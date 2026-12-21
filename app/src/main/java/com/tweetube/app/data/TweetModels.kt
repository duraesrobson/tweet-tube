package com.tweetube.app.data

import java.util.Locale

data class TweetAuthor(
    val name: String,
    val screenName: String,
    val avatarUrl: String?
)

data class VideoFormat(
    val url: String,
    val container: String?,
    val bitrate: Int,
    val width: Int?,
    val height: Int?,
    val codec: String?
)

data class VideoQuality(
    val label: String,
    val url: String,
    val height: Int?,
    val bitrate: Int
)

data class TweetVideo(
    val id: String,
    val url: String,
    val thumbnailUrl: String?,
    val durationSeconds: Double?,
    val width: Int?,
    val height: Int?,
    val isGif: Boolean,
    val formats: List<VideoFormat>
) {
    /**
     * Qualidades baixáveis (apenas MP4 progressivo, sem HLS/m3u8).
     * A primeira opção é sempre a de maior bitrate.
     */
    fun qualityOptions(): List<VideoQuality> {
        val candidates = formats
            .filter { it.isMp4() }
            .map { format ->
                val resolution = format.resolution() ?: resolutionFromUrl(format.url)
                VideoQuality(
                    label = "",
                    url = format.url,
                    height = resolution?.second ?: height,
                    bitrate = format.bitrate
                )
            }
            .ifEmpty {
                val fallback = url.takeIf { it.isNotBlank() && it.isProgressiveMp4() }
                if (fallback != null) {
                    val resolution = resolutionFromUrl(fallback)
                    listOf(VideoQuality("", fallback, resolution?.second ?: height, 0))
                } else {
                    emptyList()
                }
            }
            .distinctBy { it.url }
            .sortedWith(compareByDescending<VideoQuality> { it.bitrate }.thenByDescending { it.height ?: 0 })

        // Formatos diferentes com a mesma resolução (ex.: codecs distintos) viram uma opção só.
        val deduped = ArrayList<VideoQuality>(candidates.size)
        for (candidate in candidates) {
            val duplicatedHeight = candidate.height != null && deduped.any { it.height == candidate.height }
            if (!duplicatedHeight) deduped.add(candidate)
        }

        return deduped.mapIndexed { index, quality ->
            val label = when {
                index == 0 && quality.height != null -> "Melhor · ${quality.height}p"
                index == 0 -> "Melhor"
                quality.height != null -> "${quality.height}p"
                quality.bitrate > 0 -> String.format(Locale.US, "%.1f Mbps", quality.bitrate / 1_000_000.0)
                else -> "Alternativa ${index + 1}"
            }
            quality.copy(label = label)
        }
    }

    companion object {
        private val URL_RESOLUTION_REGEX = Regex("""/(\d{2,4})x(\d{2,4})/""")

        fun resolutionFromUrl(url: String): Pair<Int, Int>? {
            val match = URL_RESOLUTION_REGEX.find(url) ?: return null
            val width = match.groupValues[1].toIntOrNull() ?: return null
            val height = match.groupValues[2].toIntOrNull() ?: return null
            return width to height
        }
    }
}

data class TweetMedia(
    val id: String,
    val text: String,
    val author: TweetAuthor,
    val videos: List<TweetVideo>,
    val source: String
)

private fun VideoFormat.resolution(): Pair<Int, Int>? {
    val w = width ?: return null
    val h = height ?: return null
    return if (w > 0 && h > 0) w to h else null
}

private fun String.isProgressiveMp4(): Boolean {
    val path = substringBefore('?').substringBefore('#').lowercase(Locale.US)
    return path.endsWith(".mp4") && !path.endsWith(".m3u8")
}

private fun VideoFormat.isMp4(): Boolean {
    if (url.isBlank()) return false
    val c = container?.lowercase(Locale.US)
    if (c == "m3u8" || c == "hls" || c == "webm") return false
    if (url.contains(".m3u8", ignoreCase = true)) return false
    return c == "mp4" || url.isProgressiveMp4()
}
