package com.tweetube.app.ui

import android.text.format.Formatter
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.tweetube.app.R
import com.tweetube.app.data.TweetMedia
import com.tweetube.app.data.TweetVideo
import com.tweetube.app.data.VideoQuality
import com.tweetube.app.download.DownloadItem
import com.tweetube.app.download.DownloadStatus
import com.tweetube.app.download.MediaStoreSaver
import com.tweetube.app.ui.theme.BorderMuted
import com.tweetube.app.ui.theme.Danger
import com.tweetube.app.ui.theme.DeepBlack
import com.tweetube.app.ui.theme.FieldBg
import com.tweetube.app.ui.theme.HotPink
import com.tweetube.app.ui.theme.Ink
import com.tweetube.app.ui.theme.InkMuted
import com.tweetube.app.ui.theme.NeonBlue
import com.tweetube.app.ui.theme.NeonCyan
import com.tweetube.app.ui.theme.Panel
import com.tweetube.app.ui.theme.Purple
import com.tweetube.app.ui.theme.TrackBg
import java.util.Locale

// ---------- Marca e fundo ----------

@Composable
fun LogoMark(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "logoGlow")
    val glow by transition.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )
    Box(
        modifier = modifier.drawBehind {
            val radius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
            drawRoundRect(color = NeonCyan.copy(alpha = 0.10f * glow), cornerRadius = radius)
            drawRoundRect(
                color = NeonCyan.copy(alpha = glow),
                cornerRadius = radius,
                style = Stroke(width = 1.5.dp.toPx())
            )
        },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.ic_logo_mark),
            contentDescription = "Logo do tweet-tube",
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        )
    }
}

@Composable
fun RetroBackground(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Céu noturno + horizonte synthwave
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF1A1A2E), Color(0xFF141428), Color(0xFF1B1236))
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(HotPink.copy(alpha = 0.16f), Color.Transparent),
                center = Offset(w * 0.98f, h * 0.03f),
                radius = w * 0.60f
            ),
            radius = w * 0.60f,
            center = Offset(w * 0.98f, h * 0.03f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(NeonBlue.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(w * 0.04f, h * 0.16f),
                radius = w * 0.62f
            ),
            radius = w * 0.62f,
            center = Offset(w * 0.04f, h * 0.16f)
        )

        val horizonY = h * 0.84f
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    HotPink.copy(alpha = 0.50f),
                    NeonCyan.copy(alpha = 0.50f),
                    Color.Transparent
                )
            ),
            start = Offset(0f, horizonY),
            end = Offset(w, horizonY),
            strokeWidth = 1.5.dp.toPx()
        )

        val grid = NeonBlue.copy(alpha = 0.13f)
        for (i in 1..6) {
            val t = i / 6f
            val y = horizonY + (h - horizonY) * (t * t)
            drawLine(grid, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
        }
        val vanishX = w / 2f
        for (i in -6..6) {
            val targetX = w / 2f + i * w / 6f
            val startX = vanishX + (targetX - vanishX) * 0.10f
            drawLine(grid, Offset(startX, horizonY), Offset(targetX, h), strokeWidth = 1.dp.toPx())
        }
    }
    // Scanlines CRT (<= 0.06 de opacidade): só textura, nunca sobre leitura pesada.
    Canvas(modifier = modifier) {
        val step = 4.dp.toPx()
        val line = Color.Black.copy(alpha = 0.05f)
        var y = 0f
        while (y < size.height) {
            drawLine(line, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            y += step
        }
    }
}

@Composable
fun BrandHeader() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LogoMark(Modifier.size(52.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "TWEET",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Ink
                )
                Text(
                    text = "·",
                    style = MaterialTheme.typography.headlineLarge,
                    color = HotPink
                )
                Text(
                    text = "TUBE",
                    style = MaterialTheme.typography.headlineLarge,
                    color = NeonCyan
                )
            }
            Text(
                text = "BAIXE VÍDEOS DO X NO ANDROID",
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted
            )
        }
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = NeonCyan
    )
}

// ---------- Botões e inputs ----------

@Composable
fun NeonButton(
    text: String,
    modifier: Modifier = Modifier,
    iconRes: Int? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = NeonBlue,
            contentColor = DeepBlack,
            disabledContainerColor = Color(0xFF242A4A),
            disabledContentColor = InkMuted
        ),
        elevation = null,
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp
        )
    }
}

