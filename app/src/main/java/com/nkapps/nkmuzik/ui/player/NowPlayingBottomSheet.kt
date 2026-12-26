@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.media3.common.util.UnstableApi::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class
)

package com.nkapps.nkmuzik.ui.player

import androidx.compose.foundation.basicMarquee

import android.graphics.drawable.BitmapDrawable
import android.widget.Toast
import androidx.activity.compose.BackHandler
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import com.nkapps.nkmuzik.player.CastManager
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.zIndex
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.nkapps.nkmuzik.R
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.nkapps.nkmuzik.data.model.LocalTrack
import com.nkapps.nkmuzik.data.model.LyricsData
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.player.SleepTimerMode
import com.nkapps.nkmuzik.ui.theme.MysticGoldMat
import com.nkapps.nkmuzik.ui.common.DeleteTrackConfirmationDialog
import com.nkapps.nkmuzik.ui.common.TrackInfoDialog
import com.nkapps.nkmuzik.ui.equalizer.EqualizerContent
import com.nkapps.nkmuzik.ui.library.AddToPlaylistDialog
import com.nkapps.nkmuzik.ui.search.SearchViewModel
import com.nkapps.nkmuzik.ui.theme.DeepNightBlue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.nkapps.nkmuzik.utils.ArtworkUtils
import com.nkapps.nkmuzik.utils.ShareUtils
import java.util.Locale
import kotlin.math.roundToInt

