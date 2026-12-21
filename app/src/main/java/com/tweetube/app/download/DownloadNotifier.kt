package com.tweetube.app.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.tweetube.app.MainActivity
import com.tweetube.app.R

/** Canais e notificações: progresso (serviço em primeiro plano) e conclusão. */
class DownloadNotifier(private val context: Context) {
    private val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val progress = NotificationChannel(
            CHANNEL_PROGRESS,
            "Downloads em andamento",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Progresso dos vídeos sendo baixados"
            setShowBadge(false)
        }
        val done = NotificationChannel(
            CHANNEL_DONE,
            "Downloads concluídos",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Avisos quando um vídeo termina de baixar ou falha"
        }
        manager.createNotificationChannel(progress)
        manager.createNotificationChannel(done)
    }

    fun buildProgress(items: List<DownloadItem>): Notification {
        val active = items.filter { it.isActive }
        val average = if (active.isEmpty()) 0 else active.map { percentOf(it) }.average().toInt()
        val anyUnknown = active.any { !it.hasKnownSize }

        val title = when {
            active.size > 1 -> "Baixando ${active.size} vídeos"
            active.firstOrNull()?.status == DownloadStatus.QUEUED -> "Na fila"
            else -> "Baixando vídeo"
        }

        val text = when {
            active.isEmpty() -> "Preparando..."
            active.size == 1 -> {
                val item = active[0]
                when {
                    item.status == DownloadStatus.QUEUED -> item.fileName
                    item.hasKnownSize -> "${item.fileName} · $average%"
                    else -> item.fileName
                }
            }
            else -> "Média de $average%"
        }

        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            pendingFlags()
        )

        val cancel = PendingIntent.getService(
            context,
            1,
            Intent(context, DownloadService::class.java).apply {
                action = DownloadService.ACTION_CANCEL_ALL
            },
            pendingFlags()
        )

        return NotificationCompat.Builder(context, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setProgress(100, average.coerceIn(0, 100), active.isEmpty() || anyUnknown)
            .addAction(0, "Cancelar", cancel)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    fun updateProgress(items: List<DownloadItem>) {
        manager.notify(NOTIF_ID, buildProgress(items))
    }

    fun cancelProgress() {
        manager.cancel(NOTIF_ID)
    }

    fun notifyCompleted(item: DownloadItem, saved: SavedFile) {
        val view = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(saved.uri), "video/mp4")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val pending = PendingIntent.getActivity(context, item.id.hashCode(), view, pendingFlags())

        val notification = NotificationCompat.Builder(context, CHANNEL_DONE)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle("Vídeo salvo")
            .setContentText("${saved.fileName} · ${MediaStoreSaver.DOWNLOAD_DIR_LABEL}")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("${saved.fileName}\nSalvo em ${saved.displayPath}")
            )
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()

        manager.notify(item.id.hashCode(), notification)
    }

    fun notifyFailed(item: DownloadItem, message: String) {
        val openApp = PendingIntent.getActivity(
            context,
            item.id.hashCode(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            pendingFlags()
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_DONE)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle("Falha ao baixar vídeo")
            .setContentText("${item.fileName} · $message")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("${item.fileName}\n$message")
            )
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()

        manager.notify(item.id.hashCode(), notification)
    }

    private fun percentOf(item: DownloadItem): Int = when {
        item.status == DownloadStatus.DONE -> 100
        item.totalBytes > 0L -> ((item.bytesDownloaded * 100L) / item.totalBytes).toInt().coerceIn(0, 100)
        else -> 0
    }

    private fun pendingFlags(): Int =
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    companion object {
        const val NOTIF_ID = 1001
        private const val CHANNEL_PROGRESS = "downloads_progress"
        private const val CHANNEL_DONE = "downloads_done"
    }
}
