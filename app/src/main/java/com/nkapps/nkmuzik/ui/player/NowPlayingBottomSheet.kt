@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class
)

package com.nkapps.nkmuzik.ui.player
import androidx.lifecycle.compose.collectAsStateWithLifecycle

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
import androidx.compose.foundation.horizontalScroll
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

@Composable
fun NowPlayingBottomSheet(
    track: OnlineSearchResultDto,
    isPlaying: Boolean,
    isFavorite: Boolean,
    viewModel: SearchViewModel,
    onDismiss: () -> Unit,
    onPlayPauseToggle: () -> Unit,
    onToggleFavorite: () -> Unit,
    onNavigateToCategoryDetail: ((String) -> Unit)? = null,
    isLyricsExpanded: Boolean = false,
    onLyricsExpandedChange: (Boolean) -> Unit = {},
    bottomBarReservedPadding: androidx.compose.ui.unit.Dp = 0.dp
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
    LaunchedEffect(showLyrics) {
        if (!showLyrics && isLyricsExpanded) {
            onLyricsExpandedChange(false)
        }
    }
    var showLyricsSourceDialog by remember { mutableStateOf(false) }
    var selectedLyricsSource by remember { mutableStateOf("Otomatik (Varsayılan)") }
    var showQueueBottomSheet by remember { mutableStateOf(false) }

    var seekSide by remember { mutableStateOf<SeekSide?>(null) }
    var seekSeconds by remember { mutableIntStateOf(0) }
    var lastTapTime by remember { mutableLongStateOf(0L) }
    var lastTapSide by remember { mutableStateOf<SeekSide?>(null) }
    var activeArrowStep by remember { mutableIntStateOf(-1) }
    var sweepTrigger by remember { mutableIntStateOf(0) }

    val currentPosition by viewModel.currentPosition.collectAsStateWithLifecycle()
    val duration by viewModel.duration.collectAsStateWithLifecycle()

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
    val repeatMode by viewModel.repeatMode.collectAsStateWithLifecycle()
    val isShuffleEnabled by viewModel.isShuffleEnabled.collectAsStateWithLifecycle()

    val currentMode = when {
        isShuffleEnabled -> "Shuffle"
        repeatMode == Player.REPEAT_MODE_ALL -> "RepeatAll"
        repeatMode == Player.REPEAT_MODE_ONE -> "RepeatOne"
        else -> "Sequential"
    }
    val dbPlaylists by viewModel.dbPlaylists.collectAsStateWithLifecycle()
    val localTracks by viewModel.localTracks.collectAsStateWithLifecycle()
    val enableOnlineFeatures by viewModel.enableOnlineFeatures.collectAsStateWithLifecycle()
    val isOnlineHomeLayoutEnabled by viewModel.isOnlineHomeLayoutEnabled.collectAsStateWithLifecycle()
    val usageMode by viewModel.usageMode.collectAsStateWithLifecycle()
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
        !com.nkapps.nkmuzik.utils.MediaTitleParser.isUploaderChannelName(parsedArtist) &&
        !com.nkapps.nkmuzik.utils.MediaTitleParser.isCompilationOrNonArtistLabel(parsedArtist)
    }

    val isArtistClickable = (usageMode == com.nkapps.nkmuzik.data.preferences.AppUsageMode.PRO) && isOnlineHomeLayoutEnabled && isValidArtist
    val lyricsData by viewModel.lyricsData.collectAsStateWithLifecycle()
    val isFetchingLyrics by viewModel.isFetchingLyrics.collectAsStateWithLifecycle()

    LaunchedEffect(showLyrics, track.videoId, track.title) {
        if (showLyrics && !isFetchingLyrics && lyricsData.lines.isEmpty() && lyricsData.plainText.isBlank()) {
            val sourceValue = when (selectedLyricsSource) {
                "LRCLIB (Senkronize)" -> "lrclib"
                "Lyrics.ovh" -> "lyrics_ovh"
                "YouTube Altyazıları (Senkronize)" -> "youtube_cc"
                else -> "auto"
            }
            viewModel.loadLyricsForTrack(track, sourceValue)
        }
    }

    val queueItems by viewModel.queueItems.collectAsStateWithLifecycle()
    val currentQueueIndex by viewModel.currentQueueIndex.collectAsStateWithLifecycle()
    val activePlayer by viewModel.activePlayer.collectAsStateWithLifecycle()
    val isBuffering by viewModel.isBuffering.collectAsStateWithLifecycle()

    val isDownloaded = remember(localTracks, track) {
        localTracks.any { (it.videoId != null && it.videoId == track.videoId) || it.id.toString() == track.videoId || it.uri == track.url } ||
                track.url.startsWith("content:") ||
                track.url.startsWith("file:") ||
                track.url.startsWith("/storage")
    }
    val matchedLocalTrack = remember(localTracks, track) {
        localTracks.firstOrNull {
            (it.videoId != null && it.videoId == track.videoId) ||
                it.id.toString() == track.videoId ||
                it.uri == track.url
        }
    }
    val isLocalTrack = remember(matchedLocalTrack, track) {
        track.url.startsWith("content://") ||
            track.url.startsWith("file://") ||
            track.url.startsWith("/") ||
            matchedLocalTrack != null
    }
    val isPreviouslyDownloadedTrack = remember(matchedLocalTrack, track, isLocalTrack) {
        val hasYtVideoId = com.nkapps.nkmuzik.utils.ArtworkUtils.isYouTubeVideoId(track.videoId) ||
            (matchedLocalTrack?.videoId != null && com.nkapps.nkmuzik.utils.ArtworkUtils.isYouTubeVideoId(matchedLocalTrack.videoId))
        val isInDownloadsFolder = matchedLocalTrack?.album.equals("İndirilenler", ignoreCase = true) ||
            matchedLocalTrack?.filePath?.contains("NK Müzik", ignoreCase = true) == true ||
            matchedLocalTrack?.filePath?.contains("NKMuzik", ignoreCase = true) == true
        isLocalTrack && (hasYtVideoId || isInDownloadsFolder)
    }
    var downloadedInThisSession by remember(track.videoId, track.url) { mutableStateOf(false) }
    val showDownloadPill = enableOnlineFeatures && (!isLocalTrack || isPreviouslyDownloadedTrack || downloadedInThisSession)
    val isUndownloadedOnlineTrack = !isDownloaded && track.videoId.isNotBlank()

    val sleepTimerFormatted by viewModel.sleepTimerFormatted.collectAsStateWithLifecycle()
    val sleepTimerMode by viewModel.sleepTimerMode.collectAsStateWithLifecycle()
    val fxState by viewModel.audioFxState.collectAsStateWithLifecycle()

    val context = LocalContext.current

    val sliderPosition = if (duration > 0) currentPosition.toFloat() else 0f
    val sliderMax = if (duration > 0) duration.toFloat() else 100f

    val yellowColor = Color(0xFFFFB300)
    val isVideoMode by viewModel.isVideoMode.collectAsStateWithLifecycle()
    var isFullScreenVideo by remember { mutableStateOf(false) }
    var selectedVideoQuality by remember { mutableStateOf("1080p HD") }

    var isTransitioning by remember { mutableStateOf(false) }
    val modeTransitionAlpha = remember { androidx.compose.animation.core.Animatable(1f) }
    val modeTransitionScope = rememberCoroutineScope()

    val isCoverDynamicColorEnabled by viewModel.isCoverDynamicColorEnabled.collectAsStateWithLifecycle()
    val isMaterialYouEnabled by viewModel.dynamicColor.collectAsStateWithLifecycle()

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
            artworkPaletteColor = if (rawModel != null) {
                com.nkapps.nkmuzik.utils.ArtworkPaletteCache.extractColor(
                    context = context,
                    model = rawModel,
                    cacheKey = "player:${track.videoId}:${track.thumbnailUrl.ifBlank { track.title }}",
                    maxLightness = 0.26f
                )
            } else {
                null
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

    val effectiveIsVideoMode = isVideoMode && !isLocalTrack
    val isFullscreenLyrics = showLyrics && isLyricsExpanded && !effectiveIsVideoMode
    val lyricsMotionEasing = remember { CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f) }
    val navBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val targetRootBottomPadding = if (isFullscreenLyrics) {
        maxOf(bottomBarReservedPadding, navBarsBottom)
    } else {
        navBarsBottom + 12.dp
    }
    val animatedRootBottomPadding by animateDpAsState(
        targetValue = targetRootBottomPadding,
        animationSpec = tween(durationMillis = 360, easing = lyricsMotionEasing),
        label = "lyricsRootBottomPadding"
    )

    BackHandler(enabled = isFullscreenLyrics) {
        onLyricsExpandedChange(false)
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .then(playerBackgroundModifier),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 2.dp, bottom = animatedRootBottomPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            // Top Action Bar - Perfectly Centered Center Widget
            androidx.compose.animation.AnimatedVisibility(
                visible = !isFullscreenLyrics,
                enter = fadeIn(tween(durationMillis = 320, easing = lyricsMotionEasing)) +
                    androidx.compose.animation.expandVertically(
                        animationSpec = tween(durationMillis = 360, easing = lyricsMotionEasing)
                    ),
                exit = fadeOut(tween(durationMillis = 240, easing = lyricsMotionEasing)) +
                    androidx.compose.animation.shrinkVertically(
                        animationSpec = tween(durationMillis = 360, easing = lyricsMotionEasing)
                    )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 2.dp),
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
                AnimatedContent(
                    targetState = showLyrics,
                    transitionSpec = {
                        (fadeIn(tween(durationMillis = 260, easing = lyricsMotionEasing)) +
                            scaleIn(initialScale = 0.92f, animationSpec = tween(durationMillis = 260, easing = lyricsMotionEasing))) togetherWith
                            (fadeOut(tween(durationMillis = 200, easing = lyricsMotionEasing)) +
                                scaleOut(targetScale = 0.92f, animationSpec = tween(durationMillis = 200, easing = lyricsMotionEasing)))
                    },
                    label = "TopBarCenterTransition"
                ) { lyricsCenterActive ->
                if (lyricsCenterActive) {
                    IconButton(onClick = { showLyricsSourceDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = "Söz Kaynağı Ayarları",
                            modifier = Modifier.size(26.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    val isCurrentOnlineMedia = !isLocalTrack && (track.url.startsWith("http://") || track.url.startsWith("https://"))
                    val usageMode by viewModel.usageMode.collectAsStateWithLifecycle()
                    if ((isCurrentOnlineMedia || isLocalTrack) && usageMode == com.nkapps.nkmuzik.data.preferences.AppUsageMode.PRO) {
                        val activeBgColor = if (isDarkTheme) Color.White else Color.Black
                        val activeIconTint = if (isDarkTheme) Color.Black else Color.White
                        val inactiveIconTint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)

                        val videoModeWarning = stringResource(R.string.video_mode_online_only_warning)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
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
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(40.dp)
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (!isVideoMode) activeBgColor else Color.Transparent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = "Müzik Modu",
                                        modifier = Modifier.size(17.dp),
                                        tint = if (!isVideoMode) activeIconTint else inactiveIconTint
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .width(40.dp)
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isVideoMode) activeBgColor else Color.Transparent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OndemandVideo,
                                        contentDescription = "Video Modu",
                                        modifier = Modifier.size(17.dp),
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

                    // Lyrics Button (Yalnızca Kolay Kullanım modunda üst barda; PRO modda alt aksiyon çubuğunda)
                    if (isKolayAppMode) {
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
                    }

                    // Cast / Ekrana Yansıt Button (Üç noktanın hemen solunda)
                    Icon(
                        imageVector = Icons.Rounded.Cast,
                        contentDescription = "Ekrana Yansıt",
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = androidx.compose.material3.ripple(bounded = false, radius = 20.dp),
                                onClick = { CastManager.showCastDialog(context) }
                            )
                            .size(24.dp),
                        tint = MaterialTheme.colorScheme.onSurface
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
                }
            }

            // 1. Media Artwork (Full-Width HorizontalPager for Album Covers OR Animated Lyrics View)
            val configuration = LocalConfiguration.current
            val coverSquareSize = (configuration.screenWidthDp.dp - 40.dp).coerceAtLeast(220.dp)
            val expandedLyricsHeight = (configuration.screenHeightDp.dp - animatedRootBottomPadding - 32.dp)
                .coerceAtLeast(coverSquareSize)
            val animatedLyricsHeight by animateDpAsState(
                targetValue = if (isFullscreenLyrics) expandedLyricsHeight else coverSquareSize,
                animationSpec = tween(durationMillis = 360, easing = lyricsMotionEasing),
                label = "animatedLyricsHeight"
            )

            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = showLyrics,
                    transitionSpec = {
                        (fadeIn(tween(durationMillis = 320, easing = lyricsMotionEasing)) +
                            scaleIn(initialScale = 0.96f, animationSpec = tween(durationMillis = 320, easing = lyricsMotionEasing))) togetherWith
                            (fadeOut(tween(durationMillis = 220, easing = lyricsMotionEasing)) +
                                scaleOut(targetScale = 0.96f, animationSpec = tween(durationMillis = 220, easing = lyricsMotionEasing)))
                    },
                    label = "ArtworkLyricsTransition",
                    modifier = Modifier.fillMaxWidth()
                ) { lyricsActive ->
                    if (lyricsActive) {
                        val lyricsHorizontalPadding by animateDpAsState(
                            targetValue = if (isFullscreenLyrics) 12.dp else 20.dp,
                            animationSpec = tween(durationMillis = 360, easing = lyricsMotionEasing),
                            label = "lyricsHorizontalPadding"
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = lyricsHorizontalPadding)
                                .height(animatedLyricsHeight),
                            contentAlignment = Alignment.Center
                        ) {
                            InlineLyricsView(
                                lyricsData = lyricsData,
                                isFetchingLyrics = isFetchingLyrics,
                                currentPosition = currentPosition,
                                onSeekTo = { pos -> viewModel.seekTo(pos) },
                                isExpanded = isFullscreenLyrics,
                                onToggleExpand = { onLyricsExpandedChange(!isLyricsExpanded) },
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

                                val targetHorizontalPadding = if (isVideoActive) 0.dp else 20.dp
                                val animatedHorizontalPadding by animateDpAsState(
                                    targetValue = targetHorizontalPadding,
                                    animationSpec = tween(durationMillis = 480, easing = emphasizedEasing),
                                    label = "coverPaddingAnim"
                                )

                                val targetCornerSize = if (isVideoActive) 0.dp else 12.dp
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
                                                        val selectedResolution by viewModel.selectedResolution.collectAsStateWithLifecycle()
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
                                                    text = stringResource(R.string.seek_seconds_label, seekSeconds),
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

            // 2. Track Title, Artist Name & Favorite Button
            androidx.compose.animation.AnimatedVisibility(
                visible = !isFullscreenLyrics,
                enter = fadeIn(tween(durationMillis = 320, easing = lyricsMotionEasing)) +
                    androidx.compose.animation.expandVertically(
                        animationSpec = tween(durationMillis = 360, easing = lyricsMotionEasing)
                    ),
                exit = fadeOut(tween(durationMillis = 240, easing = lyricsMotionEasing)) +
                    androidx.compose.animation.shrinkVertically(
                        animationSpec = tween(durationMillis = 360, easing = lyricsMotionEasing)
                    )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.then(
                            if (isArtistClickable) {
                                Modifier.clickable {
                                    onDismiss()
                                    onNavigateToCategoryDetail?.invoke(parsedArtist)
                                }
                            } else Modifier
                        )
                    ) {
                        Text(
                            text = track.uploaderName,
                            fontSize = artistSize.sp,
                            lineHeight = (artistSize * 1.2f).sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .basicMarquee(
                                    iterations = Int.MAX_VALUE,
                                    repeatDelayMillis = 1200
                                )
                        )
                        if (isArtistClickable) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (isKolayAppMode) {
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
            }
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
                            .padding(top = 16.dp, start = 20.dp, end = 20.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.up_next),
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
                visible = !effectiveIsVideoMode && !isFullscreenLyrics,
                enter = fadeIn(tween(durationMillis = 320, easing = lyricsMotionEasing)) +
                    androidx.compose.animation.expandVertically(
                        animationSpec = tween(durationMillis = 360, easing = lyricsMotionEasing)
                    ),
                exit = fadeOut(tween(durationMillis = 240, easing = lyricsMotionEasing)) +
                    androidx.compose.animation.shrinkVertically(
                        animationSpec = tween(durationMillis = 360, easing = lyricsMotionEasing)
                    ),
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = modeTransitionAlpha.value }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (!isKolayAppMode) {
                        Spacer(modifier = Modifier.height(20.dp))

                        // YouTube Music Style Quick Action Pills (PRO Mode Only - Edge-to-Edge Scroll)
                        val pillContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                        val activePillBgColor = if (isDarkTheme) Color.White else Color.Black
                        val activePillContentColor = if (isDarkTheme) Color.Black else Color.White
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 1. Beğen
                            Surface(
                                onClick = onToggleFavorite,
                                shape = RoundedCornerShape(10.dp),
                                color = if (isFavorite) activePillBgColor else pillContainerColor
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = stringResource(R.string.section_favorites),
                                        tint = if (isFavorite) activePillContentColor else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.pill_like),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isFavorite) activePillContentColor else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            // 2. İndir (Yerel / önceden indirilmiş parçalarda gizli; yalnızca çevrimiçi parçalarda ve o oturumda indirildiyse gösterilir)
                            if (showDownloadPill) {
                                Surface(
                                    onClick = {
                                        if (isLocalTrack) {
                                            Toast.makeText(context, "Bu parça cihazda zaten mevcut", Toast.LENGTH_SHORT).show()
                                        } else {
                                            downloadedInThisSession = true
                                            viewModel.onDownloadClicked(track)
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = pillContainerColor
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isLocalTrack) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                                            contentDescription = stringResource(R.string.action_download),
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (isLocalTrack) stringResource(R.string.pill_downloaded) else stringResource(R.string.action_download),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            // 3. Şarkı Sözleri
                            Surface(
                                onClick = { showLyrics = !showLyrics },
                                shape = RoundedCornerShape(10.dp),
                                color = if (showLyrics) activePillBgColor else pillContainerColor
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lyrics,
                                        contentDescription = "Şarkı Sözleri",
                                        tint = if (showLyrics) activePillContentColor else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.pill_lyrics),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (showLyrics) activePillContentColor else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            // 4. Mix
                            Surface(
                                onClick = {
                                    onDismiss()
                                    viewModel.openTrackMix(track)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = pillContainerColor
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Radio,
                                        contentDescription = "Mix",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.pill_mix),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                    } else {
                        Spacer(modifier = Modifier.height(20.dp))
                    }

                    // 3. Playback Seek Bar (Slider with current position / total duration labels)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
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
                            val effectiveDuration = if (duration > 0L) {
                                duration
                            } else {
                                activePlayer?.duration?.takeIf { it > 0L } ?: 0L
                            }
                            val totalDurationText = when {
                                effectiveDuration > 0L -> formatMs(effectiveDuration)
                                track.durationString.isNotBlank() -> track.durationString
                                else -> "0:00"
                            }
                            Text(
                                text = totalDurationText,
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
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
            title = { Text(stringResource(R.string.lyrics_source_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val sources = listOf(
                        "Otomatik (Varsayılan)" to "auto",
                        "LRCLIB (Senkronize)" to "lrclib",
                        "Lyrics.ovh" to "lyrics_ovh",
                        "YouTube Altyazıları (Senkronize)" to "youtube_cc"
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