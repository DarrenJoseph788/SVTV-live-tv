package com.example.data.model

import com.example.data.local.ChannelEntity

object M3uParser {

    private val tvgLogoRegex = Regex("""tvg-logo\s*=\s*["']([^"']*)["']""", RegexOption.IGNORE_CASE)
    private val groupTitleRegex = Regex("""group-title\s*=\s*["']([^"']*)["']""", RegexOption.IGNORE_CASE)

    fun parse(countryCode: String, content: String): List<ChannelEntity> {
        val normalizedCode = countryCode.trim().uppercase()
        val lowerCode = normalizedCode.lowercase()
        val lines = content.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        val channels = mutableListOf<ChannelEntity>()
        val seenUrls = HashSet<String>()

        var pendingName: String? = null
        var pendingLogo: String? = null
        var pendingGroup = "General"

        for (line in lines) {
            if (line.startsWith("#EXTINF", ignoreCase = true)) {
                pendingLogo = tvgLogoRegex.find(line)?.groupValues?.getOrNull(1)?.trim()?.ifBlank { null }
                val rawGroup = groupTitleRegex.find(line)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                pendingGroup = rawGroup
                    .split(';')
                    .firstOrNull { it.isNotBlank() }
                    ?.trim()
                    ?.ifBlank { "General" }
                    ?: "General"
                pendingName = extractChannelName(line)
            } else if (line.startsWith("#")) {
                // Skip #EXTM3U, #EXTVLCOPT, #EXTGRP, or comments between #EXTINF and URL
                continue
            } else if (pendingName != null) {
                val streamUrl = line.trim()
                if (isHttpUrl(streamUrl) && seenUrls.add(streamUrl)) {
                    val id = "$lowerCode|$streamUrl"
                    channels.add(
                        ChannelEntity(
                            id = id,
                            countryCode = normalizedCode,
                            name = pendingName.ifBlank { "Channel ${channels.size + 1}" },
                            logoUrl = pendingLogo?.takeIf { isHttpUrl(it) },
                            groupTitle = pendingGroup,
                            streamUrl = streamUrl,
                            orderIndex = channels.size
                        )
                    )
                }
                pendingName = null
                pendingLogo = null
                pendingGroup = "General"
            }
        }

        return channels
    }

    private fun extractChannelName(extInfLine: String): String {
        var inQuotes = false
        var quoteChar = '"'
        var firstCommaIndex = -1
        for (i in extInfLine.indices) {
            val c = extInfLine[i]
            if (!inQuotes && (c == '"' || c == '\'')) {
                inQuotes = true
                quoteChar = c
            } else if (inQuotes && c == quoteChar) {
                inQuotes = false
            } else if (!inQuotes && c == ',') {
                firstCommaIndex = i
                break
            }
        }
        return if (firstCommaIndex >= 0 && firstCommaIndex < extInfLine.lastIndex) {
            extInfLine.substring(firstCommaIndex + 1).trim()
        } else {
            ""
        }
    }

    private fun isHttpUrl(url: String): Boolean {
        return url.startsWith("http://", ignoreCase = true) ||
            url.startsWith("https://", ignoreCase = true)
    }
}
