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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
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
    val isLoading by viewModel.isLoadingCategoryDetail.collectAsState()
    val toastMessage by viewModel.toastMessage.collectAsState()

    val selectedTrack by viewModel.selectedTrack.collectAsState()
    var trackToAddToPlaylist by remember { mutableStateOf<OnlineSearchResultDto?>(null) }
    val dbPlaylists by viewModel.dbPlaylists.collectAsState()
    val enableOnlineFeatures by viewModel.enableOnlineFeatures.collectAsState()
    val selectedMixDetail by viewModel.selectedMixDetail.collectAsState()

    var isRefreshing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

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
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    // Sticky Header Bar
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = onBack) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Geri",
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Text(
                                    text = categoryName,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Progress Indicator
                            if (isLoading || isRefreshing) {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.5.dp)
                                        .padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                            } else {
                                Spacer(modifier = Modifier.height(2.5.dp))
                            }
                        }
                    }

                    // Scrollable Category Detail Content
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 24.dp)
                    ) {
                        Spacer(modifier = Modifier.height(10.dp))

                        val detailData = categoryData
                        if (detailData != null && detailData.categoryName == categoryName) {
                            // Section 1: Şarkılar (Horizontal Carousel of 4-song Columns matching YouTube Music)
                            if (detailData.songs.isNotEmpty()) {
                                Text(
                                    text = "Şarkılar",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(start = 16.dp, bottom = 10.dp)
                                )

                                val songChunks = remember(detailData.songs) { detailData.songs.chunked(4) }

                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    itemsIndexed(songChunks, key = { chunkIdx, _ -> "chunk_$chunkIdx" }) { chunkIdx, chunk ->
                                        Column(
                                            modifier = Modifier.width(310.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            chunk.forEachIndexed { itemIdxInChunk, track ->
                                                val overallIndex = chunkIdx * 4 + itemIdxInChunk
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable {
                                                            viewModel.playMixTrackAndOpenFullPlayer(detailData.songs, overallIndex)
                                                        }
                                                        .padding(vertical = 4.dp, horizontal = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(48.dp)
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

                                                    IconButton(
                                                        onClick = { viewModel.selectTrack(track) },
                                                        modifier = Modifier.size(36.dp)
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

                                Spacer(modifier = Modifier.height(24.dp))
                            }

                            // Section 2: Resmi Stüdyo Albümleri (Official Studio Albums)
                            if (detailData.officialAlbums.isNotEmpty()) {
                                Text(
                                    text = "Albümler",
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
                                    itemsIndexed(detailData.officialAlbums, key = { index, item -> "artist_album_${index}_${item.id}" }) { _, album ->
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

                                Spacer(modifier = Modifier.height(24.dp))
                            }

                            // Section 2: Öne çıkan oynatma listeleri
                            if (detailData.featuredPlaylists.isNotEmpty()) {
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
                                                viewModel.selectTrack(track)
                                            }
                                        )
                                    }
                                }
                            }
                        } else if (isLoading) {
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
                    onAddToPlaylist = { trackToAddToPlaylist = track }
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
