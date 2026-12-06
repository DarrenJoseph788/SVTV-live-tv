package com.example.data.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

data class YouTubeSourceRef(
    val videoId: String? = null,
    val channelId: String? = null,
    val pageUrl: String
)

data class ParsedChannelCandidate(
    val name: String,
    val logoUrl: String?,
    val groupTitle: String,
    val hlsUrls: List<String>,
    val youtubeRefs: List<YouTubeSourceRef>,
    val sourceTag: String
)

object FamelackParser {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val watchRegex = Regex("""[?&]v=([A-Za-z0-9_-]{11})""")
    private val shortUrlRegex = Regex("""youtu\.be/([A-Za-z0-9_-]{11})""", RegexOption.IGNORE_CASE)
    private val embedVideoRegex = Regex("""youtube(?:-nocookie)?\.com/embed/([A-Za-z0-9_-]{11})""", RegexOption.IGNORE_CASE)
    private val liveVideoRegex = Regex("""youtube\.com/live/([A-Za-z0-9_-]{11})""", RegexOption.IGNORE_CASE)
    private val channelQueryRegex = Regex("""[?&]channel=(UC[A-Za-z0-9_-]{20,})""")
    private val channelPathRegex = Regex("""youtube\.com/channel/(UC[A-Za-z0-9_-]{20,})""", RegexOption.IGNORE_CASE)
    private val bareVideoIdRegex = Regex("""^[A-Za-z0-9_-]{11}$""")
    private val bareChannelIdRegex = Regex("""^UC[A-Za-z0-9_-]{20,}$""")
    private val handleRegex = Regex("""^@[A-Za-z0-9._-]+$""")

    fun parse(rawJson: String): List<ParsedChannelCandidate> {
        val root = runCatching { json.parseToJsonElement(rawJson) }.getOrNull() ?: return emptyList()
        val array: JsonArray = when (root) {
            is JsonArray -> root
            is JsonObject -> {
                (root["channels"] as? JsonArray)
                    ?: (root["data"] as? JsonArray)
                    ?: (root["items"] as? JsonArray)
                    ?: return emptyList()
            }
            else -> return emptyList()
        }

        val results = mutableListOf<ParsedChannelCandidate>()
        for (element in array) {
            val obj = element as? JsonObject ?: continue
            val candidate = parseChannelObject(obj) ?: continue
            results.add(candidate)
        }
        return results
    }

    private fun parseChannelObject(obj: JsonObject): ParsedChannelCandidate? {
        val name = firstNonBlankString(obj, "name", "title", "channel_name", "channelName", "native_name")
            ?: return null

        val logo = firstNonBlankString(obj, "logo", "logo_url", "logoUrl", "tvg_logo", "tvgLogo", "icon")
            ?.takeIf { isHttpUrl(it) }

        val category = extractCategory(obj)

        val hlsUrls = linkedSetOf<String>()
        val youtubeRefs = mutableListOf<YouTubeSourceRef>()

        // Standard famelack-channels / famelack-data fields + defensive fallbacks
        collectStreamEntries(obj["iptv_urls"], hlsUrls, youtubeRefs)
        collectStreamEntries(obj["iptvUrls"], hlsUrls, youtubeRefs)
        collectStreamEntries(obj["sources"], hlsUrls, youtubeRefs)
        collectStreamEntries(obj["streams"], hlsUrls, youtubeRefs)
        collectStreamEntries(obj["stream_urls"], hlsUrls, youtubeRefs)
        collectStreamEntries(obj["streamUrls"], hlsUrls, youtubeRefs)
        collectSingleUrl(firstNonBlankString(obj, "url", "stream_url", "streamUrl", "hls"), hlsUrls, youtubeRefs)

        collectYouTubeEntries(obj["youtube_urls"], youtubeRefs)
        collectYouTubeEntries(obj["youtubeUrls"], youtubeRefs)
        collectYouTubeEntries(obj["yt_urls"], youtubeRefs)
        collectYouTubeEntries(obj["youtube"], youtubeRefs)
        firstNonBlankString(obj, "youtube_url", "youtubeUrl")?.let { raw ->
            parseYouTubeRef(raw, null)?.let { youtubeRefs.add(it) }
        }
        firstNonBlankString(obj, "youtube_id", "youtubeId", "youtube_video_id", "videoId", "yt_id")?.let { raw ->
            parseYouTubeRef(raw, null)?.let { youtubeRefs.add(it) }
        }
        firstNonBlankString(obj, "youtube_channel_id", "youtubeChannelId", "channel_id", "channelId")?.let { chId ->
            parseYouTubeRef(chId, chId)?.let { youtubeRefs.add(it) }
        }

        val distinctYoutube = youtubeRefs.distinctBy {
            "${it.videoId.orEmpty()}|${it.channelId.orEmpty()}|${it.pageUrl}"
        }

        if (hlsUrls.isEmpty() && distinctYoutube.isEmpty()) {
            return null
        }

        return ParsedChannelCandidate(
            name = name,
            logoUrl = logo,
            groupTitle = category,
            hlsUrls = hlsUrls.toList(),
            youtubeRefs = distinctYoutube,
            sourceTag = "famelack"
        )
    }

    private fun extractCategory(obj: JsonObject): String {
        firstNonBlankString(obj, "category", "group", "group_title", "groupTitle")?.let { raw ->
            return formatCategory(raw)
        }
        val categoriesArray = obj["categories"] as? JsonArray
        if (categoriesArray != null) {
            for (item in categoriesArray) {
                val text = (item as? JsonPrimitive)?.contentOrNull?.trim()
                if (!text.isNullOrBlank()) {
                    return formatCategory(text)
                }
            }
        }
        return "General"
    }

