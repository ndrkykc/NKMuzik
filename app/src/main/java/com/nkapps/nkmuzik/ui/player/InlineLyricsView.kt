package com.nkapps.nkmuzik.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nkapps.nkmuzik.R
import com.nkapps.nkmuzik.data.model.LyricsData
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun InlineLyricsView(
    lyricsData: LyricsData,
    isFetchingLyrics: Boolean,
    currentPosition: Long,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
    isExpanded: Boolean = false,
    onToggleExpand: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier,
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
            if (isFetchingLyrics) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = Color(0xFFFFB300)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.loading_lyrics),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (lyricsData.lines.isNotEmpty()) {
                val activeLineIndex = remember(lyricsData.lines, currentPosition) {
                    var found = -1
                    for (i in lyricsData.lines.indices) {
                        if (lyricsData.lines[i].timestampMs <= currentPosition) {
                            found = i
                        } else {
                            break
                        }
                    }
                    found
                }

                val listState = rememberLazyListState()

                LaunchedEffect(activeLineIndex) {
                    if (activeLineIndex in lyricsData.lines.indices) {
                        listState.animateScrollToItem(index = maxOf(0, activeLineIndex - 3))
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        top = if (isExpanded && onToggleExpand != null) 42.dp else 16.dp,
                        end = 12.dp,
                        bottom = if (isExpanded) 140.dp else 32.dp
                    )
                ) {
                    itemsIndexed(
                        items = lyricsData.lines,
                        key = { index, line -> "${line.timestampMs}_$index" }
                    ) { index, line ->
                        val isActive = index == activeLineIndex
                        val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f

                        val targetColor = if (isDarkTheme) {
                            if (isActive) Color(0xFFFFD700) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                        } else {
                            if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f)
                        }
                        val animatedColor by animateColorAsState(
                            targetValue = targetColor,
                            animationSpec = tween(durationMillis = 500, easing = LinearOutSlowInEasing),
                            label = "LyricTextColor"
                        )
                        val animatedScale by animateFloatAsState(
                            targetValue = if (isActive) 1.12f else 1.00f,
                            animationSpec = tween(durationMillis = 500, easing = LinearOutSlowInEasing),
                            label = "LyricTextScale"
                        )

                        Text(
                            text = line.text,
                            fontSize = if (isActive) 20.sp else 17.sp,
                            lineHeight = if (isActive) 27.sp else 23.sp,
                            fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Bold,
                            color = animatedColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = animatedScale
                                    scaleY = animatedScale
                                }
                                .clip(MaterialTheme.shapes.small)
                                .clickable { onSeekTo(line.timestampMs) }
                                .padding(vertical = 5.dp, horizontal = 10.dp)
                        )
                    }
                }
            } else if (lyricsData.plainText.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = lyricsData.plainText,
                        fontSize = 17.sp,
                        lineHeight = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                ) {
                    Text(
                        text = stringResource(R.string.lyrics_not_found_title),
                        fontSize = 18.sp,
                        lineHeight = 25.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = stringResource(R.string.lyrics_source_title),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.lyrics_not_found_hint),
                            fontSize = 16.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Fullscreen mode keeps its exact existing top-right shrink button
            if (isExpanded && onToggleExpand != null) {
                val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
                val buttonContainerColor = if (isDarkTheme) {
                    Color.Black.copy(alpha = 0.34f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f)
                }
                val buttonContentColor = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface

                Surface(
                    onClick = onToggleExpand,
                    shape = RoundedCornerShape(10.dp),
                    color = buttonContainerColor,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CloseFullscreen,
                            contentDescription = "Küçült",
                            tint = buttonContentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Always-available bottom edge pull-down gesture zone (stays active even after cue shrinks away)
            if (!isExpanded && onToggleExpand != null) {
                val density = LocalDensity.current
                val dragTriggerPx = remember(density) { with(density) { 28.dp.toPx() } }
                val latestOnExpand by rememberUpdatedState(onToggleExpand)

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(48.dp)
                        .pointerInput(dragTriggerPx) {
                            var accumulatedDown = 0f
                            var triggered = false
                            detectVerticalDragGestures(
                                onDragStart = {
                                    accumulatedDown = 0f
                                    triggered = false
                                },
                                onDragEnd = {
                                    accumulatedDown = 0f
                                    triggered = false
                                },
                                onDragCancel = {
                                    accumulatedDown = 0f
                                    triggered = false
                                },
                                onVerticalDrag = { _, dragAmount ->
                                    if (dragAmount > 0f) {
                                        accumulatedDown += dragAmount
                                        if (!triggered && accumulatedDown >= dragTriggerPx) {
                                            triggered = true
                                            latestOnExpand()
                                        }
                                    } else if (accumulatedDown > 0f) {
                                        accumulatedDown = (accumulatedDown + dragAmount).coerceAtLeast(0f)
                                    }
                                }
                            )
                        }
                )
            }
            }

            // Dedicated non-overlapping slot below lyrics: plays once slowly, then collapses smoothly so lyrics expand back
            if (!isExpanded && onToggleExpand != null) {
                PullDownFullscreenLyricsHandle(
                    onExpand = onToggleExpand
                )
            }
        }
    }
}

