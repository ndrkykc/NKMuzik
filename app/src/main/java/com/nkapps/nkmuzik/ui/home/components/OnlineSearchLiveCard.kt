package com.nkapps.nkmuzik.ui.home.components
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import com.nkapps.nkmuzik.ui.theme.DeepNightBlue
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.nkapps.nkmuzik.R
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.downloader.DownloadStatus
import com.nkapps.nkmuzik.ui.common.DeleteTrackConfirmationDialog
import com.nkapps.nkmuzik.ui.common.TrackInfoDialog
import com.nkapps.nkmuzik.ui.library.AddToPlaylistDialog
import com.nkapps.nkmuzik.ui.search.SearchViewModel
import com.nkapps.nkmuzik.ui.theme.MysticGoldMat
import com.nkapps.nkmuzik.utils.ArtworkUtils

@Composable
fun OnlineSearchLiveCard(
    track: OnlineSearchResultDto,
    downloadInfoStatus: DownloadStatus?,
    downloadProgress: Int,
    viewModel: SearchViewModel,
    enableDownloads: Boolean = true,
    onPlayStream: () -> Unit,
    onDownload: () -> Unit,
    viewMode: Int = 0
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var showAddToPlaylistDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }

    val dbPlaylists by viewModel.dbPlaylists.collectAsStateWithLifecycle()
    val currentPlayingTrack by viewModel.currentPlayingTrack.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val isCurrentlyPlayingTrack = remember(currentPlayingTrack, track) {
        val curr = currentPlayingTrack
        curr != null && (
            (!curr.videoId.isNullOrBlank() && curr.videoId == track.videoId) ||
            (!curr.url.isNullOrBlank() && curr.url == track.url)
        )
    }

    val onDownloadClick: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
        onDownload()
    }

    val onCardBodyClick: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
        onPlayStream()
    }

    val showTitleSheen by viewModel.showTitleSheen.collectAsStateWithLifecycle()
    val usageMode by viewModel.usageMode.collectAsStateWithLifecycle()
    val useBottomNavBar by viewModel.useBottomNavBar.collectAsStateWithLifecycle()
    val miniPlayerFullStyle by viewModel.miniPlayerFullStyle.collectAsStateWithLifecycle()

    val isDarkTheme = MaterialTheme.colorScheme.background == DeepNightBlue
    
    val cardBg = if (showTitleSheen) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent

    val containerColor = if (isCurrentlyPlayingTrack) {
        if (isDarkTheme) MysticGoldMat.copy(alpha = 0.20f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    } else {
        cardBg
    }
    
    val sheenBrush = if (!showTitleSheen) {
        Brush.horizontalGradient(listOf(containerColor, containerColor))
    } else if (isCurrentlyPlayingTrack) {
        Brush.horizontalGradient(
            listOf(
                Color.Transparent,
                if (isDarkTheme) MysticGoldMat.copy(alpha = 0.35f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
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

    val isKolayView = viewMode == 2
    val isProNoNavBar = (usageMode == com.nkapps.nkmuzik.data.preferences.AppUsageMode.PRO && !useBottomNavBar)
    val isBottomNavBarSimplePlayer = (useBottomNavBar && !miniPlayerFullStyle)
    val showDownloadButtonAction = isKolayView || isProNoNavBar || isBottomNavBarSimplePlayer

    val coverSize = if (isKolayView) 82.dp else 64.dp
    val contentPadding = if (isKolayView) 9.dp else 8.dp

    val cardModifier = if (isKolayView) {
        Modifier
            .fillMaxWidth()
            .height(100.dp)
            .clickable(onClick = onCardBodyClick)
    } else {
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardBodyClick)
    }

    Card(
        modifier = cardModifier,
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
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
                    modifier = Modifier
                        .size(coverSize)
                        .aspectRatio(1f)
                        .clip(MaterialTheme.shapes.medium)
                ) {
                    val artModel = ArtworkUtils.getArtworkModel(context, track.thumbnailUrl, track.title, track.videoId, track.durationString, track.uploaderName, cropSquare = true)
                    if (artModel != null) {
                        AsyncImage(
                            model = artModel,
                            contentDescription = null,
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
                                    modifier = Modifier.size(if (isKolayView) 36.dp else 24.dp)
                                )
                            }
                        }
                    }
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
                    Spacer(modifier = Modifier.height(4.dp))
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
                    var menuExpanded by remember { mutableStateOf(false) }

                    if (showDownloadButtonAction) {
                        if (enableDownloads && downloadInfoStatus != DownloadStatus.COMPLETED && downloadInfoStatus != DownloadStatus.DOWNLOADING) {
                            IconButton(
                                onClick = onDownloadClick,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "İndir",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        } else if (downloadInfoStatus == DownloadStatus.DOWNLOADING) {
                            IconButton(
                                onClick = { viewModel.cancelDownload(track.videoId) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(
                                        progress = { if (downloadProgress > 0) downloadProgress / 100f else 0.5f },
                                        modifier = Modifier.size(32.dp),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        strokeWidth = 2.5.dp
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "İptal Et",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else if (downloadInfoStatus == DownloadStatus.COMPLETED) {
                            IconButton(
                                onClick = {},
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "İndirildi",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    } else {
                        IconButton(onClick = onCardBodyClick) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Oynat",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = stringResource(R.string.options)
                                )
                            }

                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                if (enableDownloads && downloadInfoStatus != DownloadStatus.COMPLETED && downloadInfoStatus != DownloadStatus.DOWNLOADING) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.action_download)) },
                                        onClick = {
                                            onDownloadClick()
                                            menuExpanded = false
                                        },
                                        leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) }
                                    )
                                }
                                if (downloadInfoStatus == DownloadStatus.DOWNLOADING) {
                                    DropdownMenuItem(
                                        text = { Text(androidx.compose.ui.res.stringResource(com.nkapps.nkmuzik.R.string.cancel_download_progress, downloadProgress)) },
                                        onClick = {
                                            viewModel.cancelDownload(track.videoId)
                                            menuExpanded = false
                                        },
                                        leadingIcon = { Icon(Icons.Rounded.Close, contentDescription = null) }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_add_to_queue)) },
                                    onClick = {
                                        viewModel.playNextTrack(track)
                                        menuExpanded = false
                                    },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null) }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_add_to_playlist)) },
                                    onClick = {
                                        showAddToPlaylistDialog = true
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
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddToPlaylistDialog) {
        AddToPlaylistDialog(
            playlists = dbPlaylists,
            onSelectPlaylist = { playlist ->
                viewModel.addTrackToPlaylist(playlist.id, track)
            },
            onCreateNewPlaylist = { name ->
                viewModel.createPlaylist(name)
            },
            onDismiss = { showAddToPlaylistDialog = false }
        )
    }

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


}
