@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class
)

package com.nkapps.nkmuzik.ui.player
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.Reorder
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.media3.common.Player
import coil.compose.SubcomposeAsyncImage
import com.nkapps.nkmuzik.R
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.ui.search.SearchViewModel
import com.nkapps.nkmuzik.ui.theme.MysticGoldMat
import com.nkapps.nkmuzik.utils.ArtworkUtils
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun QueueBottomSheet(
    viewModel: SearchViewModel,
    onDismiss: () -> Unit,
    onAddToPlaylist: ((OnlineSearchResultDto) -> Unit)? = null
) {
    val queueItems by viewModel.queueItems.collectAsStateWithLifecycle()
    val currentQueueIndex by viewModel.currentQueueIndex.collectAsStateWithLifecycle()
    val isShuffleEnabled by viewModel.isShuffleEnabled.collectAsStateWithLifecycle()
    val repeatMode by viewModel.repeatMode.collectAsStateWithLifecycle()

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
