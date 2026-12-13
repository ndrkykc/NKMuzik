package com.nkapps.nkmuzik.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.ui.theme.MysticGoldMat
import com.nkapps.nkmuzik.utils.ArtworkUtils

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun MiniPlayer(
    track: OnlineSearchResultDto,
    isPlaying: Boolean,
    currentPosition: Long,
    duration: Long,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dynamicColor: Boolean = true,
    isFavorite: Boolean = false,
    isFullStyle: Boolean = true,
    activePlayer: androidx.media3.common.Player? = null,
    isVideoMode: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onSkipPrevious: (() -> Unit)? = null,
    activeDownloadInfo: com.nkapps.nkmuzik.downloader.DownloadProgressInfo? = null,
    onCancelDownload: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isLightTheme = MaterialTheme.colorScheme.background == Color(0xFFF8F9FA)
    val activeProgressColor = if (isLightTheme) MysticGoldMat else Color.White
    val inactiveProgressColor = if (isLightTheme) MysticGoldMat.copy(alpha = 0.20f) else Color(0xFF505050)

    val displayTitle = activeDownloadInfo?.title ?: track.title
    val displaySubtitle = if (activeDownloadInfo != null) {
        if (activeDownloadInfo.artist.isNotBlank()) "${activeDownloadInfo.artist} • %${activeDownloadInfo.progress}" else "İndiriliyor... %${activeDownloadInfo.progress}"
    } else {
        track.uploaderName
    }
    val displayThumbnailUrl = activeDownloadInfo?.thumbnailUrl?.ifBlank { track.thumbnailUrl } ?: track.thumbnailUrl
    val displayVideoId = activeDownloadInfo?.videoId ?: track.videoId

    val isLocalTrack = track.url.startsWith("content://") || track.url.startsWith("file://") || track.url.startsWith("/")
    val isVideoActive = isVideoMode && !isLocalTrack && activePlayer != null && activeDownloadInfo == null

    if (isFullStyle) {
        // --- AKTİF SEÇENEK: DETAYLI MİNİ OYNATICI (DOKUNULMADI) ---
        val progress = if (duration > 0) {
            (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

        val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh
        val sheenBrush = Brush.horizontalGradient(
            listOf(
                surfaceColor,
                MysticGoldMat.copy(alpha = 0.10f),
                surfaceColor
            )
        )

        Surface(
            shape = CircleShape,
            tonalElevation = 8.dp,
            color = surfaceColor,
            modifier = modifier
                .fillMaxWidth()
                .height(56.dp)
                .clickable(onClick = onClick)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(sheenBrush)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .aspectRatio(1f)
                                .clip(CircleShape)
                        ) {
                            if (isVideoActive) {
                                androidx.compose.ui.viewinterop.AndroidView(
                                    factory = { ctx ->
                                        androidx.media3.ui.PlayerView(ctx).apply {
                                            player = activePlayer
                                            useController = false
                                            resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                        }
                                    },
                                    update = { playerView ->
                                        playerView.player = activePlayer
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                val artworkModel = androidx.compose.runtime.remember(displayVideoId, displayThumbnailUrl, displayTitle) {
                                    ArtworkUtils.getArtworkModel(
                                        context,
                                        displayThumbnailUrl,
                                        displayTitle,
                                        displayVideoId,
                                        track.durationString,
                                        track.uploaderName
                                    )
                                }
                                if (artworkModel != null) {
                                    AsyncImage(
                                        model = artworkModel,
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Surface(
                                        modifier = Modifier.fillMaxSize(),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.MusicNote,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = displaySubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (activeDownloadInfo != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (activeDownloadInfo == null) {
                            IconButton(
                                onClick = { onToggleFavorite?.invoke() },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Favori",
                                    tint = if (isFavorite) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = { onSkipPrevious?.invoke() },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipPrevious,
                                    contentDescription = "Önceki",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(36.dp)
                        ) {
                            val activeProgressFrac = if (activeDownloadInfo != null) {
                                (activeDownloadInfo.progress / 100f).coerceIn(0f, 1f)
                            } else {
                                progress
                            }
                            CircularProgressIndicator(
                                progress = { activeProgressFrac },
                                modifier = Modifier.size(36.dp),
                                color = if (activeDownloadInfo != null) MaterialTheme.colorScheme.primary else activeProgressColor,
                                strokeWidth = 2.5.dp,
                                trackColor = inactiveProgressColor,
                                strokeCap = StrokeCap.Round
                            )
                            IconButton(
                                onClick = {
                                    if (activeDownloadInfo != null) {
                                        onCancelDownload?.invoke()
                                    } else {
                                        onPlayPause()
                                    }
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = if (activeDownloadInfo != null) Icons.Default.Download else (if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow),
                                    contentDescription = if (activeDownloadInfo != null) "İndiriliyor" else (if (isPlaying) "Duraklat" else "Oynat"),
                                    tint = if (activeDownloadInfo != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        if (activeDownloadInfo == null) {
                            IconButton(
                                onClick = onSkipNext,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = "Sonraki",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        // --- PASİF SEÇENEK: SADE MİNİ OYNATICI (DÜZ BAR BİÇİMİNDE) ---
        val isNightBlueTheme = MaterialTheme.colorScheme.background == Color(0xFF0D1322)
        val backgroundColor = if (isNightBlueTheme) Color(0xFF182238) else MaterialTheme.colorScheme.surfaceContainer

        Surface(
            shape = androidx.compose.ui.graphics.RectangleShape,
            color = backgroundColor,
            modifier = modifier
                .fillMaxWidth()
                .height(72.dp)
                .clickable(onClick = onClick)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                    // Solda kenarları oval kare biçiminde kapak görseli (58dp)
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(10.dp))
                    ) {
                        if (isVideoActive) {
                            androidx.compose.ui.viewinterop.AndroidView(
                                factory = { ctx ->
                                    androidx.media3.ui.PlayerView(ctx).apply {
                                        player = activePlayer
                                        useController = false
                                        resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                    }
                                },
                                update = { playerView ->
                                    playerView.player = activePlayer
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            val artworkModel = androidx.compose.runtime.remember(displayVideoId, displayThumbnailUrl, displayTitle) {
                                ArtworkUtils.getArtworkModel(
                                    context,
                                    displayThumbnailUrl,
                                    displayTitle,
                                    displayVideoId,
                                    track.durationString,
                                    track.uploaderName
                                )
                            }
                            if (artworkModel != null) {
                                AsyncImage(
                                    model = artworkModel,
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Surface(
                                    modifier = Modifier.fillMaxSize(),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.MusicNote,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    // Sağında üst alanda şarkı adı, altında sanatçı adı
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = displaySubtitle,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.5.sp
                            ),
                            color = if (activeDownloadInfo != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // En sağda play/pause tuşu veya indirme ikonu
                if (activeDownloadInfo != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(44.dp)
                    ) {
                        val activeProgressFrac = (activeDownloadInfo.progress / 100f).coerceIn(0f, 1f)
                        CircularProgressIndicator(
                            progress = { activeProgressFrac },
                            modifier = Modifier.size(38.dp),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.5.dp,
                            trackColor = inactiveProgressColor,
                            strokeCap = StrokeCap.Round
                        )
                        IconButton(
                            onClick = { onCancelDownload?.invoke() },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = "İndirmeyi İptal Et",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                } else {
                    IconButton(
                        onClick = onPlayPause,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Duraklat" else "Oynat",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            val progress = if (duration > 0) {
                (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }

            androidx.compose.material3.LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(1.5.dp),
                color = activeProgressColor,
                trackColor = inactiveProgressColor,
                strokeCap = StrokeCap.Square
            )
        }
    }
}
}
