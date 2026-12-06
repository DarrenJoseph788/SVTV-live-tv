package com.example.data.model

import com.example.data.local.ChannelEntity

object ChannelMerger {

    private val whitespaceOrPunctRegex = Regex("""[^a-z0-9]""")
    private val qualityTagRegex = Regex("""\s*[\(\[]\s*\d{3,4}p\s*[\)\]]""", RegexOption.IGNORE_CASE)

    fun normalizeName(name: String): String {
        val noQuality = qualityTagRegex.replace(name, "")
        val stripped = noQuality
            .lowercase()
            .replace("tv", "")
            .replace("hd", "")
            .replace(whitespaceOrPunctRegex, "")
        return stripped.ifBlank {
            name.lowercase().replace(whitespaceOrPunctRegex, "").ifBlank { "channel" }
        }
    }

    fun fromIptvOrg(channels: List<ChannelEntity>): List<ParsedChannelCandidate> {
        return channels.map { ch ->
            ParsedChannelCandidate(
                name = ch.name,
                logoUrl = ch.logoUrl,
                groupTitle = ch.groupTitle.ifBlank { "General" },
                hlsUrls = listOfNotNull(ch.streamUrl.takeIf { it.isNotBlank() }),
                youtubeRefs = emptyList(),
                sourceTag = "iptv-org"
            )
        }
    }

    fun merge(
        countryCode: String,
        iptvOrgCandidates: List<ParsedChannelCandidate>,
        famelackCandidates: List<ParsedChannelCandidate>
    ): List<ChannelEntity> {
        val code = countryCode.trim().uppercase()
        val lowerCode = code.lowercase()

        class MutableMergedEntry(
            val normalizedName: String,
            var displayName: String,
            var logoUrl: String?,
            var groupTitle: String,
            val hlsUrls: LinkedHashSet<String> = linkedSetOf(),
            val youtubeRefs: MutableList<YouTubeSourceRef> = mutableListOf(),
            val sources: LinkedHashSet<String> = linkedSetOf()
        )

        val mergedMap = LinkedHashMap<String, MutableMergedEntry>()

        fun addCandidate(candidate: ParsedChannelCandidate) {
            val norm = normalizeName(candidate.name)
            val existing = mergedMap[norm]
            if (existing == null) {
                mergedMap[norm] = MutableMergedEntry(
                    normalizedName = norm,
                    displayName = qualityTagRegex.replace(candidate.name, "").trim()
                        .ifBlank { candidate.name.trim() },
                    logoUrl = candidate.logoUrl,
                    groupTitle = candidate.groupTitle.ifBlank { "General" },
                    hlsUrls = LinkedHashSet(candidate.hlsUrls),
                    youtubeRefs = candidate.youtubeRefs.toMutableList(),
                    sources = linkedSetOf(candidate.sourceTag)
                )
            } else {
                // Keep cleaner display name if existing lacked one or had extra tags
                val cleanNewName = qualityTagRegex.replace(candidate.name, "").trim()
                if (existing.displayName.isBlank() && cleanNewName.isNotBlank()) {
                    existing.displayName = cleanNewName
                }
                if (existing.logoUrl.isNullOrBlank() && !candidate.logoUrl.isNullOrBlank()) {
                    existing.logoUrl = candidate.logoUrl
                }
                if (existing.groupTitle.equals("General", ignoreCase = true) &&
                    !candidate.groupTitle.equals("General", ignoreCase = true) &&
                    candidate.groupTitle.isNotBlank()
                ) {
                    existing.groupTitle = candidate.groupTitle
                }
                existing.hlsUrls.addAll(candidate.hlsUrls)
                existing.youtubeRefs.addAll(candidate.youtubeRefs)
                existing.sources.add(candidate.sourceTag)
            }
        }

        // Process iptv-org first so its HLS streams take priority, then merge Famelack
        iptvOrgCandidates.forEach(::addCandidate)
        famelackCandidates.forEach(::addCandidate)

        return mergedMap.values.mapIndexed { index, entry ->
            val allHls = entry.hlsUrls.toList()
            val primaryHls = allHls.firstOrNull().orEmpty()
            val extraHls = if (allHls.size > 1) allHls.drop(1) else emptyList()

            val bestYoutube = entry.youtubeRefs.firstOrNull { !it.videoId.isNullOrBlank() }
                ?: entry.youtubeRefs.firstOrNull()

            ChannelEntity(
                id = "$lowerCode|${entry.normalizedName}",
                countryCode = code,
                name = entry.displayName,
                normalizedName = entry.normalizedName,
                logoUrl = entry.logoUrl,
                groupTitle = entry.groupTitle,
                streamUrl = primaryHls,
                fallbackStreamUrlsJson = ChannelEntity.encodeUrls(extraHls),
                youtubeVideoId = bestYoutube?.videoId,
                youtubeChannelId = bestYoutube?.channelId,
                youtubePageUrl = bestYoutube?.pageUrl,
                sourceFlags = entry.sources.joinToString("+"),
                orderIndex = index
            )
        }
    }
}
