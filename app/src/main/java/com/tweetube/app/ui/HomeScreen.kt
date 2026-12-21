package com.tweetube.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tweetube.app.download.DownloadItem
import com.tweetube.app.download.FileActions
import com.tweetube.app.download.MediaStoreSaver
import com.tweetube.app.ui.theme.DeepBlack
import com.tweetube.app.ui.theme.TweetTubeTheme

private data class PendingAction(val needsStorage: Boolean, val run: () -> Unit)

@Composable
fun HomeScreen(viewModel: TweetTubeViewModel) {
    TweetTubeTheme {
        HomeContent(viewModel)
    }
}

@Composable
private fun HomeContent(viewModel: TweetTubeViewModel) {
    val context = LocalContext.current
    val preview by viewModel.preview.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val selectedQuality by viewModel.selectedQuality.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingAction by remember { mutableStateOf<PendingAction?>(null) }
    var removeTarget by remember { mutableStateOf<DownloadItem?>(null) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message, withDismissAction = true)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val pending = pendingAction
        pendingAction = null
        if (pending != null) {
            val storageOk = !pending.needsStorage ||
                result[Manifest.permission.WRITE_EXTERNAL_STORAGE] == true
            if (storageOk) {
                pending.run()
            } else {
                viewModel.notify("Permissão de armazenamento é necessária para salvar em ${MediaStoreSaver.DOWNLOAD_DIR_LABEL}.")
            }
        }
    }

    // Pede notificação (Android 13+) e, em Android antigo, escrita no armazenamento.
    fun runWithPermissions(needsStorage: Boolean, action: () -> Unit) {
        val sdk = Build.VERSION.SDK_INT
        val missing = ArrayList<String>()
        if (sdk >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            missing.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (needsStorage && sdk <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) {
            missing.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
        if (missing.isEmpty()) {
            action()
        } else {
            pendingAction = PendingAction(needsStorage, action)
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    val needsLegacyStorage = Build.VERSION.SDK_INT <= Build.VERSION_CODES.P
    val active = downloads.filter { it.isActive }
    val history = downloads.filter { !it.isActive }

    Box(modifier = Modifier.fillMaxSize()) {
        RetroBackground(Modifier.fillMaxSize())

        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    RetroSnackbar(data.visuals.message)
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                BrandHeader()

                LinkCard(
                    urlInput = preview.urlInput,
                    isLoading = preview.isLoading,
                    onUrlChange = viewModel::onUrlChange,
                    onPaste = viewModel::pasteAndLoad,
                    onSubmit = viewModel::submit,
                    onClear = viewModel::clearInput
                )

                val media = preview.media
                when {
                    preview.isLoading -> PreviewSkeleton()
                    preview.error != null -> ErrorCard(
                        message = preview.error.orEmpty(),
                        onRetry = viewModel::retryPreview
                    )
                    media != null -> PreviewCard(
                        media = media,
                        selectedQuality = selectedQuality,
                        onSelectQuality = viewModel::selectQuality,
                        onDownload = { video, index, count ->
                            runWithPermissions(needsLegacyStorage) {
                                viewModel.startDownload(video, index, count)
                            }
                        },
                        onDownloadAll = {
                            runWithPermissions(needsLegacyStorage) {
                                viewModel.startAllDownloads()
                            }
                        }
                    )
                    else -> EmptyHint()
                }

                if (active.isNotEmpty()) {
                    ActiveDownloadsSection(
                        items = active,
                        onCancel = viewModel::cancelDownload
                    )
                }

                if (history.isNotEmpty()) {
                    HistorySection(
                        items = history,
                        onOpen = { item ->
                            if (!FileActions.open(context, item)) {
                                viewModel.notify("Nenhum app instalado consegue abrir este vídeo.")
                            }
                        },
                        onShare = { item ->
                            if (!FileActions.share(context, item)) {
                                viewModel.notify("Nenhum app disponível para compartilhar o vídeo.")
                            }
                        },
                        onRemove = { item -> removeTarget = item },
                        onRetry = viewModel::retryDownload,
                        onOpenFolder = {
                            if (!FileActions.openDownloadsFolder(context)) {
                                viewModel.notify("Não foi possível abrir o gerenciador de downloads.")
                            }
                        }
                    )
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }

    removeTarget?.let { item ->
        RemoveDialog(
            item = item,
            onConfirm = {
                removeTarget = null
                viewModel.removeItem(item)
            },
            onDismiss = { removeTarget = null }
        )
    }
}
