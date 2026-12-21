package com.tweetube.app.data

import android.content.Context
import com.tweetube.app.download.DownloadItem
import com.tweetube.app.download.DownloadStatus
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors

/** Histórico de downloads encerrados (concluídos, falhos e cancelados) em JSON. */
object HistoryStore {
    private const val FILE_NAME = "history.json"
    private val executor = Executors.newSingleThreadExecutor()

    fun load(context: Context): List<DownloadItem> {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return emptyList()
        return try {
            val array = JSONArray(file.readText())
            val items = ArrayList<DownloadItem>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                fromJson(obj)?.let { items.add(it) }
            }
            items
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Grava em background, em thread única, para manter a ordem das gravações. */
    fun save(context: Context, items: List<DownloadItem>) {
        val appContext = context.applicationContext
        val payload = JSONArray()
        items.forEach { payload.put(toJson(it)) }
        val text = payload.toString()
        executor.execute {
            try {
                val file = File(appContext.filesDir, FILE_NAME)
                val tmp = File(appContext.filesDir, "$FILE_NAME.tmp")
                tmp.writeText(text)
                if (!tmp.renameTo(file)) {
                    file.writeText(text)
                    tmp.delete()
                }
            } catch (_: Exception) {
                // Histórico é conveniência: falha ao gravar não pode derrubar o app.
            }
        }
    }

    private fun toJson(item: DownloadItem): JSONObject = JSONObject().apply {
        put("id", item.id)
        put("tweetId", item.tweetId)
        put("videoUrl", item.videoUrl)
        put("fileName", item.fileName)
        put("title", item.title)
        put("author", item.author)
        put("qualityLabel", item.qualityLabel)
        put("thumbnailUrl", item.thumbnailUrl ?: JSONObject.NULL)
        put("status", item.status.name)
        put("bytesDownloaded", item.bytesDownloaded)
        put("totalBytes", item.totalBytes)
        put("error", item.error ?: JSONObject.NULL)
        put("savedUri", item.savedUri ?: JSONObject.NULL)
        put("savedPath", item.savedPath ?: JSONObject.NULL)
        put("createdAt", item.createdAt)
    }

    private fun fromJson(obj: JSONObject): DownloadItem? {
        val status = try {
            DownloadStatus.valueOf(obj.optString("status"))
        } catch (_: Exception) {
            return null
        }
        if (status == DownloadStatus.QUEUED || status == DownloadStatus.DOWNLOADING) return null
        return DownloadItem(
            id = obj.optString("id"),
            tweetId = obj.optString("tweetId"),
            videoUrl = obj.optString("videoUrl"),
            fileName = obj.optString("fileName"),
            title = obj.optString("title"),
            author = obj.optString("author"),
            qualityLabel = obj.optString("qualityLabel"),
            thumbnailUrl = obj.optNullableString("thumbnailUrl"),
            status = status,
            bytesDownloaded = obj.optLong("bytesDownloaded", 0L),
            totalBytes = obj.optLong("totalBytes", -1L),
            error = obj.optNullableString("error"),
            savedUri = obj.optNullableString("savedUri"),
            savedPath = obj.optNullableString("savedPath"),
            createdAt = obj.optLong("createdAt", 0L)
        )
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).takeIf { it.isNotBlank() }
    }
}
