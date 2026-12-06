package com.example.data.repository

import com.example.data.local.ChannelEntity
import com.example.data.local.CountryEntity
import com.example.data.local.FavouriteEntity
import com.example.data.local.LastWatchedEntity
import com.example.data.local.StreamVaultDao
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.ChannelMerger
import com.example.data.model.FamelackParser
import com.example.data.model.M3uParser
import com.example.data.model.ParsedChannelCandidate
import com.example.data.model.RegionLookup
import com.example.data.remote.FamelackClient
import com.example.data.remote.IptvApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

data class SyncOutcome<T>(
    val data: T,
    val fromCache: Boolean,
    val isOfflineFallback: Boolean,
    val errorMessage: String? = null
)

class StreamVaultRepository(
    private val dao: StreamVaultDao,
    private val iptvApi: IptvApiService,
    private val famelackClient: FamelackClient,
    private val prefsRepo: UserPreferencesRepository
) {

    companion object {
        const val CACHE_TTL_MS = 24L * 60L * 60L * 1000L // 24 hours
    }

    fun observeCountries(): Flow<List<CountryEntity>> = dao.observeCountries()

    fun observeChannelsForCountry(countryCode: String): Flow<List<ChannelEntity>> =
        dao.observeChannelsForCountry(countryCode.uppercase())

    fun observeFavourites(): Flow<List<FavouriteEntity>> = dao.observeFavourites()

    fun observeFavouriteIds(): Flow<List<String>> = dao.observeFavouriteIds()

    fun observeLastWatched(): Flow<LastWatchedEntity?> = dao.observeLastWatched()

    suspend fun getCountryByCode(code: String): CountryEntity? =
        dao.getCountryByCode(code.uppercase())

    suspend fun getTotalCachedChannelsCount(): Int = dao.getTotalCachedChannelsCount()

    suspend fun invalidateChannelCaches() {
        withContext(Dispatchers.IO) {
            dao.invalidateAllCountryChannelCaches()
        }
    }

    suspend fun refreshCountries(forceRefresh: Boolean = false): SyncOutcome<List<CountryEntity>> =
        withContext(Dispatchers.IO) {
            val existing = dao.getCountriesOnce()
            val existingMap = existing.associateBy { it.code }
            val latestUpdate = dao.getLatestCountriesUpdate() ?: 0L
            val now = System.currentTimeMillis()
            val isFresh = existing.isNotEmpty() && (now - latestUpdate) < CACHE_TTL_MS

            if (!forceRefresh && isFresh) {
                return@withContext SyncOutcome(
                    data = existing,
                    fromCache = true,
                    isOfflineFallback = false
                )
            }

            return@withContext try {
                val remoteCountries = iptvApi.getCountries()
                val entities = remoteCountries
                    .filter { it.code.isNotBlank() && it.name.isNotBlank() }
                    .map { dto ->
                        val code = dto.code.trim().uppercase()
                        val prev = existingMap[code]
                        CountryEntity(
                            code = code,
                            name = dto.name.trim(),
                            flag = RegionLookup.flagEmoji(code, dto.flag),
                            region = RegionLookup.regionForCountryCode(code),
                            channelCount = prev?.channelCount,
                            lastUpdated = now,
                            channelsLastUpdated = prev?.channelsLastUpdated ?: 0L
                        )
                    }
                    .sortedBy { it.name }

                dao.upsertCountries(entities)
                SyncOutcome(
                    data = entities,
                    fromCache = false,
                    isOfflineFallback = false
                )
            } catch (e: Exception) {
                if (existing.isNotEmpty()) {
                    SyncOutcome(
                        data = existing,
                        fromCache = true,
                        isOfflineFallback = true,
                        errorMessage = "Showing cached countries (offline)"
                    )
                } else {
                    SyncOutcome(
                        data = emptyList(),
                        fromCache = false,
                        isOfflineFallback = true,
                        errorMessage = e.localizedMessage ?: "Unable to load countries"
                    )
                }
            }
        }

    private suspend fun fetchFamelackCandidates(lowerCode: String): Result<List<ParsedChannelCandidate>> {
        val urls = listOf(
            FamelackClient.primaryChannelsUrl(lowerCode),
            FamelackClient.famelackDataRawUrl(lowerCode),
            FamelackClient.famelackDataTvUrl(lowerCode)
        )
        val collected = mutableListOf<ParsedChannelCandidate>()
        var anySucceeded = false
        var lastError: Throwable? = null

        for (url in urls) {
            val attempt = runCatching {
                val rawJson = famelackClient.getCountryChannelsByUrl(url).use { it.string() }
                FamelackParser.parse(rawJson)
            }
            attempt.onSuccess { list ->
                anySucceeded = true
                if (list.isNotEmpty()) {
                    collected.addAll(list)
                }
            }.onFailure { err ->
                lastError = err
            }
            if (collected.any { it.youtubeRefs.isNotEmpty() }) {
                break
            }
        }

        return if (collected.isNotEmpty() || anySucceeded) {
            Result.success(collected)
        } else {
            Result.failure(lastError ?: IllegalStateException("Unable to load Famelack channels"))
        }
    }

    suspend fun loadChannelsForCountry(
        countryCode: String,
        forceRefresh: Boolean = false
    ): SyncOutcome<List<ChannelEntity>> = withContext(Dispatchers.IO) {
        val code = countryCode.trim().uppercase()
        val lowerCode = code.lowercase()
        val country = dao.getCountryByCode(code)
        val cached = dao.getChannelsForCountryOnce(code)
        val now = System.currentTimeMillis()
        val lastUpdated = country?.channelsLastUpdated ?: 0L
        val isFresh = lastUpdated > 0L && (now - lastUpdated) < CACHE_TTL_MS

        if (!forceRefresh && isFresh && (cached.isNotEmpty() || country?.channelCount == 0)) {
            return@withContext SyncOutcome(
                data = cached,
                fromCache = true,
                isOfflineFallback = false
            )
        }

        val prefs = prefsRepo.getSnapshotOnce()
        val useIptvOrg = prefs.iptvOrgEnabled
        val useFamelack = prefs.famelackEnabled

        if (!useIptvOrg && !useFamelack) {
            dao.replaceChannelsForCountry(code, emptyList(), now)
            return@withContext SyncOutcome(
                data = emptyList(),
                fromCache = false,
                isOfflineFallback = false,
                errorMessage = "All data sources are disabled in Settings."
            )
        }

        return@withContext coroutineScope {
            val iptvDeferred = async {
                if (!useIptvOrg) {
                    Result.success(emptyList<ParsedChannelCandidate>())
                } else {
                    runCatching {
                        val rawM3u = iptvApi.getCountryPlaylist(lowerCode).use { it.string() }
                        ChannelMerger.fromIptvOrg(M3uParser.parse(code, rawM3u))
                    }
                }
            }
            val famelackDeferred = async {
                if (!useFamelack) {
                    Result.success(emptyList<ParsedChannelCandidate>())
                } else {
                    fetchFamelackCandidates(lowerCode)
                }
            }

            val iptvRes = iptvDeferred.await()
            val famelackRes = famelackDeferred.await()

            val iptvFailed = useIptvOrg && iptvRes.isFailure
            val famelackFailed = useFamelack && famelackRes.isFailure
            val allEnabledFailed = (!useIptvOrg || iptvFailed) && (!useFamelack || famelackFailed)

            if (allEnabledFailed) {
                val err = iptvRes.exceptionOrNull() ?: famelackRes.exceptionOrNull()
                if (cached.isNotEmpty()) {
                    return@coroutineScope SyncOutcome(
                        data = cached,
                        fromCache = true,
                        isOfflineFallback = true,
                        errorMessage = "Offline — showing cached channels"
                    )
                } else {
                    return@coroutineScope SyncOutcome(
                        data = emptyList(),
                        fromCache = false,
                        isOfflineFallback = true,
                        errorMessage = err?.localizedMessage ?: "Unable to load channels for $code"
                    )
                }
            }

            val merged = ChannelMerger.merge(
                countryCode = code,
                iptvOrgCandidates = iptvRes.getOrDefault(emptyList()),
                famelackCandidates = famelackRes.getOrDefault(emptyList())
            )
            // Only mark cache fresh if no enabled source failed, so partial outages retry next open
            val partialWarning = when {
                famelackFailed -> "Famelack source unavailable — showing iptv-org channels"
                iptvFailed -> "iptv-org source unavailable — showing Famelack channels"
                else -> null
            }
            val cacheTimestamp = if (partialWarning == null) now else 0L
            dao.replaceChannelsForCountry(code, merged, cacheTimestamp)

            SyncOutcome(
                data = merged,
                fromCache = false,
                isOfflineFallback = partialWarning != null,
                errorMessage = partialWarning
            )
        }
    }

    suspend fun pickRandomWorkingChannel(): Result<Pair<CountryEntity, ChannelEntity>> =
        withContext(Dispatchers.IO) {
            var countries = dao.getCountriesOnce()
            if (countries.isEmpty()) {
                val synced = refreshCountries(forceRefresh = true)
                countries = synced.data
            }
            if (countries.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("No countries available"))
            }

            val countryMap = countries.associateBy { it.code }
            val candidateCodes = countries
                .filter { (it.channelCount ?: 1) > 0 }
                .shuffled()
                .take(8)

            for (candidate in candidateCodes) {
                val outcome = loadChannelsForCountry(candidate.code, forceRefresh = false)
                if (outcome.data.isNotEmpty()) {
                    val hlsPreferred = outcome.data.filter { it.hasHls }
                    val chosen = (hlsPreferred.ifEmpty { outcome.data }).random()
                    val freshCountry = dao.getCountryByCode(candidate.code) ?: candidate
                    return@withContext Result.success(freshCountry to chosen)
                }
            }

            val fallbackChannel = dao.getRandomCachedChannel()
            if (fallbackChannel != null) {
                val fallbackCountry = countryMap[fallbackChannel.countryCode]
                    ?: CountryEntity(
                        code = fallbackChannel.countryCode,
                        name = fallbackChannel.countryCode,
                        flag = RegionLookup.flagEmoji(fallbackChannel.countryCode, null),
                        region = RegionLookup.regionForCountryCode(fallbackChannel.countryCode)
                    )
                return@withContext Result.success(fallbackCountry to fallbackChannel)
            }

            Result.failure(IllegalStateException("No playable channels found. Check your connection."))
        }

    suspend fun toggleFavourite(channel: ChannelEntity, country: CountryEntity?) {
        withContext(Dispatchers.IO) {
            val existing = dao.getFavouriteById(channel.id)
            if (existing != null) {
                dao.deleteFavouriteById(channel.id)
            } else {
                val resolvedCountry = country ?: dao.getCountryByCode(channel.countryCode)
                val countryName = resolvedCountry?.name ?: channel.countryCode
                val countryFlag = resolvedCountry?.flag
                    ?: RegionLookup.flagEmoji(channel.countryCode, null)
                val nextOrder = dao.getNextFavouriteSortOrder(channel.countryCode)
                dao.upsertFavourite(
                    FavouriteEntity(
                        channelId = channel.id,
                        countryCode = channel.countryCode,
                        countryName = countryName,
                        countryFlag = countryFlag,
                        channelName = channel.name,
                        logoUrl = channel.logoUrl,
                        groupTitle = channel.groupTitle,
                        streamUrl = channel.streamUrl,
                        youtubeVideoId = channel.youtubeVideoId,
                        youtubeChannelId = channel.youtubeChannelId,
                        youtubePageUrl = channel.youtubePageUrl,
                        sortOrder = nextOrder
                    )
                )
            }
        }
    }

    suspend fun removeFavourite(channelId: String) {
        withContext(Dispatchers.IO) {
            dao.deleteFavouriteById(channelId)
        }
    }

    suspend fun restoreFavourite(favourite: FavouriteEntity) {
        withContext(Dispatchers.IO) {
            dao.upsertFavourite(favourite)
        }
    }

    suspend fun reorderFavouritesInGroup(reorderedGroup: List<FavouriteEntity>) {
        withContext(Dispatchers.IO) {
            val updated = reorderedGroup.mapIndexed { index, item ->
                item.copy(sortOrder = index)
            }
            dao.updateFavourites(updated)
        }
    }

    suspend fun saveLastWatched(
        channel: ChannelEntity,
        countryName: String,
        countryFlag: String
    ) {
        withContext(Dispatchers.IO) {
            dao.upsertLastWatched(
                LastWatchedEntity(
                    id = 0,
                    channelId = channel.id,
                    countryCode = channel.countryCode,
                    countryName = countryName,
                    countryFlag = countryFlag,
                    channelName = channel.name,
                    logoUrl = channel.logoUrl,
                    groupTitle = channel.groupTitle,
                    streamUrl = channel.streamUrl,
                    youtubeVideoId = channel.youtubeVideoId,
                    youtubeChannelId = channel.youtubeChannelId,
                    youtubePageUrl = channel.youtubePageUrl,
                    watchedAt = System.currentTimeMillis()
                )
            )
        }
    }
}
