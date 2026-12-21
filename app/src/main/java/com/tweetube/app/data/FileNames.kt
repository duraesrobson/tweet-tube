package com.tweetube.app.data

object FileNames {
    /** Só letras, números, espaço e pontuação segura; o resto vira espaço. */
    private val INVALID_CHARS = Regex("""[^\p{L}\p{N} ._\-()\[\]]""")
    private val MULTIPLE_SPACES = Regex("""\s+""")

    fun sanitizePart(raw: String, maxLength: Int): String {
        var cleaned = raw.replace(INVALID_CHARS, " ").replace(MULTIPLE_SPACES, " ").trim()
        cleaned = cleaned.trim('.', ' ', '-')
        if (cleaned.isEmpty()) return ""
        if (cleaned.length <= maxLength) return cleaned
        return cleaned.take(maxLength).trim().trimEnd('.', ' ', '-')
    }

    fun build(
        authorName: String,
        authorHandle: String,
        text: String,
        tweetId: String,
        videoIndex: Int,
        videoCount: Int
    ): String {
        val who = sanitizePart(authorName.ifBlank { authorHandle.ifBlank { "tweet" } }, 28)
        val snippet = sanitizePart(text, 40)
        val id = sanitizePart(tweetId, 24).ifBlank { "tweet" }
        val parts = buildString {
            append(who.ifBlank { "tweet" })
            if (snippet.isNotEmpty()) {
                append(" - ")
                append(snippet)
            }
            append(" [")
            append(id)
            append("]")
            if (videoCount > 1) {
                append(" (")
                append(videoIndex + 1)
                append(")")
            }
        }
        val base = sanitizePart(parts, 110).ifBlank { "tweet-$id" }
        return "$base.mp4"
    }
}
