package com.tweetube.app.ui

import android.app.Application
import android.content.ClipboardManager
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tweetube.app.data.FileNames
import com.tweetube.app.data.ParsedLink
import com.tweetube.app.data.TweetException
import com.tweetube.app.data.TweetLinkParser
import com.tweetube.app.data.TweetMedia
import com.tweetube.app.data.TweetResolver
import com.tweetube.app.data.TweetVideo
import com.tweetube.app.data.VideoQuality
import com.tweetube.app.download.DownloadItem
import com.tweetube.app.download.DownloadRequest
import com.tweetube.app.download.DownloadService
import com.tweetube.app.download.DownloadState
import com.tweetube.app.download.DownloadStatus
import com.tweetube.app.download.MediaStoreSaver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PreviewState(
    val urlInput: String = "",
    val isLoading: Boolean = false,
    val media: TweetMedia? = null,
    val error: String? = null,
    val loadedUrl: String? = null
)

class TweetTubeViewModel(application: Application) : AndroidViewModel(application) {
    private val resolver = TweetResolver(TweetResolver.createDefaultClient())

    private val _preview = MutableStateFlow(PreviewState())
    val preview: StateFlow<PreviewState> = _preview.asStateFlow()

    val downloads: StateFlow<List<DownloadItem>> = DownloadState.items

    private val _selectedQuality = MutableStateFlow<Map<String, Int>>(emptyMap())
    val selectedQuality: StateFlow<Map<String, Int>> = _selectedQuality.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var resolveJob: Job? = null

    /** Link vindo do menu Compartilhar: cola no campo e já busca a prévia. */
    fun onSharedLink(url: String) {
        loadPreview(url)
    }

    fun onUrlChange(text: String) {
        val current = _preview.value
        if (text == current.urlInput) return
        val stillLoaded = current.media != null && text.trim() == current.loadedUrl
        if (stillLoaded) {
            _preview.value = current.copy(urlInput = text)
            return
        }
        resolveJob?.cancel()
        _selectedQuality.value = emptyMap()
        _preview.value = PreviewState(urlInput = text)
    }

    fun clearInput() {
        resolveJob?.cancel()
        _selectedQuality.value = emptyMap()
        _preview.value = PreviewState()
    }