@Composable
fun GhostButton(
    text: String,
    modifier: Modifier = Modifier,
    iconRes: Int? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.Transparent,
            contentColor = NeonCyan,
            disabledContentColor = InkMuted
        ),
        contentPadding = PaddingValues(horizontal = 14.dp)
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            letterSpacing = 0.4.sp
        )
    }
}

@Composable
fun LinkCard(
    urlInput: String,
    isLoading: Boolean,
    onUrlChange: (String) -> Unit,
    onPaste: () -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val shape = RoundedCornerShape(8.dp)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_link),
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier.size(14.dp)
            )
            SectionLabel("LINK DO TWEET")
        }

        BasicTextField(
            value = urlInput,
            onValueChange = onUrlChange,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focused = it.isFocused },
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Ink),
            singleLine = true,
            cursorBrush = SolidColor(NeonCyan),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Search
            ),
            keyboardActions = KeyboardActions(onSearch = {
                focusManager.clearFocus()
                onSubmit()
            }),
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .clip(shape)
                        .background(FieldBg)
                        .border(
                            width = if (focused) 1.5.dp else 1.dp,
                            color = if (focused) NeonBlue else Color(0xFF3A3A66),
                            shape = shape
                        )
                        .padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(Modifier.weight(1f)) {
                        if (urlInput.isEmpty()) {
                            Text(
                                text = "x.com/usuario/status/...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkMuted.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                    if (urlInput.isNotEmpty()) {
                        IconTapTarget(
                            iconRes = R.drawable.ic_x,
                            contentDescription = "Limpar link",
                            tint = InkMuted,
                            onClick = onClear
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onPaste)
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_clipboard),
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Colar",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan
                        )
                    }
                }
            }
        )

        NeonButton(
            text = if (isLoading) "BUSCANDO TWEET..." else "BUSCAR VÍDEO",
            iconRes = if (isLoading) null else R.drawable.ic_search,
            enabled = !isLoading && urlInput.isNotBlank(),
            onClick = {
                focusManager.clearFocus()
                onSubmit()
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ---------- Skeletons ----------

@Composable
fun SkeletonBlock(modifier: Modifier, shape: RoundedCornerShape = RoundedCornerShape(8.dp)) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val x by transition.animateFloat(
        initialValue = -320f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerX"
    )
    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                drawRect(Color(0xFF23234A))
                val highlight = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color(0xFF3B3B78), Color.Transparent),
                    start = Offset(x, 0f),
                    end = Offset(x + 260f, size.height)
                )
                drawRect(highlight)
            }
    )
}

@Composable
fun PreviewSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Panel.copy(alpha = 0.85f))
            .border(1.dp, BorderMuted, RoundedCornerShape(10.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SkeletonBlock(Modifier.size(42.dp), RoundedCornerShape(21.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SkeletonBlock(Modifier.width(140.dp).height(12.dp))
                SkeletonBlock(Modifier.width(90.dp).height(10.dp))
            }
        }
        SkeletonBlock(Modifier.fillMaxWidth().height(12.dp))
        SkeletonBlock(Modifier.fillMaxWidth(0.72f).height(12.dp))
        SkeletonBlock(Modifier.fillMaxWidth().aspectRatio(16f / 9f))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SkeletonBlock(Modifier.width(104.dp).height(38.dp))
            SkeletonBlock(Modifier.width(78.dp).height(38.dp))
            SkeletonBlock(Modifier.width(78.dp).height(38.dp))
        }
        SkeletonBlock(Modifier.fillMaxWidth().height(50.dp))
    }
}

// ---------- Prévia do tweet ----------

