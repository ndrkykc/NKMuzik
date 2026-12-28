package com.nkapps.nkmuzik.ui.search

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.FavoriteBorder
import com.nkapps.nkmuzik.data.preferences.AppUsageMode
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.nkapps.nkmuzik.ui.theme.MysticGoldMat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import androidx.compose.ui.res.stringResource
import com.nkapps.nkmuzik.R
import coil.compose.AsyncImage
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.downloader.DownloadStatus
import com.nkapps.nkmuzik.ui.common.ShortHandleSearchIcon
import com.nkapps.nkmuzik.ui.library.AddToPlaylistDialog
import android.widget.Toast
import com.nkapps.nkmuzik.utils.ArtworkUtils
import kotlinx.coroutines.launch

@Composable
fun OnlineSearchScreen(
    viewModel: SearchViewModel,
    onNavigateToCategoryDetail: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedTrack by viewModel.selectedTrack.collectAsStateWithLifecycle()
    val selectedMixDetail by viewModel.selectedMixDetail.collectAsStateWithLifecycle()
    val dbPlaylists by viewModel.dbPlaylists.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val downloadStates by viewModel.downloadStates.collectAsStateWithLifecycle()
    val localTracks by viewModel.localTracks.collectAsStateWithLifecycle()
    val showSuggestions by viewModel.showSuggestions.collectAsStateWithLifecycle()
    val enableOnlineFeatures by viewModel.enableOnlineFeatures.collectAsStateWithLifecycle()
    val isOnlineSearchSource by viewModel.isOnlineSearchSource.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val rememberSearchHistory by viewModel.rememberSearchHistory.collectAsStateWithLifecycle()
    val hasSeenSearchSettingsHintAnim by viewModel.hasSeenSearchSettingsHintAnim.collectAsStateWithLifecycle()
    val currentUsageMode by viewModel.usageMode.collectAsStateWithLifecycle()
    val isProMode = currentUsageMode == AppUsageMode.PRO

    var trackToAddToPlaylist by remember { mutableStateOf<OnlineSearchResultDto?>(null) }
    var showSearchFilterSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(uiState) {
        if (uiState is SearchUiState.Error) {
            val errorMsg = (uiState as SearchUiState.Error).message
            Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            if (uiState !is SearchUiState.Error || (uiState as SearchUiState.Error).message != msg) {
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
            scope.launch {
                snackbarHostState.showSnackbar(msg)
            }
            viewModel.clearToastMessage()
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spokenText.isNullOrBlank()) {
                viewModel.onOnlineQueryChanged(spokenText)
                viewModel.performSearch(spokenText)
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

    val searchInteractionSource = remember { MutableInteractionSource() }
    val isSearchFocused by searchInteractionSource.collectIsFocusedAsState()

    BackHandler(enabled = selectedMixDetail != null) {
        viewModel.closeMixDetail()
    }

    if (selectedMixDetail != null) {
        com.nkapps.nkmuzik.ui.home.components.MixDetailScreen(
            mixData = selectedMixDetail!!,
            viewModel = viewModel,
            onBack = { viewModel.closeMixDetail() },
            onNavigateToCategoryDetail = onNavigateToCategoryDetail
        )
    } else {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .statusBarsPadding()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {
                        viewModel.dismissSuggestions()
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    })
                }
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    var searchBarWidth by remember { mutableIntStateOf(0) }
                    var searchBarHeight by remember { mutableIntStateOf(0) }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { 
                            viewModel.onQueryChanged(it) 
                        },
                        interactionSource = searchInteractionSource,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged {
                                searchBarWidth = it.width
                                searchBarHeight = it.height
                            },
                        textStyle = LocalTextStyle.current.copy(fontSize = 15.sp),
                        placeholder = if (isSearchFocused) null else {
                            {
                                Text(stringResource(R.string.search_hint_all))
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = ShortHandleSearchIcon,
                                contentDescription = null
                            )
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = {
                                        viewModel.onQueryChanged("")
                                        viewModel.openSuggestions()
                                    }) {
                                        Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.clear))
                                    }
                                }
                                IconButton(onClick = launchVoiceSearch) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = stringResource(R.string.voice_search),
                                        tint = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = CircleShape,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Search
                        ),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (searchQuery.isNotBlank()) {
                                    viewModel.dismissSuggestions()
                                    viewModel.performSearch(searchQuery)
                                }
                                focusManager.clearFocus()
                                keyboardController?.hide()
                            }
                        )
                    )

                    val searchCompletions by viewModel.searchCompletions.collectAsStateWithLifecycle()
                    val displayCompletions = searchQuery.isNotBlank() && searchCompletions.isNotEmpty()

                    if (showSuggestions && displayCompletions) {
                        val searchBarWidthDp = with(LocalDensity.current) { searchBarWidth.toDp() }
                        Popup(
                            alignment = Alignment.TopStart,
                            offset = IntOffset(x = 0, y = searchBarHeight),
                            onDismissRequest = { viewModel.dismissSuggestions() },
                            properties = PopupProperties(
                                focusable = false,
                                dismissOnBackPress = true,
                                dismissOnClickOutside = true
                            )
                        ) {
                            Surface(
                                modifier = Modifier
                                    .then(
                                        if (searchBarWidth > 0) Modifier.width(searchBarWidthDp)
                                        else Modifier.fillMaxWidth()
                                    )
                                    .padding(top = 4.dp)
                                    .zIndex(10f),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                tonalElevation = 4.dp,
                                shadowElevation = 6.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                ) {
                                    searchCompletions.forEach { suggestion ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    viewModel.selectCompletion(suggestion)
                                                    focusManager.clearFocus()
                                                    keyboardController?.hide()
                                                }
                                                .padding(horizontal = 16.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = ShortHandleSearchIcon,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.outline
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text(
                                                text = suggestion,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    Spacer(modifier = Modifier.height(12.dp))

                    when (val state = uiState) {
                        is SearchUiState.Idle -> {
                            if (rememberSearchHistory && searchHistory.isNotEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.search_history),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        TextButton(onClick = { viewModel.clearSearchHistory() }) {
                                            Text(
                                                text = stringResource(R.string.clear_history),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        items(searchHistory) { historyQuery ->
                                            Surface(
                                                shape = MaterialTheme.shapes.medium,
                                                color = MaterialTheme.colorScheme.surfaceContainer,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        viewModel.onQueryChanged(historyQuery)
                                                        viewModel.performSearch(historyQuery)
                                                        focusManager.clearFocus()
                                                        keyboardController?.hide()
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.History,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(20.dp),
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                        Spacer(modifier = Modifier.width(12.dp))
                                                        Text(
                                                            text = historyQuery,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            viewModel.removeSearchHistoryQuery(historyQuery)
                                                        },
                                                        modifier = Modifier.size(28.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Clear,
                                                            contentDescription = "Sil",
                                                            modifier = Modifier.size(18.dp),
                                                            tint = MaterialTheme.colorScheme.outline
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    AnimatedVisibility(
                                        visible = isProMode && searchQuery.isBlank(),
                                        enter = fadeIn(tween(260)) + expandVertically(tween(260)),
                                        exit = fadeOut(tween(240)) + shrinkVertically(tween(240))
                                    ) {
                                        PullUpSearchSettingsHint(
                                            onOpenSettings = {
                                                viewModel.dismissSuggestions()
                                                focusManager.clearFocus()
                                                keyboardController?.hide()
                                                showSearchFilterSheet = true
                                            },
                                            shouldPlayIntroBounce = hasSeenSearchSettingsHintAnim == false,
                                            onIntroBouncePlayed = { viewModel.markSearchSettingsHintAnimSeen() },
                                            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(
                                                imageVector = ShortHandleSearchIcon,
                                                contentDescription = null,
                                                modifier = Modifier.size(64.dp),
                                                tint = MaterialTheme.colorScheme.outline
                                            )
                                            Spacer(modifier = Modifier.height(16.dp))
                                            Text(
                                                stringResource(R.string.online_search_idle_prompt),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.outline
                                            )
                                        }
                                    }
                                    if (isProMode && searchQuery.isBlank()) {
                                        PullUpSearchSettingsHint(
                                            onOpenSettings = {
                                                viewModel.dismissSuggestions()
                                                focusManager.clearFocus()
                                                keyboardController?.hide()
                                                showSearchFilterSheet = true
                                            },
                                            shouldPlayIntroBounce = hasSeenSearchSettingsHintAnim == false,
                                            onIntroBouncePlayed = { viewModel.markSearchSettingsHintAnimSeen() },
                                            modifier = Modifier.padding(bottom = 16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        is SearchUiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        is SearchUiState.Error -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Error",
                                        modifier = Modifier.size(64.dp),
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge)
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Button(onClick = { viewModel.performSearch(searchQuery) }) {
                                        Text("Tekrar Dene")
                                    }
                                }
                            }
                        }
                        is SearchUiState.Success -> {
                            val usageMode by viewModel.usageMode.collectAsStateWithLifecycle()
                            val homeViewMode by viewModel.homeViewMode.collectAsStateWithLifecycle()
                            val showTitleSheen by viewModel.showTitleSheen.collectAsStateWithLifecycle()
                            val useBottomNavBar by viewModel.useBottomNavBar.collectAsStateWithLifecycle()
                            val showSearchArtistHeroCard by viewModel.showSearchArtistHeroCard.collectAsStateWithLifecycle()
                            val artistHeroCardData by viewModel.artistHeroCardData.collectAsStateWithLifecycle()
                            val isKolayAppMode = usageMode == AppUsageMode.KOLAY
                            val currentViewMode = if (isKolayAppMode) 2 else homeViewMode

                            val isSearchArtistHeroCardEnabled = (usageMode == AppUsageMode.PRO) && useBottomNavBar && showSearchArtistHeroCard

                            val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
                            val listState = androidx.compose.foundation.lazy.rememberLazyListState()

                            LaunchedEffect(state.results, artistHeroCardData) {
                                if (state.results.isNotEmpty()) {
                                    if (currentViewMode == 1) {
                                        gridState.scrollToItem(0)
                                    } else {
                                        listState.scrollToItem(0)
                                    }
                                }
                            }

                            if (currentViewMode == 1) {
                                androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                                    state = gridState,
                                    columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(2),
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 80.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (isSearchArtistHeroCardEnabled && artistHeroCardData != null) {
                                        item(
                                            key = "artist_hero_card_grid_top",
                                            span = { androidx.compose.foundation.lazy.grid.GridItemSpan(2) }
                                        ) {
                                            artistHeroCardData?.let { hero ->
                                                val favoriteArtists by viewModel.favoriteArtists.collectAsStateWithLifecycle()
                                                val isHeroFavorite = remember(favoriteArtists, hero.name) {
                                                    val normalized = hero.name.trim()
                                                    normalized.isNotBlank() && favoriteArtists.any { it.equals(normalized, ignoreCase = true) }
                                                }
                                                ArtistHeroCard(
                                                    artistData = hero,
                                                    isFavorite = isHeroFavorite,
                                                    onToggleFavorite = { viewModel.toggleFavoriteArtist(hero.name) },
                                                    onNavigateToArtist = { artistName ->
                                                        viewModel.loadCategoryDetail(artistName)
                                                        onNavigateToCategoryDetail?.invoke(artistName)
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    items(
                                        count = state.results.size,
                                        key = { index -> 
                                            val track = state.results[index]
                                            if (track.videoId.isNotBlank()) "${track.videoId}_$index" else "idx_$index" 
                                        }
                                    ) { index ->
                                        val track = state.results[index]
                                        val downloadStatus = remember(downloadStates, localTracks, track) {
                                            val info = downloadStates[track.videoId]
                                            if (info?.status == DownloadStatus.DOWNLOADING) {
                                                DownloadStatus.DOWNLOADING
                                            } else if (info?.status == DownloadStatus.COMPLETED || localTracks.any { (it.videoId != null && it.videoId == track.videoId) || it.id.toString() == track.videoId || (track.videoId.isNotBlank() && it.uri.contains(track.videoId)) }) {
                                                DownloadStatus.COMPLETED
                                            } else {
                                                viewModel.getDownloadStatus(track)
                                            }
                                        }
                                        val downloadInfo = downloadStates[track.videoId]
                                        OnlineSearchResultCard(
                                            track = track,
                                            downloadInfoStatus = downloadStatus,
                                            downloadProgress = downloadInfo?.progress ?: 0,
                                            enableDownloads = enableOnlineFeatures,
                                            viewMode = currentViewMode,
                                            showTitleSheen = showTitleSheen,
                                            onPlayStream = {
                                                viewModel.dismissSuggestions()
                                                viewModel.playStreamQueue(state.results, state.results.indexOf(track))
                                            },
                                            onDownload = {
                                                viewModel.dismissSuggestions()
                                                viewModel.onDownloadClicked(track)
                                            },
                                            onCancelDownload = {
                                                viewModel.cancelDownload(track.videoId)
                                            },
                                            onTrackOptions = {
                                                viewModel.selectTrack(track)
                                            }
                                        )
                                    }
                                }
                            } else {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 80.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (isSearchArtistHeroCardEnabled && artistHeroCardData != null) {
                                        item(key = "artist_hero_card_top") {
                                            artistHeroCardData?.let { hero ->
                                                val favoriteArtists by viewModel.favoriteArtists.collectAsStateWithLifecycle()
                                                val isHeroFavorite = remember(favoriteArtists, hero.name) {
                                                    val normalized = hero.name.trim()
                                                    normalized.isNotBlank() && favoriteArtists.any { it.equals(normalized, ignoreCase = true) }
                                                }
                                                ArtistHeroCard(
                                                    artistData = hero,
                                                    isFavorite = isHeroFavorite,
                                                    onToggleFavorite = { viewModel.toggleFavoriteArtist(hero.name) },
                                                    onNavigateToArtist = { artistName ->
                                                        viewModel.loadCategoryDetail(artistName)
                                                        onNavigateToCategoryDetail?.invoke(artistName)
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    itemsIndexed(
                                        items = state.results,
                                        key = { index, track -> if (track.videoId.isNotBlank()) "${track.videoId}_$index" else "idx_$index" }
                                    ) { _, track ->
                                        val downloadStatus = remember(downloadStates, localTracks, track) {
                                            val info = downloadStates[track.videoId]
                                            if (info?.status == DownloadStatus.DOWNLOADING) {
                                                DownloadStatus.DOWNLOADING
                                            } else if (info?.status == DownloadStatus.COMPLETED || localTracks.any { (it.videoId != null && it.videoId == track.videoId) || it.id.toString() == track.videoId || (track.videoId.isNotBlank() && it.uri.contains(track.videoId)) }) {
                                                DownloadStatus.COMPLETED
                                            } else {
                                                viewModel.getDownloadStatus(track)
                                            }
                                        }
                                        val downloadInfo = downloadStates[track.videoId]
                                        OnlineSearchResultCard(
                                            track = track,
                                            downloadInfoStatus = downloadStatus,
                                            downloadProgress = downloadInfo?.progress ?: 0,
                                            enableDownloads = enableOnlineFeatures,
                                            viewMode = currentViewMode,
                                            showTitleSheen = showTitleSheen,
                                            onPlayStream = {
                                                viewModel.dismissSuggestions()
                                                viewModel.playStreamQueue(state.results, state.results.indexOf(track))
                                            },
                                            onDownload = {
                                                viewModel.dismissSuggestions()
                                                viewModel.onDownloadClicked(track)
                                            },
                                            onCancelDownload = {
                                                viewModel.cancelDownload(track.videoId)
                                            },
                                            onTrackOptions = {
                                                viewModel.selectTrack(track)
                                            }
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

        if (showSearchFilterSheet) {
            SearchFilterSettingsSheet(
                viewModel = viewModel,
                onDismiss = { showSearchFilterSheet = false }
            )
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

@Composable
fun OnlineSearchResultCard(
    track: OnlineSearchResultDto,
    downloadInfoStatus: DownloadStatus?,
    downloadProgress: Int,
    enableDownloads: Boolean = true,
    viewMode: Int = 0,
    showTitleSheen: Boolean = false,
    onPlayStream: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onTrackOptions: (() -> Unit)? = null
) {
    val currentContext = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val onCardClick: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
        onPlayStream()
    }
    val onDownloadClick: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
        onDownload()
    }

    val isKolayView = viewMode == 2
    val cardBg = if (showTitleSheen) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent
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
            .clickable(onClick = onCardClick),
        colors = CardDefaults.cardColors(containerColor = cardBg)
    ) {
        if (viewMode == 1) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(sheenBrush)
                    .padding(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(MaterialTheme.shapes.medium)
                ) {
                    val artModel = ArtworkUtils.getArtworkModel(
                        currentContext,
                        track.thumbnailUrl,
                        track.title,
                        track.videoId,
                        track.durationString,
                        track.uploaderName,
                        cropSquare = true
                    )
                    AsyncImage(
                        model = artModel,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = track.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${track.uploaderName} • ${track.durationString}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (enableDownloads) {
                        when (downloadInfoStatus) {
                            DownloadStatus.DOWNLOADING -> {
                                IconButton(
                                    onClick = onCancelDownload,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(
                                            progress = { (if (downloadProgress > 0) downloadProgress / 100f else 0.1f).coerceIn(0f, 1f) },
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "İptal Et",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                            DownloadStatus.COMPLETED -> {
                                IconButton(
                                    onClick = {},
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = stringResource(R.string.downloaded),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            else -> {
                                IconButton(
                                    onClick = onDownloadClick,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Download,
                                        contentDescription = stringResource(R.string.action_download),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val coverSize = if (isKolayView) 90.dp else 64.dp
            val contentPadding = if (isKolayView) 10.dp else 8.dp

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(sheenBrush)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(contentPadding),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = if (isKolayView) {
                            Modifier
                                .height(coverSize)
                                .aspectRatio(16f / 9f)
                                .clip(MaterialTheme.shapes.medium)
                        } else {
                            Modifier
                                .size(coverSize)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(7.dp))
                        }
                    ) {
                        val artModel = ArtworkUtils.getArtworkModel(
                            currentContext,
                            track.thumbnailUrl,
                            track.title,
                            track.videoId,
                            track.durationString,
                            track.uploaderName,
                            cropSquare = !isKolayView
                        )
                        AsyncImage(
                            model = artModel,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = if (isKolayView) ContentScale.Fit else ContentScale.Crop
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = if (isKolayView) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isKolayView) FontWeight.Bold else FontWeight.Medium,
                            maxLines = if (isKolayView) 2 else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(if (isKolayView) 4.dp else 2.dp))
                        Text(
                            text = "${track.uploaderName} • ${track.durationString}",
                            style = if (isKolayView) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        if (enableDownloads) {
                            when (downloadInfoStatus) {
                                DownloadStatus.DOWNLOADING -> {
                                    IconButton(
                                        onClick = onCancelDownload,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            CircularProgressIndicator(
                                                progress = { (if (downloadProgress > 0) downloadProgress / 100f else 0.1f).coerceIn(0f, 1f) },
                                                modifier = Modifier.size(32.dp),
                                                strokeWidth = 2.5.dp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "İptal Et",
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                DownloadStatus.COMPLETED -> {
                                    IconButton(
                                        onClick = {},
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = stringResource(R.string.downloaded),
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                                else -> {
                                    IconButton(
                                        onClick = onDownloadClick,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Download,
                                            contentDescription = stringResource(R.string.action_download),
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (onTrackOptions != null) {
                            IconButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    onTrackOptions()
                                },
                                modifier = Modifier.size(if (isKolayView) 48.dp else 36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = stringResource(R.string.options),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(if (isKolayView) 24.dp else 20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ArtistHeroCard(
    artistData: com.nkapps.nkmuzik.data.repository.ArtistHeroCardData,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onNavigateToArtist: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // Ana kart artık tamamen tıklanabilir
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .clickable { onNavigateToArtist(artistData.name) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            ) {
                if (artistData.imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = artistData.imageUrl,
                        contentDescription = artistData.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(36.dp)
                            .align(Alignment.Center)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = artistData.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                val subtitleText = if (artistData.albumCount > 0) {
                    "${artistData.albumCount} Albüm & Single"
                } else {
                    "Sanatçı Profili"
                }

                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Sağ Taraf: Sadece Takip Et Butonu
            val isLightTheme = MaterialTheme.colorScheme.background.luminance() > 0.5f
            val outlineBorder = if (isLightTheme && isFavorite) {
                androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFF7A00))
            } else {
                null
            }
            
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isFavorite) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                border = outlineBorder,
                // Ana kartın onClick'i ile çakışmaması için
                modifier = Modifier.clickable { onToggleFavorite() }
            ) {
                Text(
                    text = if (isFavorite) "Takipten Çık" else "Takip Et",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isFavorite) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}
