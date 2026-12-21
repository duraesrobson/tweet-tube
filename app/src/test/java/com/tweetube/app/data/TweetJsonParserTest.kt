package com.tweetube.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TweetJsonParserTest {

    @Test
    fun `parseia resposta do fxtwitter com video unico`() {
        val json = """
            {
              "code": 200,
              "message": "OK",
              "tweet": {
                "id": "20",
                "text": "just setting up my twttr",
                "author": { "name": "jack", "screen_name": "jack", "avatar_url": "https://pbs.twimg.com/jack.jpg" },
                "media": {
                  "videos": [
                    {
                      "id": "v1",
                      "url": "https://video.twimg.com/vid/720x1280/main.mp4?tag=27",
                      "thumbnail_url": "https://pbs.twimg.com/thumb.jpg",
                      "duration": 15.5,
                      "width": 720,
                      "height": 1280,
                      "type": "video",
                      "formats": [
                        { "url": "https://video.twimg.com/pl/a.m3u8", "container": "m3u8" },
                        { "url": "https://video.twimg.com/vid/720x1280/main.mp4?tag=27", "bitrate": 2176000, "container": "mp4", "codec": "h264" }
                      ]
                    }
                  ]
                }
              }
            }
        """.trimIndent()

        val media = TweetJsonParser.parseFx(json)
        assertEquals("20", media.id)
        assertEquals("just setting up my twttr", media.text)
        assertEquals("jack", media.author.name)
        assertEquals("jack", media.author.screenName)
        assertEquals("https://pbs.twimg.com/jack.jpg", media.author.avatarUrl)
        assertEquals("fxtwitter", media.source)
        val video = media.videos.single()
        assertEquals("v1", video.id)
        assertEquals(15.5, video.durationSeconds!!, 0.001)
        assertEquals(1280, video.height)
        assertFalse(video.isGif)
        assertEquals(2, video.formats.size)
    }

    @Test
    fun `fxtwitter com codigo de erro vira TweetApiException`() {
        val notFound = assertThrows(TweetApiException::class.java) {
            TweetJsonParser.parseFx("""{"code":404,"message":"NOT_FOUND","tweet":null}""")
        }
        assertEquals(404, notFound.code)

        val login = assertThrows(TweetApiException::class.java) {
            TweetJsonParser.parseFx("""{"code":401,"message":"PRIVATE_TWEET","tweet":null}""")
        }
        assertEquals(401, login.code)
    }

    @Test
    fun `tweet só com foto nao tem video`() {
        val json = """
            {
              "code": 200,
              "tweet": {
                "id": "1",
                "text": "foto",
                "author": { "name": "a", "screen_name": "a" },
                "media": { "photos": [ { "url": "https://pbs.twimg.com/a.jpg" } ] }
              }
            }
        """.trimIndent()

        val error = assertThrows(TweetApiException::class.java) { TweetJsonParser.parseFx(json) }
        assertEquals(TweetJsonParser.CODE_NO_VIDEO, error.code)
        assertEquals("NO_VIDEO", error.apiMessage)
    }

    @Test
    fun `json invalido vira INVALID_JSON`() {
        val error = assertThrows(TweetApiException::class.java) {
            TweetJsonParser.parseFx("<html>cloudflare</html>")
        }
        assertEquals(TweetJsonParser.MSG_INVALID_JSON, error.apiMessage)
    }

    @Test
    fun `gif e video multiplos sao mantidos`() {
        val json = """
            {
              "code": 200,
              "tweet": {
                "id": "2",
                "text": "dois clipes",
                "author": { "name": "b", "screen_name": "b" },
                "media": {
                  "videos": [
                    { "id": "g1", "url": "https://video.twimg.com/gif.mp4", "type": "gif", "width": 480, "height": 480, "formats": [] },
                    { "id": "v2", "url": "https://video.twimg.com/vid/640x360/x.mp4", "type": "video", "width": 640, "height": 360, "duration": 8.0, "formats": [] }
                  ]
                }
              }
            }
        """.trimIndent()

        val media = TweetJsonParser.parseFx(json)
        assertEquals(2, media.videos.size)
        assertTrue(media.videos[0].isGif)
        assertNull(media.videos[0].durationSeconds)
        assertFalse(media.videos[1].isGif)
        assertEquals(8.0, media.videos[1].durationSeconds!!, 0.001)
        // Sem formats, o campo url vira o MP4 principal.
        assertEquals(1, media.videos[0].formats.size)
        assertEquals(media.videos[0].url, media.videos[0].formats[0].url)
    }

    @Test
    fun `parseia resposta do vxtwitter com midia mista`() {
        val json = """
            {
              "tweetID": "123",
              "text": "olha isso",
              "user_name": "Fulano",
              "user_screen_name": "fulano",
              "user_profile_image_url": "https://pbs.twimg.com/p.jpg",
              "media_extended": [
                { "type": "image", "url": "https://pbs.twimg.com/a.jpg" },
                { "type": "video", "url": "https://video.twimg.com/v.mp4", "thumbnail_url": "https://pbs.twimg.com/t.jpg", "duration_millis": 12500, "size": { "width": 1280, "height": 720 } },
                { "type": "gif", "url": "https://video.twimg.com/g.mp4", "size": { "width": 480, "height": 480 } }
              ]
            }
        """.trimIndent()

        val media = TweetJsonParser.parseVx(json)
        assertEquals("123", media.id)
        assertEquals("olha isso", media.text)
        assertEquals("Fulano", media.author.name)
        assertEquals("vxtwitter", media.source)
        assertEquals(2, media.videos.size)
        assertEquals(12.5, media.videos[0].durationSeconds!!, 0.001)
        assertEquals(1280, media.videos[0].width)
        assertTrue(media.videos[1].isGif)
        assertEquals("Melhor · 720p", media.videos[0].qualityOptions().single().label)
    }

    @Test
    fun `vxtwitter usa mediaURLs como fallback`() {
        val json = """
            {
              "tweetID": "9",
              "text": "antigo",
              "user_name": "X",
              "user_screen_name": "x",
              "mediaURLs": ["https://pbs.twimg.com/a.jpg", "https://video.twimg.com/amplify_video/9/vid/avc1/640x360/a.mp4"]
            }
        """.trimIndent()

        val media = TweetJsonParser.parseVx(json)
        val video = media.videos.single()
        assertEquals(360, video.height)
        assertEquals("Melhor · 360p", video.qualityOptions().single().label)
    }

    @Test
    fun `vxtwitter sem video ou com html vira erro`() {
        val noVideo = assertThrows(TweetApiException::class.java) {
            TweetJsonParser.parseVx("""{"tweetID":"1","text":"só foto","media_extended":[{"type":"image","url":"a.jpg"}]}""")
        }
        assertEquals(TweetJsonParser.CODE_NO_VIDEO, noVideo.code)

        val html = assertThrows(TweetApiException::class.java) {
            TweetJsonParser.parseVx("<!DOCTYPE html><html></html>")
        }
        assertEquals(TweetJsonParser.MSG_INVALID_JSON, html.apiMessage)
    }
}
