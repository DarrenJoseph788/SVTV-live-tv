package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Entity(tableName = "countries")
data class CountryEntity(
    @PrimaryKey val code: String,
    val name: String,
    val flag: String,
    val region: String,
    val channelCount: Int? = null,
    val lastUpdated: Long = 0L,
    val channelsLastUpdated: Long = 0L
)

@Entity(
    tableName = "channels",
    indices = [Index(value = ["countryCode"])]
)
data class ChannelEntity(
    @PrimaryKey val id: String,
    val countryCode: String,
    val name: String,
    val normalizedName: String = "",
    val logoUrl: String?,
    val groupTitle: String,
    val streamUrl: String,
    val fallbackStreamUrlsJson: String = "[]",
    val youtubeVideoId: String? = null,
    val youtubeChannelId: String? = null,
    val youtubePageUrl: String? = null,
    val sourceFlags: String = "iptv-org",
    val orderIndex: Int
) {
    val hasHls: Boolean
        get() = streamUrl.isNotBlank()

    val hasYoutube: Boolean
        get() = !youtubeVideoId.isNullOrBlank() ||
            !youtubeChannelId.isNullOrBlank() ||
            !youtubePageUrl.isNullOrBlank()

    val isYoutubeOnly: Boolean
        get() = streamUrl.isBlank() && hasYoutube

    fun allHlsUrls(): List<String> {
        val extras = runCatching {
            Json.decodeFromString<List<String>>(fallbackStreamUrlsJson)
        }.getOrDefault(emptyList())
        return (listOf(streamUrl) + extras)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }

    fun effectiveYoutubePageUrl(): String? {
        return youtubePageUrl?.takeIf { it.isNotBlank() }
            ?: youtubeVideoId?.takeIf { it.isNotBlank() }?.let { "https://www.youtube.com/watch?v=$it" }
            ?: youtubeChannelId?.takeIf { it.isNotBlank() }?.let { "https://www.youtube.com/channel/$it/live" }
    }

    companion object {
        fun encodeUrls(urls: List<String>): String = Json.encodeToString(urls)
    }
}

@Entity(tableName = "favourites")
data class FavouriteEntity(
    @PrimaryKey val channelId: String,
    val countryCode: String,
    val countryName: String,
    val countryFlag: String,
    val channelName: String,
    val logoUrl: String?,
    val groupTitle: String,
    val streamUrl: String,
    val youtubeVideoId: String? = null,
    val youtubeChannelId: String? = null,
    val youtubePageUrl: String? = null,
    val sortOrder: Int,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "last_watched")
data class LastWatchedEntity(
    @PrimaryKey val id: Int = 0,
    val channelId: String,
    val countryCode: String,
    val countryName: String,
    val countryFlag: String,
    val channelName: String,
    val logoUrl: String?,
    val groupTitle: String,
    val streamUrl: String,
    val youtubeVideoId: String? = null,
    val youtubeChannelId: String? = null,
    val youtubePageUrl: String? = null,
    val watchedAt: Long = System.currentTimeMillis()
)
