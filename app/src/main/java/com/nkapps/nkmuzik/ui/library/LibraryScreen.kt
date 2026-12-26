package com.nkapps.nkmuzik.ui.library

import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Environment
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.*
import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import com.nkapps.nkmuzik.ui.search.SearchUiState
import com.nkapps.nkmuzik.ui.common.ShortHandleSearchIcon
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Pageview
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkQuery
import coil.compose.AsyncImage
import com.nkapps.nkmuzik.R
import com.nkapps.nkmuzik.data.db.entity.PlaylistEntity
import com.nkapps.nkmuzik.data.db.entity.PlaylistTrackEntity
import com.nkapps.nkmuzik.data.model.LocalTrack
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.data.preferences.AppUsageMode
import com.nkapps.nkmuzik.data.preferences.DeletedTracksStore
import com.nkapps.nkmuzik.data.repository.LocalMediaRepository
import com.nkapps.nkmuzik.data.repository.PlaylistRepository
import com.nkapps.nkmuzik.downloader.DownloadRepository
import com.nkapps.nkmuzik.downloader.DownloadStatus
import com.nkapps.nkmuzik.ui.common.DeleteTrackConfirmationDialog
import com.nkapps.nkmuzik.ui.common.FastScrollbar
import com.nkapps.nkmuzik.ui.common.TrackInfoDialog
import com.nkapps.nkmuzik.ui.home.components.*
import com.nkapps.nkmuzik.ui.search.OnlineSearchScreen
import com.nkapps.nkmuzik.ui.search.SearchViewModel
import com.nkapps.nkmuzik.ui.search.matchesSearchQuery
import com.nkapps.nkmuzik.ui.theme.MysticGoldMat
import com.nkapps.nkmuzik.utils.ArtworkUtils
import com.nkapps.nkmuzik.utils.MediaTitleParser
import com.nkapps.nkmuzik.utils.ShareUtils
import javax.inject.Inject
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@Composable
fun PlaylistDetailView(
    playlist: PlaylistEntity,
    searchViewModel: SearchViewModel,
    onBack: () -> Unit
) {
    val playlistTracks by searchViewModel.getPlaylistTracks(playlist.id).collectAsState(emptyList())

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (playlistTracks.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.empty_playlist_message), color = MaterialTheme.colorScheme.outline)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 80.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(playlistTracks) { track ->
                    val cardBg = MaterialTheme.colorScheme.surfaceContainer
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val dto = OnlineSearchResultDto(
                                    videoId = track.trackId,
                                    title = track.title,
                                    uploaderName = track.artist,
                                    durationString = track.duration,
                                    thumbnailUrl = track.artworkUri ?: "",
                                    url = track.mediaUri
                                )
                                searchViewModel.playStreamQueue(listOf(dto), 0)
                            },
                        colors = CardDefaults.cardColors(containerColor = cardBg)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                Text(track.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary, maxLines = 1)
                            }
                            IconButton(onClick = {
                                searchViewModel.removeTrackFromPlaylist(playlist.id, track.trackId)
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete), tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

data class ArtistOrAlbumGroup(
    val name: String,
    val trackCount: Int,
    val tracks: List<LocalTrack>
)

@Composable
fun DownloadingTrackMediaCard(
    videoId: String,
    title: String,
    subtitle: String,
    progress: Int,
    thumbnailUrl: String = "",
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val cardBg = MaterialTheme.colorScheme.surfaceContainerHigh

    Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        color = cardBg,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            ) {
                val artModel = remember(thumbnailUrl, videoId) {
                    if (thumbnailUrl.isNotBlank() || videoId.isNotBlank()) {
                        ArtworkUtils.getArtworkModel(context, thumbnailUrl, title, videoId, cropSquare = true)
                    } else null
                }

                if (artModel != null) {
                    AsyncImage(
                        model = artModel,
                        contentDescription = title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(24.dp)
                            .align(Alignment.Center)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                LinearProgressIndicator(
                    progress = { if (progress > 0) progress / 100f else 0.15f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(2.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = onCancel,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Clear,
                    contentDescription = "İptal Et",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun LibraryScreen(
    onPlayTrack: (LocalTrack) -> Unit,
    searchViewModel: SearchViewModel = hiltViewModel(),
    libraryViewModel: LibraryViewModel = hiltViewModel(),
    onNavigateToSettings: (() -> Unit)? = null,
    onNavigateToCategoryDetail: ((String) -> Unit)? = null
) {
    val listState = rememberLazyListState()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current

    val favoriteArtists by searchViewModel.favoriteArtists.collectAsState()
    val favoriteArtistImages by searchViewModel.favoriteArtistImages.collectAsState()
    val useBottomNavBar by searchViewModel.useBottomNavBar.collectAsState()
    val showTitleSheen by searchViewModel.showTitleSheen.collectAsState()
    val themeMode by searchViewModel.themeMode.collectAsState()
    val enableOnlineFeatures by searchViewModel.enableOnlineFeatures.collectAsState()
    val onlineTabLabel by searchViewModel.onlineTabLabel.collectAsState()
    val usageMode by searchViewModel.usageMode.collectAsState()
    val homeViewMode by searchViewModel.homeViewMode.collectAsState()
    val selectedTrackIds by searchViewModel.selectedTrackIds.collectAsState()
    val selectedFavoriteVideoIds by searchViewModel.selectedFavoriteVideoIds.collectAsState()
    val playCounts by searchViewModel.playCounts.collectAsState()
    val downloadStates by searchViewModel.downloadStates.collectAsState()
    val onlineResults by searchViewModel.onlineResults.collectAsState()

    val isKolayAppMode = usageMode == AppUsageMode.KOLAY
    val currentViewMode = if (isKolayAppMode) 2 else homeViewMode
    val isGridViewMode = currentViewMode == 1

    var selectedSection by remember { mutableStateOf("all") }
    var currentSort by remember { mutableStateOf(TrackSortOption.DATE_ADDED) }
    var currentFilter by remember { mutableStateOf(TrackFilterOption.SONG) }

    var selectedArtistGroup by remember { mutableStateOf<String?>(null) }
    var selectedAlbumGroup by remember { mutableStateOf<String?>(null) }
    var selectedFolderGroup by remember { mutableStateOf<String?>(null) }
    var selectedPlaylistId by remember { mutableStateOf<Long?>(null) }

    var showDeleteSelectedDialog by remember { mutableStateOf(false) }
    var showAddSelectedToPlaylistDialog by remember { mutableStateOf(false) }
    var showDeleteSelectedFavoritesDialog by remember { mutableStateOf(false) }
    var showAddSelectedFavoritesToPlaylistDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        searchViewModel.loadLocalTracks()
        libraryViewModel.loadLocalTracks()
        libraryViewModel.loadDownloadedFiles()
    }

    val tracks by libraryViewModel.tracks.collectAsState()
    val downloadedFiles by libraryViewModel.downloadedFiles.collectAsState()
    val activeDownloads by libraryViewModel.activeDownloads.collectAsState()
    val dbPlaylists by searchViewModel.dbPlaylists.collectAsState()
    val favorites by searchViewModel.favorites.collectAsState()

    val searchCompletions by searchViewModel.searchCompletions.collectAsState()
    val showSuggestions by searchViewModel.showSuggestions.collectAsState()
    val searchHistory by searchViewModel.searchHistory.collectAsState()
    val rememberSearchHistory by searchViewModel.rememberSearchHistory.collectAsState()
    val isSearchingOnline by searchViewModel.isSearchingOnline.collectAsState()
    val uiState by searchViewModel.uiState.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchActive by remember { mutableStateOf(false) }
    var searchBarHeightPx by remember { mutableIntStateOf(0) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spokenText.isNullOrBlank()) {
                searchQuery = spokenText
                if (selectedSection == "online") {
                    searchViewModel.onOnlineQueryChanged(spokenText)
                    searchViewModel.performSearch(spokenText)
                }
            }
        }
    }

    val voiceSearchPrompt = stringResource(R.string.voice_search)
    val speechNotSupportedMsg = stringResource(R.string.speech_not_supported)

    val launchVoiceSearch: () -> Unit = {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, voiceSearchPrompt)
            }
            speechLauncher.launch(intent)
        } catch (_: Exception) {
            Toast.makeText(context, speechNotSupportedMsg, Toast.LENGTH_SHORT).show()
        }
    }

    var trackToAddToPlaylist by remember { mutableStateOf<LocalTrack?>(null) }
    var selectedPlaylistForDetail by remember { mutableStateOf<PlaylistEntity?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    val localTracks by searchViewModel.localTracks.collectAsState()

    val allTracks = remember(localTracks, tracks, downloadedFiles) {
        try {
            val combined = (localTracks + tracks + downloadedFiles)
            combined.distinctBy { track ->
                val normTitle = track.title.lowercase().trim()
                val normArtist = track.artist.lowercase().trim()
                if (normTitle.isNotBlank() && normArtist.isNotBlank()) {
                    "$normTitle:::$normArtist"
                } else if (!track.filePath.isNullOrBlank()) {
                    track.filePath
                } else {
                    track.id.toString()
                }
            }
        } catch (_: Exception) {
            localTracks
        }
    }

    val filteredLocalTracks: List<LocalTrack> = remember(allTracks, searchQuery, currentSort, currentFilter, playCounts) {
        try {
            if (searchQuery.isBlank()) {
                when (currentSort) {
                    TrackSortOption.NAME -> allTracks.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
                    TrackSortOption.DATE_ADDED -> allTracks.sortedByDescending { it.id }
                    TrackSortOption.PLAY_COUNT -> allTracks.sortedByDescending { searchViewModel.getPlayCount(it.id.toString()) }
                }
            } else {
                searchViewModel.searchLocalTracks(searchQuery, allTracks)
            }
        } catch (_: Exception) {
            allTracks
        }
    }

    val filteredFavoritesList: List<OnlineSearchResultDto> = remember(favorites, searchQuery, currentSort, currentFilter, playCounts, allTracks) {
        try {
            if (searchQuery.isBlank()) {
                when (currentSort) {
                    TrackSortOption.NAME -> favorites.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
                    TrackSortOption.DATE_ADDED -> favorites
                    TrackSortOption.PLAY_COUNT -> favorites.sortedByDescending { searchViewModel.getPlayCount(it.videoId) }
                }
            } else {
                searchViewModel.searchFavorites(searchQuery, favorites, allTracks)
            }
        } catch (_: Exception) {
            favorites
        }
    }

    val filteredPlaylists = remember(dbPlaylists, searchQuery) {
        try {
            if (searchQuery.isBlank()) dbPlaylists else {
                dbPlaylists.filter { pl -> pl.name.contains(searchQuery, ignoreCase = true) }
            }
        } catch (_: Exception) {
            dbPlaylists
        }
    }

    val artistGroupsList = remember(filteredLocalTracks) {
        try {
            filteredLocalTracks.groupBy { it.artist }.map { (artist, list) ->
                ArtistOrAlbumGroup(name = artist, trackCount = list.size, tracks = list)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onTap = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                })
            },
        color = MaterialTheme.colorScheme.background
    ) {
        val currentHint = when {
            selectedSection == "online" -> ""
            selectedSection == "all" && currentFilter == TrackFilterOption.SONG -> "Şarkı ara..."
            selectedSection == "all" && currentFilter == TrackFilterOption.ARTIST -> "Sanatçı ara..."
            selectedSection == "all" && currentFilter == TrackFilterOption.ALBUM -> "Albüm ara..."
            selectedSection == "all" && currentFilter == TrackFilterOption.FOLDER -> "Klasör ara..."
            selectedSection == "favorites" -> "Beğenilenlerde ara..."
            selectedSection == "playlists" -> "Çalma listesi ara..."
            else -> stringResource(R.string.search_hint_all)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            if (useBottomNavBar && !isKolayAppMode) {
                    // Üstte "Kitaplık" Başlığı + Senkronize Sağdan Sola Arama Çubuğu Geçişi
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .padding(horizontal = 4.dp)
                            .onSizeChanged { searchBarHeightPx = it.height },
                        contentAlignment = Alignment.CenterStart
                    ) {
                        // 1. Kitaplık Başlığı ve Arama İkonu (Kaymadan sağdan sola harf harf daralarak kaybolur / soldan sağa açılır)
                        androidx.compose.animation.AnimatedVisibility(
                            visible = !isSearchActive,
                            enter = expandHorizontally(expandFrom = Alignment.Start, animationSpec = tween(350, easing = FastOutSlowInEasing)) + fadeIn(animationSpec = tween(300)),
                            exit = shrinkHorizontally(shrinkTowards = Alignment.Start, animationSpec = tween(350, easing = FastOutSlowInEasing)) + fadeOut(animationSpec = tween(300)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.library_title),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip
                                )

                                IconButton(onClick = { isSearchActive = true }) {
                                    Icon(
                                        imageVector = ShortHandleSearchIcon,
                                        contentDescription = "Arama",
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        }

                        // 2. Arama Çubuğu (Arama aktif olduğunda Sağdan Sola kayarak gelir / Kapanırken Soldan Sağa kayarak çıkar)
                        val librarySearchInteractionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                        val isLibrarySearchFocused by librarySearchInteractionSource.collectIsFocusedAsState()

                        androidx.compose.animation.AnimatedVisibility(
                            visible = isSearchActive,
                            enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(350, easing = FastOutSlowInEasing)) + fadeIn(animationSpec = tween(300)),
                            exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(350, easing = FastOutSlowInEasing)) + fadeOut(animationSpec = tween(300)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                interactionSource = librarySearchInteractionSource,
                                placeholder = if (isLibrarySearchFocused) null else { { Text(currentHint) } },
                                leadingIcon = if (isLibrarySearchFocused) null else { { Icon(ShortHandleSearchIcon, contentDescription = null) } },
                                trailingIcon = {
                                    IconButton(onClick = {
                                        searchQuery = ""
                                        isSearchActive = false
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                    }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Kapat")
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = CircleShape,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Text,
                                    imeAction = ImeAction.Search
                                ),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        keyboardController?.hide()
                                    }
                                )
                            )
                        }
                    }
                } else {
                    // ESKİ STANDART ARAMA ÇUBUĞU (Arama Çubuğu Her Zaman En Üsttedir ve Ayarlar İkonu Solundadır)
            val standardSearchInteractionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            val isStandardSearchFocused by standardSearchInteractionSource.collectIsFocusedAsState()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { searchBarHeightPx = it.height },
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onNavigateToSettings != null) {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = stringResource(R.string.settings_title),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { newValue ->
                        searchQuery = newValue
                        if (selectedSection == "online") {
                            searchViewModel.onOnlineQueryChanged(newValue)
                            searchViewModel.openSuggestions()
                        }
                    },
                    interactionSource = standardSearchInteractionSource,
                    placeholder = if (isStandardSearchFocused) null else {
                        {
                            Text(if (selectedSection == "online") stringResource(R.string.search_hint_online, onlineTabLabel) else currentHint)
                        }
                    },
                    leadingIcon = if (isStandardSearchFocused) null else { { Icon(ShortHandleSearchIcon, contentDescription = null) } },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = {
                                    searchQuery = ""
                                    if (selectedSection == "online") {
                                        searchViewModel.onOnlineQueryChanged("")
                                        searchViewModel.openSuggestions()
                                    }
                                }) {
                                    Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.clear))
                                }
                            }
                            if (selectedSection == "online") {
                                IconButton(onClick = launchVoiceSearch) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = stringResource(R.string.voice_search),
                                        tint = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Search
                    ),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (selectedSection == "online") {
                                if (searchQuery.isNotBlank()) {
                                    searchViewModel.dismissSuggestions()
                                    searchViewModel.performSearch(searchQuery)
                                }
                            }
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        }
                    )
                )
            }

            val displayCompletions = searchQuery.isNotBlank() && searchCompletions.isNotEmpty()

            val density = LocalDensity.current
            val defaultOffsetPx = if (isKolayAppMode) with(density) { 68.dp.roundToPx() } else with(density) { 60.dp.roundToPx() }
            val popupYOffset = if (searchBarHeightPx > 0) searchBarHeightPx + with(density) { 6.dp.roundToPx() } else defaultOffsetPx

            if (selectedSection == "online" && showSuggestions && displayCompletions) {
                Popup(
                    alignment = Alignment.TopStart,
                    offset = IntOffset(x = 0, y = popupYOffset),
                    onDismissRequest = { searchViewModel.dismissSuggestions() },
                    properties = PopupProperties(
                        focusable = false,
                        dismissOnBackPress = true,
                        dismissOnClickOutside = true
                    )
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .zIndex(10f),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 4.dp,
                        shadowElevation = 6.dp
                    ) {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            searchCompletions.take(6).forEach { completion ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            searchQuery = completion
                                            searchViewModel.onOnlineQueryChanged(completion)
                                            searchViewModel.performSearch(completion)
                                            searchViewModel.dismissSuggestions()
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = ShortHandleSearchIcon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = completion,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Top Action Cards Row (Şarkılar, YT Online for Kolay Mod; Full Categories for Pro Mod)
            if (isKolayAppMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val isStrictlyDarkTheme = themeMode == com.nkapps.nkmuzik.ui.theme.ThemeMode.DARK || themeMode == com.nkapps.nkmuzik.ui.theme.ThemeMode.NIGHT_BLUE
                    val selectedBgColor = if (isStrictlyDarkTheme) Color.White else MaterialTheme.colorScheme.primary
                    val selectedContentColor = if (isStrictlyDarkTheme) Color.Black else MaterialTheme.colorScheme.onPrimary

                    Surface(
                        onClick = {
                            selectedSection = "all"
                            currentFilter = TrackFilterOption.SONG
                            searchViewModel.logUsageMode("local")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                        color = if (selectedSection != "online") selectedBgColor else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (selectedSection != "online") selectedContentColor else MaterialTheme.colorScheme.onSurface,
                        border = androidx.compose.foundation.BorderStroke(
                            width = if (selectedSection != "online") 2.dp else 1.dp,
                            color = if (selectedSection != "online") selectedBgColor else MaterialTheme.colorScheme.outlineVariant
                        ),
                        tonalElevation = if (selectedSection != "online") 6.dp else 2.dp,
                        shadowElevation = if (selectedSection != "online") 4.dp else 1.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Şarkılar",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            selectedSection = "online"
                            searchViewModel.logUsageMode("online")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                        color = if (selectedSection == "online") selectedBgColor else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (selectedSection == "online") selectedContentColor else MaterialTheme.colorScheme.onSurface,
                        border = androidx.compose.foundation.BorderStroke(
                            width = if (selectedSection == "online") 2.dp else 1.dp,
                            color = if (selectedSection == "online") selectedBgColor else MaterialTheme.colorScheme.outlineVariant
                        ),
                        tonalElevation = if (selectedSection == "online") 6.dp else 2.dp,
                        shadowElevation = if (selectedSection == "online") 4.dp else 1.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = ShortHandleSearchIcon,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "YT Online",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HomeCard(
                        title = stringResource(R.string.tab_songs),
                        icon = Icons.Default.MusicNote,
                        isSelected = selectedSection == "all" && currentFilter == TrackFilterOption.SONG,
                        onClick = {
                            selectedSection = "all"
                            currentFilter = TrackFilterOption.SONG
                            searchViewModel.logUsageMode("local")
                        },
                        modifier = Modifier.defaultMinSize(minWidth = 85.dp)
                    )
                    if (!useBottomNavBar) {
                        HomeCard(
                            title = onlineTabLabel,
                            icon = ShortHandleSearchIcon,
                            isSelected = selectedSection == "online",
                            onClick = {
                                selectedSection = "online"
                                searchViewModel.logUsageMode("online")
                            },
                            modifier = Modifier.defaultMinSize(minWidth = 95.dp)
                        )
                    }
                    HomeCard(
                        title = stringResource(R.string.favorite_songs_tab),
                        icon = Icons.Default.Favorite,
                        isSelected = selectedSection == "favorites",
                        onClick = {
                            selectedSection = "favorites"
                            searchViewModel.logUsageMode("local")
                        },
                        modifier = Modifier.defaultMinSize(minWidth = 110.dp)
                    )
                    HomeCard(
                        title = stringResource(R.string.section_playlists),
                        icon = Icons.AutoMirrored.Filled.PlaylistPlay,
                        isSelected = selectedSection == "playlists",
                        onClick = {
                            selectedSection = "playlists"
                            searchViewModel.logFeatureUsed("playlist")
                        },
                        modifier = Modifier.defaultMinSize(minWidth = 115.dp)
                    )
                    HomeCard(
                        title = stringResource(R.string.tab_artists),
                        icon = Icons.Default.Person,
                        isSelected = selectedSection == "all" && currentFilter == TrackFilterOption.ARTIST,
                        onClick = {
                            selectedSection = "all"
                            currentFilter = TrackFilterOption.ARTIST
                            selectedArtistGroup = null
                            searchViewModel.logUsageMode("local")
                        },
                        modifier = Modifier.defaultMinSize(minWidth = 85.dp)
                    )
                    HomeCard(
                        title = stringResource(R.string.tab_albums),
                        icon = Icons.Default.Album,
                        isSelected = selectedSection == "all" && currentFilter == TrackFilterOption.ALBUM,
                        onClick = {
                            selectedSection = "all"
                            currentFilter = TrackFilterOption.ALBUM
                            selectedAlbumGroup = null
                            searchViewModel.logUsageMode("local")
                        },
                        modifier = Modifier.defaultMinSize(minWidth = 85.dp)
                    )
                    HomeCard(
                        title = stringResource(R.string.tab_folders),
                        icon = Icons.Default.Folder,
                        isSelected = selectedSection == "all" && currentFilter == TrackFilterOption.FOLDER,
                        onClick = {
                            selectedSection = "all"
                            currentFilter = TrackFilterOption.FOLDER
                            selectedFolderGroup = null
                            searchViewModel.logUsageMode("local")
                        },
                        modifier = Modifier.defaultMinSize(minWidth = 85.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // SortAndFilterBar or MultiSelectionActionBar for "all" or "favorites"
            if (selectedSection == "all") {
                if (selectedTrackIds.isNotEmpty()) {
                    MultiSelectionActionBar(
                        selectedCount = selectedTrackIds.size,
                        onClearSelection = { searchViewModel.clearSelection() },
                        onPlaySelected = { searchViewModel.playSelectedTracks(selectedTrackIds) },
                        onAddToFavorites = { searchViewModel.addSelectedToFavorites(selectedTrackIds) },
                        onAddToPlaylist = { showAddSelectedToPlaylistDialog = true },
                        onDeleteSelected = { showDeleteSelectedDialog = true },
                        onShareSelected = {
                            val selectedTracks = allTracks.filter { it.id in selectedTrackIds }
                            ShareUtils.shareMultipleAudioFiles(context, selectedTracks)
                            searchViewModel.clearSelection()
                        }
                    )
                } else if (!isKolayAppMode) {
                    SortAndFilterBar(
                        selectedSort = currentSort,
                        onSortSelected = { sortOpt -> currentSort = sortOpt },
                        selectedFilter = currentFilter,
                        onFilterSelected = { filterOpt ->
                            currentFilter = filterOpt
                            selectedArtistGroup = null
                            selectedAlbumGroup = null
                            selectedFolderGroup = null
                        },
                        viewMode = currentViewMode,
                        onViewModeChanged = if (isKolayAppMode) null else { mode -> searchViewModel.setHomeViewMode(mode) },
                        showSortButton = !isKolayAppMode,
                        showFilterButton = false
                    )
                }
            } else if (selectedSection == "favorites") {
                if (selectedFavoriteVideoIds.isNotEmpty()) {
                    MultiSelectionActionBar(
                        selectedCount = selectedFavoriteVideoIds.size,
                        onClearSelection = { searchViewModel.clearFavoriteSelection() },
                        onPlaySelected = { searchViewModel.playSelectedFavorites(selectedFavoriteVideoIds) },
                        onAddToFavorites = { searchViewModel.removeSelectedFromFavorites(selectedFavoriteVideoIds) },
                        favoriteIcon = Icons.Rounded.FavoriteBorder,
                        favoriteContentDescription = "Beğenilerden Çıkar",
                        onAddToPlaylist = { showAddSelectedFavoritesToPlaylistDialog = true },
                        onDeleteSelected = { showDeleteSelectedFavoritesDialog = true },
                        onShareSelected = {
                            val selectedFavs = favorites.filter { it.videoId in selectedFavoriteVideoIds }
                            val localTracksForFavs = selectedFavs.mapNotNull { fav ->
                                allTracks.find { it.id.toString() == fav.videoId || it.uri == fav.url }
                            }
                            if (localTracksForFavs.isNotEmpty()) {
                                ShareUtils.shareMultipleAudioFiles(context, localTracksForFavs)
                            } else if (selectedFavs.isNotEmpty()) {
                                ShareUtils.shareAudioFile(
                                    context = context,
                                    filePath = null,
                                    uriString = selectedFavs.first().url,
                                    title = selectedFavs.first().title
                                )
                            }
                            searchViewModel.clearFavoriteSelection()
                        }
                    )
                } else if (!isKolayAppMode) {
                    SortAndFilterBar(
                        selectedSort = currentSort,
                        onSortSelected = { sortOpt -> currentSort = sortOpt },
                        selectedFilter = currentFilter,
                        onFilterSelected = { filterOpt ->
                            currentFilter = filterOpt
                            selectedArtistGroup = null
                            selectedAlbumGroup = null
                            selectedFolderGroup = null
                        },
                        viewMode = currentViewMode,
                        onViewModeChanged = if (isKolayAppMode) null else { mode -> searchViewModel.setHomeViewMode(mode) },
                        showSortButton = !isKolayAppMode,
                        showFilterButton = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Section Content
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (selectedPlaylistForDetail != null) {
                    PlaylistDetailView(
                        playlist = selectedPlaylistForDetail!!,
                        searchViewModel = searchViewModel,
                        onBack = { selectedPlaylistForDetail = null }
                    )
                } else {
                    when (selectedSection) {
                    "all" -> {
                        when (currentFilter) {
                            TrackFilterOption.SONG -> {
                                if (filteredLocalTracks.isEmpty() && activeDownloads.isEmpty()) {
                                    HomeScreenEmptyState(
                                        text = if (searchQuery.isBlank()) stringResource(R.string.empty_songs_message) else stringResource(R.string.no_music_found),
                                        icon = Icons.Default.MusicNote
                                    )
                                } else {
                                    if (!isGridViewMode) {
                                        LazyColumn(
                                            state = listState,
                                            contentPadding = PaddingValues(bottom = 80.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            items(activeDownloads) { workInfo ->
                                                val title = workInfo.outputData.getString("title") ?: workInfo.progress.getString("title") ?: ""
                                                val videoId = workInfo.outputData.getString("videoId") ?: workInfo.progress.getString("videoId") ?: ""
                                                val artUrl = workInfo.outputData.getString("thumbnailUrl") ?: workInfo.progress.getString("thumbnailUrl") ?: ""
                                                if (title.isNotBlank()) {
                                                    val progress = workInfo.progress.getInt("progress", 0)
                                                    val statusText = when {
                                                        workInfo.state == WorkInfo.State.RUNNING && progress > 0 -> "İndiriliyor • %$progress"
                                                        workInfo.state == WorkInfo.State.RUNNING -> "İndiriliyor..."
                                                        workInfo.state == WorkInfo.State.ENQUEUED || workInfo.state == WorkInfo.State.BLOCKED -> "İndirme kuyruğuna alındı (Bağlantı bekleniyor)"
                                                        workInfo.state == WorkInfo.State.FAILED -> "Bağlantı kesildi, bekleniyor..."
                                                        else -> "İndiriliyor..."
                                                    }

                                                    DownloadingTrackMediaCard(
                                                        videoId = videoId,
                                                        title = title,
                                                        subtitle = statusText,
                                                        progress = progress,
                                                        thumbnailUrl = artUrl,
                                                        onCancel = {
                                                            if (videoId.isNotBlank()) {
                                                                searchViewModel.cancelDownload(videoId)
                                                            }
                                                        }
                                                    )
                                                }
                                            }
                                            items(filteredLocalTracks, key = { it.id }) { track ->
                                                val isSelected = selectedTrackIds.contains(track.id)
                                                LocalTrackItemCard(
                                                    track = track,
                                                    viewModel = searchViewModel,
                                                    onPlay = { searchViewModel.playLocalQueue(filteredLocalTracks, filteredLocalTracks.indexOf(track)) },
                                                    isSelected = isSelected,
                                                    isSelectionMode = selectedTrackIds.isNotEmpty(),
                                                    onSelectToggle = { searchViewModel.toggleTrackSelection(track.id) },
                                                    viewMode = currentViewMode
                                                )
                                            }
                                        }
                                    } else {
                                        LazyVerticalGrid(
                                            columns = GridCells.Fixed(2),
                                            modifier = Modifier.fillMaxSize(),
                                            contentPadding = PaddingValues(bottom = 80.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            gridItems(filteredLocalTracks, key = { it.id }) { track ->
                                                val isSelected = selectedTrackIds.contains(track.id)
                                                LocalTrackGridCard(
                                                    track = track,
                                                    viewModel = searchViewModel,
                                                    onPlay = { searchViewModel.playLocalQueue(filteredLocalTracks, filteredLocalTracks.indexOf(track)) },
                                                    isSelected = isSelected,
                                                    isSelectionMode = selectedTrackIds.isNotEmpty(),
                                                    onSelectToggle = { searchViewModel.toggleTrackSelection(track.id) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            TrackFilterOption.ARTIST -> {
                                if (selectedArtistGroup == null) {
                                    val artistGroups = remember(allTracks, searchQuery) {
                                        allTracks
                                            .groupBy { it.artist.ifBlank { "Bilinmeyen Sanatçı" } }
                                            .map { (artistName, tracks) ->
                                                val firstArt = tracks.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri
                                                    ?: tracks.firstOrNull()?.uri
                                                ArtistGroup(artistName = artistName, trackCount = tracks.size, artworkUri = firstArt)
                                            }
                                            .filter { group -> searchQuery.isBlank() || group.artistName.matchesSearchQuery(searchQuery) }
                                            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.artistName })
                                    }
                                    if (artistGroups.isEmpty()) {
                                        HomeScreenEmptyState(
                                            text = if (searchQuery.isBlank()) "Sanatçı bulunamadı." else "Aradığınız kriterlere uygun sanatçı bulunamadı.",
                                            icon = Icons.Default.Person
                                        )
                                    } else {
                                        LazyColumn(
                                            modifier = Modifier.fillMaxSize(),
                                            contentPadding = PaddingValues(bottom = 80.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            items(artistGroups, key = { it.artistName }) { group ->
                                                ArtistCard(
                                                    artistName = group.artistName,
                                                    trackCount = group.trackCount,
                                                    artworkUri = group.artworkUri,
                                                    showTitleSheen = showTitleSheen,
                                                    onClick = { selectedArtistGroup = group.artistName }
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    val groupTracks = remember(allTracks, selectedArtistGroup, searchQuery) {
                                        allTracks.filter { track ->
                                            val artist = track.artist.ifBlank { "Bilinmeyen Sanatçı" }
                                            artist.equals(selectedArtistGroup, ignoreCase = true) && (searchQuery.isBlank() || track.title.matchesSearchQuery(searchQuery))
                                        }
                                    }
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        GroupDetailHeader(
                                            title = selectedArtistGroup!!,
                                            subtitle = "${groupTracks.size} Şarkı",
                                            onBack = { selectedArtistGroup = null }
                                        )
                                        LazyColumn(
                                            modifier = Modifier.fillMaxSize(),
                                            contentPadding = PaddingValues(bottom = 80.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            items(groupTracks, key = { it.id }) { track ->
                                                val isSelected = selectedTrackIds.contains(track.id)
                                                LocalTrackItemCard(
                                                    track = track,
                                                    viewModel = searchViewModel,
                                                    onPlay = { searchViewModel.playLocalQueue(groupTracks, groupTracks.indexOf(track)) },
                                                    isSelected = isSelected,
                                                    isSelectionMode = selectedTrackIds.isNotEmpty(),
                                                    onSelectToggle = { searchViewModel.toggleTrackSelection(track.id) },
                                                    viewMode = currentViewMode
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            TrackFilterOption.ALBUM -> {
                                if (selectedAlbumGroup == null) {
                                    val albumGroups = remember(allTracks, searchQuery) {
                                        allTracks
                                            .groupBy { it.album.ifBlank { "Bilinmeyen Albüm" } }
                                            .map { (albumName, tracks) ->
                                                val firstArt = tracks.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri
                                                    ?: tracks.firstOrNull()?.uri
                                                AlbumGroup(albumTitle = albumName, artistName = tracks.firstOrNull()?.artist ?: "", trackCount = tracks.size, artworkUri = firstArt)
                                            }
                                            .filter { group -> searchQuery.isBlank() || group.albumTitle.matchesSearchQuery(searchQuery) }
                                            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.albumTitle })
                                    }
                                    if (albumGroups.isEmpty()) {
                                        HomeScreenEmptyState(
                                            text = if (searchQuery.isBlank()) "Albüm bulunamadı." else "Aradığınız kriterlere uygun albüm bulunamadı.",
                                            icon = Icons.Default.Album
                                        )
                                    } else {
                                        LazyColumn(
                                            modifier = Modifier.fillMaxSize(),
                                            contentPadding = PaddingValues(bottom = 80.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            items(albumGroups, key = { it.albumTitle }) { group ->
                                                AlbumCard(
                                                    albumTitle = group.albumTitle,
                                                    artistName = group.artistName,
                                                    trackCount = group.trackCount,
                                                    artworkUri = group.artworkUri,
                                                    showTitleSheen = showTitleSheen,
                                                    onClick = { selectedAlbumGroup = group.albumTitle }
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    val groupTracks = remember(allTracks, selectedAlbumGroup, searchQuery) {
                                        allTracks.filter { track ->
                                            val album = track.album.ifBlank { "Bilinmeyen Albüm" }
                                            album.equals(selectedAlbumGroup, ignoreCase = true) && (searchQuery.isBlank() || track.title.matchesSearchQuery(searchQuery))
                                        }
                                    }
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        GroupDetailHeader(
                                            title = selectedAlbumGroup!!,
                                            subtitle = "${groupTracks.size} Şarkı",
                                            onBack = { selectedAlbumGroup = null }
                                        )
                                        LazyColumn(
                                            modifier = Modifier.fillMaxSize(),
                                            contentPadding = PaddingValues(bottom = 80.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            items(groupTracks, key = { it.id }) { track ->
                                                val isSelected = selectedTrackIds.contains(track.id)
                                                LocalTrackItemCard(
                                                    track = track,
                                                    viewModel = searchViewModel,
                                                    onPlay = { searchViewModel.playLocalQueue(groupTracks, groupTracks.indexOf(track)) },
                                                    isSelected = isSelected,
                                                    isSelectionMode = selectedTrackIds.isNotEmpty(),
                                                    onSelectToggle = { searchViewModel.toggleTrackSelection(track.id) },
                                                    viewMode = currentViewMode
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            TrackFilterOption.FOLDER -> {
                                if (selectedFolderGroup == null) {
                                    val folderGroups = remember(allTracks, searchQuery) {
                                        allTracks
                                            .groupBy { track ->
                                                val path = track.filePath
                                                if (path != null) {
                                                    val parent = File(path).parentFile?.name
                                                    if (!parent.isNullOrBlank()) parent else "Bilinmeyen Klasör"
                                                } else "Bilinmeyen Klasör"
                                            }
                                            .map { (folderName, tracks) ->
                                                val firstArt = tracks.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri
                                                    ?: tracks.firstOrNull()?.uri
                                                FolderGroup(folderName = folderName, trackCount = tracks.size, artworkUri = firstArt)
                                            }
                                            .filter { group -> searchQuery.isBlank() || group.folderName.matchesSearchQuery(searchQuery) }
                                            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.folderName })
                                    }
                                    if (folderGroups.isEmpty()) {
                                        HomeScreenEmptyState(
                                            text = if (searchQuery.isBlank()) "Klasör bulunamadı." else "Aradığınız kriterlere uygun klasör bulunamadı.",
                                            icon = Icons.Default.Folder
                                        )
                                    } else {
                                        LazyColumn(
                                            modifier = Modifier.fillMaxSize(),
                                            contentPadding = PaddingValues(bottom = 80.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            items(folderGroups, key = { it.folderName }) { group ->
                                                FolderCard(
                                                    folderName = group.folderName,
                                                    trackCount = group.trackCount,
                                                    artworkUri = group.artworkUri,
                                                    showTitleSheen = showTitleSheen,
                                                    onClick = { selectedFolderGroup = group.folderName }
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    val groupTracks = remember(allTracks, selectedFolderGroup, searchQuery) {
                                        allTracks.filter { track ->
                                            val path = track.filePath
                                            val folder = if (path != null) File(path).parentFile?.name ?: "Bilinmeyen Klasör" else "Bilinmeyen Klasör"
                                            folder.equals(selectedFolderGroup, ignoreCase = true) && (searchQuery.isBlank() || track.title.matchesSearchQuery(searchQuery))
                                        }
                                    }
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        GroupDetailHeader(
                                            title = selectedFolderGroup!!,
                                            subtitle = "${groupTracks.size} Şarkı",
                                            onBack = { selectedFolderGroup = null }
                                        )
                                        LazyColumn(
                                            modifier = Modifier.fillMaxSize(),
                                            contentPadding = PaddingValues(bottom = 80.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            items(groupTracks, key = { it.id }) { track ->
                                                val isSelected = selectedTrackIds.contains(track.id)
                                                LocalTrackItemCard(
                                                    track = track,
                                                    viewModel = searchViewModel,
                                                    onPlay = { searchViewModel.playLocalQueue(groupTracks, groupTracks.indexOf(track)) },
                                                    isSelected = isSelected,
                                                    isSelectionMode = selectedTrackIds.isNotEmpty(),
                                                    onSelectToggle = { searchViewModel.toggleTrackSelection(track.id) },
                                                    viewMode = currentViewMode
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    "favorites" -> {
                        if (filteredFavoritesList.isEmpty() && favoriteArtists.isEmpty()) {
                            HomeScreenEmptyState(
                                text = if (searchQuery.isBlank()) "Beğenilenlerinizde henüz içerik yok." else "Aradığınız beğenilen içerik bulunamadı.",
                                icon = Icons.Default.Favorite
                            )
                        } else {
                            if (!isGridViewMode) {
                                LazyColumn(
                                    state = listState,
                                    contentPadding = PaddingValues(bottom = 80.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    if (favoriteArtists.isNotEmpty() && searchQuery.isBlank()) {
                                        item(key = "fav_artists_header_list") {
                                            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                                                Text(
                                                    text = "Beğenilen Sanatçılar",
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 17.sp
                                                    ),
                                                    color = MaterialTheme.colorScheme.onBackground,
                                                    modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                                                )

                                                androidx.compose.foundation.lazy.LazyRow(
                                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    items(favoriteArtists.toList(), key = { "fav_artist_$it" }) { artistName ->
                                                        val imageUrl = favoriteArtistImages[artistName] ?: ""
                                                        Column(
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            modifier = Modifier
                                                                .width(80.dp)
                                                                .clickable {
                                                                    searchViewModel.loadCategoryDetail(artistName)
                                                                    onNavigateToCategoryDetail?.invoke(artistName)
                                                                }
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(72.dp)
                                                                    .clip(CircleShape)
                                                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                            ) {
                                                                if (imageUrl.isNotBlank()) {
                                                                    AsyncImage(
                                                                        model = imageUrl,
                                                                        contentDescription = artistName,
                                                                        modifier = Modifier.fillMaxSize(),
                                                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                                                    )
                                                                } else {
                                                                    Icon(
                                                                        imageVector = Icons.Default.Person,
                                                                        contentDescription = artistName,
                                                                        tint = MaterialTheme.colorScheme.primary,
                                                                        modifier = Modifier.size(36.dp).align(Alignment.Center)
                                                                    )
                                                                }
                                                            }

                                                            Spacer(modifier = Modifier.height(6.dp))

                                                            Text(
                                                                text = artistName,
                                                                style = MaterialTheme.typography.bodySmall.copy(
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontSize = 12.sp
                                                                ),
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    items(filteredFavoritesList, key = { it.videoId }) { favTrack ->
                                        val isSelected = selectedFavoriteVideoIds.contains(favTrack.videoId)
                                        val localMatch = filteredLocalTracks.find {
                                            it.id.toString() == favTrack.videoId || it.uri == favTrack.url || (it.filePath != null && it.filePath == favTrack.url)
                                        }
                                        val localTrack = localMatch ?: searchViewModel.dtoToLocalTrack(favTrack)

                                        LocalTrackItemCard(
                                            track = localTrack,
                                            viewModel = searchViewModel,
                                            onPlay = {
                                                if (selectedFavoriteVideoIds.isNotEmpty()) {
                                                    searchViewModel.toggleFavoriteSelection(favTrack.videoId)
                                                } else {
                                                    val index = filteredFavoritesList.indexOf(favTrack)
                                                    searchViewModel.playStreamQueue(filteredFavoritesList, if (index >= 0) index else 0)
                                                }
                                            },
                                            isSelected = isSelected,
                                            isSelectionMode = selectedFavoriteVideoIds.isNotEmpty(),
                                            onSelectToggle = { searchViewModel.toggleFavoriteSelection(favTrack.videoId) },
                                            isFavoritesTab = true,
                                            onRemoveFromFavorites = { searchViewModel.toggleFavorite(favTrack) },
                                            viewMode = currentViewMode
                                        )
                                    }
                                }
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 80.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (favoriteArtists.isNotEmpty() && searchQuery.isBlank()) {
                                        item(
                                            key = "fav_artists_header_grid",
                                            span = { GridItemSpan(2) }
                                        ) {
                                            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                                                Text(
                                                    text = "Beğenilen Sanatçılar",
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 17.sp
                                                    ),
                                                    color = MaterialTheme.colorScheme.onBackground,
                                                    modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                                                )

                                                androidx.compose.foundation.lazy.LazyRow(
                                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    items(favoriteArtists.toList(), key = { "fav_artist_$it" }) { artistName ->
                                                        val imageUrl = favoriteArtistImages[artistName] ?: ""
                                                        Column(
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            modifier = Modifier
                                                                .width(80.dp)
                                                                .clickable {
                                                                    searchViewModel.loadCategoryDetail(artistName)
                                                                    onNavigateToCategoryDetail?.invoke(artistName)
                                                                }
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(72.dp)
                                                                    .clip(CircleShape)
                                                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                            ) {
                                                                if (imageUrl.isNotBlank()) {
                                                                    AsyncImage(
                                                                        model = imageUrl,
                                                                        contentDescription = artistName,
                                                                        modifier = Modifier.fillMaxSize(),
                                                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                                                    )
                                                                } else {
                                                                    Icon(
                                                                        imageVector = Icons.Default.Person,
                                                                        contentDescription = artistName,
                                                                        tint = MaterialTheme.colorScheme.primary,
                                                                        modifier = Modifier.size(36.dp).align(Alignment.Center)
                                                                    )
                                                                }
                                                            }

                                                            Spacer(modifier = Modifier.height(6.dp))

                                                            Text(
                                                                text = artistName,
                                                                style = MaterialTheme.typography.bodySmall.copy(
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontSize = 12.sp
                                                                ),
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    gridItems(filteredFavoritesList, key = { it.videoId }) { favTrack ->
                                        val isSelected = selectedFavoriteVideoIds.contains(favTrack.videoId)
                                        val localMatch = filteredLocalTracks.find {
                                            it.id.toString() == favTrack.videoId || it.uri == favTrack.url || (it.filePath != null && it.filePath == favTrack.url)
                                        }
                                        val localTrack = localMatch ?: searchViewModel.dtoToLocalTrack(favTrack)

                                        LocalTrackGridCard(
                                            track = localTrack,
                                            viewModel = searchViewModel,
                                            onPlay = {
                                                if (selectedFavoriteVideoIds.isNotEmpty()) {
                                                    searchViewModel.toggleFavoriteSelection(favTrack.videoId)
                                                } else {
                                                    val index = filteredFavoritesList.indexOf(favTrack)
                                                    searchViewModel.playStreamQueue(filteredFavoritesList, if (index >= 0) index else 0)
                                                }
                                            },
                                            isSelected = isSelected,
                                            isSelectionMode = selectedFavoriteVideoIds.isNotEmpty(),
                                            onSelectToggle = { searchViewModel.toggleFavoriteSelection(favTrack.videoId) },
                                            isFavoritesTab = true,
                                            onRemoveFromFavorites = { searchViewModel.toggleFavorite(favTrack) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    "playlists" -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Button(
                                onClick = { showCreatePlaylistDialog = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.create_playlist))
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            if (filteredPlaylists.isEmpty()) {
                                HomeScreenEmptyState(
                                    text = stringResource(R.string.no_playlists_yet),
                                    icon = Icons.AutoMirrored.Filled.PlaylistPlay
                                )
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(bottom = 80.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(filteredPlaylists) { playlist ->
                                        PlaylistSummaryCard(
                                            playlist = playlist,
                                            viewModel = searchViewModel,
                                            onClick = { selectedPlaylistForDetail = playlist }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    "online" -> {
                        if (isSearchingOnline || uiState is SearchUiState.Loading) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        } else if (uiState is SearchUiState.Error) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    (uiState as SearchUiState.Error).message,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        } else if (onlineResults.isNotEmpty()) {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 80.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(
                                    items = onlineResults,
                                    key = { index, track -> if (track.videoId.isNotBlank()) "${track.videoId}_$index" else "idx_$index" }
                                ) { _, track ->
                                    val downloadStatus = remember(downloadStates, allTracks, track) {
                                        val info = downloadStates[track.videoId]
                                        if (info?.status == DownloadStatus.DOWNLOADING) {
                                            DownloadStatus.DOWNLOADING
                                        } else if (info?.status == DownloadStatus.COMPLETED || allTracks.any { (it.videoId != null && it.videoId == track.videoId) || it.id.toString() == track.videoId }) {
                                            DownloadStatus.COMPLETED
                                        } else {
                                            searchViewModel.getDownloadStatus(track)
                                        }
                                    }
                                    val downloadInfo = downloadStates[track.videoId]
                                    OnlineSearchLiveCard(
                                        track = track,
                                        downloadInfoStatus = downloadStatus,
                                        downloadProgress = downloadInfo?.progress ?: 0,
                                        viewModel = searchViewModel,
                                        enableDownloads = enableOnlineFeatures,
                                        onPlayStream = { searchViewModel.playStreamQueue(onlineResults, onlineResults.indexOf(track)) },
                                        onDownload = { searchViewModel.onDownloadClicked(track) },
                                        viewMode = currentViewMode
                                    )
                                }
                            }
                        } else {
                            if (rememberSearchHistory && searchHistory.isNotEmpty()) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.search_history),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        TextButton(onClick = { searchViewModel.clearSearchHistory() }) {
                                            Text(
                                                stringResource(R.string.clear_search_history_setting),
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(bottom = 80.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        items(searchHistory) { historyItem ->
                                            Card(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        searchQuery = historyItem
                                                        searchViewModel.onOnlineQueryChanged(historyItem)
                                                        searchViewModel.performSearch(historyItem)
                                                    },
                                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.History,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Text(
                                                        text = historyItem,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                HomeScreenEmptyState(
                                    text = "Aramak istediğiniz müzik adını yazın...",
                                    icon = ShortHandleSearchIcon
                                )
                            }
                        }
                    }
                }
            }

        trackToAddToPlaylist?.let { track ->
            AddToPlaylistDialog(
                playlists = dbPlaylists,
                onSelectPlaylist = { playlist ->
                    val dto = OnlineSearchResultDto(
                        videoId = if (!track.videoId.isNullOrBlank()) track.videoId!! else track.id.toString(),
                        title = track.title,
                        uploaderName = track.artist,
                        durationString = track.duration,
                        thumbnailUrl = track.artworkUri ?: "",
                        url = track.uri
                    )
                    searchViewModel.addTrackToPlaylist(playlist.id, dto)
                    trackToAddToPlaylist = null
                },
                onCreateNewPlaylist = { name ->
                    searchViewModel.createPlaylist(name)
                    trackToAddToPlaylist = null
                },
                onDismiss = { trackToAddToPlaylist = null }
            )
        }

        if (showCreatePlaylistDialog) {
            AlertDialog(
                onDismissRequest = { showCreatePlaylistDialog = false },
                title = { Text(stringResource(R.string.create_playlist)) },
                text = {
                    OutlinedTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        label = { Text(stringResource(R.string.playlist_name_label)) },
                        singleLine = true
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (newPlaylistName.isNotBlank()) {
                                searchViewModel.createPlaylist(newPlaylistName.trim())
                                newPlaylistName = ""
                                showCreatePlaylistDialog = false
                            }
                        }
                    ) {
                        Text(stringResource(R.string.save))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCreatePlaylistDialog = false }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            )
        }

        if (showDeleteSelectedDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteSelectedDialog = false },
                title = { Text("Seçili Şarkıları Sil") },
                text = { Text("${selectedTrackIds.size} adet şarkıyı silmek istediğinize emin misiniz?") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            searchViewModel.deleteSelectedTracks(selectedTrackIds)
                            showDeleteSelectedDialog = false
                        }
                    ) {
                        Text("Sil", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteSelectedDialog = false }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            )
        }

        if (showAddSelectedToPlaylistDialog) {
            AddToPlaylistDialog(
                playlists = dbPlaylists,
                onSelectPlaylist = { playlist ->
                    searchViewModel.addSelectedToPlaylist(playlist.id, selectedTrackIds)
                    showAddSelectedToPlaylistDialog = false
                },
                onCreateNewPlaylist = { name ->
                    searchViewModel.createPlaylist(name)
                    showAddSelectedToPlaylistDialog = false
                },
                onDismiss = { showAddSelectedToPlaylistDialog = false }
            )
        }

        if (showDeleteSelectedFavoritesDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteSelectedFavoritesDialog = false },
                title = { Text("Seçili Favorileri Çıkar") },
                text = { Text("${selectedFavoriteVideoIds.size} adet parçayı favorilerden çıkarmak istediğinize emin misiniz?") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            searchViewModel.removeSelectedFromFavorites(selectedFavoriteVideoIds)
                            showDeleteSelectedFavoritesDialog = false
                        }
                    ) {
                        Text("Çıkar", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteSelectedFavoritesDialog = false }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            )
        }

        if (showAddSelectedFavoritesToPlaylistDialog) {
            AddToPlaylistDialog(
                playlists = dbPlaylists,
                onSelectPlaylist = { playlist ->
                    searchViewModel.addSelectedFavoritesToPlaylist(playlist.id, selectedFavoriteVideoIds)
                    showAddSelectedFavoritesToPlaylistDialog = false
                },
                onCreateNewPlaylist = { name ->
                    searchViewModel.createPlaylist(name)
                    showAddSelectedFavoritesToPlaylistDialog = false
                },
                onDismiss = { showAddSelectedFavoritesToPlaylistDialog = false }
            )
        }
    }
}

@Composable
fun TrackRowCard(
    track: LocalTrack,
    showTitleSheen: Boolean = true,
    onPlayTrack: (LocalTrack) -> Unit,
    onPlayNextTrack: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onDelete: () -> Unit
) {
    var showInfoDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val cardBg = MaterialTheme.colorScheme.surfaceContainer
    val sheenBrush = if (!showTitleSheen) {
        Brush.horizontalGradient(listOf(cardBg, cardBg))
    } else {
        Brush.horizontalGradient(
            listOf(
                cardBg,
                MysticGoldMat.copy(alpha = 0.10f)
            )
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPlayTrack(track) },
        colors = CardDefaults.cardColors(containerColor = cardBg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(sheenBrush)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (track.artworkUri != null) {
                        AsyncImage(
                            model = track.artworkUri,
                            contentDescription = null,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(MaterialTheme.shapes.small),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    var menuExpanded by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.options))
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_add_to_queue)) },
                                onClick = {
                                    onPlayNextTrack()
                                    menuExpanded = false
                                },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_add_to_playlist)) },
                                onClick = {
                                    onAddToPlaylist()
                                    menuExpanded = false
                                },
                                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_info)) },
                                onClick = {
                                    showInfoDialog = true
                                    menuExpanded = false
                                },
                                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_delete)) },
                                onClick = {
                                    showDeleteConfirmDialog = true
                                    menuExpanded = false
                                },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showInfoDialog) {
        TrackInfoDialog(
            title = track.title,
            artist = track.artist,
            duration = track.duration,
            uriString = track.uri,
            filePath = track.filePath,
            onDismiss = { showInfoDialog = false }
        )
    }

    if (showDeleteConfirmDialog) {
        DeleteTrackConfirmationDialog(
            trackTitle = track.title,
            onConfirm = {
                onDelete()
                showDeleteConfirmDialog = false
            },
            onDismiss = { showDeleteConfirmDialog = false }
        )
    }
}
}
}