@Composable
fun ErrorCard(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF2A1730))
            .border(1.dp, Danger.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_alert),
                contentDescription = null,
                tint = Danger,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = Ink
            )
        }
        GhostButton(
            text = "TENTAR DE NOVO",
            iconRes = R.drawable.ic_refresh,
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun EmptyHint() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(Panel.copy(alpha = 0.7f))
                .border(1.dp, Purple.copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_film),
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier.size(28.dp)
            )
        }
        Text(
            text = "Compartilhe um tweet com vídeo pelo botão Compartilhar do X. O link chega aqui pronto para baixar, ou cole o link acima.",
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Composable
fun PreviewCard(
    media: TweetMedia,
    selectedQuality: Map<String, Int>,
    onSelectQuality: (TweetVideo, Int) -> Unit,
    onDownload: (TweetVideo, Int, Int) -> Unit,
    onDownloadAll: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Panel.copy(alpha = 0.94f))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        NeonBlue.copy(alpha = 0.55f),
                        Purple.copy(alpha = 0.35f),
                        HotPink.copy(alpha = 0.45f)
                    )
                ),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AuthorAvatar(media.author.avatarUrl, media.author.name)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = media.author.name.ifBlank { media.author.screenName.ifBlank { "Tweet" } },
                    style = MaterialTheme.typography.titleSmall,
                    color = Ink,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (media.author.screenName.isNotBlank()) {
                    Text(
                        text = "@${media.author.screenName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            SourcePill(media.source)
        }

        if (media.text.isNotBlank()) {
            Text(
                text = media.text,
                style = MaterialTheme.typography.bodyMedium,
                color = Ink,
                maxLines = 7,
                overflow = TextOverflow.Ellipsis
            )
        }

        media.videos.forEachIndexed { index, video ->
            VideoBlock(
                video = video,
                index = index,
                count = media.videos.size,
                selectedQualityIndex = (selectedQuality[video.id] ?: 0)
                    .coerceIn(0, (video.qualityOptions().size - 1).coerceAtLeast(0)),
                onSelectQuality = { qualityIndex -> onSelectQuality(video, qualityIndex) },
                onDownload = { onDownload(video, index, media.videos.size) }
            )
        }

        if (media.videos.size > 1) {
            GhostButton(
                text = "BAIXAR TODOS (${media.videos.size})",
                iconRes = R.drawable.ic_download,
                onClick = onDownloadAll,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun AuthorAvatar(url: String?, name: String) {
    val shape = CircleShape
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(shape)
            .background(Color(0xFF2B2B54))
            .border(1.5.dp, NeonCyan.copy(alpha = 0.8f), shape),
        contentAlignment = Alignment.Center
    ) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
                contentDescription = "Avatar de ${name}",
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = name.trim().take(1).uppercase(Locale.ROOT).ifBlank { "T" },
                style = MaterialTheme.typography.titleMedium,
                color = NeonCyan
            )
        }
    }
}

@Composable
private fun SourcePill(source: String) {
    val label = when (source) {
        "fxtwitter" -> "FX"
        "vxtwitter" -> "VX"
        else -> source.uppercase(Locale.ROOT)
    }
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = InkMuted,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .border(1.dp, BorderMuted, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp)
    )
}

@Composable
private fun VideoBlock(
    video: TweetVideo,
    index: Int,
    count: Int,
    selectedQualityIndex: Int,
    onSelectQuality: (Int) -> Unit,
    onDownload: () -> Unit
) {
    val options = remember(video) { video.qualityOptions() }
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (count > 1) {
            SectionLabel("VÍDEO ${index + 1} DE $count")
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF101020))
                .border(1.dp, BorderMuted, RoundedCornerShape(8.dp))
        ) {
            if (!video.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = "Miniatura do vídeo",
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_film),
                    contentDescription = null,
                    tint = InkMuted.copy(alpha = 0.6f),
                    modifier = Modifier.size(36.dp).align(Alignment.Center)
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6101020)))
                    )
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (video.isGif) {
                    MediaBadge("GIF", NeonCyan)
                }
                video.durationSeconds?.let { MediaBadge(formatDuration(it), Ink) }
                val bestHeight = options.firstOrNull()?.height ?: video.height
                if (bestHeight != null && bestHeight > 0) {
                    MediaBadge("${bestHeight}p", NeonCyan)
                }
            }
        }

        SectionLabel("QUALIDADE")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (options.isEmpty()) {
                Text(
                    text = "Nenhum MP4 disponível para este vídeo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Danger
                )
            } else {
                options.forEachIndexed { qualityIndex, quality ->
                    QualityChip(
                        label = quality.label,
                        selected = qualityIndex == selectedQualityIndex,
                        onClick = { onSelectQuality(qualityIndex) }
                    )
                }
            }
        }

        NeonButton(
            text = if (count > 1) "BAIXAR ESTE VÍDEO" else "BAIXAR VÍDEO",
            iconRes = R.drawable.ic_download,
            enabled = options.isNotEmpty(),
            onClick = onDownload,
            modifier = Modifier.fillMaxWidth()
        )

        if (options.isNotEmpty()) {
            val chosen = options.getOrNull(selectedQualityIndex) ?: options.first()
            val best = options.first()
            val gifNote = if (video.isGif) "GIF em MP4" else "MP4"
            val bitrateNote = if (chosen.bitrate > 0) {
                String.format(Locale.US, " · %.1f Mbps", chosen.bitrate / 1_000_000.0)
            } else {
                ""
            }
            val qualityNote = if (chosen === best) "Melhor qualidade" else "Qualidade reduzida"
            Text(
                text = "$gifNote · $qualityNote$bitrateNote · salva em ${MediaStoreSaver.DOWNLOAD_DIR_LABEL}",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
        }
    }
}

