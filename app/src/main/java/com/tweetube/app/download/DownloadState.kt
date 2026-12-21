package com.tweetube.app.download

import android.content.Context
import com.tweetube.app.data.HistoryStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Estado em memória da fila + histórico, observável pela UI.
 * O serviço em primeiro plano é quem executa os downloads e chama estas transições.
 */
object DownloadState {
    private const val MAX_HISTORY = 60
    private val lock = Any()

    private val _items = MutableStateFlow<List<DownloadItem>>(emptyList())
    val items: StateFlow<List<DownloadItem>> = _items.asStateFlow()

    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        if (appContext != null) return
        synchronized(lock) {
            if (appContext != null) return
            val ctx = context.applicationContext
            appContext = ctx
            val history = HistoryStore.load(ctx)
            _items.value = _items.value.filter { it.isActive } + history.take(MAX_HISTORY)
        }
    }

    fun snapshot(): List<DownloadItem> = _items.value

    fun hasQueued(): Boolean = synchronized(lock) { _items.value.any { it.status == DownloadStatus.QUEUED } }

    fun enqueue(request: DownloadRequest): DownloadItem {
        val item = DownloadItem(
            id = UUID.randomUUID().toString(),
            tweetId = request.tweetId,
            videoUrl = request.videoUrl,
            fileName = request.fileName,
            title = request.title,
            author = request.author,
            qualityLabel = request.qualityLabel,
            thumbnailUrl = request.thumbnailUrl,
            status = DownloadStatus.QUEUED,
            createdAt = System.currentTimeMillis()
        )
        synchronized(lock) { _items.value = listOf(item) + _items.value }
        return item
    }

    fun retry(item: DownloadItem): DownloadItem = enqueue(
        DownloadRequest(
            tweetId = item.tweetId,
            videoUrl = item.videoUrl,
            fileName = item.fileName,
            title = item.title,
            author = item.author,
            qualityLabel = item.qualityLabel,
            thumbnailUrl = item.thumbnailUrl
        )
    )

    /** Pega o próximo da fila e já marca como baixando (atômico). */
    fun takeNextQueued(): DownloadItem? = synchronized(lock) {
        val next = _items.value.firstOrNull { it.status == DownloadStatus.QUEUED } ?: return null
        val started = next.copy(
            status = DownloadStatus.DOWNLOADING,
            bytesDownloaded = 0L,
            totalBytes = -1L,
            error = null
        )
        _items.value = _items.value.map { if (it.id == next.id) started else it }
        started
    }

    fun updateProgress(id: String, bytes: Long, total: Long) {
        synchronized(lock) {
            _items.value = _items.value.map { item ->
                if (item.id == id && item.status == DownloadStatus.DOWNLOADING) {
                    item.copy(
                        bytesDownloaded = bytes,
                        totalBytes = if (total > 0L) total else item.totalBytes
                    )
                } else {
                    item
                }
            }
        }
    }

    fun markDone(id: String, saved: SavedFile, sizeBytes: Long) {
        finish(id) { item ->
            item.copy(
                status = DownloadStatus.DONE,
                fileName = saved.fileName,
                savedUri = saved.uri,
                savedPath = saved.displayPath,
                bytesDownloaded = sizeBytes,
                totalBytes = sizeBytes,
                error = null
            )
        }
    }

    fun markFailed(id: String, message: String) {
        finish(id) { it.copy(status = DownloadStatus.FAILED, error = message) }
    }

    fun markCanceled(id: String) {
        finish(id) { it.copy(status = DownloadStatus.CANCELED, error = null) }
    }

    /** Cancela todos os itens ainda na fila. */
    fun cancelQueued(): Boolean {
        var changed = false
        val snapshot: List<DownloadItem>
        synchronized(lock) {
            _items.value = _items.value.map { item ->
                if (item.status == DownloadStatus.QUEUED) {
                    changed = true
                    item.copy(status = DownloadStatus.CANCELED, error = null)
                } else {
                    item
                }
            }
            snapshot = terminalSnapshot()
        }
        if (changed) persist(snapshot)
        return changed
    }

    /** Remove um item do histórico (o arquivo é apagado por quem chama). */
    fun remove(id: String) {
        val snapshot: List<DownloadItem>
        synchronized(lock) {
            _items.value = _items.value.filterNot { it.id == id }
            snapshot = terminalSnapshot()
        }
        persist(snapshot)
    }

    private fun finish(id: String, transform: (DownloadItem) -> DownloadItem) {
        val snapshot: List<DownloadItem>
        var changed = false
        synchronized(lock) {
            _items.value = _items.value.map { item ->
                if (item.id == id && item.isActive) {
                    changed = true
                    transform(item)
                } else if (item.id == id) {
                    transform(item)
                } else {
                    item
                }
            }
            snapshot = terminalSnapshot()
        }
        if (changed) persist(snapshot)
    }

    private fun terminalSnapshot(): List<DownloadItem> =
        _items.value.filter { !it.isActive }.take(MAX_HISTORY)

    private fun persist(snapshot: List<DownloadItem>) {
        appContext?.let { HistoryStore.save(it, snapshot) }
    }
}
