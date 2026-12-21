package com.tweetube.app.download

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.ConnectException
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

/**
 * Executa a fila de downloads em primeiro plano (tipo dataSync): o download
 * continua com a tela apagada ou o app em segundo plano.
 */
class DownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val notifier by lazy { DownloadNotifier(this) }
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }

    private var queueJob: Job? = null
    private val runningJobs = ConcurrentHashMap<String, Job>()
    private val runningCalls = ConcurrentHashMap<String, Call>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        notifier.createChannels()
        // Restos de downloads interrompidos quando o processo morreu.
        File(cacheDir, "downloads").listFiles()?.forEach { file ->
            if (file.name.endsWith(".part")) file.delete()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                ensureForeground()
                startQueueIfNeeded()
            }
            ACTION_CANCEL_ALL -> {
                cancelAll()
            }
            ACTION_CANCEL -> {
                intent.getStringExtra(EXTRA_ID)?.let { cancelOne(it) }
                if (DownloadState.snapshot().none { it.isActive }) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun ensureForeground() {
        val notification = notifier.buildProgress(DownloadState.snapshot())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                DownloadNotifier.NOTIF_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(DownloadNotifier.NOTIF_ID, notification)
        }
    }

    private fun startQueueIfNeeded() {
        if (queueJob?.isActive == true) return
        queueJob = scope.launch {
            try {
                processQueue()
            } finally {
                withContext(NonCancellable) {
                    queueJob = null
                    if (DownloadState.hasQueued()) {
                        // Chegou item novo enquanto a fila encerrava.
                        ensureForeground()
                        startQueueIfNeeded()
                    } else {
                        notifier.cancelProgress()
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                }
            }
        }
    }

    private suspend fun processQueue() = coroutineScope {
        val activeJobs = mutableListOf<Job>()
        while (currentCoroutineContext().isActive) {
            activeJobs.removeAll { it.isCompleted }

            if (activeJobs.size >= MAX_CONCURRENT) {
                activeJobs.first().join()
                continue
            }

            val next = DownloadState.takeNextQueued()
            if (next == null) {
                if (activeJobs.isEmpty()) break
                activeJobs.first().join()
                continue
            }

            notifier.updateProgress(DownloadState.snapshot())
            val job = launch(start = CoroutineStart.LAZY) {
                try {
                    runDownload(next)
                } finally {
                    runningJobs.remove(next.id)
                }
            }
            runningJobs[next.id] = job
            activeJobs += job
            job.start()
        }
        activeJobs.joinAll()
    }

    private suspend fun runDownload(item: DownloadItem) {
        val tempDir = File(cacheDir, "downloads").apply { mkdirs() }
        val part = File(tempDir, "${item.id}.part")
        val job = coroutineContext[Job]
        var call: Call? = null

        try {
            coroutineContext.ensureActive()
            val request = Request.Builder()
                .url(item.videoUrl)
                .header("User-Agent", USER_AGENT)
                .header("Referer", "https://x.com/")
                .build()
            val httpCall = client.newCall(request)
            call = httpCall
            runningCalls[item.id] = httpCall

            val cancelHandle = job?.invokeOnCompletion { cause ->
                if (cause != null) httpCall.cancel()
            }

            try {
                httpCall.execute().use { response ->
                    if (!response.isSuccessful) {
                        throw DownloadFailure("O servidor recusou o download (HTTP ${response.code}).")
                    }
                    val body = response.body
                    val total = body.contentLength().takeIf { it > 0L } ?: -1L
                    var done = 0L
                    var lastUpdate = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(part).use { output ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                coroutineContext.ensureActive()
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                done += read

                                val now = SystemClock.elapsedRealtime()
                                if (now - lastUpdate >= PROGRESS_INTERVAL_MS) {
                                    lastUpdate = now
                                    DownloadState.updateProgress(item.id, done, total)
                                    notifier.updateProgress(DownloadState.snapshot())
                                }
                            }
                        }
                    }

                    DownloadState.updateProgress(item.id, done, total)
                    notifier.updateProgress(DownloadState.snapshot())
                }
            } finally {
                cancelHandle?.dispose()
            }

            coroutineContext.ensureActive()
            val length = part.length()
            if (length <= 0L) throw DownloadFailure("O vídeo baixado veio vazio.")

            val saved = try {
                MediaStoreSaver.save(this, part, item.fileName, "video/mp4")
            } catch (e: SecurityException) {
                throw DownloadFailure("Sem permissão para salvar em ${MediaStoreSaver.DOWNLOAD_DIR_LABEL}.")
            } catch (e: IOException) {
                throw DownloadFailure(e.message ?: "Não foi possível salvar o vídeo.")
            }

            part.delete()
            DownloadState.markDone(item.id, saved, length)
            notifier.notifyCompleted(item.copy(fileName = saved.fileName), saved)
            notifier.updateProgress(DownloadState.snapshot())
        } catch (e: CancellationException) {
            part.delete()
            DownloadState.markCanceled(item.id)
            notifier.updateProgress(DownloadState.snapshot())
        } catch (e: Exception) {
            part.delete()
            val wasCanceled = !currentCoroutineContext().isActive || call?.isCanceled() == true
            if (wasCanceled) {
                DownloadState.markCanceled(item.id)
                notifier.updateProgress(DownloadState.snapshot())
            } else {
                Log.w(TAG, "Falha no download ${item.id}", e)
                val message = friendlyError(e)
                DownloadState.markFailed(item.id, message)
                notifier.notifyFailed(item, message)
                notifier.updateProgress(DownloadState.snapshot())
            }
        } finally {
            runningCalls.remove(item.id)
        }
    }

    private fun friendlyError(e: Exception): String = when (e) {
        is DownloadFailure -> e.message ?: "Falha ao baixar o vídeo."
        is UnknownHostException, is ConnectException -> "Sem conexão com a internet."
        is IOException -> "A conexão caiu durante o download. Tente de novo."
        else -> e.message?.takeIf { it.isNotBlank() } ?: "Falha inesperada ao baixar o vídeo."
    }

    private fun cancelAll() {
        DownloadState.cancelQueued()
        val downloading = DownloadState.snapshot().filter { it.status == DownloadStatus.DOWNLOADING }
        downloading.forEach { item ->
            runningCalls[item.id]?.cancel()
            runningJobs[item.id]?.cancel()
        }
        notifier.updateProgress(DownloadState.snapshot())
        if (downloading.isEmpty() && queueJob?.isActive != true) {
            notifier.cancelProgress()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun cancelOne(id: String) {
        val item = DownloadState.snapshot().firstOrNull { it.id == id } ?: return
        when (item.status) {
            DownloadStatus.QUEUED -> DownloadState.markCanceled(id)
            DownloadStatus.DOWNLOADING -> {
                runningCalls[id]?.cancel()
                runningJobs[id]?.cancel()
            }
            else -> Unit
        }
        notifier.updateProgress(DownloadState.snapshot())
    }

    private class DownloadFailure(message: String) : Exception(message)

    companion object {
        private const val TAG = "TweetTube"
        private const val ACTION_START = "com.tweetube.app.action.START_DOWNLOADS"
        const val ACTION_CANCEL_ALL = "com.tweetube.app.action.CANCEL_ALL"
        private const val ACTION_CANCEL = "com.tweetube.app.action.CANCEL_ONE"
        private const val EXTRA_ID = "extra_id"
        private const val MAX_CONCURRENT = 2
        private const val PROGRESS_INTERVAL_MS = 500L
        private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) tweet-tube/1.0"

        /** Enfileira e garante o serviço em primeiro plano. */
        fun enqueue(context: Context, request: DownloadRequest): DownloadItem {
            val item = DownloadState.enqueue(request)
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
            return item
        }

        /** Cancela um download específico (na fila ou em andamento). */
        fun cancel(context: Context, id: String) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_CANCEL
                putExtra(EXTRA_ID, id)
            }
            try {
                context.startService(intent)
            } catch (e: Exception) {
                Log.w(TAG, "Não foi possível avisar o serviço para cancelar", e)
                DownloadState.markCanceled(id)
            }
        }
    }
}
