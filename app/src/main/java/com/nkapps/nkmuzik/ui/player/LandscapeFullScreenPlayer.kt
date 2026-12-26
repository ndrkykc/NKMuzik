@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.media3.common.util.UnstableApi::class
)

package com.nkapps.nkmuzik.ui.player
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import com.nkapps.nkmuzik.R
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.ui.search.SearchViewModel
import com.nkapps.nkmuzik.ui.theme.MysticGoldMat
import com.nkapps.nkmuzik.utils.ArtworkUtils
import java.util.Locale

internal enum class SeekSide { LEFT, RIGHT }

@OptIn(ExperimentalMaterial3Api::class, androidx.media3.common.util.UnstableApi::class)
@Composable
fun LandscapeFullScreenPlayer(
    track: OnlineSearchResultDto,
    isPlaying: Boolean,
    currentPosition: Long,
    duration: Long,
    viewModel: SearchViewModel,
    onDismiss: () -> Unit,
    onPlayPauseToggle: () -> Unit
) {
    val activePlayer by viewModel.activePlayer.collectAsStateWithLifecycle()
    val isVideoMode by viewModel.isVideoMode.collectAsStateWithLifecycle()
    val yellowColor = Color(0xFFFFB300)

    val localTracks by viewModel.localTracks.collectAsStateWithLifecycle()
    val isBuffering by viewModel.isBuffering.collectAsStateWithLifecycle()
    val isLocalTrack = remember(localTracks, track) {
        track.url.startsWith("content://") ||
        track.url.startsWith("file://") ||
        track.url.startsWith("/") ||
        localTracks.any { (it.videoId != null && it.videoId == track.videoId) || it.id.toString() == track.videoId || it.uri == track.url }
    }

    val isOnlineMedia = !isLocalTrack && (track.url.startsWith("http://") || track.url.startsWith("https://"))
    val isVideoActive = isOnlineMedia && isVideoMode

    var showFullscreenControls by remember { mutableStateOf(true) }
    var showVideoSettingsSheet by remember { mutableStateOf(false) }

    var lastTapTime by remember { mutableLongStateOf(0L) }
    var lastTapSide by remember { mutableStateOf<SeekSide?>(null) }
    var seekSeconds by remember { mutableIntStateOf(0) }
    var seekSide by remember { mutableStateOf<SeekSide?>(null) }
    var sweepTrigger by remember { mutableIntStateOf(0) }
    var activeArrowStep by remember { mutableIntStateOf(-1) }

    LaunchedEffect(sweepTrigger) {
        if (sweepTrigger > 0) {
            repeat(3) { step ->
                activeArrowStep = step
                kotlinx.coroutines.delay(120)
            }
            kotlinx.coroutines.delay(600)
            seekSide = null
            seekSeconds = 0
            lastTapSide = null
            activeArrowStep = -1
        }
    }

    val sliderPosition = if (duration > 0) currentPosition.toFloat() else 0f
    val sliderMax = if (duration > 0) duration.toFloat() else 100f

    if (showVideoSettingsSheet) {
        VideoSettingsBottomSheet(
            track = track,
            viewModel = viewModel,
            onDismiss = { showVideoSettingsSheet = false }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true
        )
    ) {
        val dialogView = LocalView.current
        val context = LocalContext.current

        DisposableEffect(dialogView) {
            val dialogWindow = (dialogView.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
            val activityWindow = (context as? android.app.Activity)?.window

            fun applyImmersiveFullscreen(targetWindow: android.view.Window?) {
                if (targetWindow == null) return
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                    targetWindow.attributes.layoutInDisplayCutoutMode =
                        android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
                val insetsController = androidx.core.view.WindowInsetsControllerCompat(targetWindow, targetWindow.decorView)
                insetsController.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                insetsController.systemBarsBehavior =
                    androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }

            fun resetFullscreen(targetWindow: android.view.Window?) {
                if (targetWindow == null) return
                val insetsController = androidx.core.view.WindowInsetsControllerCompat(targetWindow, targetWindow.decorView)
                insetsController.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            }

            applyImmersiveFullscreen(dialogWindow)
            if (activityWindow != null && activityWindow != dialogWindow) {
                applyImmersiveFullscreen(activityWindow)
            }

            onDispose {
                resetFullscreen(dialogWindow)
                if (activityWindow != null && activityWindow != dialogWindow) {
                    resetFullscreen(activityWindow)
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(track.videoId) {
                    detectTapGestures(
                        onTap = { offset ->
                            val now = System.currentTimeMillis()
                            val isRight = offset.x > size.width / 2
                            val clickedSide = if (isRight) SeekSide.RIGHT else SeekSide.LEFT

                            if (now - lastTapTime < 450 && (lastTapSide == clickedSide || lastTapSide == null)) {
                                if (seekSeconds == 0) {
                                    seekSeconds = 10
                                } else {
                                    seekSeconds += 10
                                }
                                seekSide = clickedSide
                                lastTapSide = clickedSide
                                sweepTrigger++

                                val deltaMs = if (clickedSide == SeekSide.RIGHT) 10_000L else -10_000L
                                val newPos = (currentPosition + deltaMs).coerceIn(0L, duration)
                                viewModel.seekTo(newPos)
                            } else {
                                lastTapSide = clickedSide
                                showFullscreenControls = !showFullscreenControls
                            }
                            lastTapTime = now
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            if (isVideoActive) {
                if (activePlayer != null) {
                    // --- VIDEO LANDSCAPE / FULLSCREEN ---
                    Box(modifier = Modifier.fillMaxSize()) {
                        AndroidView(
                            factory = { ctx ->
                                androidx.media3.ui.PlayerView(ctx).apply {
                                    player = activePlayer
                                    useController = false
                                    resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
                                }
                            },
                            update = { playerView ->
                                playerView.player = activePlayer
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        if (isBuffering) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.5f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = MysticGoldMat,
                                    modifier = Modifier.size(52.dp),
                                    strokeWidth = 4.dp
                                )
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize().background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = MysticGoldMat,
                            modifier = Modifier.size(52.dp),
                            strokeWidth = 4.dp
                        )
                    }
                }
            } else {
                // --- MUSIC LANDSCAPE / FULLSCREEN ---
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF161622),
                                    Color(0xFF09090E)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight(0.75f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        val artworkContext = LocalContext.current
                        val artworkModel = remember(track.videoId, track.thumbnailUrl, track.title) {
                            ArtworkUtils.getArtworkModel(
                                context = artworkContext,
                                uriOrUrl = track.thumbnailUrl,
                                title = track.title,
                                videoId = track.videoId,
                                durationString = track.durationString,
                                uploaderName = track.uploaderName,
                                cropSquare = true
                            )
                        }
                        val secondaryArtUrl = remember(track.videoId, track.thumbnailUrl) {
                            ArtworkUtils.getSecondaryFallbackThumbnailUrl(track.thumbnailUrl, track.videoId)
                        }

                        SubcomposeAsyncImage(
                            model = artworkModel,
                            contentDescription = track.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            error = {
                                if (!secondaryArtUrl.isNullOrBlank()) {
                                    SubcomposeAsyncImage(
                                        model = ArtworkUtils.getArtworkModel(
                                            context = artworkContext,
                                            uriOrUrl = secondaryArtUrl,
                                            title = track.title,
                                            videoId = track.videoId,
                                            cropSquare = true
                                        ),
                                        contentDescription = track.title,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop,
                                        error = {
                                            DefaultArtworkView(
                                                modifier = Modifier.fillMaxSize(),
                                                title = track.title,
                                                trackId = track.videoId
                                            )
                                        }
                                    )
                                } else {
                                    DefaultArtworkView(
                                        modifier = Modifier.fillMaxSize(),
                                        title = track.title,
                                        trackId = track.videoId
                                    )
                                }
                            }
                        )
                    }
                }
            }

            // Double tap seeking arrow animation overlay
            if (seekSide != null) {
                val isRight = (seekSide == SeekSide.RIGHT)
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(0.5f)
                        .align(if (isRight) Alignment.CenterEnd else Alignment.CenterStart)
                        .background(
                            Brush.horizontalGradient(
                                if (isRight) listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                                else listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)
                            )
                        ),
                    contentAlignment = if (isRight) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(
                            start = if (isRight) 0.dp else 24.dp,
                            end = if (isRight) 24.dp else 0.dp
                        )
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val a0 = if (activeArrowStep == 0) 1f else 0f
                            val a1 = if (activeArrowStep == 1) 1f else 0f
                            val a2 = if (activeArrowStep == 2) 1f else 0f
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White.copy(alpha = if (isRight) a0 else a2), modifier = Modifier.size(24.dp).then(if (!isRight) Modifier.graphicsLayer { rotationZ = 180f } else Modifier))
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White.copy(alpha = a1), modifier = Modifier.size(24.dp).then(if (!isRight) Modifier.graphicsLayer { rotationZ = 180f } else Modifier))
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White.copy(alpha = if (isRight) a2 else a0), modifier = Modifier.size(24.dp).then(if (!isRight) Modifier.graphicsLayer { rotationZ = 180f } else Modifier))
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(stringResource(R.string.seek_seconds_label, seekSeconds), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                    }
                }
            }

            // Embedded Controls Overlay (Toggled on single tap)
            AnimatedVisibility(
                visible = showFullscreenControls,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f))) {

                    // Top Bar: Close / Down Arrow + Quality (for video)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Kapat",
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        if (isVideoActive) {
                            val selectedResolution by viewModel.selectedResolution.collectAsStateWithLifecycle()
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.6f),
                                modifier = Modifier.clickable { showVideoSettingsSheet = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Settings, "Kalite", tint = yellowColor, modifier = Modifier.size(16.dp))
                                    Text(selectedResolution, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                }
                            }
                        }
                    }

                    // Center: Controls (Play / Pause, Skip Prev/Next for Music)
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(28.dp)
                    ) {
                        if (!isVideoActive) {
                            IconButton(onClick = { viewModel.skipToPrevious() }, modifier = Modifier.size(52.dp)) {
                                Icon(Icons.Default.SkipPrevious, "Önceki", tint = Color.White, modifier = Modifier.size(42.dp))
                            }
                        }

                        IconButton(onClick = onPlayPauseToggle, modifier = Modifier.size(72.dp)) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = stringResource(R.string.action_play),
                                tint = Color.White,
                                modifier = Modifier.size(72.dp)
                            )
                        }

                        if (!isVideoActive) {
                            IconButton(onClick = { viewModel.skipToNext() }, modifier = Modifier.size(52.dp)) {
                                Icon(Icons.Default.SkipNext, "Sonraki", tint = Color.White, modifier = Modifier.size(42.dp))
                            }
                        }
                    }

                    // Bottom Bar: Title/Artist + SeekBar + Exit Fullscreen
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.uploaderName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.LightGray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FullscreenExit,
                                    contentDescription = "Çıkış",
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(formatMs(currentPosition), color = Color.White, style = MaterialTheme.typography.labelSmall)
                            Box(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                                SleekVideoProgressBar(
                                    value = sliderPosition,
                                    valueRange = 0f..sliderMax,
                                    onValueChange = { viewModel.seekTo(it.toLong()) },
                                    activeColor = yellowColor
                                )
                            }
                            Text(formatMs(duration), color = Color.White, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

internal fun formatMs(ms: Long): String {
    if (ms <= 0) return "0:00"
    val totalSeconds = ms / 1000
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return String.format(Locale.getDefault(), "%d:%02d", mins, secs)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SleekVideoProgressBar(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    activeColor: Color,
    inactiveTrackColor: Color = Color.White.copy(alpha = 0.30f),
    trackHeight: Dp = 3.dp,
    modifier: Modifier = Modifier
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        thumb = {},
        track = { sliderState ->
            SliderDefaults.Track(
                sliderState = sliderState,
                modifier = Modifier.height(trackHeight),
                colors = SliderDefaults.colors(
                    activeTrackColor = activeColor,
                    inactiveTrackColor = inactiveTrackColor
                )
            )
        },
        modifier = modifier
    )
}
