package com.tweetube.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TweetLinkParserTest {

    @Test
    fun `extrai URL de texto compartilhado com emoji e query`() {
        val text = "Olha esse vídeo 😂 https://x.com/fulano/status/1234567890?s=20&t=abc"
        assertEquals("https://x.com/fulano/status/1234567890?s=20&t=abc", TweetLinkParser.extractFirstUrl(text))
    }

    @Test
    fun `extrai dominio solto sem esquema`() {
        assertEquals(
            "https://x.com/fulano/status/123",
            TweetLinkParser.extractFirstUrl("x.com/fulano/status/123")
        )
        assertEquals(
            "https://www.x.com/fulano/status/123",
            TweetLinkParser.extractFirstUrl("www.x.com/fulano/status/123")
        )
    }

    @Test
    fun `remove pontuacao no fim do link`() {
        assertEquals(
            "https://x.com/fulano/status/123",
            TweetLinkParser.extractFirstUrl("Deu certo (https://x.com/fulano/status/123).")
        )
        assertEquals(
            "https://x.com/fulano/status/123",
            TweetLinkParser.extractFirstUrl("link: https://x.com/fulano/status/123,")
        )
    }

    @Test
    fun `texto sem link retorna null`() {
        assertNull(TweetLinkParser.extractFirstUrl("só um texto qualquer"))
        assertNull(TweetLinkParser.extractFirstUrl("   "))
    }

    @Test
    fun `normaliza x twitter mobile e www`() {
        val expected = ParsedLink.Tweet("123", "fulano", "https://x.com/fulano/status/123")
        assertEquals(expected, TweetLinkParser.parse("https://x.com/fulano/status/123?s=20"))
        assertEquals(expected, TweetLinkParser.parse("https://twitter.com/fulano/status/123"))
        assertEquals(expected, TweetLinkParser.parse("https://mobile.twitter.com/fulano/status/123"))
        assertEquals(expected, TweetLinkParser.parse("https://www.twitter.com/fulano/status/123"))
        assertEquals(expected, TweetLinkParser.parse("https://mobile.x.com/fulano/status/123/video/1"))
        assertEquals(expected, TweetLinkParser.parse("https://x.com/fulano/status/123/"))
    }

    @Test
    fun `aceita link do fxtwitter e vxtwitter`() {
        val expected = ParsedLink.Tweet("123", "fulano", "https://x.com/fulano/status/123")
        assertEquals(expected, TweetLinkParser.parse("https://fxtwitter.com/fulano/status/123"))
        assertEquals(expected, TweetLinkParser.parse("https://vxtwitter.com/fulano/status/123?s=20"))
    }

    @Test
    fun `tweet sem usuario vira i`() {
        assertEquals(
            ParsedLink.Tweet("123", null, "https://x.com/i/status/123"),
            TweetLinkParser.parse("https://x.com/i/status/123")
        )
        assertEquals(
            ParsedLink.Tweet("123", null, "https://x.com/i/status/123"),
            TweetLinkParser.parse("https://x.com/i/web/status/123")
        )
        assertEquals(
            ParsedLink.Tweet("123", null, "https://x.com/i/status/123"),
            TweetLinkParser.parse("https://twitter.com/i/status/123/video/1")
        )
    }

    @Test
    fun `link curto t co vira Short`() {
        assertEquals(ParsedLink.Short("https://t.co/abc123"), TweetLinkParser.parse("https://t.co/abc123"))
        assertEquals(ParsedLink.Short("https://t.co/abc123"), TweetLinkParser.parse("t.co/abc123"))
    }

    @Test
    fun `outros links nao sao tweet`() {
        assertTrue(TweetLinkParser.parse("https://youtube.com/watch?v=abc") is ParsedLink.Other)
        assertTrue(TweetLinkParser.parse("https://x.com/fulano") is ParsedLink.Other)
        assertTrue(TweetLinkParser.parse("https://x.com/fulano/status/abc") is ParsedLink.Other)
        assertTrue(TweetLinkParser.parse("https://example.com/status/123") is ParsedLink.Other)
        assertTrue(TweetLinkParser.parse("") is ParsedLink.Other)
        assertTrue(TweetLinkParser.parse("texto sem link") is ParsedLink.Other)
    }

    @Test
    fun `link compartilhado prefere o link do tweet`() {
        val text = "Confira https://example.com/noticia e https://x.com/fulano/status/999?s=20"
        assertEquals("https://x.com/fulano/status/999?s=20", TweetLinkParser.findShareableLink(text))
        assertEquals("https://t.co/abc123", TweetLinkParser.findShareableLink("veja https://example.com e t.co/abc123"))
        assertEquals("https://example.com/x", TweetLinkParser.findShareableLink("sem tweet: https://example.com/x"))
        assertNull(TweetLinkParser.findShareableLink("sem link"))
    }

    @Test
    fun `com varios links usa o primeiro`() {
        val text = "https://youtube.com/watch?v=x e https://x.com/fulano/status/999"
        assertEquals("https://youtube.com/watch?v=x", TweetLinkParser.extractFirstUrl(text))
        assertTrue(TweetLinkParser.parse(text) is ParsedLink.Other)
    }
}
