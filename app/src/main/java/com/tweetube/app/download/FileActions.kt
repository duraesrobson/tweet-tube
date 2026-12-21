package com.tweetube.app.download

import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri

/** Ações do histórico sobre o arquivo salvo (abrir, compartilhar, pasta). */
object FileActions {
    fun open(context: Context, item: DownloadItem): Boolean {
        val uri = item.savedUri ?: return false
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(uri), "video/mp4")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return startChooser(context, intent, "Abrir vídeo com")
    }

    fun share(context: Context, item: DownloadItem): Boolean {
        val uri = item.savedUri ?: return false
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, Uri.parse(uri))
            clipData = ClipData.newUri(context.contentResolver, item.fileName, Uri.parse(uri))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return startChooser(context, intent, "Compartilhar vídeo")
    }

    fun openDownloadsFolder(context: Context): Boolean {
        return try {
            context.startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    private fun startChooser(context: Context, intent: Intent, title: String): Boolean {
        return try {
            val chooser = Intent.createChooser(intent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
