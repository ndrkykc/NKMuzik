package com.nkapps.nkmuzik.ui.home.components
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import android.app.Activity
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.luminance
import androidx.core.view.WindowInsetsControllerCompat
import com.nkapps.nkmuzik.ui.theme.DeepNightBlue
import com.nkapps.nkmuzik.ui.theme.PureBlackBackground
import android.graphics.drawable.BitmapDrawable
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.ui.res.stringResource
import com.nkapps.nkmuzik.R
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.ui.search.MixDetailData
import com.nkapps.nkmuzik.ui.search.SearchViewModel
import com.nkapps.nkmuzik.ui.theme.DeepNightBlue
import com.nkapps.nkmuzik.ui.theme.MysticGoldMat
import com.nkapps.nkmuzik.utils.ArtworkUtils
import kotlinx.coroutines.launch
import java.util.Locale

private fun formatMs(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
}

private fun lerp(start: Dp, stop: Dp, fraction: Float): Dp = start + (stop - start) * fraction.coerceIn(0f, 1f)
private fun lerp(start: TextUnit, stop: TextUnit, fraction: Float): TextUnit = (start.value + (stop.value - start.value) * fraction.coerceIn(0f, 1f)).sp

@Composable
fun MixDetailScreen(
    mixData: MixDetailData,
    viewModel: SearchViewModel,
    onBack: () -> Unit,
    onNavigateToCategoryDetail: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val isDarkTheme = isSystemInDarkTheme()
    val coroutineScope = rememberCoroutineScope()

    val currentPlayingTrack by viewModel.currentPlayingTrack.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val isShuffleEnabled by viewModel.isShuffleEnabled.collectAsStateWithLifecycle()
    val repeatMode by viewModel.repeatMode.collectAsStateWithLifecycle()
    val currentPosition by viewModel.currentPosition.collectAsStateWithLifecycle()
    val duration by viewModel.duration.collectAsStateWithLifecycle()
    val isHeroExpanded by viewModel.isMixHeroExpanded.collectAsStateWithLifecycle()
    var activeTrackForSheet by remember { mutableStateOf<OnlineSearchResultDto?>(null) }
    val enableOnlineFeatures by viewModel.enableOnlineFeatures.collectAsStateWithLifecycle()
    val dbPlaylists by viewModel.dbPlaylists.collectAsStateWithLifecycle()
    var trackToAddToPlaylist by remember { mutableStateOf<OnlineSearchResultDto?>(null) }

    val isMixActive = currentPlayingTrack != null && mixData.tracks.any { it.videoId == currentPlayingTrack?.videoId }
    val listState = rememberLazyListState()

    // 0 = Hero, 1 = Beta Notice (4s), 2 = Full Player Arrow Hint (3s)
    var headerNoticeStage by remember { mutableStateOf(0) }
    var hasShownBetaNotice by rememberSaveable(mixData.title) { mutableStateOf(false) }

    val isAlbumView = mixData.subtitle.startsWith("Albüm", ignoreCase = true) || mixData.subtitle.startsWith("Album", ignoreCase = true)

    LaunchedEffect(mixData.title) {
        if (isAlbumView && !hasShownBetaNotice) {
            delay(3000)
            headerNoticeStage = 1
            delay(4000)
            headerNoticeStage = 2
            delay(3000)
            headerNoticeStage = 0
            hasShownBetaNotice = true
        }
    }

    // Smooth continuous spring-driven expansion progress (0f to 1f)
    val expandAnim = remember { Animatable(if (isHeroExpanded) 1f else 0f) }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                if (delta < 0 && expandAnim.value > 0f) {
                    val newProgress = (expandAnim.value + delta / 320f).coerceIn(0f, 1f)
                    coroutineScope.launch {
                        expandAnim.snapTo(newProgress)
                    }
                    return Offset(0f, delta)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val delta = available.y
                if (delta > 0) {
                    val newProgress = (expandAnim.value + delta / 320f).coerceIn(0f, 1f)
                    coroutineScope.launch {
                        expandAnim.snapTo(newProgress)
                    }
                    return Offset(0f, delta)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val target = if (expandAnim.value > 0.4f) 1f else 0f
                viewModel.setMixHeroExpand(target == 1f)
                expandAnim.animateTo(target, animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                return Velocity.Zero
            }
        }
    }

    LaunchedEffect(isHeroExpanded) {
        val target = if (isHeroExpanded) 1f else 0f
        if (expandAnim.targetValue != target) {
            expandAnim.animateTo(target, animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
        }
    }

    // Auto-collapse header when user scrolls the track list downwards
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress && (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) && (isHeroExpanded || expandAnim.value > 0f)) {
            viewModel.setMixHeroExpand(false)
            expandAnim.animateTo(0f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
        }
    }

    val isCoverDynamicColorEnabled by viewModel.isCoverDynamicColorEnabled.collectAsStateWithLifecycle()
    var coverPaletteColor by remember { mutableStateOf<Color?>(null) }

    LaunchedEffect(mixData.thumbnailUrl, mixData.seedTrack?.videoId, isCoverDynamicColorEnabled) {
        if (isCoverDynamicColorEnabled) {
            val thumbUrl = mixData.thumbnailUrl.ifBlank { mixData.seedTrack?.thumbnailUrl ?: "" }
            val rawModel = ArtworkUtils.getRawArtworkModel(
                context,
                thumbUrl,
                mixData.title,
                mixData.seedTrack?.videoId ?: "",
                "",
                mixData.subtitle
            )
            coverPaletteColor = if (rawModel != null) {
                com.nkapps.nkmuzik.utils.ArtworkPaletteCache.extractColor(
                    context = context,
                    model = rawModel,
                    cacheKey = "mix:${mixData.seedTrack?.videoId ?: ""}:${thumbUrl.ifBlank { mixData.title }}"
                )
            } else {
                null
            }
        } else {
            coverPaletteColor = null
        }
    }

    val defaultBg = MaterialTheme.colorScheme.background
    val animatedCoverBgColor by animateColorAsState(
        targetValue = if (isCoverDynamicColorEnabled && coverPaletteColor != null) {
            coverPaletteColor!!
        } else {
            defaultBg
        },
        animationSpec = tween(400)
    )

    val dynamicHeaderBrush = remember(isCoverDynamicColorEnabled, coverPaletteColor, animatedCoverBgColor, defaultBg) {
        if (isCoverDynamicColorEnabled && coverPaletteColor != null) {
            Brush.verticalGradient(
                colors = listOf(
                    animatedCoverBgColor.copy(alpha = 0.50f),
                    animatedCoverBgColor.copy(alpha = 0.20f),
                    defaultBg
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    defaultBg,
                    defaultBg
                )
            )
        }
    }

    val isDefaultDark = MaterialTheme.colorScheme.background == DeepNightBlue || MaterialTheme.colorScheme.background == PureBlackBackground

    SideEffect {
        val window = (context as? Activity)?.window
        if (window != null) {
            val insetsController = WindowInsetsControllerCompat(window, window.decorView)
            if (isCoverDynamicColorEnabled && coverPaletteColor != null) {
                val isLightCover = coverPaletteColor!!.luminance() > 0.45f
                insetsController.isAppearanceLightStatusBars = isLightCover
            } else {
                insetsController.isAppearanceLightStatusBars = !isDefaultDark
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(dynamicHeaderBrush)
                .statusBarsPadding()
        ) {
            // FIXED STICKY TOP CONTAINER (Nav Bar + Hero Header + Media Controls)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = tween(300))
            ) {
                // Top Navigation Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        if (isHeroExpanded || expandAnim.value > 0.5f) {
                            viewModel.setMixHeroExpand(false)
                            coroutineScope.launch {
                                expandAnim.animateTo(0f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                            }
                        } else {
                            onBack()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Geri",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { com.nkapps.nkmuzik.player.CastManager.showCastDialog(context) }) {
                            Icon(
                                imageVector = Icons.Rounded.Cast,
                                contentDescription = "Cast",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        val highlightPlayerArrow = headerNoticeStage == 2
                        IconButton(
                            onClick = { viewModel.openFullPlayer() },
                            modifier = if (highlightPlayerArrow) {
                                Modifier.background(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = CircleShape
                                )
                            } else {
                                Modifier
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = stringResource(R.string.album_player_hint_title),
                                tint = if (highlightPlayerArrow) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }

                // Continuous Drag Gesture Area for Synchronized Expansion/Collapsing
                val p = expandAnim.value.coerceIn(0f, 1f)

                // 2-Phase Animation Calculations:
                // Phase 1 (p: 0.0 -> 0.5): In-Place Scaling on Left from 110.dp to 230.dp
                val pScale = (p / 0.5f).coerceIn(0f, 1f)
                // Phase 2 (p: 0.5 -> 1.0): Horizontal Translation from Left (-1f) to Center (0f) AFTER growing
                val pTranslate = ((p - 0.5f) / 0.5f).coerceIn(0f, 1f)

                val artworkSize = lerp(110.dp, 230.dp, pScale)
                val artworkHorizontalBias = -1f + pTranslate

                val displayTitle = mixData.title
                val displaySubtitle = if (mixData.subtitle.isNotBlank()) mixData.subtitle else stringResource(R.string.mix_subtitle_format, mixData.tracks.size)

                // Artwork resolving based on inspected album/mix data
                val currentArtUrl = mixData.thumbnailUrl
                val currentArtVideoId = mixData.seedTrack?.videoId ?: ""
                val currentArtTitle = mixData.title

                AnimatedContent(
                    targetState = headerNoticeStage,
                    transitionSpec = {
                        if (targetState > initialState) {
                            (slideInHorizontally { width -> width } + fadeIn(animationSpec = tween(400)))
                                .togetherWith(slideOutHorizontally { width -> -width } + fadeOut(animationSpec = tween(400)))
                        } else {
                            (slideInHorizontally { width -> -width } + fadeIn(animationSpec = tween(400)))
                                .togetherWith(slideOutHorizontally { width -> width } + fadeOut(animationSpec = tween(400)))
                        }
                    },
                    label = "HeaderBetaAnimation"
                ) { stage ->
                    if (stage == 1) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .height(120.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = "Beta Bilgisi",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.album_notice_title),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        ),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(R.string.album_notice_desc),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 13.sp,
                                            lineHeight = 17.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else if (stage == 2) {
                        Surface(
                            onClick = { viewModel.openFullPlayer() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .height(120.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.album_player_hint_title),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        ),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(R.string.album_player_hint_desc),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 13.sp,
                                            lineHeight = 17.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = stringResource(R.string.album_player_hint_title),
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures(
                                        onDragEnd = {
                                            coroutineScope.launch {
                                                val target = if (expandAnim.value > 0.4f) 1f else 0f
                                                viewModel.setMixHeroExpand(target == 1f)
                                                expandAnim.animateTo(target, animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                                            }
                                        },
                                        onDragCancel = {
                                            coroutineScope.launch {
                                                val target = if (expandAnim.value > 0.4f) 1f else 0f
                                                viewModel.setMixHeroExpand(target == 1f)
                                                expandAnim.animateTo(target, animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                                            }
                                        },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            coroutineScope.launch {
                                                val newProgress = (expandAnim.value + dragAmount / 320f).coerceIn(0f, 1f)
                                                expandAnim.snapTo(newProgress)
                                            }
                                        }
                                    )
                                }
                        ) {
                            val totalWidth = maxWidth
                            val startX = 16.dp
                            val targetCenterX = (totalWidth - artworkSize) / 2
                            val currentX = lerp(startX, targetCenterX, pTranslate)

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Artwork & Compact Info Box Container
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(artworkSize)
                                ) {
                                    // Artwork Box shifting smoothly from startX (16.dp) to targetCenterX (Exact Screen Center!)
                                    Box(
                                        modifier = Modifier
                                            .offset(x = currentX)
                                            .size(artworkSize)
                                            .clip(RoundedCornerShape(lerp(12.dp, 16.dp, pScale)))
                                            .background(MaterialTheme.colorScheme.surfaceContainer)
                                    ) {
                                        val artModel = remember(currentArtUrl, currentArtVideoId) {
                                            ArtworkUtils.getArtworkModel(
                                                context,
                                                currentArtUrl,
                                                currentArtTitle,
                                                currentArtVideoId,
                                                cropSquare = true
                                            )
                                        }
                                        AsyncImage(
                                            model = artModel,
                                            contentDescription = mixData.title,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }

                                    // Compact View Text on the right of artwork (Fades out during Phase 1 scaling)
                                    if (pScale < 0.9f) {
                                        val compactTextAlpha = (1f - pScale).coerceIn(0f, 1f)
                                        if (compactTextAlpha > 0f) {
                                            val textStartX = currentX + artworkSize + 16.dp
                                            Column(
                                                modifier = Modifier
                                                    .offset(x = textStartX)
                                                    .padding(end = 16.dp)
                                                    .fillMaxWidth()
                                                    .height(artworkSize)
                                                    .graphicsLayer { alpha = compactTextAlpha },
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = displayTitle,
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 17.5.sp
                                                    ),
                                                    color = MaterialTheme.colorScheme.onBackground,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = displaySubtitle,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }

                                // Expanded View Centered Text (Fades in during Phase 2 translation to center)
                                if (pTranslate > 0.1f) {
                                    val centeredTextAlpha = pTranslate.coerceIn(0f, 1f)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 10.dp)
                                            .graphicsLayer { alpha = centeredTextAlpha },
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = displayTitle,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = lerp(18.sp, 21.sp, pScale)
                                            ),
                                            color = MaterialTheme.colorScheme.onBackground,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 24.dp)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = displaySubtitle,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // CONTROLS AREA: If Mix is active -> Big Player Style Controls; If Not -> SHUFFLE & PLAY
                if (isMixActive) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        val isLightTheme = !isDarkTheme
                        val activeProgressColor = if (isLightTheme) MysticGoldMat else Color.White
                        val inactiveProgressColor = if (isLightTheme) MysticGoldMat.copy(alpha = 0.20f) else Color(0xFF505050)

                        val playPauseBg = if (isDarkTheme) Color.White else Color(0xFFE0E0E0)
                        val playPauseIconTint = if (isDarkTheme) DeepNightBlue else Color.Black

                        // Progress Slider & Duration
                        val pos = currentPosition.coerceAtLeast(0L).toFloat()
                        val dur = duration.coerceAtLeast(1L).toFloat()
                        val progress = (pos / dur).coerceIn(0f, 1f)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatMs(currentPosition),
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = formatMs(duration),
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Slider(
                            value = progress,
                            onValueChange = { newFrac -> viewModel.seekTo((newFrac * dur).toLong()) },
                            thumb = {},
                            track = { sliderState ->
                                SliderDefaults.Track(
                                    sliderState = sliderState,
                                    modifier = Modifier.height(4.dp),
                                    colors = SliderDefaults.colors(
                                        activeTrackColor = activeProgressColor,
                                        inactiveTrackColor = inactiveProgressColor
                                    )
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                        )

                        // Media Control Buttons (Exact Big Player Styling for every theme)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 1. Shuffle
                            IconButton(
                                onClick = { viewModel.toggleShuffle() },
                                modifier = Modifier.size(44.dp)
                            ) {
                                val shuffleTint = if (isShuffleEnabled) MysticGoldMat else MaterialTheme.colorScheme.onSurface
                                Icon(
                                    imageVector = Icons.Default.Shuffle,
                                    contentDescription = "Karıştır",
                                    tint = shuffleTint,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            // 2. Skip Previous
                            IconButton(
                                onClick = { viewModel.skipToPrevious() },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipPrevious,
                                    contentDescription = "Önceki",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(34.dp)
                                )
                            }

                            // 3. Play / Pause (Big Player Circular Filled Button Style)
                            FilledIconButton(
                                onClick = { viewModel.togglePlayPause() },
                                modifier = Modifier.size(56.dp),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = playPauseBg,
                                    contentColor = playPauseIconTint
                                )
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Duraklat" else "Oynat",
                                    modifier = Modifier.size(36.dp),
                                    tint = playPauseIconTint
                                )
                            }

                            // 4. Skip Next
                            IconButton(
                                onClick = { viewModel.skipToNext() },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = "Sonraki",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(34.dp)
                                )
                            }

                            // 5. Repeat Mode
                            IconButton(
                                onClick = { viewModel.toggleRepeat() },
                                modifier = Modifier.size(44.dp)
                            ) {
                                val (repeatIcon, repeatTint) = when (repeatMode) {
                                    androidx.media3.common.Player.REPEAT_MODE_ONE -> Icons.Default.RepeatOne to MysticGoldMat
                                    androidx.media3.common.Player.REPEAT_MODE_ALL -> Icons.Default.Repeat to MysticGoldMat
                                    else -> Icons.Default.Repeat to MaterialTheme.colorScheme.onSurface
                                }
                                Icon(
                                    imageVector = repeatIcon,
                                    contentDescription = "Tekrar Et",
                                    tint = repeatTint,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                } else {
                    // Not Active: Standard SHUFFLE & PLAY Buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                viewModel.playStreamQueue(mixData.tracks.shuffled(), 0, isFromMix = true)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shuffle,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_shuffle).uppercase(),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            )
                        }

                        Button(
                            onClick = {
                                viewModel.playStreamQueue(mixData.tracks, 0, isFromMix = true)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.onBackground,
                                contentColor = MaterialTheme.colorScheme.background
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_play).uppercase(),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }

            // INDEPENDENT SCROLLABLE TRACK LIST (Underneath Sticky Header)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .nestedScroll(nestedScrollConnection),
                contentPadding = PaddingValues(bottom = 90.dp)
            ) {
                itemsIndexed(mixData.tracks, key = { index, track -> "mix_detail_${index}_${track.videoId}" }) { index, track ->
                    val isCurrentTrack = currentPlayingTrack?.videoId == track.videoId
                    MixTrackRowItem(
                        track = track,
                        isCurrentTrack = isCurrentTrack,
                        onClick = {
                            viewModel.playStreamQueue(mixData.tracks, index, isFromMix = true)
                        },
                        onTrackOptions = {
                            activeTrackForSheet = track
                        }
                    )
                }
            }

            activeTrackForSheet?.let { track ->
                com.nkapps.nkmuzik.ui.search.MediaActionBottomSheet(
                    track = track,
                    viewModel = viewModel,
                    enableDownloads = enableOnlineFeatures,
                    onDismiss = { activeTrackForSheet = null },
                    onPlayStream = { viewModel.onPlayStreamClicked(track) },
                    onDownload = { viewModel.onDownloadClicked(track) },
                    onAddToPlaylist = { trackToAddToPlaylist = track },
                    onNavigateToCategoryDetail = { artistName ->
                        viewModel.closeMixDetail()
                        onNavigateToCategoryDetail?.invoke(artistName)
                    }
                )
            }

            trackToAddToPlaylist?.let { track ->
                com.nkapps.nkmuzik.ui.library.AddToPlaylistDialog(
                    playlists = dbPlaylists,
                    onSelectPlaylist = { playlist ->
                        viewModel.addTrackToPlaylist(playlist.id, track)
                    },
                    onCreateNewPlaylist = { name ->
                        viewModel.createPlaylist(name)
                    },
                    onDismiss = { trackToAddToPlaylist = null }
                )
            }
        }
    }
}

@Composable
private fun MixTrackRowItem(
    track: OnlineSearchResultDto,
    isCurrentTrack: Boolean,
    onClick: () -> Unit,
    onTrackOptions: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val rowBg = if (isCurrentTrack) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(rowBg)
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
            ) {
                val artModel = ArtworkUtils.getArtworkModel(
                    context,
                    track.thumbnailUrl,
                    track.title,
                    track.videoId,
                    track.durationString,
                    track.uploaderName,
                    cropSquare = true
                )
                AsyncImage(
                    model = artModel,
                    contentDescription = track.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Title and Artist
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isCurrentTrack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Oynatılıyor",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(16.dp)
                                .padding(end = 4.dp)
                        )
                    }
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (isCurrentTrack) FontWeight.ExtraBold else FontWeight.Bold,
                            fontSize = 14.5.sp
                        ),
                        color = if (isCurrentTrack) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                val detailText = if (track.durationString.isNotBlank()) {
                    "${track.uploaderName} • ${track.durationString}"
                } else {
                    track.uploaderName
                }
                Text(
                    text = detailText,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = if (isCurrentTrack) MaterialTheme.colorScheme.primary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(4.dp))

        // More options
        IconButton(
            onClick = { onTrackOptions?.invoke() },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "Seçenekler",
                tint = if (isCurrentTrack) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
