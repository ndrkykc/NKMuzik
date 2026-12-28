package com.nkapps.nkmuzik.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nkapps.nkmuzik.R
import com.nkapps.nkmuzik.data.model.LyricsData
import com.nkapps.nkmuzik.ui.theme.DeepNightBlue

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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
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
                        top = if (onToggleExpand != null) 42.dp else 20.dp,
                        end = 12.dp,
                        bottom = 140.dp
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

            if (onToggleExpand != null) {
                val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
                val buttonContainerColor = if (isDarkTheme) {
                    Color.Black.copy(alpha = 0.34f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f)
                }
                val buttonContentColor = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface

                Surface(
                    onClick = onToggleExpand,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                    color = buttonContainerColor,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AnimatedContent(
                            targetState = isExpanded,
                            transitionSpec = {
                                (fadeIn(tween(220)) + scaleIn(initialScale = 0.82f, animationSpec = tween(220))) togetherWith
                                    (fadeOut(tween(180)) + scaleOut(targetScale = 0.82f, animationSpec = tween(180)))
                            },
                            label = "LyricsExpandIcon"
                        ) { expanded ->
                            Icon(
                                imageVector = if (expanded) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                                contentDescription = if (expanded) "Küçült" else "Tam Ekran",
                                tint = buttonContentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
