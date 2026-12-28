package com.nkapps.nkmuzik.ui.main

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import com.nkapps.nkmuzik.ui.player.InlineLyricsView
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.zIndex
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nkapps.nkmuzik.R
import com.nkapps.nkmuzik.ui.navigation.AppBottomNavigationBar
import com.nkapps.nkmuzik.ui.navigation.AppNavHost
import com.nkapps.nkmuzik.ui.navigation.Screen
import com.nkapps.nkmuzik.ui.permission.PermissionHandler
import com.nkapps.nkmuzik.ui.player.LandscapeFullScreenPlayer
import com.nkapps.nkmuzik.ui.player.MiniPlayer
import com.nkapps.nkmuzik.ui.player.NowPlayingBottomSheet
import com.nkapps.nkmuzik.ui.search.SearchViewModel

@Composable
fun MainScreen(viewModel: SearchViewModel = hiltViewModel()) {
    PermissionHandler(
        onPermissionsGranted = {
            viewModel.loadLocalTracks()
        }
    ) {
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route

        val useBottomNavBar by viewModel.useBottomNavBar.collectAsStateWithLifecycle()
        val queueItems by viewModel.queueItems.collectAsStateWithLifecycle()
        val currentQueueIndex by viewModel.currentQueueIndex.collectAsStateWithLifecycle()
        val currentPlayingTrack by viewModel.currentPlayingTrack.collectAsStateWithLifecycle()
        val activeDownloadInfo by viewModel.activeDownloadInfo.collectAsStateWithLifecycle()
        val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
        val currentPosition by viewModel.currentPosition.collectAsStateWithLifecycle()
        val duration by viewModel.duration.collectAsStateWithLifecycle()
        val dynamicColor by viewModel.dynamicColor.collectAsStateWithLifecycle()
        val miniPlayerFullStyle by viewModel.miniPlayerFullStyle.collectAsStateWithLifecycle()
        val activePlayer by viewModel.activePlayer.collectAsStateWithLifecycle()
        val isVideoMode by viewModel.isVideoMode.collectAsStateWithLifecycle()
        val favorites by viewModel.favorites.collectAsStateWithLifecycle()

        val isCurrentTrackFavorite = remember(favorites, currentPlayingTrack) {
            val t = currentPlayingTrack ?: return@remember false
            favorites.any { fav ->
                (t.videoId.isNotBlank() && fav.videoId == t.videoId) ||
                    (t.url.isNotBlank() && fav.url == t.url)
            }
        }

        val effectiveTrack = remember(activeDownloadInfo, currentPlayingTrack) {
            if (activeDownloadInfo != null) {
                com.nkapps.nkmuzik.data.model.OnlineSearchResultDto(
                    videoId = activeDownloadInfo!!.videoId,
                    title = activeDownloadInfo!!.title,
                    uploaderName = if (activeDownloadInfo!!.artist.isNotBlank()) activeDownloadInfo!!.artist else "İndiriliyor",
                    durationString = "",
                    thumbnailUrl = activeDownloadInfo!!.thumbnailUrl,
                    url = ""
                )
            } else {
                currentPlayingTrack
            }
        }
        val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
        var showNowPlaying by rememberSaveable { mutableStateOf(false) }
        var isLyricsFullscreen by rememberSaveable { mutableStateOf(false) }
        var showLyricsOverlay by rememberSaveable { mutableStateOf(false) }

        LaunchedEffect(showNowPlaying) {
            if (!showNowPlaying) {
                isLyricsFullscreen = false
            }
        }

        val context = LocalContext.current
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val coroutineScope = rememberCoroutineScope()

        var backPressedTime by remember { mutableLongStateOf(0L) }

        BackHandler(enabled = true) {
            if (showLyricsOverlay) {
                showLyricsOverlay = false
                showNowPlaying = true
            } else if (isLyricsFullscreen) {
                isLyricsFullscreen = false
            } else if (showNowPlaying) {
                showNowPlaying = false
            } else if (navController.previousBackStackEntry != null) {
                navController.popBackStack()
            } else {
                val currentTime = System.currentTimeMillis()
                if (currentTime - backPressedTime < 2000L) {
                    (context as? Activity)?.finish()
                } else {
                    backPressedTime = currentTime
                    Toast.makeText(context, context.resources.getString(R.string.press_again_to_exit), Toast.LENGTH_SHORT).show()
                }
            }
        }

        val snackbarHostState = remember { SnackbarHostState() }

        LaunchedEffect(Unit) {
            viewModel.openFullPlayerEvent.collect {
                showNowPlaying = true
            }
        }

        LaunchedEffect(Unit) {
            viewModel.openCategoryDetailEvent.collect { artistName ->
                navController.navigate(Screen.CategoryDetail(artistName))
            }
        }

        LaunchedEffect(toastMessage) {
            toastMessage?.let { msg ->
                snackbarHostState.showSnackbar(msg)
                viewModel.clearToastMessage()
            }
        }

        val selectedMixDetail by viewModel.selectedMixDetail.collectAsStateWithLifecycle()

        LaunchedEffect(currentRoute) {
            if (currentRoute?.contains("Home") == false) {
                viewModel.closeMixDetail()
            }
        }

        val miniPlayerEnter = slideInVertically(
            initialOffsetY = { h -> h },
            animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing)
        ) + fadeIn(animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing))

        val miniPlayerExit = slideOutVertically(
            targetOffsetY = { h -> h },
            animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing)
        ) + fadeOut(animationSpec = tween(durationMillis = 350, easing = FastOutLinearInEasing))

        val nowPlayingEnter = slideInVertically(
            initialOffsetY = { h -> h },
            animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing)
        ) + fadeIn(animationSpec = tween(durationMillis = 400, easing = LinearOutSlowInEasing))

        val nowPlayingExit = slideOutVertically(
            targetOffsetY = { h -> h },
            animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing)
        ) + fadeOut(animationSpec = tween(durationMillis = 350, easing = FastOutLinearInEasing))

        Scaffold(
            contentWindowInsets = WindowInsets(0.dp),
            containerColor = Color.Transparent,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    })
                },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                val nextQueueTrack = remember(queueItems, currentQueueIndex) {
                    if (queueItems.size > 1 && currentQueueIndex in queueItems.indices) {
                        queueItems[(currentQueueIndex + 1) % queueItems.size]
                    } else null
                }
                val prevQueueTrack = remember(queueItems, currentQueueIndex) {
                    if (queueItems.size > 1 && currentQueueIndex in queueItems.indices) {
                        queueItems[(currentQueueIndex - 1 + queueItems.size) % queueItems.size]
                    } else null
                }
                if (useBottomNavBar) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(10f)
                            .navigationBarsPadding()
                    ) {
                        effectiveTrack?.let { track ->
                            AnimatedVisibility(
                                visible = (!showNowPlaying || isLyricsFullscreen) && selectedMixDetail == null,
                                enter = miniPlayerEnter,
                                exit = miniPlayerExit
                            ) {
                                MiniPlayer(
                                    track = track,
                                    prevTrack = prevQueueTrack,
                                    nextTrack = nextQueueTrack,
                                    isPlaying = isPlaying,
                                    currentPosition = currentPosition,
                                    duration = duration,
                                    isFavorite = if (activeDownloadInfo != null) false else isCurrentTrackFavorite,
                                    isFullStyle = miniPlayerFullStyle,
                                    activePlayer = activePlayer,
                                    isVideoMode = isVideoMode,
                                    onToggleFavorite = { viewModel.toggleFavorite(track) },
                                    onSkipPrevious = { viewModel.skipToPrevious() },
                                    onPlayPause = {
                                        if (activeDownloadInfo != null) {
                                            activeDownloadInfo?.let { viewModel.cancelDownload(it.videoId) }
                                        } else {
                                            viewModel.togglePlayPause()
                                        }
                                    },
                                    onSkipNext = { viewModel.skipToNext() },
                                    onClick = {
                                        if (activeDownloadInfo == null) {
                                            if (isLyricsFullscreen) {
                                                isLyricsFullscreen = false
                                            } else if (viewModel.handleMiniPlayerClick()) {
                                                if (currentRoute?.contains("Home") == false) {
                                                    navController.navigate(Screen.Home) {
                                                        popUpTo(navController.graph.startDestinationId) {
                                                            saveState = true
                                                        }
                                                        launchSingleTop = true
                                                        restoreState = true
                                                    }
                                                }
                                            } else {
                                                showNowPlaying = true
                                            }
                                        }
                                    },
                                    dynamicColor = dynamicColor,
                                    activeDownloadInfo = activeDownloadInfo,
                                    onCancelDownload = {
                                        activeDownloadInfo?.let { viewModel.cancelDownload(it.videoId) }
                                    },
                                    modifier = if (miniPlayerFullStyle) {
                                        Modifier.padding(start = 12.dp, end = 12.dp, bottom = 6.dp)
                                    } else {
                                        Modifier.fillMaxWidth()
                                    }
                                )
                            }
                        }

                        AppBottomNavigationBar(
                            currentRoute = currentRoute,
                            onNavigate = { screen ->
                                viewModel.closeMixDetail()
                                showLyricsOverlay = false
                                isLyricsFullscreen = false
                                val wasNowPlayingOpen = showNowPlaying
                                if (showNowPlaying) {
                                    showNowPlaying = false
                                }

                                val currentRouteName = currentRoute ?: ""
                                val canPopBack = navController.previousBackStackEntry != null

                                val isHomeTabActive = currentRouteName.contains("Home") || currentRouteName.contains("CategoryDetail") || currentRouteName.contains("ExploreCategories")
                                val isSearchTabActive = currentRouteName.contains("Search")
                                val isLibraryTabActive = currentRouteName.contains("Library")
                                val isSettingsTabActive = currentRouteName.contains("Settings") || currentRouteName.contains("Equalizer") || currentRouteName.contains("About") || currentRouteName.contains("ProSettings") || currentRouteName.contains("AdvancedSettings")

                                val isCurrentTabClicked = when (screen) {
                                    is Screen.Home -> isHomeTabActive
                                    is Screen.Search -> isSearchTabActive
                                    is Screen.Library -> isLibraryTabActive
                                    is Screen.Settings -> isSettingsTabActive
                                    else -> false
                                }

                                if (isCurrentTabClicked) {
                                    if (canPopBack) {
                                        navController.popBackStack()
                                    }
                                } else {
                                    if (canPopBack) {
                                        navController.popBackStack()
                                    }
                                    if (wasNowPlayingOpen) {
                                        coroutineScope.launch {
                                            kotlinx.coroutines.delay(120)
                                            navController.navigate(screen) {
                                                popUpTo(navController.graph.startDestinationId) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    } else {
                                        navController.navigate(screen) {
                                            popUpTo(navController.graph.startDestinationId) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                }
                            }
                        )
                    }
                } else {
                    effectiveTrack?.let { track ->
                        AnimatedVisibility(
                            visible = (!showNowPlaying || isLyricsFullscreen) && selectedMixDetail == null,
                            enter = miniPlayerEnter,
                            exit = miniPlayerExit
                        ) {
                            val isNightBlueTheme = MaterialTheme.colorScheme.background == Color(0xFF0D1322)
                            val miniPlayerBackgroundColor = if (isNightBlueTheme) Color(0xFF182238) else MaterialTheme.colorScheme.surfaceContainer

                            Column(
                                modifier = if (!miniPlayerFullStyle) Modifier.background(miniPlayerBackgroundColor).navigationBarsPadding() else Modifier
                            ) {
                                if (miniPlayerFullStyle) {
                                    Spacer(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .background(Color.Transparent)
                                    )
                                }
                                MiniPlayer(
                                    track = track,
                                    prevTrack = prevQueueTrack,
                                    nextTrack = nextQueueTrack,
                                    isPlaying = isPlaying,
                                    currentPosition = currentPosition,
                                    duration = duration,
                                    isFavorite = if (activeDownloadInfo != null) false else isCurrentTrackFavorite,
                                    isFullStyle = miniPlayerFullStyle,
                                    activePlayer = activePlayer,
                                    isVideoMode = isVideoMode,
                                    onToggleFavorite = { viewModel.toggleFavorite(track) },
                                    onSkipPrevious = { viewModel.skipToPrevious() },
                                    onPlayPause = {
                                        if (activeDownloadInfo != null) {
                                            activeDownloadInfo?.let { viewModel.cancelDownload(it.videoId) }
                                        } else {
                                            viewModel.togglePlayPause()
                                        }
                                    },
                                    onSkipNext = { viewModel.skipToNext() },
                                    onClick = {
                                        if (activeDownloadInfo == null) {
                                            if (isLyricsFullscreen) {
                                                isLyricsFullscreen = false
                                            } else if (viewModel.handleMiniPlayerClick()) {
                                                if (currentRoute?.contains("Home") == false) {
                                                    navController.navigate(Screen.Home) {
                                                        popUpTo(navController.graph.startDestinationId) {
                                                            saveState = true
                                                        }
                                                        launchSingleTop = true
                                                        restoreState = true
                                                    }
                                                }
                                            } else {
                                                showNowPlaying = true
                                            }
                                        }
                                    },
                                    dynamicColor = dynamicColor,
                                    activeDownloadInfo = activeDownloadInfo,
                                    onCancelDownload = {
                                        activeDownloadInfo?.let { viewModel.cancelDownload(it.videoId) }
                                    },
                                    modifier = if (miniPlayerFullStyle) {
                                        Modifier
                                            .navigationBarsPadding()
                                            .padding(start = 16.dp, end = 16.dp, bottom = 28.dp)
                                    } else {
                                        Modifier.fillMaxWidth()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            AppNavHost(
                navController = navController,
                viewModel = viewModel,
                modifier = Modifier.padding(innerPadding)
            )

            AnimatedVisibility(
                visible = showNowPlaying && currentPlayingTrack != null,
                enter = nowPlayingEnter,
                exit = nowPlayingExit
            ) {
                currentPlayingTrack?.let { track ->
                    NowPlayingBottomSheet(
                        track = track,
                        isPlaying = isPlaying,
                        isFavorite = isCurrentTrackFavorite,
                        viewModel = viewModel,
                        onDismiss = {
                            isLyricsFullscreen = false
                            showNowPlaying = false
                        },
                        onPlayPauseToggle = { viewModel.togglePlayPause() },
                        onToggleFavorite = { viewModel.toggleFavorite(track) },
                        onNavigateToCategoryDetail = { artistName ->
                            isLyricsFullscreen = false
                            showNowPlaying = false
                            viewModel.loadCategoryDetail(artistName)
                            navController.navigate(com.nkapps.nkmuzik.ui.navigation.Screen.CategoryDetail(artistName))
                        },
                        isLyricsExpanded = isLyricsFullscreen,
                        onLyricsExpandedChange = { isLyricsFullscreen = it },
                        bottomBarReservedPadding = innerPadding.calculateBottomPadding()
                    )
                }
            }

            val isLandscape = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
            var isLandscapeDismissed by remember(currentPlayingTrack?.videoId) { mutableStateOf(false) }

            if (isLandscape && !isLandscapeDismissed && currentPlayingTrack != null) {
                LandscapeFullScreenPlayer(
                    track = currentPlayingTrack!!,
                    isPlaying = isPlaying,
                    currentPosition = currentPosition,
                    duration = duration,
                    viewModel = viewModel,
                    onDismiss = { isLandscapeDismissed = true },
                    onPlayPauseToggle = { viewModel.togglePlayPause() }
                )
            }
        }
    }
}