    fun pasteAndLoad() {
        val app = getApplication<Application>()
        val clipboard = app.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val text = clipboard
            ?.primaryClip
            ?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)
            ?.coerceToText(app)
            ?.toString()
            ?.trim()
            .orEmpty()
        if (text.isEmpty()) {
            emit("A área de transferência está vazia.")
            return
        }
        val url = TweetLinkParser.findShareableLink(text) ?: text
        loadPreview(url)
    }

    fun submit() {
        val current = _preview.value
        val input = current.urlInput.trim()
        if (input.isEmpty()) {
            emit("Cole o link de um tweet primeiro.")
            return
        }
        if (input == current.loadedUrl && (current.media != null || current.isLoading)) return
        loadPreview(input)
    }

    fun retryPreview() {
        val previous = _preview.value.loadedUrl ?: _preview.value.urlInput
        if (previous.isNotBlank()) loadPreview(previous)
    }

    fun loadPreview(rawInput: String) {
        val extracted = TweetLinkParser.findShareableLink(rawInput) ?: rawInput.trim()
        val canonicalInput = when (val parsed = TweetLinkParser.parse(extracted)) {
            is ParsedLink.Tweet -> parsed.canonicalUrl
            else -> extracted
        }
        resolveJob?.cancel()
        _selectedQuality.value = emptyMap()
        _preview.value = PreviewState(
            urlInput = canonicalInput,
            isLoading = true,
            media = null,
            error = null,
            loadedUrl = canonicalInput
        )

        resolveJob = viewModelScope.launch {
            try {
                val media = resolver.resolve(canonicalInput)
                _preview.value = _preview.value.copy(
                    isLoading = false,
                    media = media,
                    error = null,
                    loadedUrl = canonicalInput
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: TweetException) {
                _preview.value = _preview.value.copy(
                    isLoading = false,
                    media = null,
                    error = e.message ?: "Não foi possível carregar o tweet."
                )
            } catch (_: Exception) {
                _preview.value = _preview.value.copy(
                    isLoading = false,
                    media = null,
                    error = "Algo deu errado ao consultar o tweet. Tente de novo."
                )
            }
        }
    }

    fun selectQuality(video: TweetVideo, index: Int) {
        _selectedQuality.value = _selectedQuality.value + (video.id to index)
    }

    fun startDownload(video: TweetVideo, videoIndex: Int, videoCount: Int, silent: Boolean = false) {
        val media = _preview.value.media ?: return
        val options = video.qualityOptions()
        if (options.isEmpty()) {
            emit("Nenhuma qualidade disponível para este vídeo.")
            return
        }
        val selected = (_selectedQuality.value[video.id] ?: 0).coerceIn(0, options.lastIndex)
        val quality: VideoQuality = options[selected]
        val request = buildRequest(media, video, quality, videoIndex, videoCount)
        DownloadService.enqueue(getApplication(), request)
        if (!silent) emit("Vídeo adicionado à fila de download.")
    }

    fun startAllDownloads() {
        val media = _preview.value.media ?: return
        var queued = 0
        media.videos.forEachIndexed { index, video ->
            val options = video.qualityOptions()
            if (options.isNotEmpty()) {
                val selected = (_selectedQuality.value[video.id] ?: 0).coerceIn(0, options.lastIndex)
                DownloadService.enqueue(
                    getApplication(),
                    buildRequest(media, video, options[selected], index, media.videos.size)
                )
                queued++
            }
        }
        when {
            queued == 0 -> emit("Nenhuma qualidade disponível para estes vídeos.")
            queued == 1 -> emit("Vídeo adicionado à fila de download.")
            else -> emit("$queued vídeos adicionados à fila de download.")
        }
    }

    private fun buildRequest(
        media: TweetMedia,
        video: TweetVideo,
        quality: VideoQuality,
        videoIndex: Int,
        videoCount: Int
    ): DownloadRequest {
        val fileName = FileNames.build(
            authorName = media.author.name,
            authorHandle = media.author.screenName,
            text = media.text,
            tweetId = media.id,
            videoIndex = videoIndex,
            videoCount = videoCount
        )
        return DownloadRequest(
            tweetId = media.id,
            videoUrl = quality.url,
            fileName = fileName,
            title = media.text.take(80),
            author = media.author.screenName.ifBlank { media.author.name },
            qualityLabel = quality.label,
            thumbnailUrl = video.thumbnailUrl
        )
    }

    fun cancelDownload(item: DownloadItem) {
        DownloadService.cancel(getApplication(), item.id)
    }

    fun retryDownload(item: DownloadItem) {
        // Reaproveita o mesmo caminho de enfileiramento do serviço.
        DownloadService.enqueue(
            getApplication(),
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
        emit("Tentando baixar de novo.")
    }

    fun removeItem(item: DownloadItem) {
        viewModelScope.launch {
            if (item.status == DownloadStatus.DONE) {
                try {
                    val deleted = withContext(Dispatchers.IO) {
                        MediaStoreSaver.delete(getApplication(), item)
                    }
                    if (!deleted) {
                        DownloadState.remove(item.id)
                        emit("O arquivo já não estava em ${MediaStoreSaver.DOWNLOAD_DIR_LABEL}. Item removido do histórico.")
                        return@launch
                    }
                } catch (_: SecurityException) {
                    emit("O Android pediu confirmação para apagar este arquivo. Tente novamente pela galeria ou pelo app Arquivos.")
                    return@launch
                }
            }
            DownloadState.remove(item.id)
            emit("Item removido do histórico.")
        }
    }

    fun notify(message: String) = emit(message)

    private fun emit(message: String) {
        _messages.tryEmit(message)
    }
}
