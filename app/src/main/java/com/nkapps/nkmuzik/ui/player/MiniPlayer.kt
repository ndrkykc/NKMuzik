package com.nkapps.nkmuzik.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.ui.theme.MysticGoldMat
import com.nkapps.nkmuzik.utils.ArtworkUtils
import kotlinx.coroutines.launch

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
    prevTrack: OnlineSearchResultDto? = null,
    nextTrack: OnlineSearchResultDto? = null,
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
    val isLightTheme = MaterialTheme.colorScheme.background == Color(0xFFF8F9FA)
    val activeProgressColor = if (isLightTheme) MysticGoldMat else Color.White
    val inactiveProgressColor = if (isLightTheme) MysticGoldMat.copy(alpha = 0.20f) else Color(0xFF505050)

    val isLocalTrack = track.url.startsWith("content://") || track.url.startsWith("file://") || track.url.startsWith("/")
    val isVideoActive = isVideoMode && !isLocalTrack && activePlayer != null && activeDownloadInfo == null

    // Synchronized 3-track sliding strip: current, prev (-width), and next (+width) move locked 1:1 with the finger
    val density = LocalDensity.current
    val swipeThresholdPx = remember(density) { with(density) { 48.dp.toPx() } }
    var viewportWidthPx by remember { mutableFloatStateOf(0f) }
    val dragOffsetX = remember { Animatable(0f) }
    var visualOffsetX by remember { mutableFloatStateOf(0f) }
    val swipeScope = rememberCoroutineScope()

    // Frozen visual trio held steady during the release-completion glide AND until MediaController emits the new track
    var frozenCurrent by remember { mutableStateOf<OnlineSearchResultDto?>(null) }
    var frozenPrev by remember { mutableStateOf<OnlineSearchResultDto?>(null) }
    var frozenNext by remember { mutableStateOf<OnlineSearchResultDto?>(null) }
    var isCompletingTransition by remember { mutableStateOf(false) }
    var awaitingTrackChange by remember { mutableStateOf(false) }
    var preSkipTrackKey by remember { mutableStateOf<String?>(null) }

    val currentTrackKey = "${track.videoId}|${track.url}"
    val canSwipe by rememberUpdatedState(activeDownloadInfo == null)
    val latestTrack by rememberUpdatedState(track)
    val latestPrev by rememberUpdatedState(prevTrack)
    val latestNext by rememberUpdatedState(nextTrack)
    val latestOnSkipNext by rememberUpdatedState(onSkipNext)
    val latestOnSkipPrevious by rememberUpdatedState(onSkipPrevious)

    fun resetTransitionAtomically() {
        Snapshot.withMutableSnapshot {
            frozenCurrent = null
            frozenPrev = null
            frozenNext = null
            awaitingTrackChange = false
            preSkipTrackKey = null
            isCompletingTransition = false
            visualOffsetX = 0f
        }
    }

    // Atomic handoff: the instant glide is done AND real `track` has updated, swap frozen->live at x=0 in ONE frame
    LaunchedEffect(currentTrackKey, awaitingTrackChange) {
        if (awaitingTrackChange && currentTrackKey != preSkipTrackKey) {
            resetTransitionAtomically()
            dragOffsetX.snapTo(0f)
        } else if (!isCompletingTransition && !awaitingTrackChange && visualOffsetX != 0f) {
            resetTransitionAtomically()
            dragOffsetX.snapTo(0f)
        }
    }

    // Safety fallback in case player repeated the exact same track (e.g. Repeat-One) so UI never stays frozen
    LaunchedEffect(awaitingTrackChange) {
        if (awaitingTrackChange) {
            kotlinx.coroutines.delay(550L)
            if (awaitingTrackChange) {
                resetTransitionAtomically()
                dragOffsetX.snapTo(0f)
            }
        }
    }

    fun triggerAnimatedSkip(isNext: Boolean) {
        if (!canSwipe || isCompletingTransition) return
        val width = viewportWidthPx.coerceAtLeast(with(density) { 220.dp.toPx() })
        val targetOffset = if (isNext) -width else width
        val hasAdjacent = if (isNext) latestNext != null else latestPrev != null
        val startKey = "${latestTrack.videoId}|${latestTrack.url}"

        swipeScope.launch {
            isCompletingTransition = true
            preSkipTrackKey = startKey
            frozenCurrent = latestTrack
            frozenPrev = latestPrev
            frozenNext = latestNext

            // Start playback skip immediately so audio transition has zero delay
            if (isNext) latestOnSkipNext() else latestOnSkipPrevious?.invoke()

            if (hasAdjacent) {
                dragOffsetX.snapTo(visualOffsetX)
                dragOffsetX.animateTo(
                    targetValue = targetOffset,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                ) {
                    visualOffsetX = value
                }
                // If MediaController already updated `track` during the 220ms glide, hand off atomically right now;
                // otherwise keep incoming track parked cleanly at x==0 until `track` arrives.
                val liveKeyNow = "${latestTrack.videoId}|${latestTrack.url}"
                if (liveKeyNow != startKey) {
                    resetTransitionAtomically()
                    dragOffsetX.snapTo(0f)
                } else {
                    awaitingTrackChange = true
                }
            } else {
                dragOffsetX.snapTo(visualOffsetX)
                dragOffsetX.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)
                ) {
                    visualOffsetX = value
                }
                resetTransitionAtomically()
            }
        }
    }

    val horizontalSwipeModifier = Modifier.pointerInput(swipeThresholdPx) {
        var accumulatedX = 0f
        detectHorizontalDragGestures(
            onDragStart = {
                if (canSwipe && !isCompletingTransition) {
                    accumulatedX = visualOffsetX
                }
            },
            onDragCancel = {
                accumulatedX = 0f
                if (!isCompletingTransition) {
                    swipeScope.launch {
                        dragOffsetX.snapTo(visualOffsetX)
                        dragOffsetX.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)) {
                            visualOffsetX = value
                        }
                    }
                }
            },
            onDragEnd = {
                if (!isCompletingTransition) {
                    val currentDx = visualOffsetX
                    when {
                        canSwipe && currentDx <= -swipeThresholdPx -> triggerAnimatedSkip(isNext = true)
                        canSwipe && currentDx >= swipeThresholdPx -> triggerAnimatedSkip(isNext = false)
                        else -> {
                            swipeScope.launch {
                                dragOffsetX.snapTo(visualOffsetX)
                                dragOffsetX.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)) {
                                    visualOffsetX = value
                                }
                            }
                        }
                    }
                }
                accumulatedX = 0f
            },
            onHorizontalDrag = { _, dragAmount ->
                if (!canSwipe || isCompletingTransition) return@detectHorizontalDragGestures
                val width = viewportWidthPx.coerceAtLeast(with(density) { 220.dp.toPx() })
                accumulatedX = (accumulatedX + dragAmount).coerceIn(-width, width)
                visualOffsetX = accumulatedX
            }
        )
    }

    val activeCenterTrack = remember(frozenCurrent, track, activeDownloadInfo) {
        val base = frozenCurrent ?: track
        if (activeDownloadInfo != null) {
            base.copy(
                videoId = activeDownloadInfo.videoId,
                title = activeDownloadInfo.title,
                uploaderName = if (activeDownloadInfo.artist.isNotBlank()) "${activeDownloadInfo.artist} • %${activeDownloadInfo.progress}" else "İndiriliyor... %${activeDownloadInfo.progress}",
                thumbnailUrl = activeDownloadInfo.thumbnailUrl.ifBlank { base.thumbnailUrl }
            )
        } else {
            base
        }
    }
    val activePrevTrack = if (activeDownloadInfo == null) (frozenPrev ?: prevTrack) else null
    val activeNextTrack = if (activeDownloadInfo == null) (frozenNext ?: nextTrack) else null

    if (isFullStyle) {
        // --- AKTİF SEÇENEK: DETAYLI MİNİ OYNATICI ---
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
                .then(horizontalSwipeModifier)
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
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .onSizeChanged { viewportWidthPx = it.width.toFloat() }
                            .clipToBounds(),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        val dx = visualOffsetX
                        val w = viewportWidthPx

                        // Previous track sliding in from the left (-w + dx)
                        if (dx > 0.5f && activePrevTrack != null && w > 0f) {
                            MiniPlayerFullTrackRow(
                                item = activePrevTrack,
                                isVideoSlot = false,
                                activePlayer = null,
                                isDownloading = false,
                                modifier = Modifier.graphicsLayer { translationX = -w + dx }
                            )
                        }

                        // Current track sliding directly with the finger (dx)
                        MiniPlayerFullTrackRow(
                            item = activeCenterTrack,
                            isVideoSlot = isVideoActive && frozenCurrent == null,
                            activePlayer = activePlayer,
                            isDownloading = activeDownloadInfo != null,
                            modifier = Modifier.graphicsLayer { translationX = dx }
                        )

                        // Next track sliding in from the right (+w + dx)
                        if (dx < -0.5f && activeNextTrack != null && w > 0f) {
                            MiniPlayerFullTrackRow(
                                item = activeNextTrack,
                                isVideoSlot = false,
                                activePlayer = null,
                                isDownloading = false,
                                modifier = Modifier.graphicsLayer { translationX = w + dx }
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
                                onClick = { triggerAnimatedSkip(isNext = true) },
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
                .then(horizontalSwipeModifier)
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
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .onSizeChanged { viewportWidthPx = it.width.toFloat() }
                            .clipToBounds(),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        val dx = visualOffsetX
                        val w = viewportWidthPx

                        // Previous track sliding in from the left (-w + dx)
                        if (dx > 0.5f && activePrevTrack != null && w > 0f) {
                            MiniPlayerSimpleTrackRow(
                                item = activePrevTrack,
                                isVideoSlot = false,
                                activePlayer = null,
                                isDownloading = false,
                                modifier = Modifier.graphicsLayer { translationX = -w + dx }
                            )
                        }

                        // Current track sliding directly with the finger (dx)
                        MiniPlayerSimpleTrackRow(
                            item = activeCenterTrack,
                            isVideoSlot = isVideoActive && frozenCurrent == null,
                            activePlayer = activePlayer,
                            isDownloading = activeDownloadInfo != null,
                            modifier = Modifier.graphicsLayer { translationX = dx }
                        )

                        // Next track sliding in from the right (+w + dx)
                        if (dx < -0.5f && activeNextTrack != null && w > 0f) {
                            MiniPlayerSimpleTrackRow(
                                item = activeNextTrack,
                                isVideoSlot = false,
                                activePlayer = null,
                                isDownloading = false,
                                modifier = Modifier.graphicsLayer { translationX = w + dx }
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

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun MiniPlayerFullTrackRow(
    item: OnlineSearchResultDto,
    isVideoSlot: Boolean,
    activePlayer: androidx.media3.common.Player?,
    isDownloading: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .aspectRatio(1f)
                .clip(CircleShape)
        ) {
            if (isVideoSlot && activePlayer != null) {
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
                val artworkModel = remember(item.videoId, item.thumbnailUrl, item.title) {
                    ArtworkUtils.getArtworkModel(
                        context,
                        item.thumbnailUrl,
                        item.title,
                        item.videoId,
                        item.durationString,
                        item.uploaderName
                    )
                }
                AsyncImage(
                    model = artworkModel,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.uploaderName,
                style = MaterialTheme.typography.bodySmall,
                color = if (isDownloading) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun MiniPlayerSimpleTrackRow(
    item: OnlineSearchResultDto,
    isVideoSlot: Boolean,
    activePlayer: androidx.media3.common.Player?,
    isDownloading: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(6.dp))
        ) {
            if (isVideoSlot && activePlayer != null) {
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
                val artworkModel = remember(item.videoId, item.thumbnailUrl, item.title) {
                    ArtworkUtils.getArtworkModel(
                        context,
                        item.thumbnailUrl,
                        item.title,
                        item.videoId,
                        item.durationString,
                        item.uploaderName
                    )
                }
                AsyncImage(
                    model = artworkModel,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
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
                text = item.uploaderName,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.5.sp
                ),
                color = if (isDownloading) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
