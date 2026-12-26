package com.nkapps.nkmuzik.ui.home

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.graphics.drawable.BitmapDrawable
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.graphics.Brush
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.luminance
import androidx.core.view.WindowInsetsControllerCompat
import com.nkapps.nkmuzik.ui.theme.DeepNightBlue
import com.nkapps.nkmuzik.ui.theme.PureBlackBackground
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import com.nkapps.nkmuzik.ui.common.ShortHandleSearchIcon
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.nkapps.nkmuzik.utils.ArtworkUtils
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import com.nkapps.nkmuzik.R
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.downloader.DownloadStatus
import com.nkapps.nkmuzik.ui.home.components.AlbumCard
import com.nkapps.nkmuzik.ui.home.components.AlbumGroup
import com.nkapps.nkmuzik.ui.home.components.ArtistCard
import com.nkapps.nkmuzik.ui.home.components.ArtistGroup
import com.nkapps.nkmuzik.ui.home.components.FolderCard
import com.nkapps.nkmuzik.ui.home.components.FolderGroup
import com.nkapps.nkmuzik.ui.home.components.GreatestHitCard
import com.nkapps.nkmuzik.ui.home.components.GreatestHitsSection
import com.nkapps.nkmuzik.ui.home.components.GroupDetailHeader
import com.nkapps.nkmuzik.ui.home.components.HomeCard
import com.nkapps.nkmuzik.ui.home.components.HomeScreenEmptyState
import com.nkapps.nkmuzik.ui.home.components.LocalTrackGridCard
import com.nkapps.nkmuzik.ui.home.components.LocalTrackItemCard
import com.nkapps.nkmuzik.ui.home.components.MultiSelectionActionBar
import com.nkapps.nkmuzik.ui.home.components.OnlineSearchLiveCard
import com.nkapps.nkmuzik.ui.home.components.PlaylistSummaryCard
import com.nkapps.nkmuzik.ui.home.components.SortAndFilterBar
import com.nkapps.nkmuzik.ui.home.components.TrackCard
import com.nkapps.nkmuzik.ui.home.components.TrackFilterOption
import com.nkapps.nkmuzik.ui.home.components.TrackSortOption
import com.nkapps.nkmuzik.ui.home.components.getFolderName
import com.nkapps.nkmuzik.ui.home.components.getFolderNameForDto
import com.nkapps.nkmuzik.ui.library.AddToPlaylistDialog
import com.nkapps.nkmuzik.ui.search.MediaActionBottomSheet
import com.nkapps.nkmuzik.ui.search.MixDetailData
import com.nkapps.nkmuzik.ui.search.SearchUiState
import com.nkapps.nkmuzik.ui.search.SearchViewModel
import com.nkapps.nkmuzik.ui.search.matchesSearchQuery
import com.nkapps.nkmuzik.utils.ShareUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MostPlayedCard(
    track: OnlineSearchResultDto,
    viewModel: SearchViewModel,
    onClick: () -> Unit,
    onArtistClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val showTitleSheen by viewModel.showTitleSheen.collectAsState()
    val cardBg = if (showTitleSheen) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent

    Column(
        modifier = Modifier.width(110.dp)
    ) {
        Box(
            modifier = Modifier
                .size(110.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(cardBg)
                .clickable(onClick = onClick)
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
            if (artModel != null) {
                AsyncImage(
                    model = artModel,
                    contentDescription = track.title,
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
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = track.title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clickable(onClick = onClick)
        )
        Text(
            text = track.uploaderName,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.sp,
                textDecoration = if (onArtistClick != null) TextDecoration.Underline else TextDecoration.None
            ),
            color = if (onArtistClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clickable {
                if (onArtistClick != null) onArtistClick() else onClick()
            }
        )
    }
}

@Composable
fun MixSectionCard(
    section: com.nkapps.nkmuzik.ui.search.YouTubeMixSection,
    viewModel: SearchViewModel,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val cardBg = MaterialTheme.colorScheme.surfaceContainer
    val displayArt = section.thumbnailUrl.ifBlank {
        section.tracks.firstOrNull { it.thumbnailUrl.isNotBlank() }?.thumbnailUrl ?: ""
    }

    Column(
        modifier = Modifier
            .width(120.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(cardBg)
        ) {
            val artModel = ArtworkUtils.getArtworkModel(
                context,
                displayArt,
                section.title,
                section.seedTrack?.videoId ?: section.tracks.firstOrNull { ArtworkUtils.isYouTubeVideoId(it.videoId) }?.videoId ?: "",
                section.seedTrack?.durationString ?: "",
                section.subtitle,
                cropSquare = true
            )
            if (artModel != null) {
                AsyncImage(
                    model = artModel,
                    contentDescription = section.title,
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
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = section.title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = section.subtitle,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ArtistMixCard(
    mix: com.nkapps.nkmuzik.ui.search.ArtistMixItem,
    viewModel: SearchViewModel,
    onClick: () -> Unit,
    onPlay: () -> Unit
) {
    val context = LocalContext.current
    val cardBg = MaterialTheme.colorScheme.surfaceContainer
    val isFavorite = viewModel.isFavorite(mix.seedTrack)

    Card(
        modifier = Modifier
            .width(195.dp)
            .height(110.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg)
    ) {
        Row(
            modifier = Modifier.fillMaxSize()
        ) {
            // Sol Taraf: Kapak Görseli (dikey büyüklük diğer mikslerle aynı: 110.dp)
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(0.42f)
                    .clip(RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                val displayArt = mix.thumbnailUrl.ifBlank {
                    mix.tracks.firstOrNull { it.thumbnailUrl.isNotBlank() }?.thumbnailUrl ?: ""
                }
                val artModel = ArtworkUtils.getArtworkModel(
                    context,
                    displayArt,
                    mix.title,
                    mix.seedTrack.videoId,
                    mix.seedTrack.durationString,
                    mix.artistName,
                    cropSquare = true
                )
                if (artModel != null) {
                    AsyncImage(
                        model = artModel,
                        contentDescription = mix.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            // Sağ Taraf: Üstte Sanatçı Mix Adı (daha büyük), Altta Beğen ve Oynat İkonları
            Column(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight()
                    .padding(8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Üst Alan: Sanatçı Mix Adı (Büyük ve Belirgin)
                Text(
                    text = mix.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        lineHeight = 18.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Alt Alan: Beğen (Kalp) ve Oynat İkon Butonları (Dairesel dolgu yok, aralarında 10.dp boşluk var)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.toggleFavorite(mix.seedTrack) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Beğen",
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    IconButton(
                        onClick = onPlay,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Oynat",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: SearchViewModel,
    onNavigateToCategoryDetail: ((String) -> Unit)? = null,
    onNavigateToExploreCategories: (() -> Unit)? = null,
    onNavigateToSettings: (() -> Unit)? = null,
    isLibraryMode: Boolean = false
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val localTracks by viewModel.localTracks.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val playCounts by viewModel.playCounts.collectAsState()
    val toastMessage by viewModel.toastMessage.collectAsState()
    val selectedTrack by viewModel.selectedTrack.collectAsState()
    var trackToAddToPlaylist by remember { mutableStateOf<OnlineSearchResultDto?>(null) }
    val dbPlaylists by viewModel.dbPlaylists.collectAsState()
    val enableOnlineFeatures by viewModel.enableOnlineFeatures.collectAsState()
    val greatestHitsSections by viewModel.greatestHitsSections.collectAsState()
    val isProOnboardingCompleted by viewModel.isProOnboardingCompleted.collectAsState()
    val usageMode by viewModel.usageMode.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val showTitleSheen by viewModel.showTitleSheen.collectAsState()
    var showComingSoonDialog by remember { mutableStateOf(false) }

    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearToastMessage()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.loadLocalTracks()
    }

    // Most played tracks for Offline section
    val mostPlayedTracks = remember(localTracks, playCounts) {
        val localOnlyCombined = localTracks.map { localTrack ->
            OnlineSearchResultDto(
                videoId = localTrack.id.toString(),
                title = localTrack.title,
                uploaderName = localTrack.artist,
                durationString = localTrack.duration,
                thumbnailUrl = localTrack.artworkUri ?: "",
                url = localTrack.uri
            )
        }.distinctBy { it.videoId }

        val sorted = localOnlyCombined
            .map { track -> track to viewModel.getPlayCount(track.videoId) }
            .sortedByDescending { it.second }
            .map { it.first }

        if (sorted.isEmpty()) localOnlyCombined.take(10) else sorted.take(15)
    }

    val recentTracks by viewModel.recentTracks.collectAsState()

    val isCoverDynamicColorEnabled by viewModel.isCoverDynamicColorEnabled.collectAsState()
    val currentPlayingTrack by viewModel.currentPlayingTrack.collectAsState()
    var homeCoverPaletteColor by remember { mutableStateOf<Color?>(null) }

    val activeHomeCoverTrack = remember(currentPlayingTrack, recentTracks) {
        currentPlayingTrack ?: recentTracks.firstOrNull()
    }

    LaunchedEffect(activeHomeCoverTrack, isCoverDynamicColorEnabled) {
        if (isCoverDynamicColorEnabled && activeHomeCoverTrack != null) {
            val thumbUrl = activeHomeCoverTrack.thumbnailUrl
            val rawModel = ArtworkUtils.getRawArtworkModel(
                context,
                thumbUrl,
                activeHomeCoverTrack.title,
                activeHomeCoverTrack.videoId,
                activeHomeCoverTrack.durationString,
                activeHomeCoverTrack.uploaderName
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
                                val swatch = palette.darkVibrantSwatch ?: palette.dominantSwatch ?: palette.mutedSwatch
                                val intColor = swatch?.rgb ?: palette.getDarkVibrantColor(palette.getDominantColor(0))
                                if (intColor != 0) {
                                    homeCoverPaletteColor = Color(intColor)
                                } else {
                                    homeCoverPaletteColor = null
                                }
                            } else {
                                homeCoverPaletteColor = null
                            }
                        } else {
                            homeCoverPaletteColor = null
                        }
                    } catch (_: Exception) {
                        homeCoverPaletteColor = null
                    }
                }
            } else {
                homeCoverPaletteColor = null
            }
        } else {
            homeCoverPaletteColor = null
        }
    }

    val defaultBg = MaterialTheme.colorScheme.background
    val animatedHomeCoverColor by animateColorAsState(
        targetValue = if (isCoverDynamicColorEnabled && homeCoverPaletteColor != null) {
            homeCoverPaletteColor!!
        } else {
            defaultBg
        },
        animationSpec = androidx.compose.animation.core.tween(400)
    )

    val dynamicHomeHeaderBrush = remember(isCoverDynamicColorEnabled, homeCoverPaletteColor, animatedHomeCoverColor, defaultBg) {
        if (isCoverDynamicColorEnabled && homeCoverPaletteColor != null) {
            Brush.verticalGradient(
                colors = listOf(
                    animatedHomeCoverColor.copy(alpha = 0.45f),
                    animatedHomeCoverColor.copy(alpha = 0.15f),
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
            if (isCoverDynamicColorEnabled && homeCoverPaletteColor != null) {
                val isLightCover = homeCoverPaletteColor!!.luminance() > 0.45f
                insetsController.isAppearanceLightStatusBars = isLightCover
            } else {
                insetsController.isAppearanceLightStatusBars = !isDefaultDark
            }
        }
    }

    val selectedMood by viewModel.selectedMood.collectAsState()
    val moodContentSections by viewModel.moodContentSections.collectAsState()
    val moodAlbums by viewModel.moodAlbums.collectAsState()
    val isLoadingMoodContent by viewModel.isLoadingMoodContent.collectAsState()
    var expandedMoodSections by remember { mutableStateOf(setOf<String>()) }

    val moodList = listOf("Tümü", "Enerjik", "Keyifli", "Rahatlama", "Parti", "Hüzünlü", "Antrenman")

    val seedMixSectionsState by viewModel.seedMixSections.collectAsState()
    val radioMixSectionsState by viewModel.radioMixSections.collectAsState()

    val proOnboardingTimestamp by viewModel.proOnboardingTimestamp.collectAsState()
    val onlineTrackPlayCount by viewModel.onlineTrackPlayCount.collectAsState()

    // 3-Phase Progressive Evolution Online Quick Picks (Excluding Local MP3s)
    val quickPicks = remember(
        recentTracks,
        favorites,
        playCounts,
        seedMixSectionsState,
        radioMixSectionsState,
        proOnboardingTimestamp,
        onlineTrackPlayCount
    ) {
        // 1. Filter ONLY online tracks from listening history & favorites (Strictly exclude local MP3s)
        val onlineHistoryCandidates = (recentTracks + favorites)
            .distinctBy { it.videoId }
            .filter { track ->
                ArtworkUtils.isYouTubeVideoId(track.videoId) &&
                !track.url.startsWith("content://") &&
                !track.url.startsWith("file://") &&
                !track.url.startsWith("/")
            }
            .map { track -> track to viewModel.getPlayCount(track.videoId) }
            .sortedByDescending { it.second }
            .map { it.first }

        // 2. Interleave tracks from selected onboarding artists & mix sections
        val availableSections = if (seedMixSectionsState.isNotEmpty()) seedMixSectionsState else radioMixSectionsState
        val sectionTracksList = availableSections.map { section ->
            section.tracks.filter { track ->
                ArtworkUtils.isYouTubeVideoId(track.videoId) &&
                !track.title.endsWith("Mix", ignoreCase = true) &&
                !track.title.endsWith("Hitleri", ignoreCase = true)
            }
        }

        val interleavedOnboardingTracks = mutableListOf<OnlineSearchResultDto>()
        val maxTracks = sectionTracksList.maxOfOrNull { it.size } ?: 0

        for (i in 0 until maxTracks) {
            for (sectionTracks in sectionTracksList) {
                if (i < sectionTracks.size) {
                    interleavedOnboardingTracks.add(sectionTracks[i])
                }
            }
        }

        val cleanOnboardingPool = interleavedOnboardingTracks.distinctBy { it.videoId }

        // 3. Determine Evolution Phase based on onboarding timestamp and online play count
        val elapsedMillis = System.currentTimeMillis() - proOnboardingTimestamp
        val isPhase1 = elapsedMillis < 24 * 3600_000L && onlineTrackPlayCount < 15L
        val isPhase2 = !isPhase1 && (elapsedMillis < 3 * 24 * 3600_000L || onlineTrackPlayCount < 50L)

        val result = mutableListOf<OnlineSearchResultDto>()

        if (isPhase1) {
            // Phase 1 (%100 Selected Artists)
            result.addAll(cleanOnboardingPool.take(8))
            if (result.size < 8) {
                val remaining = 8 - result.size
                result.addAll(onlineHistoryCandidates.filter { cand -> result.none { it.videoId == cand.videoId } }.take(remaining))
            }
        } else if (isPhase2) {
            // Phase 2 (%70 Selected Artists / %30 Online History)
            val onboardingTake = cleanOnboardingPool.take(5)
            val historyTake = onlineHistoryCandidates.filter { cand -> onboardingTake.none { it.videoId == cand.videoId } }.take(3)

            var oIdx = 0
            var hIdx = 0
            while (result.size < 8 && (oIdx < onboardingTake.size || hIdx < historyTake.size)) {
                if (oIdx < onboardingTake.size && (result.size % 3 != 2 || hIdx >= historyTake.size)) {
                    result.add(onboardingTake[oIdx++])
                } else if (hIdx < historyTake.size) {
                    result.add(historyTake[hIdx++])
                }
            }

            if (result.size < 8) {
                val remaining = cleanOnboardingPool.filter { cand -> result.none { it.videoId == cand.videoId } }
                result.addAll(remaining.take(8 - result.size))
            }
        } else {
            // Phase 3 (%50-%50 Interleaved Hybrid)
            var oIdx = 0
            var hIdx = 0
            val onboardingList = cleanOnboardingPool.toList()
            val historyList = onlineHistoryCandidates.filter { cand -> onboardingList.none { it.videoId == cand.videoId } }

            while (result.size < 8 && (oIdx < onboardingList.size || hIdx < historyList.size)) {
                if (oIdx < onboardingList.size && (result.size % 2 == 0 || hIdx >= historyList.size)) {
                    result.add(onboardingList[oIdx++])
                } else if (hIdx < historyList.size) {
                    result.add(historyList[hIdx++])
                }
            }

            if (result.size < 8) {
                val remaining = cleanOnboardingPool.filter { cand -> result.none { it.videoId == cand.videoId } }
                result.addAll(remaining.take(8 - result.size))
            }
        }

        if (result.isEmpty()) {
            cleanOnboardingPool.take(8)
        } else {
            result.distinctBy { it.videoId }.take(8)
        }
    }

    val isNetworkAvailable by viewModel.isNetworkAvailable.collectAsState()
    val seedMixSections by viewModel.seedMixSections.collectAsState()
    val radioMixSections by viewModel.radioMixSections.collectAsState()
    val artistMixSections by viewModel.artistMixSections.collectAsState()
    val selectedMixDetail by viewModel.selectedMixDetail.collectAsState()
    val isLoadingProHomeContent by viewModel.isLoadingProHomeContent.collectAsState()

    // Top online track for seed selection (calculated from recent played online tracks + favorites)
    val topOnlineTrack = remember(recentTracks, favorites, playCounts) {
        val onlineCandidates = (recentTracks + favorites).distinctBy { it.videoId }.filter {
            it.url.startsWith("http://") || it.url.startsWith("https://") || (!it.url.startsWith("content://") && !it.url.startsWith("file://") && !it.url.startsWith("/"))
        }
        onlineCandidates
            .map { track -> track to viewModel.getPlayCount(track.videoId) }
            .sortedByDescending { it.second }
            .map { it.first }
            .firstOrNull()
    }

    LaunchedEffect(usageMode, topOnlineTrack) {
        if (usageMode == com.nkapps.nkmuzik.data.preferences.AppUsageMode.PRO) {
            viewModel.loadProHomeContent(topOnlineTrack)
        }
    }

    BackHandler(enabled = selectedMixDetail != null) {
        viewModel.closeMixDetail()
    }
    val coroutineScope = rememberCoroutineScope()

    if (selectedMixDetail != null) {
        com.nkapps.nkmuzik.ui.home.components.MixDetailScreen(
            mixData = selectedMixDetail!!,
            viewModel = viewModel,
            onBack = { viewModel.closeMixDetail() },
            onNavigateToCategoryDetail = onNavigateToCategoryDetail
        )
    } else {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {
                        viewModel.dismissSuggestions()
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    })
                },
            color = MaterialTheme.colorScheme.background
        ) {
            val isHomeLoading = isLoadingProHomeContent || isLoadingMoodContent

            val playTrackOrShowOfflineNotice: (() -> Unit) -> Unit = { action ->
                if (!isNetworkAvailable) {
                    Toast.makeText(context, "İnternet Bağlantısı Yok", Toast.LENGTH_SHORT).show()
                } else {
                    action()
                }
            }

            var expandedHomeSections by remember { mutableStateOf(setOf("Hızlı Başlat", "Yerel En Çok Dinlenenler", "Tüm Zamanların En Büyük Hitleri", "Sanatçı Mix'leri", "Şarkı Mix'leri", "Sanatçı Radyoları", "Keşfet")) }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(dynamicHomeHeaderBrush)
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp)
            ) {
                    AnimatedVisibility(
                        visible = isHomeLoading
                    ) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp)
                                .padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    }

                    if (!isHomeLoading) {
                        Spacer(modifier = Modifier.height(2.5.dp))
                    }

                    // Offline Info Banner Card (When Internet Connection is Unavailable)
                    AnimatedVisibility(visible = !isNetworkAvailable) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "İnternet Yok",
                                            tint = MaterialTheme.colorScheme.errorContainer,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = stringResource(R.string.no_internet_connection),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }

                    // Top Mood Filter Chips
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        items(moodList) { mood ->
                            val isSelected = selectedMood == mood
                            val moodLabel = when (mood) {
                                "Enerjik" -> stringResource(R.string.mood_energetic)
                                "Keyifli" -> stringResource(R.string.mood_upbeat)
                                "Rahatlama" -> stringResource(R.string.mood_relaxing)
                                "Parti" -> stringResource(R.string.mood_party)
                                "Hüzünlü" -> stringResource(R.string.mood_sad)
                                "Antrenman" -> stringResource(R.string.mood_workout)
                                else -> stringResource(R.string.section_all)
                            }
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    viewModel.selectMood(mood)
                                },
                                label = {
                                    Text(
                                        text = moodLabel,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.onBackground,
                                    selectedLabelColor = MaterialTheme.colorScheme.background,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                shape = RoundedCornerShape(20.dp),
                                border = null
                            )
                        }
                    }

                    val isAllMood = selectedMood == "Tümü" || selectedMood.isBlank()

                    if (isAllMood) {
                        // 1. Section: Hızlı Başlat (3-row Carousel)
                        if (quickPicks.isNotEmpty()) {
                            val isQuickStartExpanded = expandedHomeSections.contains("Hızlı Başlat")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 12.dp, top = 4.dp, bottom = 6.dp)
                                    .clickable {
                                        expandedHomeSections = if (isQuickStartExpanded) expandedHomeSections - "Hızlı Başlat" else expandedHomeSections + "Hızlı Başlat"
                                    },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.quick_start),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Icon(
                                    imageVector = if (isQuickStartExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = if (isQuickStartExpanded) "Daralt" else "Genişlet",
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(26.dp)
                                )
                            }

                            AnimatedVisibility(
                                visible = isQuickStartExpanded,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                val quickPickChunks = remember(quickPicks) { quickPicks.chunked(3) }

                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    itemsIndexed(quickPickChunks, key = { chunkIdx, _ -> "qp_chunk_$chunkIdx" }) { _, chunk ->
                                        Column(
                                            modifier = Modifier.width(270.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            chunk.forEach { track ->
                                                Surface(
                                                    onClick = {
                                                        playTrackOrShowOfflineNotice {
                                                            val trackIdx = quickPicks.indexOf(track)
                                                            if (trackIdx >= 0) {
                                                                viewModel.playMixTrackAndOpenFullPlayer(quickPicks, trackIdx)
                                                            }
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = Color.Transparent,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(58.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(46.dp)
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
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
                                                            if (artModel != null) {
                                                                AsyncImage(
                                                                    model = artModel,
                                                                    contentDescription = track.title,
                                                                    modifier = Modifier.fillMaxSize(),
                                                                    contentScale = ContentScale.Crop
                                                                )
                                                            } else {
                                                                Icon(
                                                                    imageVector = Icons.Default.MusicNote,
                                                                    contentDescription = null,
                                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    modifier = Modifier
                                                                        .size(24.dp)
                                                                        .align(Alignment.Center)
                                                                )
                                                            }
                                                        }

                                                        Spacer(modifier = Modifier.width(10.dp))

                                                        Column(
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Text(
                                                                text = track.title,
                                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontSize = 13.5.sp
                                                                ),
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )

                                                            Text(
                                                                text = track.uploaderName,
                                                                style = MaterialTheme.typography.bodySmall.copy(
                                                                    fontSize = 11.5.sp
                                                                ),
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }

                                                        IconButton(
                                                            onClick = { viewModel.selectTrack(track) },
                                                            modifier = Modifier.size(32.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.MoreVert,
                                                                contentDescription = "Seçenekler",
                                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                thickness = 1.dp
                            )
                        }

                        // 2. Section: Yerel En Çok Dinlenenler
                        if (mostPlayedTracks.isNotEmpty()) {
                            val isLocalMostPlayedExpanded = expandedHomeSections.contains("Yerel En Çok Dinlenenler")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 12.dp, top = 4.dp, bottom = 6.dp)
                                    .clickable {
                                        expandedHomeSections = if (isLocalMostPlayedExpanded) expandedHomeSections - "Yerel En Çok Dinlenenler" else expandedHomeSections + "Yerel En Çok Dinlenenler"
                                    },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.local_most_played),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Icon(
                                    imageVector = if (isLocalMostPlayedExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = if (isLocalMostPlayedExpanded) "Daralt" else "Genişlet",
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(26.dp)
                                )
                            }

                            AnimatedVisibility(
                                visible = isLocalMostPlayedExpanded,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(mostPlayedTracks, key = { it.videoId }) { track ->
                                        MostPlayedCard(
                                            track = track,
                                            viewModel = viewModel,
                                            onClick = {
                                                viewModel.playStreamQueue(mostPlayedTracks, mostPlayedTracks.indexOf(track))
                                            }
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                thickness = 1.dp
                            )
                        }

                        // 3. Pro Mode Dynamic Sections (Tüm Zamanların En Büyük Hitleri, Sanatçı Mix'leri, Şarkı Mix'leri, Sanatçı Radyoları)
                        if (usageMode == com.nkapps.nkmuzik.data.preferences.AppUsageMode.PRO) {
                            // Section: Tüm zamanların en büyük hitleri
                            if (greatestHitsSections.isNotEmpty()) {
                                GreatestHitsSection(viewModel = viewModel, sections = greatestHitsSections)
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                    thickness = 1.dp
                                )
                            }

                            if (isLoadingProHomeContent && seedMixSections.isEmpty() && radioMixSections.isEmpty() && artistMixSections.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp),
                                        strokeWidth = 2.5.dp
                                    )
                                }
                            }

                            // Section 2: Size Özel Sanatçı Mix'leri (16:9 Oranlı Yatay Kartlar)
                            if (artistMixSections.isNotEmpty()) {
                                val isArtistMixesExpanded = expandedHomeSections.contains("Sanatçı Mix'leri")
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 12.dp, top = 4.dp, bottom = 6.dp)
                                        .clickable {
                                            expandedHomeSections = if (isArtistMixesExpanded) expandedHomeSections - "Sanatçı Mix'leri" else expandedHomeSections + "Sanatçı Mix'leri"
                                        },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.artist_mixes_title),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Icon(
                                        imageVector = if (isArtistMixesExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = if (isArtistMixesExpanded) "Daralt" else "Genişlet",
                                        tint = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }

                                AnimatedVisibility(
                                    visible = isArtistMixesExpanded,
                                    enter = fadeIn() + expandVertically(),
                                    exit = fadeOut() + shrinkVertically()
                                ) {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        itemsIndexed(artistMixSections, key = { index, item -> "artist_mix_${index}_${item.id}" }) { _, mix ->
                                            ArtistMixCard(
                                                mix = mix,
                                                viewModel = viewModel,
                                                onClick = {
                                                    viewModel.openMixDetail(
                                                        com.nkapps.nkmuzik.ui.search.MixDetailData(
                                                            title = mix.title,
                                                            subtitle = "${mix.artistName} Miksi",
                                                            thumbnailUrl = mix.thumbnailUrl,
                                                            seedTrack = mix.seedTrack,
                                                            tracks = mix.tracks
                                                        )
                                                    )
                                                },
                                                onPlay = {
                                                    val detail = com.nkapps.nkmuzik.ui.search.MixDetailData(
                                                        title = mix.title,
                                                        subtitle = "${mix.artistName} Miksi",
                                                        thumbnailUrl = mix.thumbnailUrl,
                                                        seedTrack = mix.seedTrack,
                                                        tracks = mix.tracks
                                                    )
                                                    viewModel.playMixQueue(detail, 0)
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            // Section 3: Sana Özel Şarkı Mix'leri (Son Dinlenen 10 Şarkı/Sanatçı Miksi)
                            if (seedMixSections.isNotEmpty()) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                    thickness = 1.dp
                                )
                                val isSeedMixesExpanded = expandedHomeSections.contains("Şarkı Mix'leri")
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 12.dp, top = 4.dp, bottom = 6.dp)
                                        .clickable {
                                            expandedHomeSections = if (isSeedMixesExpanded) expandedHomeSections - "Şarkı Mix'leri" else expandedHomeSections + "Şarkı Mix'leri"
                                        },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.seed_mixes_title),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Icon(
                                        imageVector = if (isSeedMixesExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = if (isSeedMixesExpanded) "Daralt" else "Genişlet",
                                        tint = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }

                                AnimatedVisibility(
                                    visible = isSeedMixesExpanded,
                                    enter = fadeIn() + expandVertically(),
                                    exit = fadeOut() + shrinkVertically()
                                ) {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        itemsIndexed(seedMixSections, key = { index, item -> "seed_sec_${index}_${item.id}" }) { _, section ->
                                            MixSectionCard(
                                                section = section,
                                                viewModel = viewModel,
                                                onClick = {
                                                    viewModel.openMixDetail(
                                                        com.nkapps.nkmuzik.ui.search.MixDetailData(
                                                            title = section.title,
                                                            subtitle = section.subtitle,
                                                            thumbnailUrl = section.thumbnailUrl.ifBlank { section.tracks.firstOrNull()?.thumbnailUrl ?: "" },
                                                            seedTrack = section.seedTrack ?: section.tracks.firstOrNull(),
                                                            tracks = section.tracks
                                                        )
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            // Section 4: Sanatçı Radyoları ve Keşfet Miksleri (Farklı Radyo ve İçerikler)
                            if (radioMixSections.isNotEmpty()) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                    thickness = 1.dp
                                )
                                val isRadioMixesExpanded = expandedHomeSections.contains("Sanatçı Radyoları")
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 12.dp, top = 4.dp, bottom = 6.dp)
                                        .clickable {
                                            expandedHomeSections = if (isRadioMixesExpanded) expandedHomeSections - "Sanatçı Radyoları" else expandedHomeSections + "Sanatçı Radyoları"
                                        },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.radio_mixes_title),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Icon(
                                        imageVector = if (isRadioMixesExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = if (isRadioMixesExpanded) "Daralt" else "Genişlet",
                                        tint = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }

                                AnimatedVisibility(
                                    visible = isRadioMixesExpanded,
                                    enter = fadeIn() + expandVertically(),
                                    exit = fadeOut() + shrinkVertically()
                                ) {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        itemsIndexed(radioMixSections, key = { index, item -> "radio_sec_${index}_${item.id}" }) { _, section ->
                                            MixSectionCard(
                                                section = section,
                                                viewModel = viewModel,
                                                onClick = {
                                                    viewModel.openMixDetail(
                                                        com.nkapps.nkmuzik.ui.search.MixDetailData(
                                                            title = section.title,
                                                            subtitle = section.subtitle,
                                                            thumbnailUrl = section.thumbnailUrl.ifBlank { section.tracks.firstOrNull()?.thumbnailUrl ?: "" },
                                                            seedTrack = section.seedTrack ?: section.tracks.firstOrNull(),
                                                            tracks = section.tracks
                                                        )
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 4. Section: Keşfet
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            thickness = 1.dp
                        )
                        val isExploreExpanded = expandedHomeSections.contains("Keşfet")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 12.dp, top = 4.dp, bottom = 6.dp)
                                .clickable {
                                    expandedHomeSections = if (isExploreExpanded) expandedHomeSections - "Keşfet" else expandedHomeSections + "Keşfet"
                                },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.explore_title),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                ),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Icon(
                                imageVector = if (isExploreExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (isExploreExpanded) "Daralt" else "Genişlet",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        AnimatedVisibility(
                            visible = isExploreExpanded,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // 1. Yeni çıkanlar
                                Card(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(98.dp)
                                        .clickable {
                                            showComingSoonDialog = true
                                        },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 11.dp, vertical = 9.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Album,
                                                    contentDescription = "Yeni Çıkanlar",
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth(),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            Text(
                                                text = stringResource(R.string.explore_new_releases),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.5.sp,
                                                    lineHeight = 16.sp
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                // 2. Listeler
                                Card(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(98.dp)
                                        .clickable {
                                            showComingSoonDialog = true
                                        },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 11.dp, vertical = 9.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                                                    contentDescription = "Listeler",
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth(),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            Text(
                                                text = stringResource(R.string.explore_charts),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.5.sp,
                                                    lineHeight = 16.sp
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                // 3. Ruh halleri ve türler
                                Card(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(98.dp)
                                        .clickable {
                                            onNavigateToExploreCategories?.invoke()
                                        },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 11.dp, vertical = 9.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.MusicNote,
                                                    contentDescription = "Ruh halleri ve türler",
                                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth(),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            Text(
                                                text = stringResource(R.string.explore_moods_and_genres),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.5.sp,
                                                    lineHeight = 16.sp
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Mood Specific Sections (Enerjik, Keyifli, Rahatlama, Parti, Hüzünlü, Antrenman)
                        if (isLoadingMoodContent) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp),
                                    strokeWidth = 3.dp
                                )
                            }
                        } else if (moodContentSections.isNotEmpty()) {
                            // Section 1: Mood Şarkıları
                            val allMoodTracks = remember(moodContentSections) {
                                moodContentSections.flatMap { it.tracks }.distinctBy { it.videoId }
                            }

                            if (allMoodTracks.isNotEmpty()) {
                                val isEnglish = com.nkapps.nkmuzik.utils.LanguageManager.getLanguage() == "en"
                                val localizedMoodName = when (selectedMood) {
                                    "Enerjik" -> if (isEnglish) "Energetic" else "Enerjik"
                                    "Keyifli" -> if (isEnglish) "Upbeat" else "Keyifli"
                                    "Rahatlama" -> if (isEnglish) "Relaxing" else "Rahatlama"
                                    "Parti" -> if (isEnglish) "Party" else "Parti"
                                    "Hüzünlü" -> if (isEnglish) "Sad" else "Hüzünlü"
                                    "Antrenman" -> if (isEnglish) "Workout" else "Antrenman"
                                    else -> if (isEnglish) "All" else "Tümü"
                                }
                                val moodSongsTitle = if (isEnglish) "$localizedMoodName Songs" else "$localizedMoodName Şarkıları"
                                Text(
                                    text = moodSongsTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(start = 16.dp, top = 6.dp, bottom = 10.dp)
                                )

                                val moodTrackChunks = remember(allMoodTracks) { allMoodTracks.chunked(2) }

                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    itemsIndexed(moodTrackChunks, key = { chunkIdx, _ -> "mood_trk_chunk_${selectedMood}_$chunkIdx" }) { _, chunk ->
                                        Column(
                                            modifier = Modifier.width(270.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            chunk.forEach { track ->
                                                Surface(
                                                    onClick = {
                                                        playTrackOrShowOfflineNotice {
                                                            val trackIdx = allMoodTracks.indexOf(track)
                                                            if (trackIdx >= 0) {
                                                                viewModel.playMixTrackAndOpenFullPlayer(allMoodTracks, trackIdx)
                                                            }
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = if (showTitleSheen) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(58.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(46.dp)
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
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
                                                            if (artModel != null) {
                                                                AsyncImage(
                                                                    model = artModel,
                                                                    contentDescription = track.title,
                                                                    modifier = Modifier.fillMaxSize(),
                                                                    contentScale = ContentScale.Crop
                                                                )
                                                            } else {
                                                                Icon(
                                                                    imageVector = Icons.Default.MusicNote,
                                                                    contentDescription = null,
                                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    modifier = Modifier
                                                                        .size(24.dp)
                                                                        .align(Alignment.Center)
                                                                )
                                                            }
                                                        }

                                                        Spacer(modifier = Modifier.width(10.dp))

                                                        Column(
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Text(
                                                                text = track.title,
                                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontSize = 13.5.sp
                                                                ),
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )

                                                            Text(
                                                                text = track.uploaderName,
                                                                style = MaterialTheme.typography.bodySmall.copy(
                                                                    fontSize = 11.5.sp
                                                                ),
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }

                                                        IconButton(
                                                            onClick = { viewModel.selectTrack(track) },
                                                            modifier = Modifier.size(32.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.MoreVert,
                                                                contentDescription = "Seçenekler",
                                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Section 2: Mood Albümleri & Single'ları (Albümler, Single & EP'ler)
                            if (moodAlbums.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(20.dp))
                                val studioAlbums = remember(moodAlbums) {
                                    moodAlbums.filter { 
                                        it.subtitle.contains("Albüm", ignoreCase = true) || 
                                        it.subtitle.contains("Album", ignoreCase = true) 
                                    }
                                }

                                val singlesAndEps = remember(moodAlbums) {
                                    moodAlbums.filter { 
                                        it.subtitle.contains("Single", ignoreCase = true) || 
                                        it.subtitle.contains("EP", ignoreCase = true) 
                                    }
                                }

                                val compilationsAndOthers = remember(moodAlbums, studioAlbums, singlesAndEps) {
                                    moodAlbums.filter { album ->
                                        !studioAlbums.contains(album) && !singlesAndEps.contains(album)
                                    }
                                }

                                val categorizedMoodSections = remember(studioAlbums, singlesAndEps, compilationsAndOthers) {
                                    listOf(
                                        "Albümler" to studioAlbums,
                                        "Single & EP'ler" to singlesAndEps,
                                        "Derlemeler & Diğer" to compilationsAndOthers
                                    ).filter { it.second.isNotEmpty() }
                                }

                                categorizedMoodSections.forEach { (sectionTitle, albumList) ->
                                    val isExpanded = expandedMoodSections.contains(sectionTitle)

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 12.dp, bottom = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = sectionTitle,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 18.sp
                                            ),
                                            color = MaterialTheme.colorScheme.onBackground
                                        )

                                        IconButton(
                                            onClick = {
                                                expandedMoodSections = if (isExpanded) {
                                                    expandedMoodSections - sectionTitle
                                                } else {
                                                    expandedMoodSections + sectionTitle
                                                }
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = if (isExpanded) "Daralt" else "Genişlet",
                                                tint = MaterialTheme.colorScheme.onBackground,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }

                                    if (isExpanded) {
                                        val albumPairs = remember(albumList) { albumList.chunked(2) }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp),
                                            verticalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            albumPairs.forEach { pair ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                                ) {
                                                    pair.forEach { album ->
                                                        val mixDetail = remember(album) {
                                                            MixDetailData(
                                                                title = album.title,
                                                                subtitle = album.subtitle,
                                                                thumbnailUrl = album.thumbnailUrl.ifBlank { album.tracks.firstOrNull()?.thumbnailUrl ?: "" },
                                                                seedTrack = album.seedTrack ?: album.tracks.firstOrNull(),
                                                                tracks = album.tracks
                                                            )
                                                        }

                                                        Column(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .clickable {
                                                                    viewModel.openMixDetailWithLazyFetch(mixDetail)
                                                                }
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .aspectRatio(1f)
                                                                    .clip(RoundedCornerShape(12.dp))
                                                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                            ) {
                                                                val artModel = ArtworkUtils.getArtworkModel(
                                                                    context,
                                                                    album.thumbnailUrl,
                                                                    album.title,
                                                                    album.tracks.firstOrNull()?.videoId ?: "",
                                                                    "",
                                                                    album.subtitle,
                                                                    cropSquare = true
                                                                )
                                                                if (artModel != null) {
                                                                    AsyncImage(
                                                                        model = artModel,
                                                                        contentDescription = album.title,
                                                                        modifier = Modifier.fillMaxSize(),
                                                                        contentScale = ContentScale.Crop
                                                                    )
                                                                } else {
                                                                    Icon(
                                                                        imageVector = Icons.Default.MusicNote,
                                                                        contentDescription = null,
                                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                        modifier = Modifier
                                                                            .size(40.dp)
                                                                            .align(Alignment.Center)
                                                                    )
                                                                }
                                                            }

                                                            Spacer(modifier = Modifier.height(6.dp))

                                                            Text(
                                                                text = album.title,
                                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontSize = 14.sp
                                                                ),
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )

                                                            Text(
                                                                text = album.subtitle,
                                                                style = MaterialTheme.typography.bodySmall.copy(
                                                                    fontSize = 12.sp
                                                                ),
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                    if (pair.size == 1) {
                                                        Spacer(modifier = Modifier.weight(1f))
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            itemsIndexed(albumList, key = { index, item -> "mood_alb_${sectionTitle}_${index}_${item.id}" }) { _, album ->
                                                val mixDetail = remember(album) {
                                                    MixDetailData(
                                                        title = album.title,
                                                        subtitle = album.subtitle,
                                                        thumbnailUrl = album.thumbnailUrl.ifBlank { album.tracks.firstOrNull()?.thumbnailUrl ?: "" },
                                                        seedTrack = album.seedTrack ?: album.tracks.firstOrNull(),
                                                        tracks = album.tracks
                                                    )
                                                }

                                                Column(
                                                    modifier = Modifier
                                                        .width(150.dp)
                                                        .clickable {
                                                            viewModel.openMixDetailWithLazyFetch(mixDetail)
                                                        }
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(150.dp)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                    ) {
                                                        val artModel = ArtworkUtils.getArtworkModel(
                                                            context,
                                                            album.thumbnailUrl,
                                                            album.title,
                                                            album.tracks.firstOrNull()?.videoId ?: "",
                                                            "",
                                                            album.subtitle,
                                                            cropSquare = true
                                                        )
                                                        if (artModel != null) {
                                                            AsyncImage(
                                                                model = artModel,
                                                                contentDescription = album.title,
                                                                modifier = Modifier.fillMaxSize(),
                                                                contentScale = ContentScale.Crop
                                                            )
                                                        } else {
                                                            Icon(
                                                                imageVector = Icons.Default.MusicNote,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier
                                                                    .size(40.dp)
                                                                    .align(Alignment.Center)
                                                            )
                                                        }
                                                    }

                                                    Spacer(modifier = Modifier.height(6.dp))

                                                    Text(
                                                        text = album.title,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 14.sp
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )

                                                    Text(
                                                        text = album.subtitle,
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontSize = 12.sp
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(20.dp))
                                }
                            }

                            // Section 3: Mood Listeleri
                            Spacer(modifier = Modifier.height(20.dp))
                            val isEnglish = com.nkapps.nkmuzik.utils.LanguageManager.getLanguage() == "en"
                            val localizedMoodName = when (selectedMood) {
                                "Enerjik" -> if (isEnglish) "Energetic" else "Enerjik"
                                "Keyifli" -> if (isEnglish) "Upbeat" else "Keyifli"
                                "Rahatlama" -> if (isEnglish) "Relaxing" else "Rahatlama"
                                "Parti" -> if (isEnglish) "Party" else "Parti"
                                "Hüzünlü" -> if (isEnglish) "Sad" else "Hüzünlü"
                                "Antrenman" -> if (isEnglish) "Workout" else "Antrenman"
                                else -> if (isEnglish) "All" else "Tümü"
                            }
                            val moodPlaylistsTitle = if (isEnglish) "$localizedMoodName Playlists" else "$localizedMoodName Listeleri"
                            Text(
                                text = moodPlaylistsTitle,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(start = 16.dp, bottom = 10.dp)
                            )

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                itemsIndexed(moodContentSections, key = { index, item -> "mood_playlist_${selectedMood}_${index}_${item.id}" }) { _, section ->
                                    val mixDetail = remember(section) {
                                        com.nkapps.nkmuzik.ui.search.MixDetailData(
                                            title = section.title,
                                            subtitle = section.subtitle,
                                            thumbnailUrl = section.thumbnailUrl.ifBlank { section.tracks.firstOrNull()?.thumbnailUrl ?: "" },
                                            seedTrack = section.seedTrack ?: section.tracks.firstOrNull(),
                                            tracks = section.tracks
                                        )
                                    }

                                    GreatestHitCard(
                                        section = section,
                                        onOpenDetail = {
                                            viewModel.openMixDetail(mixDetail)
                                        },
                                        onPlayAll = {
                                            viewModel.playMixTrackAndOpenFullPlayer(section.tracks, 0)
                                        },
                                        onTrackClick = { _, index ->
                                            viewModel.playMixTrackAndOpenFullPlayer(section.tracks, index)
                                        },
                                        onTrackOptions = { track ->
                                            viewModel.selectTrack(track)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

            selectedTrack?.let { track ->
                MediaActionBottomSheet(
                    track = track,
                    viewModel = viewModel,
                    enableDownloads = enableOnlineFeatures,
                    onDismiss = { viewModel.selectTrack(null) },
                    onPlayStream = { viewModel.onPlayStreamClicked(track) },
                    onDownload = { viewModel.onDownloadClicked(track) },
                    onAddToPlaylist = { trackToAddToPlaylist = track },
                    onNavigateToCategoryDetail = onNavigateToCategoryDetail
                )
            }

            trackToAddToPlaylist?.let { track ->
                AddToPlaylistDialog(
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

    if (showComingSoonDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showComingSoonDialog = false },
            title = {
                Text(
                    text = "Bilgi",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = "Çok yakında...",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = { showComingSoonDialog = false }
                ) {
                    Text(text = "Tamam", color = MaterialTheme.colorScheme.primary)
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