private enum class SeekSide { LEFT, RIGHT }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoSettingsBottomSheet(
    track: OnlineSearchResultDto,
    viewModel: SearchViewModel,
    onDismiss: () -> Unit
) {
    val qualityCategory by viewModel.videoQualityCategory.collectAsState()
    val selectedResolution by viewModel.selectedResolution.collectAsState()
    val availableQualities by viewModel.availableQualities.collectAsState()
    val playbackSpeed by viewModel.playbackSpeed.collectAsState()

    var activeSubMenu by remember { mutableStateOf<String?>(null) }
    var isSubtitlesEnabled by remember { mutableStateOf(false) }
    var selectedSubtitleLanguage by remember { mutableStateOf("Kapalı") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .navigationBarsPadding()
        ) {
            when (activeSubMenu) {
                null -> {
                    Text(
                        text = stringResource(R.string.video_settings_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    // 1. Kalite
                    Surface(
                        onClick = { activeSubMenu = "quality" },
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Transparent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Kalite", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = if (qualityCategory == "Gelişmiş") "Gelişmiş • $selectedResolution" else "$qualityCategory • $selectedResolution",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // 2. Oynatma Hızı
                    Surface(
                        onClick = { activeSubMenu = "speed" },
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Transparent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Oynatma Hızı", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = if (playbackSpeed == 1.0f) "Normal" else "${playbackSpeed}x",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // 3. Alt Yazılar
                    Surface(
                        onClick = { activeSubMenu = "subtitles" },
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Transparent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Alt Yazılar", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                Text(selectedSubtitleLanguage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                "quality" -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 12.dp)
                    ) {
                        IconButton(onClick = { activeSubMenu = null }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Geri")
                        }
                        Text("Kalite Seçimi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    listOf(
                        "Otomatik" to "İnternet bağlantınıza göre kaliteyi otomatik ayarlar",
                        "Yüksek Görüntü Kalitesi" to "Daha fazla veri kullanır (1080p veya en yüksek)",
                        "Veri Tasarrufu" to "Daha az veri kullanır (360p / 480p)",
                        "Gelişmiş" to "Özel bir çözünürlük seçin"
                    ).forEach { (cat, desc) ->
                        Surface(
                            onClick = {
                                if (cat == "Gelişmiş") {
                                    activeSubMenu = "advanced_quality"
                                } else {
                                    viewModel.selectVideoQualityCategory(cat, track)
                                    onDismiss()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Transparent,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = (qualityCategory == cat),
                                    onClick = null
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cat, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                "advanced_quality" -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 12.dp)
                    ) {
                        IconButton(onClick = { activeSubMenu = "quality" }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Geri")
                        }
                        Text("Gelişmiş Kalite Seçimi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    if (availableQualities.isNotEmpty()) {
                        availableQualities.forEach { qualityDto ->
                            Surface(
                                onClick = {
                                    viewModel.selectSpecificResolution(qualityDto, track)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = Color.Transparent,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = (selectedResolution == qualityDto.resolution),
                                        onClick = null
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(qualityDto.resolution, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    } else {
                        listOf("1080p Full HD", "720p HD", "480p SD", "360p").forEach { res ->
                            Surface(
                                onClick = {
                                    viewModel.selectVideoQualityCategory(res, track)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = Color.Transparent,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = (selectedResolution == res),
                                        onClick = null
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(res, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                "speed" -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 12.dp)
                    ) {
                        IconButton(onClick = { activeSubMenu = null }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                        }
                        Text("Oynatma Hızı Ayarı", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Ayarla", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = String.format(Locale.getDefault(), "%.2fx", playbackSpeed),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Sleek Slider without thumb / vertical knob!
                    SleekVideoProgressBar(
                        value = playbackSpeed,
                        valueRange = 0.25f..2.0f,
                        onValueChange = { speed ->
                            val rounded = (speed * 20).roundToInt() / 20.0f
                            viewModel.setPlaybackSpeed(rounded)
                        },
                        activeColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Hazır Hızlar", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(12.dp))

                    val presets = listOf(
                        0.25f to "0.25x",
                        0.50f to "0.50x",
                        0.75f to "0.75x",
                        1.00f to "1.0x",
                        1.25f to "1.25x",
                        1.50f to "1.50x",
                        1.75f to "1.75x",
                        2.00f to "2.0x"
                    )

                    // Horizontal Scrollable Presets Row (Hazır satırlar yatayda seçilebilir)
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(presets.size) { idx ->
                            val (speedVal, label) = presets[idx]
                            val isSelected = Math.abs(playbackSpeed - speedVal) < 0.05f
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    viewModel.setPlaybackSpeed(speedVal)
                                },
                                label = {
                                    Text(
                                        text = label,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }

                "subtitles" -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 12.dp)
                    ) {
                        IconButton(onClick = { activeSubMenu = null }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Geri")
                        }
                        Text("Alt Yazı Seçenekleri", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    Surface(
                        onClick = {
                            isSubtitlesEnabled = false
                            selectedSubtitleLanguage = "Kapalı"
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Transparent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (!isSubtitlesEnabled),
                                onClick = null
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Altyazıları Kapat", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    listOf("Türkçe (Otomatik)", "Türkçe", "English").forEach { lang ->
                        Surface(
                            onClick = {
                                isSubtitlesEnabled = true
                                selectedSubtitleLanguage = lang
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Transparent,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = (isSubtitlesEnabled && selectedSubtitleLanguage == lang),
                                    onClick = null
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(lang, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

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
    val activePlayer by viewModel.activePlayer.collectAsState()
    val isVideoMode by viewModel.isVideoMode.collectAsState()
    val yellowColor = Color(0xFFFFB300)

    val localTracks by viewModel.localTracks.collectAsState()
    val isBuffering by viewModel.isBuffering.collectAsState()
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
        val dialogView = androidx.compose.ui.platform.LocalView.current
        val context = androidx.compose.ui.platform.LocalContext.current

        androidx.compose.runtime.DisposableEffect(dialogView) {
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
                        val context = LocalContext.current
                        val artworkModel = remember(track.videoId, track.thumbnailUrl, track.title) {
                            ArtworkUtils.getArtworkModel(
                                context = context,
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
                                            context = context,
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
                        Text("$seekSeconds saniye", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                    }
                }
            }

            // Embedded Controls Overlay (Toggled on single tap)
            androidx.compose.animation.AnimatedVisibility(
                visible = showFullscreenControls,
                enter = androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.fadeOut(),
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
                            val selectedResolution by viewModel.selectedResolution.collectAsState()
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

private fun formatMs(ms: Long): String {
    if (ms <= 0) return "0:00"
    val totalSeconds = ms / 1000
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return String.format(Locale.getDefault(), "%d:%02d", mins, secs)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SleekVideoProgressBar(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    activeColor: Color,
    inactiveTrackColor: Color = Color.White.copy(alpha = 0.30f),
    trackHeight: androidx.compose.ui.unit.Dp = 3.dp,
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun QueueBottomSheet(
    viewModel: SearchViewModel,
    onDismiss: () -> Unit,
    onAddToPlaylist: ((OnlineSearchResultDto) -> Unit)? = null
) {
    val queueItems by viewModel.queueItems.collectAsState()
    val currentQueueIndex by viewModel.currentQueueIndex.collectAsState()
    val isShuffleEnabled by viewModel.isShuffleEnabled.collectAsState()
    val repeatMode by viewModel.repeatMode.collectAsState()

    val currentMode = when {
        isShuffleEnabled -> "Shuffle"
        repeatMode == Player.REPEAT_MODE_ALL -> "RepeatAll"
        repeatMode == Player.REPEAT_MODE_ONE -> "RepeatOne"
        else -> "Sequential"
    }

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = false
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.up_next),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Playback Mode Cycle Button
                    IconButton(
                        onClick = {
                            viewModel.cyclePlaybackMode()
                        }
                    ) {
                        val modeIcon = when (currentMode) {
                            "RepeatAll" -> Icons.Rounded.Repeat
                            "RepeatOne" -> Icons.Rounded.RepeatOne
                            "Shuffle" -> Icons.Rounded.Shuffle
                            else -> Icons.Rounded.Repeat
                        }
                        val modeTint = if (currentMode == "Sequential") {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        } else {
                            Color(0xFFFFB300)
                        }

                        Icon(
                            imageVector = modeIcon,
                            contentDescription = stringResource(R.string.play_mode),
                            tint = modeTint,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Kapat",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider()

            if (queueItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.empty_queue),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val listState = rememberLazyListState()
                val density = LocalDensity.current
                val itemHeightPx = with(density) { 68.dp.toPx() }
                var measuredItemHeightPx by remember { mutableFloatStateOf(itemHeightPx) }

                var draggedItemKey by remember { mutableStateOf<String?>(null) }
                var draggedStartIndex by remember { mutableStateOf<Int?>(null) }
                var dragOffsetY by remember { mutableFloatStateOf(0f) }

                var localQueueItems by remember { mutableStateOf(queueItems) }
                
                LaunchedEffect(queueItems) {
                    if (draggedItemKey == null) {
                        localQueueItems = queueItems
                    }
                }

                val stableKeyMap = remember { java.util.IdentityHashMap<OnlineSearchResultDto, String>() }
                val stableKeys = remember(localQueueItems) {
                    localQueueItems.map { item ->
                        var key = stableKeyMap[item]
                        if (key == null) {
                            key = java.util.UUID.randomUUID().toString()
                            stableKeyMap[item] = key
                        }
                        key
                    }
                }
                
                val playingTrack = queueItems.getOrNull(currentQueueIndex)

                val currentTargetIndex = remember(draggedStartIndex, dragOffsetY, measuredItemHeightPx, localQueueItems.size) {
                    val startIdx = draggedStartIndex ?: return@remember null
                    val effectiveHeight = if (measuredItemHeightPx > 0f) measuredItemHeightPx else itemHeightPx
                    val steps = (dragOffsetY / effectiveHeight).roundToInt()
                    (startIdx + steps).coerceIn(0, localQueueItems.size - 1)
                }

                LaunchedEffect(currentTargetIndex, dragOffsetY) {
                    val currentIdx = currentTargetIndex ?: return@LaunchedEffect
                    val layoutInfo = listState.layoutInfo
                    val visibleItems = layoutInfo.visibleItemsInfo
                    if (visibleItems.isEmpty()) return@LaunchedEffect

                    val firstVisible = visibleItems.first().index
                    val lastVisible = visibleItems.last().index

                    if (currentIdx >= lastVisible - 1 && currentIdx < localQueueItems.size - 1) {
                        listState.scrollBy(itemHeightPx)
                    } else if (currentIdx <= firstVisible + 1 && currentIdx > 0) {
                        listState.scrollBy(-itemHeightPx)
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(
                        items = localQueueItems,
                        key = { index, _ -> stableKeys.getOrElse(index) { index } }
                    ) { index, item ->
                        val itemKey = stableKeys.getOrElse(index) { "$index" }
                        val isPlayingItem = (item === playingTrack || item == playingTrack)
                        val isBeingDragged = (draggedItemKey == itemKey)

                        val animatedOffset = if (isBeingDragged) dragOffsetY else 0f

                        val cardBg = MaterialTheme.colorScheme.surfaceContainer
                        val sheenBrush = if (isPlayingItem) {
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                )
                            )
                        } else {
                            Brush.horizontalGradient(
                                listOf(
                                    cardBg,
                                    MysticGoldMat.copy(alpha = 0.10f)
                                )
                            )
                        }

                        val containerColor = if (isBeingDragged) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                        } else if (isPlayingItem) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        } else {
                            cardBg
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { if (it.height > 0) measuredItemHeightPx = it.height.toFloat() }
                                .zIndex(if (isBeingDragged) 2f else 0f)
                                .graphicsLayer {
                                    translationY = animatedOffset
                                }
                                .clip(MaterialTheme.shapes.medium)
                                .pointerInput(itemKey) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            draggedItemKey = itemKey
                                            draggedStartIndex = localQueueItems.indexOfFirst { stableKeys[localQueueItems.indexOf(it)] == itemKey }
                                            dragOffsetY = 0f
                                        },
                                        onDragEnd = {
                                            val finalIdx = draggedStartIndex
                                            val originalIdx = queueItems.indexOfFirst { stableKeys[queueItems.indexOf(it)] == itemKey }
                                            
                                            if (originalIdx != -1 && finalIdx != null && originalIdx != finalIdx) {
                                                viewModel.reorderQueue(originalIdx, finalIdx)
                                            }
                                            
                                            draggedItemKey = null
                                            draggedStartIndex = null
                                            dragOffsetY = 0f
                                        },
                                        onDragCancel = {
                                            localQueueItems = queueItems
                                            draggedItemKey = null
                                            draggedStartIndex = null
                                            dragOffsetY = 0f
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffsetY += dragAmount.y
                                            
                                            val currentIdx = draggedStartIndex ?: return@detectDragGesturesAfterLongPress
                                            val effectiveHeight = if (measuredItemHeightPx > 0f) measuredItemHeightPx else itemHeightPx
                                            
                                            if (dragOffsetY > effectiveHeight * 0.5f && currentIdx < localQueueItems.size - 1) {
                                                val list = localQueueItems.toMutableList()
                                                val movedItem = list.removeAt(currentIdx)
                                                list.add(currentIdx + 1, movedItem)
                                                localQueueItems = list
                                                
                                                draggedStartIndex = currentIdx + 1
                                                dragOffsetY -= effectiveHeight
                                            } else if (dragOffsetY < -effectiveHeight * 0.5f && currentIdx > 0) {
                                                val list = localQueueItems.toMutableList()
                                                val movedItem = list.removeAt(currentIdx)
                                                list.add(currentIdx - 1, movedItem)
                                                localQueueItems = list
                                                
                                                draggedStartIndex = currentIdx - 1
                                                dragOffsetY += effectiveHeight
                                            }
                                        }
                                    )
                                }
                                .clickable {
                                    if (draggedItemKey == null) {
                                        viewModel.skipToQueueItem(index)
                                    }
                                },
                            colors = CardDefaults.cardColors(containerColor = containerColor),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(sheenBrush)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Artwork / Playing indicator
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .aspectRatio(1f)
                                            .clip(MaterialTheme.shapes.medium)
                                    ) {
                                        val artworkModel = ArtworkUtils.getArtworkModel(
                                            LocalContext.current,
                                            item.thumbnailUrl,
                                            item.title,
                                            item.videoId
                                        )
                                        if (artworkModel != null) {
                                            SubcomposeAsyncImage(
                                                model = artworkModel,
                                                contentDescription = null,
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop,
                                                error = {
                                                    DefaultArtworkView(
                                                        modifier = Modifier.fillMaxSize(),
                                                        title = item.title
                                                    )
                                                }
                                            )
                                        } else {
                                            DefaultArtworkView(
                                                modifier = Modifier.fillMaxSize(),
                                                title = item.title
                                            )
                                        }

                                        if (isPlayingItem) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color.Black.copy(alpha = 0.4f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                                    contentDescription = null,
                                                    tint = Color(0xFFFFB300),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    // Track Title & Artist
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                            fontWeight = FontWeight.Medium,
                                            color = if (isPlayingItem) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = if (item.durationString.isNotBlank()) "${item.uploaderName} • ${item.durationString}" else item.uploaderName,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                            color = Color(0xFFB0B0B0),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    // Reorder Drag Handle Icon
                                    Icon(
                                        imageVector = Icons.Rounded.Reorder,
                                        contentDescription = "Sırala",
                                        tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                        modifier = Modifier
                                            .padding(start = 8.dp, end = 4.dp)
                                            .size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NowPlayingBottomSheet(
    track: OnlineSearchResultDto,
    isPlaying: Boolean,
    isFavorite: Boolean,
    viewModel: SearchViewModel,
    onDismiss: () -> Unit,
    onPlayPauseToggle: () -> Unit,
    onToggleFavorite: () -> Unit,
    onNavigateToCategoryDetail: ((String) -> Unit)? = null
) {
    var showOptionsMenu by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showAddToPlaylistDialog by remember { mutableStateOf(false) }
    var trackToAddToPlaylist by remember { mutableStateOf<OnlineSearchResultDto?>(null) }
    var showEqualizerDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }

    var showEditDialog by remember { mutableStateOf(false) }
    var showVideoSettingsSheet by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    var showLyricsSourceDialog by remember { mutableStateOf(false) }
    var selectedLyricsSource by remember { mutableStateOf("Musixmatch") }
    var showQueueBottomSheet by remember { mutableStateOf(false) }

    var seekSide by remember { mutableStateOf<SeekSide?>(null) }
    var seekSeconds by remember { mutableIntStateOf(0) }
    var lastTapTime by remember { mutableLongStateOf(0L) }
    var lastTapSide by remember { mutableStateOf<SeekSide?>(null) }
    var activeArrowStep by remember { mutableIntStateOf(-1) }
    var sweepTrigger by remember { mutableIntStateOf(0) }

    val currentPosition by viewModel.currentPosition.collectAsState()
    val duration by viewModel.duration.collectAsState()

    LaunchedEffect(sweepTrigger) {
        if (sweepTrigger > 0) {
            activeArrowStep = 0
            kotlinx.coroutines.delay(200)
            activeArrowStep = 1
            kotlinx.coroutines.delay(200)
            activeArrowStep = 2
            kotlinx.coroutines.delay(220)
            activeArrowStep = -1
        }
    }

    LaunchedEffect(seekSeconds) {
        if (seekSeconds > 0) {
            kotlinx.coroutines.delay(800)
            seekSide = null
            seekSeconds = 0
            lastTapSide = null
            activeArrowStep = -1
        }
    }
    val repeatMode by viewModel.repeatMode.collectAsState()
    val isShuffleEnabled by viewModel.isShuffleEnabled.collectAsState()

    val currentMode = when {
        isShuffleEnabled -> "Shuffle"
        repeatMode == Player.REPEAT_MODE_ALL -> "RepeatAll"
        repeatMode == Player.REPEAT_MODE_ONE -> "RepeatOne"
        else -> "Sequential"
    }
    val dbPlaylists by viewModel.dbPlaylists.collectAsState()
    val localTracks by viewModel.localTracks.collectAsState()
    val enableOnlineFeatures by viewModel.enableOnlineFeatures.collectAsState()
    val isOnlineHomeLayoutEnabled by viewModel.isOnlineHomeLayoutEnabled.collectAsState()
    val usageMode by viewModel.usageMode.collectAsState()
    val isKolayAppMode = usageMode == com.nkapps.nkmuzik.data.preferences.AppUsageMode.KOLAY

    val parsedArtist = remember(track.title, track.uploaderName) {
        val parsed = com.nkapps.nkmuzik.utils.MediaTitleParser.parse(track.title, track.uploaderName)
        parsed.artist
    }

    val isValidArtist = remember(parsedArtist) {
        parsedArtist.isNotBlank() &&
        parsedArtist != "Sanatçı" &&
        parsedArtist != "Bilinmeyen Sanatçı" &&
        parsedArtist != "Unknown" &&
        !com.nkapps.nkmuzik.utils.MediaTitleParser.isUploaderChannelName(parsedArtist)
    }

    val isArtistClickable = (usageMode == com.nkapps.nkmuzik.data.preferences.AppUsageMode.PRO) && isOnlineHomeLayoutEnabled && isValidArtist
    val lyricsData by viewModel.lyricsData.collectAsState()
    val isFetchingLyrics by viewModel.isFetchingLyrics.collectAsState()

    val queueItems by viewModel.queueItems.collectAsState()
    val currentQueueIndex by viewModel.currentQueueIndex.collectAsState()
    val activePlayer by viewModel.activePlayer.collectAsState()
    val isBuffering by viewModel.isBuffering.collectAsState()

    val isDownloaded = remember(localTracks, track) {
        localTracks.any { (it.videoId != null && it.videoId == track.videoId) || it.id.toString() == track.videoId || it.uri == track.url } ||
                track.url.startsWith("content:") ||
                track.url.startsWith("file:") ||
                track.url.startsWith("/storage")
    }
    val isLocalTrack = remember(localTracks, track) {
        track.url.startsWith("content://") ||
        track.url.startsWith("file://") ||
        track.url.startsWith("/") ||
        localTracks.any { (it.videoId != null && it.videoId == track.videoId) || it.id.toString() == track.videoId || it.uri == track.url }
    }
    val isUndownloadedOnlineTrack = !isDownloaded && track.videoId.isNotBlank()

    val sleepTimerFormatted by viewModel.sleepTimerFormatted.collectAsState()
    val sleepTimerMode by viewModel.sleepTimerMode.collectAsState()
    val fxState by viewModel.audioFxState.collectAsState()

    val context = LocalContext.current

    val sliderPosition = if (duration > 0) currentPosition.toFloat() else 0f
    val sliderMax = if (duration > 0) duration.toFloat() else 100f

    val yellowColor = Color(0xFFFFB300)
    val isVideoMode by viewModel.isVideoMode.collectAsState()
    var isFullScreenVideo by remember { mutableStateOf(false) }
    var selectedVideoQuality by remember { mutableStateOf("1080p HD") }

    var isTransitioning by remember { mutableStateOf(false) }
    val modeTransitionAlpha = remember { androidx.compose.animation.core.Animatable(1f) }
    val modeTransitionScope = rememberCoroutineScope()

    val isCoverDynamicColorEnabled by viewModel.isCoverDynamicColorEnabled.collectAsState()
    val isMaterialYouEnabled by viewModel.dynamicColor.collectAsState()

    var artworkPaletteColor by remember { mutableStateOf<Color?>(null) }

    LaunchedEffect(track, isCoverDynamicColorEnabled) {
        if (isCoverDynamicColorEnabled) {
            val rawModel = ArtworkUtils.getRawArtworkModel(
                context,
                track.thumbnailUrl,
                track.title,
                track.videoId,
                track.durationString,
                track.uploaderName
            )
            if (rawModel != null) {
                withContext(Dispatchers.IO) {
                    try {
                        val request = ImageRequest.Builder(context)
                            .data(rawModel)
                            .allowHardware(false)
                            .build()
                        val result = context.imageLoader.execute(request)
                        if (result is SuccessResult) {
                            val bitmap = (result.drawable as? BitmapDrawable)?.bitmap
                            if (bitmap != null) {
                                val palette = Palette.from(bitmap).generate()
                                val swatch = palette.darkVibrantSwatch ?: palette.dominantSwatch
                                val intColor = swatch?.rgb ?: palette.getDarkVibrantColor(palette.getDominantColor(0))
                                if (intColor != 0) {
                                    artworkPaletteColor = Color(intColor)
                                } else {
                                    artworkPaletteColor = null
                                }
                            } else {
                                artworkPaletteColor = null
                            }
                        } else {
                            artworkPaletteColor = null
                        }
                    } catch (_: Exception) {
                        artworkPaletteColor = null
                    }
                }
            } else {
                artworkPaletteColor = null
            }
        } else {
            artworkPaletteColor = null
        }
    }

    val useCoverColor = isCoverDynamicColorEnabled
    val useMaterialYou = isMaterialYouEnabled
    val defaultBg = MaterialTheme.colorScheme.background
    val isDarkTheme = defaultBg == DeepNightBlue || defaultBg == Color.Black || defaultBg == Color(0xFF000000)

    val backgroundColor = when {
        useCoverColor && artworkPaletteColor != null -> artworkPaletteColor!!
        useMaterialYou -> MaterialTheme.colorScheme.primaryContainer
        else -> defaultBg
    }

    val animatedBgColor by animateColorAsState(
        targetValue = backgroundColor,
        animationSpec = tween(
            durationMillis = 800,
            easing = FastOutSlowInEasing
        ),
        label = "PlayerBackgroundColorAnimation"
    )

    val playerBackgroundModifier = Modifier.background(
        Brush.verticalGradient(listOf(animatedBgColor, defaultBg))
    )

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .then(playerBackgroundModifier),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(top = 2.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            // Top Action Bar - Perfectly Centered Center Widget
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                // Left: Close Button (Dışa kaydırılarak kapak sol sınırı ile hizalandı)
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = (-8).dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.close),
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Exact Screen Center: Mode Toggle Widget OR "Söz Kaynağı" Icon (When Lyrics Active)
                if (showLyrics) {
                    IconButton(onClick = { showLyricsSourceDialog = true }) {
                        Box(
                            modifier = Modifier.size(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubble,
                                contentDescription = "Söz Kaynağı Ayarları",
                                modifier = Modifier.size(22.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .align(Alignment.TopEnd)
                                    .background(MaterialTheme.colorScheme.surface, CircleShape)
                                    .padding(1.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                } else {
                    val isCurrentOnlineMedia = !isLocalTrack && (track.url.startsWith("http://") || track.url.startsWith("https://"))
                    val usageMode by viewModel.usageMode.collectAsState()
                    if ((isCurrentOnlineMedia || isLocalTrack) && usageMode == com.nkapps.nkmuzik.data.preferences.AppUsageMode.PRO) {
                        val activeBgColor = if (isDarkTheme) Color.White else Color.Black
                        val activeIconTint = if (isDarkTheme) Color.Black else Color.White
                        val inactiveIconTint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)

                        val videoModeWarning = stringResource(R.string.video_mode_online_only_warning)
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                            modifier = Modifier
                                .height(34.dp)
                                .clickable {
                                    if (isLocalTrack) {
                                        Toast.makeText(context, videoModeWarning, Toast.LENGTH_SHORT).show()
                                    } else {
                                        val newMode = !isVideoMode
                                        viewModel.toggleVideoMode(track, newMode, isManual = true)
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(if (!isVideoMode) activeBgColor else Color.Transparent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = "Müzik Modu",
                                        modifier = Modifier.size(16.dp),
                                        tint = if (!isVideoMode) activeIconTint else inactiveIconTint
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(if (isVideoMode) activeBgColor else Color.Transparent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OndemandVideo,
                                        contentDescription = "Video Modu",
                                        modifier = Modifier.size(16.dp),
                                        tint = if (isVideoMode) activeIconTint else inactiveIconTint
                                    )
                                }
                            }
                        }
                    } else if (sleepTimerMode !is SleepTimerMode.Off) {
                        AssistChip(
                            onClick = { showSleepTimerDialog = true },
                            label = { Text(sleepTimerFormatted ?: stringResource(R.string.sleep_timer), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface) },
                            leadingIcon = { Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurface) },
                            colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f))
                        )
                    }
                }

                // Right: Action Buttons (Lyrics & Options Menu)
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset(x = 8.dp), // Orijinal hizalama değeri
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp) // Hafif boşluk
                ) {
                    val context = LocalContext.current

                    // Lyrics Button (Sıfır padding ile, tam bitişik)
                    Icon(
                        imageVector = Icons.Rounded.Lyrics,
                        contentDescription = "Şarkı Sözleri",
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = androidx.compose.material3.ripple(bounded = false, radius = 20.dp),
                                onClick = { showLyrics = !showLyrics }
                            )
                            .size(24.dp),
                        tint = if (showLyrics) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )

                    // Options Menu (Üç Nokta) (Sıfır padding ile, tam bitişik)
                    Box {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.more),
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                    indication = androidx.compose.material3.ripple(bounded = false, radius = 20.dp),
                                    onClick = { showOptionsMenu = true }
                                )
                                .size(28.dp),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                            DropdownMenu(
                                expanded = showOptionsMenu,
                                onDismissRequest = { showOptionsMenu = false }
                            ) {
                                // 1. Ekran Yansıtma / Cast (Moved into Options Menu)
                                DropdownMenuItem(
                                    text = { Text("Ekrana Yansıt") },
                                    leadingIcon = { Icon(Icons.Rounded.Cast, contentDescription = null) },
                                    onClick = {
                                        showOptionsMenu = false
                                        CastManager.showCastDialog(context)
                                    }
                                )
                                if (isUndownloadedOnlineTrack || track.url.startsWith("http")) {
                                    if (enableOnlineFeatures) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.action_download)) },
                                            leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                                            onClick = {
                                                showOptionsMenu = false
                                                viewModel.onDownloadClicked(track)
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.action_add_to_queue)) },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null) },
                                        onClick = {
                                            showOptionsMenu = false
                                            viewModel.addToQueue(track)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.equalizer_and_sound_effects)) },
                                        leadingIcon = { Icon(Icons.Default.Equalizer, contentDescription = null) },
                                        onClick = {
                                            showOptionsMenu = false
                                            showEqualizerDialog = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.action_add_to_playlist)) },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null) },
                                        onClick = {
                                            showOptionsMenu = false
                                            trackToAddToPlaylist = track
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (isFavorite) stringResource(R.string.action_remove_from_favorites) else stringResource(R.string.action_add_to_favorites)) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                contentDescription = null,
                                                tint = if (isFavorite) yellowColor else MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        onClick = {
                                            showOptionsMenu = false
                                            onToggleFavorite()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.sleep_timer)) },
                                        leadingIcon = { Icon(Icons.Default.Timer, contentDescription = null) },
                                        onClick = {
                                            showOptionsMenu = false
                                            showSleepTimerDialog = true
                                        }
                                    )
                                } else {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.action_add_to_queue)) },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null) },
                                        onClick = {
                                            showOptionsMenu = false
                                            viewModel.addToQueue(track)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.equalizer_and_sound_effects)) },
                                        leadingIcon = { Icon(Icons.Default.Equalizer, contentDescription = null) },
                                        onClick = {
                                            showOptionsMenu = false
                                            showEqualizerDialog = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.action_add_to_playlist)) },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null) },
                                        onClick = {
                                            showOptionsMenu = false
                                            trackToAddToPlaylist = track
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.sleep_timer)) },
                                        leadingIcon = { Icon(Icons.Default.Timer, contentDescription = null) },
                                        onClick = {
                                            showOptionsMenu = false
                                            showSleepTimerDialog = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.share)) },
                                        leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                        onClick = {
                                            showOptionsMenu = false
                                            ShareUtils.shareAudioFile(
                                                context = context,
                                                filePath = null,
                                                uriString = track.url,
                                                title = track.title
                                            )
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.action_edit)) },
                                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                        onClick = {
                                            showOptionsMenu = false
                                            showEditDialog = true
                                        }
                                    )


                                }
                            }
                        }
                    }
                }

            Spacer(modifier = Modifier.height(6.dp))

            val effectiveIsVideoMode = isVideoMode && !isLocalTrack

            // 1. Media Artwork (Full-Width HorizontalPager for Album Covers OR Crossfaded Lyrics View)
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Crossfade(
                    targetState = showLyrics,
                    animationSpec = tween(durationMillis = 300),
                    label = "ArtworkLyricsCrossfade",
                    modifier = Modifier.fillMaxWidth()
                ) { lyricsActive ->
                    if (lyricsActive) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            InlineLyricsView(
                                lyricsData = lyricsData,
                                isFetchingLyrics = isFetchingLyrics,
                                currentPosition = currentPosition,
                                onSeekTo = { pos -> viewModel.seekTo(pos) },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        val pageCount = if (queueItems.isNotEmpty()) queueItems.size else 1
                        val safeQueueIndex = currentQueueIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                        val pagerState = rememberPagerState(
                            initialPage = safeQueueIndex,
                            pageCount = { pageCount }
                        )

                        LaunchedEffect(safeQueueIndex) {
                            if (pagerState.currentPage != safeQueueIndex && safeQueueIndex in 0 until pageCount) {
                                pagerState.scrollToPage(safeQueueIndex)
                            }
                        }

                        LaunchedEffect(pagerState.isScrollInProgress) {
                            if (!pagerState.isScrollInProgress) {
                                val targetPage = pagerState.currentPage
                                if (targetPage != safeQueueIndex && targetPage in queueItems.indices) {
                                    viewModel.skipToQueueItem(targetPage)
                                }
                            }
                        }

                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 0.dp),
                                pageSpacing = 16.dp
                            ) { page ->
                                val pageTrack = if (queueItems.isNotEmpty() && page in queueItems.indices) {
                                    queueItems[page]
                                } else {
                                    track
                                }

                                var showVideoControls by remember { mutableStateOf(false) }

                                val isPageLocalTrack = remember(localTracks, pageTrack) {
                                    pageTrack.url.startsWith("content://") ||
                                    pageTrack.url.startsWith("file://") ||
                                    pageTrack.url.startsWith("/") ||
                                    localTracks.any { (it.videoId != null && it.videoId == pageTrack.videoId) || it.id.toString() == pageTrack.videoId || it.uri == pageTrack.url }
                                }
                                val isOnlineMedia = !isPageLocalTrack && (pageTrack.url.startsWith("http://") || pageTrack.url.startsWith("https://"))
                                val isVideoActive = isOnlineMedia && isVideoMode

                                val targetAspectRatio = if (isVideoActive) (16f / 9f) else 1f
                                val emphasizedEasing = remember { CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f) }

                                val animatedAspectRatio by animateFloatAsState(
                                    targetValue = targetAspectRatio,
                                    animationSpec = tween(durationMillis = 480, easing = emphasizedEasing),
                                    label = "coverAspectRatioAnim"
                                )

                                val targetHorizontalPadding = if (isVideoActive) 0.dp else 24.dp
                                val animatedHorizontalPadding by animateDpAsState(
                                    targetValue = targetHorizontalPadding,
                                    animationSpec = tween(durationMillis = 480, easing = emphasizedEasing),
                                    label = "coverPaddingAnim"
                                )

                                val targetCornerSize = if (isVideoActive) 0.dp else 20.dp
                                val animatedCornerSize by animateDpAsState(
                                    targetValue = targetCornerSize,
                                    animationSpec = tween(durationMillis = 480, easing = emphasizedEasing),
                                    label = "coverCornerAnim"
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = animatedHorizontalPadding)
                                        .aspectRatio(animatedAspectRatio)
                                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(animatedCornerSize))
                                        .background(Color.Black)
                                        .pointerInput(pageTrack.videoId) {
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
                                                        showVideoControls = !showVideoControls
                                                    }
                                                    lastTapTime = now
                                                }
                                            )
                                        }
                                ) {
                                    val isCurrentPlayingPage = pageTrack.videoId == track.videoId

                                    // 1. Cover Artwork (Always rendered underneath as a solid background layer)
                                    val artworkModel = remember(pageTrack.videoId, pageTrack.thumbnailUrl, pageTrack.title, isVideoActive) {
                                        ArtworkUtils.getArtworkModel(
                                            context = context,
                                            uriOrUrl = pageTrack.thumbnailUrl,
                                            title = pageTrack.title,
                                            videoId = pageTrack.videoId,
                                            durationString = pageTrack.durationString,
                                            uploaderName = pageTrack.uploaderName,
                                            cropSquare = !isVideoActive
                                        )
                                    }
                                    SubcomposeAsyncImage(
                                        model = artworkModel,
                                        contentDescription = pageTrack.title,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = if (isVideoActive) ContentScale.Fit else ContentScale.Crop,
                                        error = {
                                            DefaultArtworkView(
                                                modifier = Modifier.fillMaxSize(),
                                                title = pageTrack.title,
                                                trackId = pageTrack.videoId
                                            )
                                        }
                                    )

                                    // 2. Video Player Surface (Rendered on top when Video Mode is active)
                                    if (isVideoActive && isCurrentPlayingPage) {
                                        if (activePlayer != null) {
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
                                                            modifier = Modifier.size(44.dp),
                                                            strokeWidth = 3.5.dp
                                                        )
                                                    }
                                                }

                                                androidx.compose.animation.AnimatedVisibility(
                                                    visible = showVideoControls && !isBuffering,
                                                    enter = androidx.compose.animation.fadeIn(),
                                                    exit = androidx.compose.animation.fadeOut(),
                                                    modifier = Modifier.fillMaxSize()
                                                ) {
                                                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f))) {
                                                        
                                                        // Center: Play / Pause
                                                        IconButton(
                                                            onClick = onPlayPauseToggle,
                                                            modifier = Modifier.align(Alignment.Center).size(64.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                                contentDescription = "Play/Pause",
                                                                tint = Color.White,
                                                                modifier = Modifier.size(64.dp)
                                                            )
                                                        }
                                                        
                                                        // Top Right: Quality
                                                        val selectedResolution by viewModel.selectedResolution.collectAsState()
                                                        Box(
                                                            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                                                        ) {
                                                            Surface(
                                                                shape = CircleShape,
                                                                color = Color.Transparent,
                                                                modifier = Modifier.clickable { showVideoSettingsSheet = true }
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Rounded.Settings,
                                                                        contentDescription = "Kalite Seçimi",
                                                                        tint = yellowColor,
                                                                        modifier = Modifier.size(16.dp)
                                                                    )
                                                                    Text(
                                                                        text = selectedResolution,
                                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                        color = Color.White
                                                                    )
                                                                }
                                                            }
                                                        }

                                                        // Bottom Bar: SeekBar & Exit Fullscreen
                                                        Row(
                                                            modifier = Modifier
                                                                .align(Alignment.BottomCenter)
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 8.dp, vertical = 8.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(formatMs(currentPosition), color = Color.White, style = MaterialTheme.typography.labelSmall)
                                                            Box(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                                                                SleekVideoProgressBar(
                                                                    value = sliderPosition,
                                                                    valueRange = 0f..sliderMax,
                                                                    onValueChange = { viewModel.seekTo(it.toLong()) },
                                                                    activeColor = yellowColor
                                                                )
                                                            }
                                                            Text(formatMs(duration), color = Color.White, style = MaterialTheme.typography.labelSmall)
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            IconButton(
                                                                onClick = { isFullScreenVideo = true },
                                                                modifier = Modifier.size(32.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Fullscreen,
                                                                    contentDescription = "Tam Ekran",
                                                                    tint = Color.White,
                                                                    modifier = Modifier.size(26.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color.Black.copy(alpha = 0.5f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CircularProgressIndicator(
                                                    color = MysticGoldMat,
                                                    modifier = Modifier.size(36.dp),
                                                    strokeWidth = 3.dp
                                                )
                                            }
                                        }
                                    }

                                    if (seekSide != null && pageTrack.videoId == track.videoId) {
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
                                                    start = if (isRight) 0.dp else 20.dp,
                                                    end = if (isRight) 20.dp else 0.dp
                                                )
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    val a0 = if (activeArrowStep == 0) 1f else 0f
                                                    val a1 = if (activeArrowStep == 1) 1f else 0f
                                                    val a2 = if (activeArrowStep == 2) 1f else 0f
                                                    val rotateMod = if (!isRight) Modifier.graphicsLayer { rotationZ = 180f } else Modifier

                                                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White.copy(alpha = if (isRight) a0 else a2), modifier = Modifier.size(22.dp).then(rotateMod))
                                                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White.copy(alpha = a1), modifier = Modifier.size(22.dp).then(rotateMod))
                                                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White.copy(alpha = if (isRight) a2 else a0), modifier = Modifier.size(22.dp).then(rotateMod))
                                                }

                                                Spacer(modifier = Modifier.height(4.dp))

                                                Text(
                                                    text = "$seekSeconds saniye",
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp
                                                    ),
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 2. Track Title, Artist Name & Favorite Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .graphicsLayer { alpha = modeTransitionAlpha.value },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.Start
                ) {
                    val titleSize by animateFloatAsState(targetValue = if (effectiveIsVideoMode) 17f else 21f, label = "titleSize")
                    val artistSize by animateFloatAsState(targetValue = if (effectiveIsVideoMode) 13f else 18f, label = "artistSize")

                    Text(
                        text = track.title,
                        fontSize = titleSize.sp,
                        lineHeight = (titleSize * 1.25f).sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.basicMarquee(
                            iterations = Int.MAX_VALUE,
                            repeatDelayMillis = 1200
                        )
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = track.uploaderName,
                        fontSize = artistSize.sp,
                        lineHeight = (artistSize * 1.2f).sp,
                        color = if (isArtistClickable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .then(
                                if (isArtistClickable) {
                                    Modifier.clickable {
                                        onDismiss()
                                        onNavigateToCategoryDetail?.invoke(parsedArtist)
                                    }
                                } else Modifier
                            )
                            .basicMarquee(
                                iterations = Int.MAX_VALUE,
                                repeatDelayMillis = 1200
                            )
                    )
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.offset(x = 8.dp)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(R.string.section_favorites),
                        modifier = Modifier.size(28.dp),
                        tint = if (isFavorite) yellowColor else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Up Next List when Video is playing
            androidx.compose.animation.AnimatedVisibility(
                visible = effectiveIsVideoMode,
                enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.expandVertically(),
                exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.shrinkVertically(),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .graphicsLayer { alpha = modeTransitionAlpha.value }
            ) {
                val nextTracks = queueItems.drop(currentQueueIndex + 1).take(20)
                if (nextTracks.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 16.dp, start = 24.dp, end = 24.dp)
                    ) {
                        Text(
                            text = "Sıradakiler",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            itemsIndexed(nextTracks) { index, item ->
                                val actualIndex = currentQueueIndex + 1 + index
                                Box(modifier = Modifier.padding(vertical = 4.dp)) {
                                    com.nkapps.nkmuzik.ui.home.components.TrackCard(
                                        track = item,
                                        viewModel = viewModel,
                                        onPlay = { viewModel.skipToQueueItem(actualIndex) },
                                        viewMode = if (isKolayAppMode) 2 else 0
                                    )
                                }
                            }
                        }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = !effectiveIsVideoMode,
                enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.expandVertically(),
                exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.shrinkVertically(),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 24.dp)
                    .graphicsLayer { alpha = modeTransitionAlpha.value }
            ) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    Spacer(modifier = Modifier.height(20.dp))

                    // 3. Playback Seek Bar (Slider with current position / total duration labels)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val isLightTheme = !isDarkTheme
                        val activeProgressColor = if (isLightTheme) MysticGoldMat else Color.White
                        val inactiveProgressColor = if (isLightTheme) MysticGoldMat.copy(alpha = 0.20f) else Color(0xFF505050)

                        SleekVideoProgressBar(
                            value = sliderPosition,
                            onValueChange = { newValue -> viewModel.seekTo(newValue.toLong()) },
                            valueRange = 0f..sliderMax,
                            activeColor = activeProgressColor,
                            inactiveTrackColor = inactiveProgressColor,
                            trackHeight = 5.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = (-4).dp)
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatMs(currentPosition),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (duration > 0) formatMs(duration) else track.durationString,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 4. Playback Controls (100% Equal Clear Distance/Gaps Between Adjacent Button Edges)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 1. Queue Button (Opens Sıradakiler)
                        IconButton(
                            onClick = { showQueueBottomSheet = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = stringResource(R.string.up_next),
                                modifier = Modifier.size(28.dp),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // 2. Skip Previous
                        IconButton(
                            onClick = { viewModel.skipToPrevious() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipPrevious,
                                contentDescription = stringResource(R.string.previous_track),
                                modifier = Modifier.size(38.dp),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        val playPauseBg = if (isDarkTheme) Color.White else Color(0xFFE0E0E0)
                        val playPauseIconTint = if (isDarkTheme) DeepNightBlue else Color.Black

                        // 3. Play / Pause Toggle
                        FilledIconButton(
                            onClick = onPlayPauseToggle,
                            modifier = Modifier.size(60.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = playPauseBg,
                                contentColor = playPauseIconTint
                            )
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = stringResource(R.string.action_play),
                                modifier = Modifier.size(40.dp),
                                tint = playPauseIconTint
                            )
                        }

                        // 4. Skip Next
                        IconButton(
                            onClick = { viewModel.skipToNext() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = stringResource(R.string.next_track),
                                modifier = Modifier.size(38.dp),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // 5. Playback Mode Cycle Button
                        IconButton(
                            onClick = { viewModel.cyclePlaybackMode() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            val modeIcon = when (currentMode) {
                                "RepeatAll" -> Icons.Rounded.Repeat
                                "RepeatOne" -> Icons.Rounded.RepeatOne
                                "Shuffle" -> Icons.Rounded.Shuffle
                                else -> Icons.Rounded.Repeat
                            }
                            val modeTint = if (currentMode == "Sequential") {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                yellowColor
                            }

                            Icon(
                                imageVector = modeIcon,
                                contentDescription = stringResource(R.string.play_mode),
                                modifier = Modifier.size(28.dp),
                                tint = modeTint
                            )
                        }
                    }
                }

                // Queue Bottom Sheet (Sıradakiler Çekmecesi - Dialog Kapsayıcısı İçinde)
                if (showQueueBottomSheet) {
                    QueueBottomSheet(
                        viewModel = viewModel,
                        onDismiss = { showQueueBottomSheet = false }
                    )
                }
            }

    // Lyrics Source Selection Dialog
    if (showLyricsSourceDialog) {
        AlertDialog(
            onDismissRequest = { showLyricsSourceDialog = false },
            title = { Text("Şarkı Sözü Kaynağı") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val sources = listOf(
                        "Musixmatch" to "musixmatch",
                        "LRCLIB" to "lrclib",
                        "Genius" to "genius"
                    )
                    sources.forEach { (label, value) ->
                        val isSelected = selectedLyricsSource == label
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedLyricsSource = label
                                    showLyricsSourceDialog = false
                                    viewModel.loadLyricsForTrack(track, value)
                                    Toast.makeText(context, "$label seçildi.", Toast.LENGTH_SHORT).show()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                                if (isSelected) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showLyricsSourceDialog = false }) { Text("Kapat") }
            }
        )
    }

    // Add To Playlist Dialog
    if (showAddToPlaylistDialog || trackToAddToPlaylist != null) {
        val targetTrack = trackToAddToPlaylist ?: track
        AddToPlaylistDialog(
            playlists = dbPlaylists,
            onSelectPlaylist = { playlist ->
                viewModel.addTrackToPlaylist(playlist.id, targetTrack)
                trackToAddToPlaylist = null
                showAddToPlaylistDialog = false
            },
            onCreateNewPlaylist = { name ->
                viewModel.createPlaylist(name)
            },
            onDismiss = {
                trackToAddToPlaylist = null
                showAddToPlaylistDialog = false
            }
        )
    }

    // Sleep Timer Dialog
    if (showSleepTimerDialog) {
        AlertDialog(
            onDismissRequest = { showSleepTimerDialog = false },
            title = { Text(stringResource(R.string.sleep_timer)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val timerPresets = listOf(15, 30, 45, 60)
                    timerPresets.forEach { mins ->
                        TextButton(
                            onClick = {
                                viewModel.startSleepTimer(mins)
                                showSleepTimerDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.stop_after_minutes, mins), style = MaterialTheme.typography.bodyLarge)
                        }
                    }

                    TextButton(
                        onClick = {
                            viewModel.setSleepTimerEndOfTrack()
                            showSleepTimerDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.stop_at_end_of_song), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                    }

                    if (sleepTimerMode !is SleepTimerMode.Off) {
                        HorizontalDivider()
                        TextButton(
                            onClick = {
                                viewModel.cancelSleepTimer()
                                showSleepTimerDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.cancel_timer), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showSleepTimerDialog = false }) { Text(stringResource(R.string.close)) }
            }
        )
    }

    // Equalizer Dialog
    if (showEqualizerDialog) {
        AlertDialog(
            onDismissRequest = { showEqualizerDialog = false },
            title = { Text(stringResource(R.string.equalizer_and_sound_effects)) },
            text = {
                Box(modifier = Modifier.heightIn(max = 450.dp)) {
                    EqualizerContent(
                        fxState = fxState,
                        onToggleEqualizer = { viewModel.setEqualizerEnabled(it) },
                        onSelectPreset = { viewModel.selectEqualizerPreset(it) },
                        onBandLevelChange = { bandIndex, levelMilliBel ->
                            viewModel.setEqualizerBandLevel(bandIndex, levelMilliBel)
                        },
                        onToggleBassBoost = { viewModel.setBassBoostEnabled(it) },
                        onBassBoostStrengthChange = { viewModel.setBassBoostStrength(it) }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showEqualizerDialog = false }) { Text(stringResource(R.string.ok)) }
            }
        )
    }

    // Track Info Dialog
    if (showInfoDialog) {
        TrackInfoDialog(
            title = track.title,
            artist = track.uploaderName,
            duration = track.durationString,
            uriString = track.url,
            filePath = null,
            onDismiss = { showInfoDialog = false }
        )
    }

    // Edit Track Dialog
    if (showEditDialog) {
        var isSavingEdit by remember { mutableStateOf(false) }
        val localTrack = LocalTrack(
            id = track.videoId.hashCode().toLong(),
            title = track.title,
            artist = track.uploaderName,
            album = "İndirilenler",
            duration = track.durationString,
            uri = track.url,
            artworkUri = track.thumbnailUrl,
            filePath = if (track.url.startsWith("file://") || track.url.startsWith("/")) track.url else null,
            videoId = track.videoId
        )

        com.nkapps.nkmuzik.ui.common.EditTrackScreen(
            track = localTrack,
            isSaving = isSavingEdit,
            onConfirm = { newTitle, newArtist, newAlbum, newArtworkUri, newLyrics ->
                isSavingEdit = true
                viewModel.updateLocalTrackMetaData(
                    track = localTrack,
                    newTitle = newTitle,
                    newArtist = newArtist,
                    newAlbum = newAlbum,
                    newArtworkUri = newArtworkUri,
                    newLyrics = newLyrics
                ) {
                    isSavingEdit = false
                    showEditDialog = false
                }
            },
            onDismiss = { showEditDialog = false }
        )
    }

    if (showVideoSettingsSheet) {
        VideoSettingsBottomSheet(
            track = track,
            viewModel = viewModel,
            onDismiss = { showVideoSettingsSheet = false }
        )
    }

    // Fullscreen / Landscape Media Player Overlay inside NowPlayingBottomSheet
    if (isFullScreenVideo && activePlayer != null) {
        LandscapeFullScreenPlayer(
            track = track,
            isPlaying = isPlaying,
            currentPosition = currentPosition,
            duration = duration,
            viewModel = viewModel,
            onDismiss = { isFullScreenVideo = false },
            onPlayPauseToggle = onPlayPauseToggle
        )
    }
}
}
}

@Composable
fun PlayerSeekBar(
    sliderPosition: Float,
    sliderMax: Float,
    primaryColor: Color,
    inactiveTrackColor: Color,
    matteGoldBrush: Brush,
    onSeekTo: (Long) -> Unit
) {
    Slider(
        value = sliderPosition,
        onValueChange = { newValue -> onSeekTo(newValue.toLong()) },
        valueRange = 0f..sliderMax,
        colors = SliderDefaults.colors(
            activeTrackColor = primaryColor,
            inactiveTrackColor = inactiveTrackColor,
            thumbColor = primaryColor
        )
    )
}