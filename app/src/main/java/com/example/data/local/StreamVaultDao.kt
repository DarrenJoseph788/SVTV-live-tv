package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StreamVaultDao {

    // Countries
    @Query("SELECT * FROM countries ORDER BY name ASC")
    fun observeCountries(): Flow<List<CountryEntity>>

    @Query("SELECT * FROM countries ORDER BY name ASC")
    suspend fun getCountriesOnce(): List<CountryEntity>

    @Query("SELECT * FROM countries WHERE code = :code LIMIT 1")
    suspend fun getCountryByCode(code: String): CountryEntity?

    @Query("SELECT MAX(lastUpdated) FROM countries")
    suspend fun getLatestCountriesUpdate(): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCountries(countries: List<CountryEntity>)

    @Query("UPDATE countries SET channelCount = :count, channelsLastUpdated = :updatedAt WHERE code = :code")
    suspend fun updateCountryChannelMeta(code: String, count: Int, updatedAt: Long)

    @Query("UPDATE countries SET channelsLastUpdated = 0")
    suspend fun invalidateAllCountryChannelCaches()

    // Channels
    @Query("SELECT * FROM channels WHERE countryCode = :countryCode ORDER BY orderIndex ASC")
    fun observeChannelsForCountry(countryCode: String): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE countryCode = :countryCode ORDER BY orderIndex ASC")
    suspend fun getChannelsForCountryOnce(countryCode: String): List<ChannelEntity>

    @Query("SELECT * FROM channels ORDER BY RANDOM() LIMIT 1")
    suspend fun getRandomCachedChannel(): ChannelEntity?

    @Query("SELECT COUNT(*) FROM channels")
    suspend fun getTotalCachedChannelsCount(): Int

    @Query("DELETE FROM channels WHERE countryCode = :countryCode")
    suspend fun deleteChannelsForCountry(countryCode: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannels(channels: List<ChannelEntity>)

    @Transaction
    suspend fun replaceChannelsForCountry(countryCode: String, channels: List<ChannelEntity>, updatedAt: Long) {
        deleteChannelsForCountry(countryCode)
        if (channels.isNotEmpty()) {
            insertChannels(channels)
        }
        updateCountryChannelMeta(countryCode, channels.size, updatedAt)
    }

    // Favourites (persisted separately so channel cache refreshes never wipe favourites)
    @Query("SELECT * FROM favourites ORDER BY countryName ASC, sortOrder ASC, addedAt ASC")
    fun observeFavourites(): Flow<List<FavouriteEntity>>

    @Query("SELECT channelId FROM favourites")
    fun observeFavouriteIds(): Flow<List<String>>

    @Query("SELECT * FROM favourites WHERE channelId = :channelId LIMIT 1")
    suspend fun getFavouriteById(channelId: String): FavouriteEntity?

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM favourites WHERE countryCode = :countryCode")
    suspend fun getNextFavouriteSortOrder(countryCode: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavourite(favourite: FavouriteEntity)

    @Update
    suspend fun updateFavourites(favourites: List<FavouriteEntity>)

    @Query("DELETE FROM favourites WHERE channelId = :channelId")
    suspend fun deleteFavouriteById(channelId: String)

    // Last Watched
    @Query("SELECT * FROM last_watched WHERE id = 0 LIMIT 1")
    fun observeLastWatched(): Flow<LastWatchedEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLastWatched(lastWatched: LastWatchedEntity)
}