@Composable
private fun MediaBadge(text: String, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xCC101020))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp)
    )
}

@Composable
private fun QualityChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .heightIn(min = 42.dp)
            .clip(shape)
            .background(if (selected) NeonBlue.copy(alpha = 0.18f) else Color(0xFF1B1B34))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) NeonBlue else Color(0xFF3A3A66),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) NeonCyan else Ink
        )
    }
}

// ---------- Downloads em andamento ----------

@Composable
fun ActiveDownloadsSection(
    items: List<DownloadItem>,
    onCancel: (DownloadItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionLabel("EM ANDAMENTO")
            CountBadge(items.size)
        }
        items.forEach { item ->
            ActiveDownloadCard(item = item, onCancel = { onCancel(item) })
        }
    }
}

@Composable
private fun ActiveDownloadCard(item: DownloadItem, onCancel: () -> Unit) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Panel.copy(alpha = 0.92f))
            .border(1.dp, BorderMuted, RoundedCornerShape(8.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.titleSmall,
                    color = Ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val statusLine = when (item.status) {
                    DownloadStatus.QUEUED -> "Na fila · ${item.qualityLabel}"
                    DownloadStatus.DOWNLOADING -> {
                        val percent = if (item.hasKnownSize) " · ${(item.progress * 100).toInt()}%" else ""
                        val sizes = if (item.hasKnownSize) {
                            val done = Formatter.formatShortFileSize(context, item.bytesDownloaded)
                            val total = Formatter.formatShortFileSize(context, item.totalBytes)
                            " · $done de $total"
                        } else if (item.bytesDownloaded > 0L) {
                            " · ${Formatter.formatShortFileSize(context, item.bytesDownloaded)}"
                        } else {
                            ""
                        }
                        "Baixando$percent$sizes"
                    }
                    else -> ""
                }
                Text(
                    text = statusLine,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (item.status == DownloadStatus.QUEUED) InkMuted else NeonCyan
                )
            }
            IconTapTarget(
                iconRes = R.drawable.ic_x,
                contentDescription = "Cancelar download de ${item.fileName}",
                tint = Danger,
                onClick = onCancel
            )
        }
        NeonProgressBar(
            progress = if (item.status == DownloadStatus.DOWNLOADING && item.hasKnownSize) item.progress else null
        )
    }
}

@Composable
private fun NeonProgressBar(progress: Float?, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(4.dp)
    if (progress == null) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(shape)
                .background(TrackBg)
        ) {
            val transition = rememberInfiniteTransition(label = "indeterminate")
            val fraction by transition.animateFloat(
                initialValue = -0.35f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1300, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "indeterminateX"
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.34f)
                    .offset(x = maxWidth * fraction)
                    .background(Brush.horizontalGradient(listOf(NeonBlue, NeonCyan)))
            )
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(shape)
                .background(TrackBg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .background(Brush.horizontalGradient(listOf(NeonBlue, NeonCyan)))
            )
        }
    }
}

// ---------- Histórico ----------

@Composable
fun HistorySection(
    items: List<DownloadItem>,
    onOpen: (DownloadItem) -> Unit,
    onShare: (DownloadItem) -> Unit,
    onRemove: (DownloadItem) -> Unit,
    onRetry: (DownloadItem) -> Unit,
    onOpenFolder: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SectionLabel("CONCLUÍDOS")
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onOpenFolder)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_folder),
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Abrir Downloads",
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonCyan
                )
            }
        }
        items.forEach { item ->
            HistoryCard(
                item = item,
                onOpen = { onOpen(item) },
                onShare = { onShare(item) },
                onRemove = { onRemove(item) },
                onRetry = { onRetry(item) }
            )
        }
    }
}

