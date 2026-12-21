package com.tweetube.app.data

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Erro vindo das APIs de resolução (código HTTP ou mensagem da API). */
class TweetApiException(val code: Int, val apiMessage: String) : Exception(apiMessage)

object TweetJsonParser {
    const val CODE_NO_VIDEO = 422
    const val MSG_INVALID_JSON = "INVALID_JSON"

    /** Resposta de https://api.fxtwitter.com/status/<id> */
    fun parseFx(json: String): TweetMedia {
        val root = try {
            JSONObject(json)
        } catch (_: JSONException) {
            throw TweetApiException(502, MSG_INVALID_JSON)
        }

        val code = root.optInt("code", 200)
        if (code != 200) throw TweetApiException(code, root.optString("message"))

        val tweet = root.optJSONObject("tweet") ?: throw TweetApiException(404, "NOT_FOUND")
        val videosArray = tweet.optJSONObject("media")?.optJSONArray("videos")
        val videos = ArrayList<TweetVideo>()

        if (videosArray != null) {
            for (i in 0 until videosArray.length()) {
                val obj = videosArray.optJSONObject(i) ?: continue
                val primaryUrl = obj.optString("url")
                val width = obj.optInt("width", 0).takeIf { it > 0 }
                val height = obj.optInt("height", 0).takeIf { it > 0 }
                val formats = ArrayList<VideoFormat>()

                obj.optJSONArray("formats")?.let { array ->
                    for (j in 0 until array.length()) {
                        val format = parseFormat(array.optJSONObject(j) ?: continue)
                        if (format != null) formats.add(format)
                    }
                }

                // Se a lista de formatos não trouxe o MP4 principal, usa o campo url como fallback.
                if (primaryUrl.isProgressiveMp4() && formats.none { it.url == primaryUrl }) {
                    val resolution = TweetVideo.resolutionFromUrl(primaryUrl)
                    formats.add(0, VideoFormat(primaryUrl, "mp4", 0, resolution?.first, resolution?.second, null))
                }

                val duration = obj.optDouble("duration", Double.NaN)
                videos.add(
                    TweetVideo(
                        id = obj.optString("id").ifBlank { "fx-$i" },
                        url = primaryUrl,
                        thumbnailUrl = obj.optString("thumbnail_url").ifBlank { null },
                        durationSeconds = duration.takeIf { !it.isNaN() && it > 0.0 },
                        width = width,
                        height = height,
                        isGif = obj.optString("type").equals("gif", ignoreCase = true),
                        formats = formats
                    )
                )
            }
        }

        if (videos.isEmpty()) throw TweetApiException(CODE_NO_VIDEO, "NO_VIDEO")

        val author = tweet.optJSONObject("author")
        return TweetMedia(
            id = tweet.optString("id").ifBlank { "" },
            text = tweet.optString("text").orEmpty(),
            author = TweetAuthor(
                name = author?.optString("name").orEmpty(),
                screenName = author?.optString("screen_name").orEmpty(),
                avatarUrl = author?.optString("avatar_url").orEmpty().ifBlank { null }
            ),
            videos = videos,
            source = "fxtwitter"
        )
    }

    private fun parseFormat(obj: JSONObject): VideoFormat? {
        val url = obj.optString("url")
        if (url.isBlank()) return null
        return VideoFormat(
            url = url,
            container = obj.optString("container").ifBlank { null },
            bitrate = obj.optInt("bitrate", 0),
            width = obj.optInt("width", 0).takeIf { it > 0 },
            height = obj.optInt("height", 0).takeIf { it > 0 },
            codec = obj.optString("codec").ifBlank { null }
        )
    }

    /** Resposta de https://api.vxtwitter.com/<usuario>/status/<id> */
    fun parseVx(json: String): TweetMedia {
        val root = try {
            JSONObject(json)
        } catch (_: JSONException) {
            throw TweetApiException(502, MSG_INVALID_JSON)
        }

        val videos = ArrayList<TweetVideo>()
        root.optJSONArray("media_extended")?.let { array ->
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val type = item.optString("type").lowercase()
                if (type != "video" && type != "gif") continue
                val url = item.optString("url")
                if (url.isBlank()) continue
                val size = item.optJSONObject("size")
                val width = size?.optInt("width", 0)?.takeIf { it > 0 }
                val height = size?.optInt("height", 0)?.takeIf { it > 0 }
                val durationMillis = item.optLong("duration_millis", 0L)
                videos.add(
                    TweetVideo(
                        id = "vx-$i",
                        url = url,
                        thumbnailUrl = item.optString("thumbnail_url").ifBlank { null },
                        durationSeconds = durationMillis.takeIf { it > 0L }?.div(1000.0),
                        width = width,
                        height = height,
                        isGif = type == "gif",
                        formats = listOf(VideoFormat(url, "mp4", 0, width, height, null))
                    )
                )
            }
        }

        // Fallback para respostas antigas que só traziam mediaURLs.
        if (videos.isEmpty()) {
            root.optJSONArray("mediaURLs")?.let { array ->
                for (i in 0 until array.length()) {
                    val url = array.optString(i)
                    if (url.isProgressiveMp4()) {
                        val resolution = TweetVideo.resolutionFromUrl(url)
                        videos.add(
                            TweetVideo(
                                id = "vx-$i",
                                url = url,
                                thumbnailUrl = null,
                                durationSeconds = null,
                                width = resolution?.first,
                                height = resolution?.second,
                                isGif = false,
                                formats = listOf(
                                    VideoFormat(url, "mp4", 0, resolution?.first, resolution?.second, null)
                                )
                            )
                        )
                    }
                }
            }
        }

        if (videos.isEmpty()) throw TweetApiException(CODE_NO_VIDEO, "NO_VIDEO")

        return TweetMedia(
            id = root.optString("tweetID").ifBlank { "" },
            text = root.optString("text").orEmpty(),
            author = TweetAuthor(
                name = root.optString("user_name").orEmpty(),
                screenName = root.optString("user_screen_name").orEmpty(),
                avatarUrl = root.optString("user_profile_image_url").orEmpty().ifBlank { null }
            ),
            videos = videos,
            source = "vxtwitter"
        )
    }
}

private fun String.isProgressiveMp4(): Boolean {
    val path = substringBefore('?').substringBefore('#').lowercase()
    return path.endsWith(".mp4")
}
