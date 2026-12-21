package com.tweetube.app.download

enum class DownloadStatus { QUEUED, DOWNLOADING, DONE, FAILED, CANCELED }

data class DownloadItem(
    val id: String,
    val tweetId: String,
    val videoUrl: String,
    val fileName: String,
    val title: String,
    val author: String,
    val qualityLabel: String,
    val thumbnailUrl: String?,
    val status: DownloadStatus,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = -1L,
    val error: String? = null,
    val savedUri: String? = null,
    val savedPath: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    val isActive: Boolean
        get() = status == DownloadStatus.QUEUED || status == DownloadStatus.DOWNLOADING

    val hasKnownSize: Boolean
        get() = totalBytes > 0L

    val progress: Float
        get() = when {
            status == DownloadStatus.DONE -> 1f
            totalBytes > 0L -> (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }
}

/** Dados necessários para (re)iniciar um download. */
data class DownloadRequest(
    val tweetId: String,
    val videoUrl: String,
    val fileName: String,
    val title: String,
    val author: String,
    val qualityLabel: String,
    val thumbnailUrl: String? = null
)
