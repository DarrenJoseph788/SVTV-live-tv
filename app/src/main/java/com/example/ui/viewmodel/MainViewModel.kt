package com.example.ui.viewmodel

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ads.AdManager
import com.example.ads.ConsentUiState
import com.example.data.local.ChannelEntity
import com.example.data.local.CountryEntity
import com.example.data.local.FavouriteEntity
import com.example.data.local.LastWatchedEntity
import com.example.data.local.LaunchDestination
import com.example.data.local.StreamVaultDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.RegionLookup
import com.example.data.remote.NetworkModule
import com.example.data.repository.StreamVaultRepository
import com.example.player.PlayerUiState
import com.example.player.StreamPlayerController
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CountriesUiState(
    val countries: List<CountryEntity> = emptyList(),
    val searchQuery: String = "",
    val selectedRegion: String = "All",
    val isLoading: Boolean = false,
    val isPickingRandom: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
) {
    val filteredCountries: List<CountryEntity>
        get() = countries.filter { country ->
            val matchesRegion = selectedRegion == "All" || country.region == selectedRegion
            val query = searchQuery.trim()
            val matchesSearch = query.isEmpty() ||
                country.name.contains(query, ignoreCase = true) ||
                country.code.contains(query, ignoreCase = true)
            matchesRegion && matchesSearch
        }
}

data class ChannelsUiState(
    val country: CountryEntity? = null,
    val channels: List<ChannelEntity> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: String = "All",
    val isLoading: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
) {
    val youtubeCount: Int
        get() = channels.count { it.hasYoutube }

    val categories: List<String>
        get() {
            val distinct = channels.map { it.groupTitle.ifBlank { "General" } }
                .distinct()
                .sorted()
            val ytChip = if (youtubeCount > 0 && distinct.none { it.equals("YouTube", ignoreCase = true) }) {
                listOf("YouTube")
            } else {
                emptyList()
            }
            return listOf("All") + ytChip + distinct
        }

    val filteredChannels: List<ChannelEntity>
        get() = channels.filter { channel ->
            val matchesCat = when (selectedCategory) {
                "All" -> true
                "YouTube" -> channel.hasYoutube || channel.groupTitle.equals("YouTube", ignoreCase = true)
                else -> channel.groupTitle == selectedCategory
            }
            val query = searchQuery.trim()
            val matchesSearch = query.isEmpty() ||
                channel.name.contains(query, ignoreCase = true) ||
                channel.groupTitle.contains(query, ignoreCase = true)
            matchesCat && matchesSearch
        }
}

data class CountryFavouritesGroup(
    val countryCode: String,
    val countryName: String,
    val countryFlag: String,
    val items: List<FavouriteEntity>
)

data class FavouritesUiState(
    val groups: List<CountryFavouritesGroup> = emptyList(),
    val lastWatched: LastWatchedEntity? = null
)

data class SettingsUiState(
    val launchDestination: LaunchDestination = LaunchDestination.COUNTRIES,
    val lastCountryCode: String? = null,
    val lastCountryName: String? = null,
    val cachedCountriesCount: Int = 0,
    val cachedChannelsCount: Int = 0,
    val iptvOrgEnabled: Boolean = true,
    val famelackEnabled: Boolean = true,
    val isRefreshingChannels: Boolean = false,
    val consentUiState: ConsentUiState = ConsentUiState(),
    val feedbackMessage: String? = null
)

enum class StartupRouteTarget {
    PENDING,
    COUNTRIES,
    CHANNELS,
    FAVOURITES
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = StreamVaultDatabase.getInstance(application)
    private val prefsRepo = UserPreferencesRepository(application)
    val repository = StreamVaultRepository(
        dao = database.dao(),
        iptvApi = NetworkModule.apiService,
        famelackClient = NetworkModule.famelackClient,
        prefsRepo = prefsRepo
    )
    val adManager = AdManager(application, prefsRepo)
    val playerController = StreamPlayerController(application, repository, adManager)

    private var channelsObserveJob: Job? = null

    private val _startupTarget = MutableStateFlow(StartupRouteTarget.PENDING)
    val startupTarget: StateFlow<StartupRouteTarget> = _startupTarget.asStateFlow()

    private val _countrySearch = MutableStateFlow("")
    private val _selectedRegion = MutableStateFlow("All")
    private val _countriesLoading = MutableStateFlow(false)
    private val _pickingRandom = MutableStateFlow(false)
    private val _countriesStatus = MutableStateFlow<String?>(null)
    private val _countriesError = MutableStateFlow<String?>(null)

