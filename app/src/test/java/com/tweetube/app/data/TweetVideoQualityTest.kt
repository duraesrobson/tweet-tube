package com.tweetube.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TweetVideoQualityTest {

    private fun videosJsonWithFormats(): String = """
        {
          "code": 200,
          "message": "OK",
          "tweet": {
            "id": "2063700108672200714",
            "text": "Via jasonthebot_twitch",
            "author": {
              "name": "VIDEO",
              "screen_name": "pahrduve",
              "avatar_url": "https://pbs.twimg.com/a.jpg"
            },
            "media": {
              "videos": [
                {
                  "id": "2063700045552058369",
                  "url": "https://video.twimg.com/amplify_video/1/vid/avc1/720x720/best.mp4?tag=27",
                  "thumbnail_url": "https://pbs.twimg.com/thumb.jpg",
                  "duration": 78.666,
                  "width": 720,
                  "height": 720,
                  "format": "video/mp4",
                  "type": "video",
                  "formats": [
                    { "url": "https://video.twimg.com/amplify_video/1/pl/abc.m3u8?tag=27", "container": "m3u8" },
                    { "url": "https://video.twimg.com/amplify_video/1/vid/avc1/320x320/low.mp4?tag=27", "bitrate": 432000, "container": "mp4", "codec": "h264" },
                    { "url": "https://video.twimg.com/amplify_video/1/vid/avc1/540x540/mid.mp4?tag=27", "bitrate": 832000, "container": "mp4", "codec": "h264" },
                    { "url": "https://video.twimg.com/amplify_video/1/vid/avc1/720x720/best.mp4?tag=27", "bitrate": 1280000, "container": "mp4", "codec": "h264" }
                  ]
                }
              ]
            }
          }
        }
    """.trimIndent()

    @Test
    fun `qualidades ignoram m3u8 e ordenam por bitrate`() {
        val media = TweetJsonParser.parseFx(videosJsonWithFormats())
        val video = media.videos.single()
        val options = video.qualityOptions()

        assertEquals(3, options.size)
        assertEquals(listOf("Melhor · 720p", "540p", "320p"), options.map { it.label })
        assertEquals(1280000, options[0].bitrate)
        assertTrue(options.none { it.url.contains(".m3u8") })
        assertTrue(options[0].url.endsWith("best.mp4?tag=27"))
    }

    @Test
    fun `remove duplicatas de mesma resolucao mantendo maior bitrate`() {
        val video = TweetVideo(
            id = "v",
            url = "https://x/best.mp4",
            thumbnailUrl = null,
            durationSeconds = 10.0,
            width = 1280,
            height = 720,
            isGif = false,
            formats = listOf(
                VideoFormat("https://video.twimg.com/vid/avc1/1280x720/a.mp4", "mp4", 2_000_000, 1280, 720, "h264"),
                VideoFormat("https://video.twimg.com/vid/avc1/1280x720/b.mp4", "mp4", 1_000_000, 1280, 720, "h264"),
                VideoFormat("https://video.twimg.com/vid/avc1/640x360/c.mp4", "mp4", 500_000, 640, 360, "h264")
            )
        )

        val options = video.qualityOptions()
        assertEquals(2, options.size)
        assertEquals("Melhor · 720p", options[0].label)
        assertTrue(options[0].url.endsWith("/a.mp4"))
        assertEquals("360p", options[1].label)
    }

    @Test
    fun `descobre resolucao pela url quando o formato nao informa`() {
        val video = TweetVideo(
            id = "v",
            url = "",
            thumbnailUrl = null,
            durationSeconds = null,
            width = 1080,
            height = 1080,
            isGif = false,
            formats = listOf(
                VideoFormat("https://video.twimg.com/amplify_video/1/vid/avc1/1080x1080/hd.mp4?tag=27", "mp4", 0, null, null, null),
                VideoFormat("https://video.twimg.com/amplify_video/1/vid/avc1/480x480/sd.mp4?tag=27", "mp4", 0, null, null, null)
            )
        )

        val options = video.qualityOptions()
        assertEquals(listOf("Melhor · 1080p", "480p"), options.map { it.label })
    }

    @Test
    fun `usa url principal como fallback quando nao ha formatos`() {
        val video = TweetVideo(
            id = "v",
            url = "https://video.twimg.com/amplify_video/1/vid/avc1/720x1280/main.mp4?tag=27",
            thumbnailUrl = null,
            durationSeconds = 12.5,
            width = 720,
            height = 1280,
            isGif = false,
            formats = emptyList()
        )

        val options = video.qualityOptions()
        assertEquals(1, options.size)
        assertEquals("Melhor · 1280p", options.single().label)
        assertEquals(video.url, options.single().url)
    }

    @Test
    fun `sem mp4 baixavel nao oferece qualidade`() {
        val video = TweetVideo(
            id = "v",
            url = "https://video.twimg.com/pl/abc.m3u8",
            thumbnailUrl = null,
            durationSeconds = null,
            width = 720,
            height = 720,
            isGif = false,
            formats = listOf(
                VideoFormat("https://video.twimg.com/pl/abc.m3u8", "m3u8", 0, null, null, null)
            )
        )

        assertTrue(video.qualityOptions().isEmpty())
    }
}