@Composable
private fun HistoryCard(
    item: DownloadItem,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onRemove: () -> Unit,
    onRetry: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Panel.copy(alpha = 0.92f))
            .border(1.dp, BorderMuted, RoundedCornerShape(8.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF101020))
                    .border(1.dp, BorderMuted, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (!item.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.thumbnailUrl,
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.ic_film),
                        contentDescription = null,
                        tint = InkMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.titleSmall,
                    color = Ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                when (item.status) {
                    DownloadStatus.DONE -> Text(
                        text = "${item.savedPath ?: MediaStoreSaver.DOWNLOAD_DIR_LABEL} · ${Formatter.formatShortFileSize(context, item.bytesDownloaded)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    DownloadStatus.FAILED -> Text(
                        text = item.error ?: "Falha ao baixar o vídeo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Danger,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    DownloadStatus.CANCELED -> Text(
                        text = "Download cancelado.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                    else -> Unit
                }
            }

            StatusPill(item.status)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            when (item.status) {
                DownloadStatus.DONE -> {
                    ActionChip(R.drawable.ic_open, "Abrir", NeonCyan, onOpen)
                    ActionChip(R.drawable.ic_share, "Compartilhar", NeonCyan, onShare)
                }
                DownloadStatus.FAILED, DownloadStatus.CANCELED -> {
                    ActionChip(R.drawable.ic_refresh, "Tentar de novo", NeonBlue, onRetry)
                }
                else -> Unit
            }
            Spacer(Modifier.weight(1f))
            ActionChip(R.drawable.ic_trash, "Remover", Danger, onRemove)
        }
    }
}

@Composable
private fun StatusPill(status: DownloadStatus) {
    val (text, color) = when (status) {
        DownloadStatus.DONE -> "SALVO" to NeonCyan
        DownloadStatus.FAILED -> "FALHOU" to Danger
        DownloadStatus.CANCELED -> "CANCELADO" to InkMuted
        DownloadStatus.QUEUED -> "NA FILA" to InkMuted
        DownloadStatus.DOWNLOADING -> "BAIXANDO" to NeonCyan
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp)
    )
}

@Composable
private fun ActionChip(iconRes: Int, label: String, color: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = color
        )
    }
}

// ---------- Utilitários de UI ----------

@Composable
fun CountBadge(count: Int) {
    Text(
        text = "$count",
        style = MaterialTheme.typography.labelSmall,
        color = DeepBlack,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(NeonCyan)
            .padding(horizontal = 5.dp, vertical = 1.dp)
    )
}

@Composable
fun IconTapTarget(
    iconRes: Int,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun RetroSnackbar(message: String) {
    Row(
        modifier = Modifier
            .padding(12.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF26264A))
            .border(1.dp, NeonCyan.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(NeonCyan)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = Ink
        )
    }
}

@Composable
fun RemoveDialog(
    item: DownloadItem,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val removesFile = item.status == DownloadStatus.DONE
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(10.dp),
        containerColor = Panel,
        titleContentColor = Ink,
        textContentColor = InkMuted,
        title = {
            Text(
                text = if (removesFile) "REMOVER VÍDEO?" else "REMOVER DO HISTÓRICO?",
                style = MaterialTheme.typography.titleMedium,
                color = Ink
            )
        },
        text = {
            Text(
                text = if (removesFile) {
                    "O arquivo será apagado de ${MediaStoreSaver.DOWNLOAD_DIR_LABEL} e o item sai do histórico.\n\n${item.fileName}"
                } else {
                    "O item sai do histórico. Nenhum arquivo será apagado.\n\n${item.fileName}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = if (removesFile) "APAGAR" else "REMOVER",
                    style = MaterialTheme.typography.labelLarge,
                    color = Danger
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "CANCELAR",
                    style = MaterialTheme.typography.labelLarge,
                    color = Ink
                )
            }
        }
    )
}

fun formatDuration(seconds: Double): String {
    val total = seconds.toLong().coerceAtLeast(0L)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%d:%02d", m, s)
}