    private val _selectedCountry = MutableStateFlow<CountryEntity?>(null)
    private val _countryChannels = MutableStateFlow<List<ChannelEntity>>(emptyList())
    private val _channelSearch = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow("All")
    private val _channelsLoading = MutableStateFlow(false)
    private val _channelsStatus = MutableStateFlow<String?>(null)
    private val _channelsError = MutableStateFlow<String?>(null)

    private val _cachedChannelsCount = MutableStateFlow(0)
    private val _isRefreshingSettingsChannels = MutableStateFlow(false)
    private val _settingsFeedback = MutableStateFlow<String?>(null)

    val playerState: StateFlow<PlayerUiState> = playerController.state

    val favouriteIds: StateFlow<Set<String>> = repository.observeFavouriteIds()
        .combine(MutableStateFlow(Unit)) { ids, _ -> ids.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val countriesUiState: StateFlow<CountriesUiState> = combine(
        repository.observeCountries(),
        _countrySearch,
        _selectedRegion,
        _countriesLoading,
        _pickingRandom,
        _countriesStatus,
        _countriesError
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        CountriesUiState(
            countries = values[0] as List<CountryEntity>,
            searchQuery = values[1] as String,
            selectedRegion = values[2] as String,
            isLoading = values[3] as Boolean,
            isPickingRandom = values[4] as Boolean,
            statusMessage = values[5] as String?,
            errorMessage = values[6] as String?
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CountriesUiState())

    val channelsUiState: StateFlow<ChannelsUiState> = combine(
        _selectedCountry,
        _countryChannels,
        _channelSearch,
        _selectedCategory,
        _channelsLoading,
        _channelsStatus,
        _channelsError
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        ChannelsUiState(
            country = values[0] as CountryEntity?,
            channels = values[1] as List<ChannelEntity>,
            searchQuery = values[2] as String,
            selectedCategory = values[3] as String,
            isLoading = values[4] as Boolean,
            statusMessage = values[5] as String?,
            errorMessage = values[6] as String?
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ChannelsUiState())

    val favouritesUiState: StateFlow<FavouritesUiState> = combine(
        repository.observeFavourites(),
        repository.observeLastWatched()
    ) { favs, lastWatched ->
        val grouped = favs
            .groupBy { it.countryCode }
            .map { (code, items) ->
                val first = items.first()
                CountryFavouritesGroup(
                    countryCode = code,
                    countryName = first.countryName,
                    countryFlag = first.countryFlag,
                    items = items.sortedBy { it.sortOrder }
                )
            }
            .sortedBy { it.countryName }
        FavouritesUiState(groups = grouped, lastWatched = lastWatched)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FavouritesUiState())

    val settingsUiState: StateFlow<SettingsUiState> = combine(
        prefsRepo.prefsFlow,
        repository.observeCountries(),
        _cachedChannelsCount,
        _isRefreshingSettingsChannels,
        adManager.consentState,
        _settingsFeedback
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val prefs = values[0] as com.example.data.local.UserPrefsSnapshot
        @Suppress("UNCHECKED_CAST")
        val countries = values[1] as List<CountryEntity>
        val channelCount = values[2] as Int
        val refreshing = values[3] as Boolean
        val consent = values[4] as ConsentUiState
        val feedback = values[5] as String?

        val lastCountry = prefs.lastCountryCode?.let { code ->
            countries.firstOrNull { it.code.equals(code, ignoreCase = true) }
        }
        SettingsUiState(
            launchDestination = prefs.launchDestination,
            lastCountryCode = prefs.lastCountryCode,
            lastCountryName = lastCountry?.name,
            cachedCountriesCount = countries.size,
            cachedChannelsCount = channelCount,
            iptvOrgEnabled = prefs.iptvOrgEnabled,
            famelackEnabled = prefs.famelackEnabled,
            isRefreshingChannels = refreshing,
            consentUiState = consent,
            feedbackMessage = feedback
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsUiState())

    init {
        viewModelScope.launch {
            val prefs = prefsRepo.getSnapshotOnce()
            refreshCountries(forceRefresh = false)
            _cachedChannelsCount.value = repository.getTotalCachedChannelsCount()

            val lastCode = prefs.lastCountryCode
            if (lastCode != null) {
                loadCountryByCode(lastCode, forceRefresh = false)
            }

            _startupTarget.value = when (prefs.launchDestination) {
                LaunchDestination.FAVOURITES -> StartupRouteTarget.FAVOURITES
                LaunchDestination.COUNTRIES -> {
                    if (lastCode != null) StartupRouteTarget.CHANNELS else StartupRouteTarget.COUNTRIES
                }
            }
        }
    }

    fun initializeAdsAndConsent(activity: Activity) {
        playerController.attachActivityProvider { activity }
        adManager.initializeConsentAndAds(activity)
    }

    fun refreshCountries(forceRefresh: Boolean = true) {
        viewModelScope.launch {
            _countriesLoading.value = true
            _countriesError.value = null
            _countriesStatus.value = null
            val outcome = repository.refreshCountries(forceRefresh)
            _countriesLoading.value = false
            if (outcome.isOfflineFallback) {
                if (outcome.data.isNotEmpty()) {
                    _countriesStatus.value = outcome.errorMessage
                } else {
                    _countriesError.value = outcome.errorMessage
                }
            }
            _cachedChannelsCount.value = repository.getTotalCachedChannelsCount()
        }
    }

    fun onCountrySearchChanged(query: String) {
        _countrySearch.value = query
    }

    fun onRegionSelected(region: String) {
        _selectedRegion.value = region
    }

    fun selectCountry(country: CountryEntity, onReady: () -> Unit = {}) {
        viewModelScope.launch {
            prefsRepo.setLastCountryCode(country.code)
            loadCountryInternal(country, forceRefresh = false)
            onReady()
        }
    }

    private suspend fun loadCountryByCode(code: String, forceRefresh: Boolean) {
        val country = repository.getCountryByCode(code) ?: CountryEntity(
            code = code.uppercase(),
            name = code.uppercase(),
            flag = RegionLookup.flagEmoji(code, null),
            region = RegionLookup.regionForCountryCode(code)
        )
        loadCountryInternal(country, forceRefresh)
    }

    private fun loadCountryInternal(country: CountryEntity, forceRefresh: Boolean) {
        _selectedCountry.value = country
        _selectedCategory.value = "All"
        _channelSearch.value = ""
        _channelsError.value = null
        _channelsStatus.value = null

        channelsObserveJob?.cancel()
        channelsObserveJob = viewModelScope.launch {
            repository.observeChannelsForCountry(country.code).collect { list ->
                _countryChannels.value = list
            }
        }

        viewModelScope.launch {
            _channelsLoading.value = true
            val outcome = repository.loadChannelsForCountry(country.code, forceRefresh = forceRefresh)
            _channelsLoading.value = false
            repository.getCountryByCode(country.code)?.let { updated ->
                _selectedCountry.value = updated
            }
            if (outcome.isOfflineFallback) {
                if (outcome.data.isNotEmpty()) {
                    _channelsStatus.value = outcome.errorMessage
                } else {
                    _channelsError.value = outcome.errorMessage
                }
            } else if (outcome.data.isEmpty()) {
                _channelsError.value = outcome.errorMessage
                    ?: "No streams found for ${country.name}."
            }
            _cachedChannelsCount.value = repository.getTotalCachedChannelsCount()
        }
    }

    fun refreshCurrentCountryChannels() {
        val country = _selectedCountry.value ?: return
        loadCountryInternal(country, forceRefresh = true)
    }

    fun onChannelSearchChanged(query: String) {
        _channelSearch.value = query
    }

    fun onCategorySelected(category: String) {
        _selectedCategory.value = category
    }

    fun playRandomChannel(onNavigateToChannels: () -> Unit) {
        if (_pickingRandom.value) return
        viewModelScope.launch {
            _pickingRandom.value = true
            _countriesError.value = null
            val result = repository.pickRandomWorkingChannel()
            _pickingRandom.value = false
            result.onSuccess { (country, channel) ->
                prefsRepo.setLastCountryCode(country.code)
                loadCountryInternal(country, forceRefresh = false)
                val cachedList = repository.loadChannelsForCountry(country.code, false).data
                playerController.playChannel(
                    channel = channel,
                    countryName = country.name,
                    countryFlag = country.flag,
                    playlist = cachedList.ifEmpty { listOf(channel) },
                    countAsChannelChange = true
                )
                onNavigateToChannels()
            }.onFailure { err ->
                _countriesError.value = err.message ?: "Could not find a live channel right now."
            }
        }
    }

    fun playChannelFromCountryList(channel: ChannelEntity) {
        val country = _selectedCountry.value
        val countryName = country?.name ?: channel.countryCode
        val countryFlag = country?.flag ?: RegionLookup.flagEmoji(channel.countryCode, null)
        val currentList = channelsUiState.value.filteredChannels.ifEmpty { _countryChannels.value }
        playerController.playChannel(
            channel = channel,
            countryName = countryName,
            countryFlag = countryFlag,
            playlist = currentList,
            countAsChannelChange = true
        )
    }

    fun playFavourite(favourite: FavouriteEntity, allFavourites: List<FavouriteEntity>) {
        val playlist = allFavourites.map { fav ->
            ChannelEntity(
                id = fav.channelId,
                countryCode = fav.countryCode,
                name = fav.channelName,
                logoUrl = fav.logoUrl,
                groupTitle = fav.groupTitle,
                streamUrl = fav.streamUrl,
                youtubeVideoId = fav.youtubeVideoId,
                youtubeChannelId = fav.youtubeChannelId,
                youtubePageUrl = fav.youtubePageUrl,
                orderIndex = fav.sortOrder
            )
        }
        val target = playlist.firstOrNull { it.id == favourite.channelId } ?: return
        playerController.playChannel(
            channel = target,
            countryName = favourite.countryName,
            countryFlag = favourite.countryFlag,
            playlist = playlist,
            countAsChannelChange = true
        )
    }

    fun playLastWatched() {
        val last = favouritesUiState.value.lastWatched ?: return
        val channel = ChannelEntity(
            id = last.channelId,
            countryCode = last.countryCode,
            name = last.channelName,
            logoUrl = last.logoUrl,
            groupTitle = last.groupTitle,
            streamUrl = last.streamUrl,
            youtubeVideoId = last.youtubeVideoId,
            youtubeChannelId = last.youtubeChannelId,
            youtubePageUrl = last.youtubePageUrl,
            orderIndex = 0
        )
        viewModelScope.launch {
            val cached = repository.loadChannelsForCountry(last.countryCode, forceRefresh = false).data
            playerController.playChannel(
                channel = channel,
                countryName = last.countryName,
                countryFlag = last.countryFlag,
                playlist = cached.ifEmpty { listOf(channel) },
                countAsChannelChange = true
            )
        }
    }

    fun toggleFavourite(channel: ChannelEntity) {
        viewModelScope.launch {
            val country = _selectedCountry.value?.takeIf { it.code == channel.countryCode }
                ?: repository.getCountryByCode(channel.countryCode)
            repository.toggleFavourite(channel, country)
        }
    }

    fun removeFavourite(favourite: FavouriteEntity) {
        viewModelScope.launch {
            repository.removeFavourite(favourite.channelId)
        }
    }

    fun restoreFavourite(favourite: FavouriteEntity) {
        viewModelScope.launch {
            repository.restoreFavourite(favourite)
        }
    }

    fun reorderFavouritesInGroup(reorderedGroup: List<FavouriteEntity>) {
        viewModelScope.launch {
            repository.reorderFavouritesInGroup(reorderedGroup)
        }
    }

    fun setLaunchDestination(destination: LaunchDestination) {
        viewModelScope.launch {
            prefsRepo.setLaunchDestination(destination)
        }
    }

    fun setIptvOrgEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setIptvOrgEnabled(enabled)
            repository.invalidateChannelCaches()
            _selectedCountry.value?.let { loadCountryInternal(it, forceRefresh = true) }
        }
    }

    fun setFamelackEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setFamelackEnabled(enabled)
            repository.invalidateChannelCaches()
            _selectedCountry.value?.let { loadCountryInternal(it, forceRefresh = true) }
        }
    }

