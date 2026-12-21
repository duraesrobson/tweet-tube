package com.tweetube.app.download

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException

data class SavedFile(val uri: String, val displayPath: String, val fileName: String)

/** Publica o arquivo baixado (temporário em cacheDir) em Download/tweet-tube. */
object MediaStoreSaver {
    const val FOLDER = "tweet-tube"
    const val DOWNLOAD_DIR_LABEL = "Download/tweet-tube"

    fun save(context: Context, source: File, fileName: String, mimeType: String): SavedFile {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveScoped(context, source, fileName, mimeType)
        } else {
            saveLegacy(context, source, fileName, mimeType)
        }
    }

    private fun saveScoped(context: Context, source: File, fileName: String, mimeType: String): SavedFile {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, mimeType)
            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$FOLDER")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }

        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        val uri = resolver.insert(collection, values)
            ?: throw IOException("Não foi possível criar o arquivo em $DOWNLOAD_DIR_LABEL.")

        try {
            resolver.openOutputStream(uri)?.use { output ->
                source.inputStream().use { input -> input.copyTo(output) }
            } ?: throw IOException("Não foi possível gravar em $DOWNLOAD_DIR_LABEL.")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw e
        }

        val actualName = queryDisplayName(context, uri) ?: fileName
        return SavedFile(
            uri = uri.toString(),
            displayPath = "${Environment.DIRECTORY_DOWNLOADS}/$FOLDER/$actualName",
            fileName = actualName
        )
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver
            .query(uri, arrayOf(MediaStore.Downloads.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
    }.getOrNull()

    @Suppress("DEPRECATION")
    private fun saveLegacy(context: Context, source: File, fileName: String, mimeType: String): SavedFile {
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), FOLDER)
        if (!dir.exists() && !dir.mkdirs()) {
            throw IOException("Não foi possível criar a pasta $DOWNLOAD_DIR_LABEL.")
        }
        val target = uniqueFile(dir, fileName)
        source.copyTo(target, overwrite = false)
        MediaScannerConnection.scanFile(context, arrayOf(target.absolutePath), arrayOf(mimeType), null)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
        return SavedFile(
            uri = uri.toString(),
            displayPath = "$DOWNLOAD_DIR_LABEL/${target.name}",
            fileName = target.name
        )
    }

    private fun uniqueFile(dir: File, fileName: String): File {
        var candidate = File(dir, fileName)
        if (!candidate.exists()) return candidate
        val base = fileName.substringBeforeLast('.', fileName)
        val ext = fileName.substringAfterLast('.', "")
        var index = 2
        while (candidate.exists()) {
            val name = if (ext.isNotEmpty()) "$base ($index).$ext" else "$base ($index)"
            candidate = File(dir, name)
            index++
        }
        return candidate
    }

    /**
     * Apaga o arquivo salvo. Retorna true se o arquivo foi removido
     * (ou se ele já não existia mais).
     * @throws SecurityException quando o Android exige confirmação da remoção.
     */
    fun delete(context: Context, item: DownloadItem): Boolean {
        val uri = item.savedUri ?: return false
        if (uri.startsWith("content://media")) {
            return context.contentResolver.delete(Uri.parse(uri), null, null) > 0
        }
        // API 24-28: veio do FileProvider, então apaga o File correspondente.
        val relative = item.savedPath?.removePrefix("$DOWNLOAD_DIR_LABEL/") ?: return false
        @Suppress("DEPRECATION")
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), FOLDER)
        val file = File(dir, relative)
        if (!file.exists()) return false
        val deleted = file.delete()
        if (deleted) {
            MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf("video/mp4"), null)
        }
        return deleted
    }
}