    private fun formatCategory(raw: String): String {
        val first = raw.split(';', ',').firstOrNull { it.isNotBlank() }?.trim() ?: return "General"
        return if (first.all { it.isLowerCase() || !it.isLetter() }) {
            first.replaceFirstChar { it.uppercase() }
        } else {
            first
        }
    }

    private fun collectStreamEntries(
        element: JsonElement?,
        hlsOut: MutableSet<String>,
        youtubeOut: MutableList<YouTubeSourceRef>
    ) {
        when (element) {
            is JsonPrimitive -> collectSingleUrl(element.contentOrNull, hlsOut, youtubeOut)
            is JsonObject -> {
                val url = firstNonBlankString(element, "url", "stream_url", "streamUrl", "src")
                val type = firstNonBlankString(element, "type", "format")?.lowercase()
                if (url != null) {
                    if (type == "youtube" || isYouTubeUrl(url)) {
                        val chId = firstNonBlankString(element, "channel_id", "channelId", "youtube_channel_id", "youtubeChannelId")
                        parseYouTubeRef(url, chId)?.let { youtubeOut.add(it) }
                    } else if (isHttpUrl(url)) {
                        hlsOut.add(url)
                    }
                }
            }
            is JsonArray -> {
                for (item in element) {
                    collectStreamEntries(item, hlsOut, youtubeOut)
                }
            }
            else -> Unit
        }
    }

    private fun collectSingleUrl(
        raw: String?,
        hlsOut: MutableSet<String>,
        youtubeOut: MutableList<YouTubeSourceRef>
    ) {
        val url = raw?.trim()?.takeIf { it.isNotBlank() } ?: return
        if (isYouTubeUrl(url)) {
            parseYouTubeRef(url, null)?.let { youtubeOut.add(it) }
        } else if (isHttpUrl(url)) {
            hlsOut.add(url)
        }
    }

    private fun collectYouTubeEntries(
        element: JsonElement?,
        youtubeOut: MutableList<YouTubeSourceRef>
    ) {
        when (element) {
            is JsonPrimitive -> {
                element.contentOrNull?.trim()?.takeIf { it.isNotBlank() }?.let { raw ->
                    parseYouTubeRef(raw, null)?.let { youtubeOut.add(it) }
                }
            }
            is JsonObject -> {
                val url = firstNonBlankString(element, "url", "page_url", "pageUrl", "embed_url", "embedUrl")
                val vid = firstNonBlankString(element, "video_id", "videoId", "id", "youtube_id", "youtubeId")
                val chId = firstNonBlankString(element, "channel_id", "channelId", "youtube_channel_id", "youtubeChannelId")
                val rawInput = url ?: vid ?: chId
                if (rawInput != null) {
                    val parsed = parseYouTubeRef(rawInput, chId)
                    if (parsed != null) {
                        val merged = parsed.copy(
                            videoId = parsed.videoId ?: vid?.takeIf { bareVideoIdRegex.matches(it) },
                            channelId = parsed.channelId ?: chId?.takeIf { bareChannelIdRegex.matches(it) }
                        )
                        youtubeOut.add(merged)
                    }
                }
            }
            is JsonArray -> {
                for (item in element) {
                    collectYouTubeEntries(item, youtubeOut)
                }
            }
            else -> Unit
        }
    }

    fun parseYouTubeRef(rawInput: String, fallbackChannelId: String? = null): YouTubeSourceRef? {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return null
        val input = if (!isHttpUrl(trimmed) &&
            (trimmed.contains("youtube.com", ignoreCase = true) || trimmed.contains("youtu.be", ignoreCase = true))
        ) {
            "https://${trimmed.trimStart('/')}"
        } else {
            trimmed
        }

        val rawVideoId = watchRegex.find(input)?.groupValues?.getOrNull(1)
            ?: shortUrlRegex.find(input)?.groupValues?.getOrNull(1)
            ?: embedVideoRegex.find(input)?.groupValues?.getOrNull(1)
            ?: liveVideoRegex.find(input)?.groupValues?.getOrNull(1)
            ?: if (bareVideoIdRegex.matches(input)) input else null
        val videoId = rawVideoId?.takeUnless { it.equals("live_stream", ignoreCase = true) }

        val channelId = channelQueryRegex.find(input)?.groupValues?.getOrNull(1)
            ?: channelPathRegex.find(input)?.groupValues?.getOrNull(1)
            ?: if (bareChannelIdRegex.matches(input)) input else fallbackChannelId?.takeIf {
                bareChannelIdRegex.matches(it.trim())
            }

        val pageUrl = when {
            isHttpUrl(input) -> input
            videoId != null -> "https://www.youtube.com/watch?v=$videoId"
            channelId != null -> "https://www.youtube.com/channel/$channelId/live"
            handleRegex.matches(input) -> "https://www.youtube.com/$input/live"
            else -> return null
        }

        return YouTubeSourceRef(
            videoId = videoId,
            channelId = channelId,
            pageUrl = pageUrl
        )
    }

    private fun firstNonBlankString(obj: JsonObject, vararg keys: String): String? {
        for (key in keys) {
            val value = (obj[key] as? JsonPrimitive)?.contentOrNull?.trim()
            if (!value.isNullOrBlank()) return value
        }
        return null
    }

    private fun isYouTubeUrl(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("youtube.com") || lower.contains("youtu.be")
    }

    private fun isHttpUrl(url: String): Boolean {
        return url.startsWith("http://", ignoreCase = true) ||
            url.startsWith("https://", ignoreCase = true)
    }
}
