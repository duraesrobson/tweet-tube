package com.tweetube.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FileNamesTest {

    @Test
    fun `monta nome com autor trecho e id`() {
        assertEquals(
            "Fulano - Vídeo incrível do dia [123456].mp4",
            FileNames.build("Fulano", "fulano", "Vídeo incrível do dia", "123456", 0, 1)
        )
    }

    @Test
    fun `usa handle quando nao tem nome e ignora texto vazio`() {
        assertEquals(
            "fulano [123].mp4",
            FileNames.build("", "fulano", "   ", "123", 0, 1)
        )
        assertEquals(
            "tweet [123].mp4",
            FileNames.build("", "", "", "123", 0, 1)
        )
    }

    @Test
    fun `numera quando ha varios videos`() {
        assertEquals(
            "Fulano - clipe [77] (2).mp4",
            FileNames.build("Fulano", "fulano", "clipe", "77", 1, 3)
        )
    }

    @Test
    fun `remove caracteres invalidos emojis e quebras de linha`() {
        val name = FileNames.build(
            authorName = "João / Silva: \"Teste\"",
            authorHandle = "joao",
            text = "Olha isso 😂 <script>alert(1)</script>\nsegunda linha",
            tweetId = "9876543210",
            videoIndex = 0,
            videoCount = 1
        )

        assertTrue(name.endsWith(".mp4"))
        assertFalse(name.contains("/"))
        assertFalse(name.contains(":"))
        assertFalse(name.contains("<"))
        assertFalse(name.contains(">"))
        assertFalse(name.contains("\""))
        assertFalse(name.contains("\n"))
        assertFalse(name.contains("😂"))
        assertTrue(name.contains("[9876543210]"))
        assertTrue(name.length <= 120)
    }

    @Test
    fun `limita tamanho do nome`() {
        val name = FileNames.build(
            authorName = "A".repeat(100),
            authorHandle = "a",
            text = "B".repeat(200),
            tweetId = "1234567890123456789",
            videoIndex = 0,
            videoCount = 1
        )
        assertTrue(name.endsWith(".mp4"))
        assertTrue(name.length <= 114)
        assertTrue(name.contains("[1234567890123456789]"))
        assertTrue(name.contains("A".repeat(28)))
        assertTrue(name.contains("B".repeat(40)))
    }

    @Test
    fun `nao comeca nem termina com ponto`() {
        val name = FileNames.build("...", ".", "...texto...", "1", 0, 1)
        assertFalse(name.startsWith("."))
        assertTrue(name.endsWith(".mp4"))
    }
}
