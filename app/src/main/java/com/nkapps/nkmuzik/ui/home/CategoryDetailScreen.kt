package com.nkapps.nkmuzik.ui.home

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.graphics.drawable.BitmapDrawable
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nkapps.nkmuzik.utils.MediaTitleParser
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.ui.home.components.GreatestHitCard
import com.nkapps.nkmuzik.ui.home.components.MixDetailScreen
import com.nkapps.nkmuzik.ui.library.AddToPlaylistDialog
import com.nkapps.nkmuzik.ui.search.MediaActionBottomSheet
import com.nkapps.nkmuzik.ui.search.MixDetailData
import com.nkapps.nkmuzik.ui.search.SearchViewModel
import com.nkapps.nkmuzik.utils.ArtworkUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDetailScreen(
    categoryName: String,
    viewModel: SearchViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val categoryData by viewModel.categoryDetailData.collectAsState()
    val artistHeroCardData by viewModel.artistHeroCardData.collectAsState()
    val isLoading by viewModel.isLoadingCategoryDetail.collectAsState()
    val toastMessage by viewModel.toastMessage.collectAsState()

    val selectedTrack by viewModel.selectedTrack.collectAsState()
    var trackToAddToPlaylist by remember { mutableStateOf<OnlineSearchResultDto?>(null) }
    val dbPlaylists by viewModel.dbPlaylists.collectAsState()
    val enableOnlineFeatures by viewModel.enableOnlineFeatures.collectAsState()
    val selectedMixDetail by viewModel.selectedMixDetail.collectAsState()

    var isRefreshing by remember { mutableStateOf(false) }
    var expandedSections by remember { mutableStateOf(setOf<String>()) }
    val coroutineScope = rememberCoroutineScope()

    val heroData = artistHeroCardData
    val heroProfileUrl = remember(categoryData, heroData) {
        heroData?.imageUrl?.ifBlank { null }
            ?: categoryData?.songs?.firstOrNull { it.thumbnailUrl.isNotBlank() }?.thumbnailUrl
            ?: ""
    }

    val defaultBg = MaterialTheme.colorScheme.background
    var showMoreBottomSheet by remember { mutableStateOf(false) }
    var headerBgColor by remember { mutableStateOf<Color?>(null) }
    val dominantColorAnim by animateColorAsState(
        targetValue = headerBgColor ?: defaultBg,
        animationSpec = androidx.compose.animation.core.tween(400),
        label = "artistHeaderColorAnim"
    )

    LaunchedEffect(heroProfileUrl) {
        if (heroProfileUrl.isNotBlank()) {
            withContext(Dispatchers.IO) {
                try {
                    val request = ImageRequest.Builder(context)
                        .data(heroProfileUrl)
                        .allowHardware(false)
                        .build()
                    val result = context.imageLoader.execute(request)
                    if (result is SuccessResult) {
                        val bitmap = (result.drawable as? BitmapDrawable)?.bitmap
                        bitmap?.let { b ->
                            val palette = Palette.from(b).generate()
                            val swatch = palette.darkVibrantSwatch ?: palette.dominantSwatch ?: palette.mutedSwatch
                            val intColor = swatch?.rgb ?: palette.getDarkVibrantColor(palette.getDominantColor(0))
                            if (intColor != 0) {
                                headerBgColor = Color(intColor)
                            } else {
                                headerBgColor = null
                            }
                        }
                    }
                } catch (_: Exception) {
                    headerBgColor = null
                }
            }
        } else {
            headerBgColor = null
        }
    }

    val isCoverDynamicColorEnabled by viewModel.isCoverDynamicColorEnabled.collectAsState()
    val dynamicArtistHeaderBrush = remember(isCoverDynamicColorEnabled, headerBgColor, dominantColorAnim, defaultBg) {
        if (isCoverDynamicColorEnabled && headerBgColor != null) {
            Brush.verticalGradient(
                colors = listOf(
                    dominantColorAnim.copy(alpha = 0.55f),
                    dominantColorAnim.copy(alpha = 0.20f),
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

    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearToastMessage()
        }
    }

    LaunchedEffect(categoryName) {
        viewModel.loadCategoryDetail(categoryName, forceRefresh = false)
    }

    BackHandler(enabled = selectedMixDetail != null) {
        viewModel.closeMixDetail()
    }

    if (selectedMixDetail != null) {
        MixDetailScreen(
            mixData = selectedMixDetail!!,
            viewModel = viewModel,
            onBack = { viewModel.closeMixDetail() },
            onNavigateToCategoryDetail = { artistName ->
                viewModel.closeMixDetail()
                if (!artistName.equals(categoryName, ignoreCase = true)) {
                    viewModel.loadCategoryDetail(artistName)
                }
            }
        )
    } else {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            val scrollState = rememberScrollState()
            val maxHeroHeightPx = with(LocalDensity.current) { 260.dp.toPx() }
            val collapseFraction = (scrollState.value.toFloat() / maxHeroHeightPx).coerceIn(0f, 1f)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(dynamicArtistHeaderBrush)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    PullToRefreshBox(
                        isRefreshing = isLoading || isRefreshing,
                        onRefresh = {
                            coroutineScope.launch {
                                isRefreshing = true
                                viewModel.loadCategoryDetail(categoryName, forceRefresh = true)
                                isRefreshing = false
                            }
                        },
                        indicator = {},
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Scrollable Category Detail Content (Extends all the way to top edge behind status bar)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState)
                                .padding(bottom = 24.dp)
                        ) {
                        var selectedChips by remember { mutableStateOf(setOf<String>()) }
                        val currentDetailData = categoryData
                        val isDataForThisCategory = currentDetailData != null && currentDetailData.categoryName == categoryName
                        val hasDataForThisCategory = isDataForThisCategory && (currentDetailData!!.songs.isNotEmpty() || currentDetailData.officialAlbums.isNotEmpty() || currentDetailData.featuredPlaylists.isNotEmpty())

                        if (isDataForThisCategory && hasDataForThisCategory) {
                            val detailData = currentDetailData!!
                            val isNewReleases = categoryName.contains("Yeni Çıkanlar", ignoreCase = true)
                            val isTopCharts = categoryName.contains("Top 100", ignoreCase = true)
                            val isSpecialCategory = isNewReleases || isTopCharts

                            if (isSpecialCategory) {
                                Spacer(modifier = Modifier.height(16.dp))
                            } else {
                                val parsedCategory = remember(categoryName) { MediaTitleParser.parse(categoryName, "") }
                                val cleanArtistQuery = if (parsedCategory.artist.isNotBlank() && parsedCategory.artist != "Sanatçı") {
                                    parsedCategory.artist
                                } else {
                                    categoryName
                                }

                                val isGenreOrMoodCategory = remember(categoryName) {
                                    val genresAndMoods = listOf(
                                        "Pop", "Rock", "Türkü", "Arabesk", "Rap", "Trap", "Akustik", "Indie", "Alternatif",
                                        "Elektronik", "Caz", "Blues", "Klasik", "Tasavvuf", "Nostalji", "Yabancı",
                                        "Enerjik", "Keyifli", "Rahatlama", "Parti", "Hüzünlü", "Antrenman", "90'lar"
                                    )
                                    genresAndMoods.any { categoryName.contains(it, ignoreCase = true) }
                                }

                                val heroData = artistHeroCardData
                                val isDeezerVerifiedArtist = remember(cleanArtistQuery, heroData, isGenreOrMoodCategory) {
                                    !isGenreOrMoodCategory && heroData != null && (
                                        heroData.name.equals(cleanArtistQuery, ignoreCase = true) ||
                                        heroData.name.equals(categoryName, ignoreCase = true)
                                    )
                                }

                                val heroProfileUrl = remember(heroData, detailData.songs) {
                                    heroData?.imageUrl?.ifBlank { null }
                                        ?: detailData.songs.firstOrNull { it.thumbnailUrl.isNotBlank() }?.thumbnailUrl
                                        ?: ""
                                }

                                var showImagePreviewDialog by remember { mutableStateOf(false) }

                                // Fullscreen Image Preview Lightbox Dialog
                                if (showImagePreviewDialog && heroProfileUrl.isNotBlank()) {
                                    Dialog(
                                        onDismissRequest = { showImagePreviewDialog = false },
                                        properties = DialogProperties(usePlatformDefaultWidth = false)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.88f))
                                                .clickable { showImagePreviewDialog = false },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                                modifier = Modifier.padding(24.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(280.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                ) {
                                                    val artModel = remember(heroProfileUrl, categoryName) {
                                                        ArtworkUtils.getArtworkModel(context, heroProfileUrl, categoryName, cropSquare = true)
                                                    }
                                                    if (artModel != null) {
                                                        AsyncImage(
                                                            model = artModel,
                                                            contentDescription = categoryName,
                                                            modifier = Modifier.fillMaxSize(),
                                                            contentScale = ContentScale.Crop
                                                        )
                                                    } else {
                                                        Icon(
                                                            imageVector = Icons.Default.Person,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier
                                                                .size(100.dp)
                                                                .align(Alignment.Center)
                                                        )
                                                    }
                                                }

                                                Spacer(modifier = Modifier.height(16.dp))

                                                Text(
                                                    text = categoryName,
                                                    style = MaterialTheme.typography.titleLarge.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 22.sp
                                                    ),
                                                    color = Color.White
                                                )

                                                Spacer(modifier = Modifier.height(20.dp))

                                                IconButton(
                                                    onClick = { showImagePreviewDialog = false },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .background(Color.White.copy(alpha = 0.2f), CircleShape)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "Kapat",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // 1. SPOTIFY STYLE HERO ARTIST IMAGE (Anchored at TopCenter, height = 330.dp, bottom edge meets divider)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(330.dp)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .clickable {
                                            if (heroProfileUrl.isNotBlank()) {
                                                showImagePreviewDialog = true
                                            }
                                        }
                                ) {
                                    val artModel = remember(heroProfileUrl, categoryName) {
                                        if (heroProfileUrl.isNotBlank()) {
                                            ArtworkUtils.getArtworkModel(context, heroProfileUrl, categoryName, cropSquare = true)
                                        } else null
                                    }
                                    if (artModel != null) {
                                        AsyncImage(
                                            model = artModel,
                                            contentDescription = categoryName,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop,
                                            alignment = Alignment.TopCenter
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Person,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(90.dp)
                                            )
                                        }
                                    }

                                    // Dark Bottom Gradient for Legible White Text & Overlaid Controls
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color.Transparent,
                                                        Color.Black.copy(alpha = 0.25f),
                                                        Color.Black.copy(alpha = 0.88f)
                                                    ),
                                                    startY = 120f
                                                )
                                            )
                                    )

                                    // Overlaid Artist Name & Verified Badge on Bottom-Left of Image
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(start = 20.dp, bottom = 16.dp, end = 170.dp)
                                    ) {
                                        Text(
                                            text = categoryName,
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 28.sp
                                            ),
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        if (isDeezerVerifiedArtist) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Verified,
                                                    contentDescription = "Doğrulanmış Sanatçı",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Doğrulanmış Sanatçı",
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontWeight = FontWeight.Medium,
                                                        fontSize = 12.5.sp
                                                    ),
                                                    color = Color.White.copy(alpha = 0.9f)
                                                )
                                            }
                                        }
                                    }

                                    // Overlaid Action Buttons on Bottom-Right of Image (Takip Et & Dark Grey Play Button)
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(end = 20.dp, bottom = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        val isFavoriteArtist = viewModel.isFavoriteArtist(categoryName)
                                        if (isFavoriteArtist) {
                                            Button(
                                                onClick = { viewModel.toggleFavoriteArtist(categoryName) },
                                                shape = RoundedCornerShape(22.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = Color.Transparent,
                                                    contentColor = Color.White
                                                ),
                                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.8f))
                                            ) {
                                                Text(
                                                    text = "Takip Ediliyor",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp
                                                    )
                                                )
                                            }
                                        } else {
                                            OutlinedButton(
                                                onClick = { viewModel.toggleFavoriteArtist(categoryName) },
                                                shape = RoundedCornerShape(22.dp),
                                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.8f))
                                            ) {
                                                Text(
                                                    text = "Takip Et",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp
                                                    ),
                                                    color = Color.White
                                                )
                                            }
                                        }

                                        IconButton(
                                            onClick = {
                                                val allTracksToPlay = mutableListOf<OnlineSearchResultDto>()
                                                allTracksToPlay.addAll(detailData.songs)
                                                detailData.officialAlbums.forEach { album ->
                                                    album.tracks.forEach { t ->
                                                        if (allTracksToPlay.none { it.videoId == t.videoId }) {
                                                            allTracksToPlay.add(t)
                                                        }
                                                    }
                                                }
                                                if (allTracksToPlay.isNotEmpty()) {
                                                    viewModel.playMixTrackAndOpenFullPlayer(allTracksToPlay, 0)
                                                }
                                            },
                                            modifier = Modifier
                                                .size(46.dp)
                                                .background(
                                                    color = Color(0xFFFF7A00),
                                                    shape = CircleShape
                                                )
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = "Tümünü Oynat",
                                                tint = Color.White,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                val filterOptions = remember { listOf("Şarkılar", "Albümler", "Single & EP'ler", "Oynatma Listeleri") }
                                val isDarkThemeForPills = MaterialTheme.colorScheme.background.luminance() < 0.5f
                                val pillContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                                val activePillBgColor = if (isDarkThemeForPills) Color.White else Color.Black
                                val activePillContentColor = if (isDarkThemeForPills) Color.Black else Color.White

                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 12.dp)
                                ) {
                                    itemsIndexed(filterOptions, key = { _, item -> "chip_$item" }) { _, chipName ->
                                        val isSelected = selectedChips.contains(chipName)
                                        Surface(
                                            onClick = {
                                                selectedChips = if (isSelected) selectedChips - chipName else selectedChips + chipName
                                            },
                                            shape = CircleShape,
                                            color = if (isSelected) activePillBgColor else pillContainerColor,
                                            contentColor = if (isSelected) activePillContentColor else MaterialTheme.colorScheme.onSurface
                                        ) {
                                            Text(
                                                text = chipName,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    fontSize = 13.sp
                                                ),
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }

                            // Section 1: Şarkılar (Aesthetic Smooth Animated Scroll)
                            val isSongsVisible = selectedChips.isEmpty() || selectedChips.contains("Şarkılar")
                            AnimatedVisibility(
                                visible = detailData.songs.isNotEmpty() && isSongsVisible,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "Şarkılar",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.padding(start = 16.dp, bottom = 10.dp)
                                    )

                                    val songChunks = remember(detailData.songs) { detailData.songs.chunked(3) }

                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        itemsIndexed(songChunks, key = { chunkIdx, _ -> "chunk_$chunkIdx" }) { chunkIdx, chunk ->
                                            Column(
                                                modifier = Modifier.width(320.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                chunk.forEachIndexed { itemIdxInChunk, track ->
                                                    val overallIndex = chunkIdx * 3 + itemIdxInChunk
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 4.dp, horizontal = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .clickable {
                                                                    viewModel.playMixTrackAndOpenFullPlayer(detailData.songs, overallIndex)
                                                                },
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(50.dp)
                                                                    .clip(RoundedCornerShape(8.dp))
                                                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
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

                                                            Spacer(modifier = Modifier.width(12.dp))

                                                            Column(
                                                                modifier = Modifier.weight(1f)
                                                            ) {
                                                                Text(
                                                                    text = track.title,
                                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                                        fontWeight = FontWeight.Bold,
                                                                        fontSize = 14.5.sp
                                                                    ),
                                                                    color = MaterialTheme.colorScheme.onSurface,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )

                                                                val detailText = remember(track) {
                                                                    val info = track.description.ifBlank { track.durationString }
                                                                    if (info.isNotBlank()) "${track.uploaderName} • $info" else track.uploaderName
                                                                }

                                                                Text(
                                                                    text = detailText,
                                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                                        fontSize = 12.5.sp
                                                                    ),
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                        }

                                                        Spacer(modifier = Modifier.width(4.dp))

                                                        IconButton(
                                                            onClick = {
                                                                android.util.Log.d("CategoryDetailScreen", "3-dots clicked for: ${track.title}")
                                                                viewModel.selectTrack(track)
                                                            },
                                                            modifier = Modifier.size(40.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.MoreVert,
                                                                contentDescription = "Daha Fazla",
                                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                        thickness = 1.dp
                                    )
                                }
                            }

                            // Section 2: Categorized Discography (Albümler, Single & EP'ler, Derlemeler)
                            if (detailData.officialAlbums.isNotEmpty()) {
                                val singlesAndEps = remember(detailData.officialAlbums) {
                                    detailData.officialAlbums.filter { album ->
                                        album.subtitle.contains("Single", ignoreCase = true) || 
                                        album.subtitle.contains("EP", ignoreCase = true) 
                                    }
                                }

                                val compilationsAndOthers = remember(detailData.officialAlbums) {
                                    detailData.officialAlbums.filter { album ->
                                        album.subtitle.contains("Derleme", ignoreCase = true) || 
                                        album.subtitle.contains("Compilation", ignoreCase = true) ||
                                        album.subtitle.contains("Various Artists", ignoreCase = true)
                                    }
                                }

                                val studioAlbums = remember(detailData.officialAlbums, singlesAndEps, compilationsAndOthers) {
                                    detailData.officialAlbums.filter { album ->
                                        !singlesAndEps.contains(album) && !compilationsAndOthers.contains(album)
                                    }
                                }

                                val categorizedSections = remember(studioAlbums, singlesAndEps, compilationsAndOthers, selectedChips) {
                                    val all = listOf(
                                        "Albümler" to studioAlbums,
                                        "Single & EP'ler" to singlesAndEps,
                                        "Derlemeler & Diğer" to compilationsAndOthers
                                    ).filter { it.second.isNotEmpty() }
                                    if (selectedChips.isEmpty()) {
                                        all
                                    } else {
                                        all.filter { (title, _) ->
                                            (selectedChips.contains("Albümler") && title == "Albümler") ||
                                            (selectedChips.contains("Single & EP'ler") && title == "Single & EP'ler")
                                        }
                                    }
                                }

                                categorizedSections.forEach { (sectionTitle, albumList) ->
                                    val isExpanded = expandedSections.contains(sectionTitle)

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
                                                expandedSections = if (isExpanded) {
                                                    expandedSections - sectionTitle
                                                } else {
                                                    expandedSections + sectionTitle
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
                                            itemsIndexed(albumList, key = { index, item -> "${sectionTitle}_${index}_${item.id}" }) { _, album ->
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

                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                        thickness = 1.dp
                                    )
                                }
                            }

                            // Section 2: Öne çıkan oynatma listeleri
                            val isPlaylistsVisible = selectedChips.isEmpty() || selectedChips.contains("Oynatma Listeleri")
                            AnimatedVisibility(
                                visible = detailData.featuredPlaylists.isNotEmpty() && isPlaylistsVisible,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "Öne çıkan oynatma listeleri",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.padding(start = 16.dp, bottom = 12.dp)
                                    )

                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    itemsIndexed(detailData.featuredPlaylists, key = { index, item -> "cat_feat_${index}_${item.id}" }) { _, section ->
                                        val mixDetail = remember(section) {
                                            MixDetailData(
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
                                                android.util.Log.d("CategoryDetailScreen", "GreatestHit 3-dots clicked for: ${track.title}")
                                                viewModel.selectTrack(track)
                                            }
                                        )
                                    }
                                }

                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                    thickness = 1.dp
                                )
                                }
                            }
                        }

                        val isDataEmpty = !hasDataForThisCategory
                        if ((isLoading || isRefreshing) && isDataEmpty) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(450.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.primary,
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = "İçerikler Yükleniyor...",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else if (isDataEmpty && !isLoading && !isRefreshing) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(450.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.size(64.dp)
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = "İçerik yüklenemedi",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Bağlantınızı kontrol edip yenileyebilirsiniz.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(20.dp))
                                    Button(
                                        onClick = {
                                            viewModel.loadCategoryDetail(categoryName, forceRefresh = true)
                                        },
                                        shape = RoundedCornerShape(20.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(text = "Yenile", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

                // Sticky Overlay TopBar (100% Exact Page Background Match on Scroll - Zero Color Difference & Zero Lines)
                val topBarColor = remember(defaultBg, collapseFraction) {
                    androidx.compose.ui.graphics.lerp(
                        start = Color.Transparent,
                        stop = defaultBg,
                        fraction = collapseFraction
                    )
                }

                Surface(
                    color = topBarColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Geri",
                                    tint = Color.White
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (collapseFraction > 0.5f) {
                                    Text(
                                        text = categoryName,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp
                                        ),
                                        color = if (defaultBg.luminance() > 0.5f) {
                                            Color.Black.copy(alpha = ((collapseFraction - 0.5f) * 2f).coerceIn(0f, 1f))
                                        } else {
                                            Color.White.copy(alpha = ((collapseFraction - 0.5f) * 2f).coerceIn(0f, 1f))
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            IconButton(onClick = { showMoreBottomSheet = true }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Daha Fazla Seçenek",
                                    tint = Color.White
                                )
                            }
                        }

                        if (isLoading || isRefreshing) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                                    .padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = Color.Transparent
                            )
                        }
                    }
                }
            }
        }

            if (showMoreBottomSheet) {
                val heroData = artistHeroCardData
                val heroProfileUrl = remember(heroData, categoryData?.songs) {
                    heroData?.imageUrl?.ifBlank { null }
                        ?: categoryData?.songs?.firstOrNull { it.thumbnailUrl.isNotBlank() }?.thumbnailUrl
                        ?: ""
                }
                val isFavoriteArtist = viewModel.isFavoriteArtist(categoryName)

                ModalBottomSheet(
                    onDismissRequest = { showMoreBottomSheet = false },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        // Header Row: Left Circular Artist Photo + Center Artist Name
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                val artModel = remember(heroProfileUrl, categoryName) {
                                    if (heroProfileUrl.isNotBlank()) {
                                        ArtworkUtils.getArtworkModel(context, heroProfileUrl, categoryName, cropSquare = true)
                                    } else null
                                }
                                if (artModel != null) {
                                    AsyncImage(
                                        model = artModel,
                                        contentDescription = categoryName,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .align(Alignment.Center)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Text(
                                text = categoryName,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        Spacer(modifier = Modifier.height(8.dp))

                        // Option 1: Paylaş
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    showMoreBottomSheet = false
                                    coroutineScope.launch {
                                        val artistUrl = viewModel.resolveArtistShareUrl(categoryName)
                                        val shareText = buildString {
                                            append("$categoryName — NK Müzik'te dinleyin!\n")
                                            append(artistUrl)
                                            append("\n\nNK Müzik: https://github.com/ndrkykc/NKMuzik/releases")
                                        }
                                        val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(android.content.Intent.createChooser(shareIntent, "Sanatçıyı Paylaş"))
                                    }
                                }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = "Paylaş",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Option 2: Takip Et / Takip Etmeyi Bırak
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    showMoreBottomSheet = false
                                    viewModel.toggleFavoriteArtist(categoryName)
                                }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isFavoriteArtist) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                tint = if (isFavoriteArtist) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = if (isFavoriteArtist) "Takip Etmeyi Bırak" else "Takip Et",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Option 3: Sanatçı Radyosuna Git (MixDetailScreen Ekranına Yönlendirme)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    showMoreBottomSheet = false
                                    val allArtistTracks = mutableListOf<OnlineSearchResultDto>()
                                    categoryData?.songs?.let { allArtistTracks.addAll(it) }
                                    categoryData?.officialAlbums?.forEach { album ->
                                        album.tracks.forEach { t ->
                                            if (allArtistTracks.none { it.videoId == t.videoId }) {
                                                allArtistTracks.add(t)
                                            }
                                        }
                                    }
                                    val radioMixData = MixDetailData(
                                        title = "$categoryName Radyosu",
                                        subtitle = "$categoryName ve benzeri sanatçılardan öne çıkan şarkılar",
                                        thumbnailUrl = heroProfileUrl,
                                        seedTrack = allArtistTracks.firstOrNull(),
                                        tracks = allArtistTracks
                                    )
                                    viewModel.openMixDetail(radioMixData)
                                }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Radio,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = "Sanatçı Radyosuna Git",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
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
                    onNavigateToCategoryDetail = { artistName ->
                        if (!artistName.equals(categoryName, ignoreCase = true)) {
                            viewModel.loadCategoryDetail(artistName)
                        }
                    }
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
}