@Composable
private fun PullDownFullscreenLyricsHandle(
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val demoGlidePx = remember(density) { with(density) { 16.dp.toPx() } }
    val dragTriggerPx = remember(density) { with(density) { 28.dp.toPx() } }
    val maxDragFollowPx = remember(density) { with(density) { 22.dp.toPx() } }

    var showSlot by remember { mutableStateOf(false) }
    val handOffsetY = remember { Animatable(0f) }
    val trailProgress = remember { Animatable(0f) }
    val dragFollowY = remember { Animatable(0f) }
    val dragScope = rememberCoroutineScope()
    val latestOnExpand by rememberUpdatedState(onExpand)

    // Waits briefly so lyrics settle first, expands in, plays one calm downward glide, then collapses smoothly
    LaunchedEffect(Unit) {
        delay(450L)
        showSlot = true
        delay(360L)

        val glideJob = launch {
            handOffsetY.animateTo(
                targetValue = demoGlidePx,
                animationSpec = tween(durationMillis = 1500, easing = FastOutSlowInEasing)
            )
        }
        val trailJob = launch {
            trailProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1450, easing = FastOutSlowInEasing)
            )
        }
        glideJob.join()
        trailJob.join()

        delay(480L)
        showSlot = false
    }

    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val circleBgColor = if (isDarkTheme) {
        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f)
    }
    val circleBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val labelColor = MaterialTheme.colorScheme.onSurface
    val iconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)

    AnimatedVisibility(
        visible = showSlot,
        enter = fadeIn(tween(360)) + expandVertically(tween(420, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(500, easing = FastOutSlowInEasing)) +
            shrinkVertically(tween(620, easing = FastOutSlowInEasing)),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 6.dp)
                .pointerInput(dragTriggerPx) {
                    var accumulatedDown = 0f
                    var triggered = false
                    detectVerticalDragGestures(
                        onDragStart = {
                            accumulatedDown = 0f
                            triggered = false
                        },
                        onDragEnd = {
                            accumulatedDown = 0f
                            triggered = false
                            dragScope.launch {
                                dragFollowY.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                            }
                        },
                        onDragCancel = {
                            accumulatedDown = 0f
                            triggered = false
                            dragScope.launch {
                                dragFollowY.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                            }
                        },
                        onVerticalDrag = { _, dragAmount ->
                            if (dragAmount > 0f) {
                                accumulatedDown += dragAmount
                                dragScope.launch {
                                    dragFollowY.snapTo((accumulatedDown * 0.45f).coerceAtMost(maxDragFollowPx))
                                }
                                if (!triggered && accumulatedDown >= dragTriggerPx) {
                                    triggered = true
                                    latestOnExpand()
                                    dragScope.launch {
                                        dragFollowY.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                                    }
                                }
                            } else if (accumulatedDown > 0f) {
                                accumulatedDown = (accumulatedDown + dragAmount).coerceAtLeast(0f)
                                dragScope.launch {
                                    dragFollowY.snapTo((accumulatedDown * 0.45f).coerceAtMost(maxDragFollowPx))
                                }
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = CircleShape,
                color = circleBgColor,
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, circleBorderColor),
                modifier = Modifier
                    .size(114.dp)
                    .graphicsLayer {
                        translationY = dragFollowY.value
                    }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.lyrics_fullscreen_label),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            lineHeight = 14.5.sp,
                            letterSpacing = 0.1.sp
                        ),
                        color = labelColor,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(46.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        if (trailProgress.value > 0.01f) {
                            Canvas(
                                modifier = Modifier
                                    .width(14.dp)
                                    .height(26.dp)
                            ) {
                                val endY = (size.height * trailProgress.value).coerceAtLeast(2f)
                                drawLine(
                                    color = iconColor.copy(alpha = 0.45f * trailProgress.value),
                                    start = Offset(size.width / 2f, 2f),
                                    end = Offset(size.width / 2f, endY),
                                    strokeWidth = 2.6.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.TouchApp,
                            contentDescription = stringResource(R.string.lyrics_fullscreen_label),
                            tint = iconColor,
                            modifier = Modifier
                                .size(28.dp)
                                .graphicsLayer {
                                    translationY = handOffsetY.value
                                }
                        )
                    }
                }
            }
        }
    }
}
