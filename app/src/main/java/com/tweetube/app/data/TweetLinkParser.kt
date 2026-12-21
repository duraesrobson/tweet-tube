package com.tweetube.app.data

import java.net.URI

/** Resultado do parse de um link colado ou compartilhado. */
sealed interface ParsedLink {
    data class Tweet(
        val statusId: String,
        val screenName: String?,
        val canonicalUrl: String
    ) : ParsedLink

    /** Link curto do t.co que precisa ser resolvido antes de virar um tweet. */
    data class Short(val url: String) : ParsedLink

    /** Qualquer outro link (ou texto sem link). */
    data class Other(val url: String) : ParsedLink
}

object TweetLinkParser {
    private val SCHEME_REGEX = Regex("""(?i)https?://[^\s<>"']+""")
    private val BARE_REGEX = Regex(
        """(?i)(?<![\w/.@-])(?:[a-z0-9-]+\.)*(?:x\.com|twitter\.com|vxtwitter\.com|fxtwitter\.com|t\.co)/[^\s<>"']+"""
    )
    private val HANDLE_REGEX = Regex("^[A-Za-z0-9_]{1,20}$")
    private val TRAILING = charArrayOf(
        '.', ',', ';', ':', '!', '?', ')', ']', '}', '>', '"', '\'', '…', '»', '”', '’'
    )

    private val X_HOSTS = setOf("x.com", "twitter.com", "vxtwitter.com", "fxtwitter.com")

    /**
     * Extrai a primeira URL do texto. Aceita link completo (https://...) ou
     * domínio solto (x.com/user/status/123), como vem em textos compartilhados.
     */
    fun extractFirstUrl(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null

        val match = SCHEME_REGEX.find(trimmed) ?: BARE_REGEX.find(trimmed) ?: return null
        var url = match.value.trimEnd(*TRAILING)
        if (!url.startsWith("http://", ignoreCase = true) && !url.startsWith("https://", ignoreCase = true)) {
            url = "https://" + url
        }
        return url.ifBlank { null }
    }

    /**
     * Link mais adequado para o app dentro de um texto compartilhado: prefere o
     * primeiro link de tweet (x.com/twitter/fxtwitter/vxtwitter/t.co) e só cai
     * no primeiro link qualquer quando nenhum é de tweet.
     */
    fun findShareableLink(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null

        val schemeMatches = SCHEME_REGEX.findAll(trimmed).toList()
        val bareMatches = BARE_REGEX.findAll(trimmed).toList()
        // Um domínio solto dentro de uma URL com esquema já foi coberto pelo match maior.
        val bareOnly = bareMatches.filter { bare ->
            schemeMatches.none { scheme ->
                bare.range.first >= scheme.range.first && bare.range.last <= scheme.range.last
            }
        }
        val matches = (schemeMatches + bareOnly)
            .sortedBy { it.range.first }
            .map { it.value }
        if (matches.isEmpty()) return null

        val urls = matches.map { raw ->
            val cleaned = raw.trimEnd(*TRAILING)
            if (cleaned.startsWith("http://", ignoreCase = true) || cleaned.startsWith("https://", ignoreCase = true)) {
                cleaned
            } else {
                "https://" + cleaned
            }
        }.filter { it.isNotBlank() }

        return urls.firstOrNull { url ->
            val parsed = parse(url)
            parsed is ParsedLink.Tweet || parsed is ParsedLink.Short
        } ?: urls.firstOrNull()
    }

    /** Normaliza o link: x.com/twitter.com/vxtwitter/fxtwitter com /status/<id> viram um Tweet. */
    fun parse(rawInput: String): ParsedLink {
        val candidate = extractFirstUrl(rawInput) ?: rawInput.trim()
        if (candidate.isEmpty()) return ParsedLink.Other("")

        val withScheme = if (candidate.startsWith("http://", ignoreCase = true) ||
            candidate.startsWith("https://", ignoreCase = true)
        ) candidate else "https://" + candidate

        val uri = try {
            URI(withScheme)
        } catch (_: Exception) {
            return ParsedLink.Other(candidate)
        }

        val host = normalizeHost(uri.host ?: return ParsedLink.Other(candidate))
        if (host == "t.co") return ParsedLink.Short(withScheme)
        if (host !in X_HOSTS) return ParsedLink.Other(candidate)

        val segments = (uri.path ?: "").split('/').filter { it.isNotEmpty() }
        val statusIndex = segments.indexOf("status")
        if (statusIndex < 1 || statusIndex + 1 >= segments.size) return ParsedLink.Other(candidate)

        val statusId = segments[statusIndex + 1]
        if (statusId.isEmpty() || !statusId.all { it.isDigit() }) return ParsedLink.Other(candidate)

        val handleSegment = segments[statusIndex - 1]
        val screenName = handleSegment
            .takeIf { it != "i" && it != "web" && it != "status" }
            ?.takeIf { HANDLE_REGEX.matches(it) }

        val canonical = "https://x.com/" + (screenName ?: "i") + "/status/" + statusId
        return ParsedLink.Tweet(statusId, screenName, canonical)
    }

    private fun normalizeHost(rawHost: String): String {
        var host = rawHost.lowercase()
        if (host.startsWith("www.")) host = host.removePrefix("www.")
        if (host.startsWith("mobile.")) host = host.removePrefix("mobile.")
        else if (host.startsWith("m.")) host = host.removePrefix("m.")
        return host
    }
}