    fun refreshChannelsFromSettings() {
        viewModelScope.launch {
            _isRefreshingSettingsChannels.value = true
            repository.refreshCountries(forceRefresh = true)
            repository.invalidateChannelCaches()
            val country = _selectedCountry.value
                ?: prefsRepo.getSnapshotOnce().lastCountryCode?.let { repository.getCountryByCode(it) }
            val count = if (country != null) {
                val res = repository.loadChannelsForCountry(country.code, forceRefresh = true)
                val updatedCountry = repository.getCountryByCode(country.code) ?: country
                if (_selectedCountry.value == null) {
                    loadCountryInternal(updatedCountry, forceRefresh = false)
                } else {
                    _selectedCountry.value = updatedCountry
                }
                res.data.size
            } else {
                0
            }
            _cachedChannelsCount.value = repository.getTotalCachedChannelsCount()
            _isRefreshingSettingsChannels.value = false
            _settingsFeedback.value = if (country != null) {
                "Refreshed $count channels for ${country.name}"
            } else {
                "Country directory refreshed"
            }
        }
    }

    fun openUmpConsentForm(activity: Activity) {
        adManager.openConsentForm(activity) { message ->
            _settingsFeedback.value = message
        }
    }

    fun clearSettingsFeedback() {
        _settingsFeedback.value = null
    }

    override fun onCleared() {
        super.onCleared()
        playerController.release()
    }
}
