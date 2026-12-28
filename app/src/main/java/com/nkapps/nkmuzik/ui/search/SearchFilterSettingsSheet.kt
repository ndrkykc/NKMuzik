package com.nkapps.nkmuzik.ui.search

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nkapps.nkmuzik.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Card-free centered bottom swipe-up handle for Search Settings:
 * "Arama Ayarları" label resting above a wide upward chevron.
 * - On the user's very first visit after install ([shouldPlayIntroBounce] == true), plays a single
 *   staggered nudge bounce (chevron bumps up first, then the label reacts right after impact) and
 *   marks itself seen via [onIntroBouncePlayed].
 * - Dragging upward directly on this handle (or tapping it) opens Search Settings.
 */
@Composable
fun PullUpSearchSettingsHint(
    onOpenSettings: () -> Unit,
    shouldPlayIntroBounce: Boolean = false,
    onIntroBouncePlayed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val arrowBumpPx = remember(density) { with(density) { 8.dp.toPx() } }
    val textBumpPx = remember(density) { with(density) { 10.dp.toPx() } }
    val dragTriggerPx = remember(density) { with(density) { 28.dp.toPx() } }
    val maxDragFollowPx = remember(density) { with(density) { 20.dp.toPx() } }

    val arrowOffsetY = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(0f) }
    val dragFollowY = remember { Animatable(0f) }
    val dragScope = rememberCoroutineScope()
    val latestOnOpen by rememberUpdatedState(onOpenSettings)
    val latestOnIntroPlayed by rememberUpdatedState(onIntroBouncePlayed)

    LaunchedEffect(shouldPlayIntroBounce) {
        if (!shouldPlayIntroBounce) return@LaunchedEffect
        delay(380L)
        // 1. Wide upward chevron nudges up smoothly first and settles gently
        val arrowJob = launch {
            arrowOffsetY.animateTo(
                targetValue = -arrowBumpPx,
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
            )
            arrowOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.68f,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        // 2. Staggered impact: label reacts and hops smoothly right after chevron nudge
        delay(165L)
        val textJob = launch {
            textOffsetY.animateTo(
                targetValue = -textBumpPx,
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
            )
            textOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.60f,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        arrowJob.join()
        textJob.join()
        latestOnIntroPlayed()
    }

    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.88f)
    val arrowColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(dragTriggerPx) {
                var accumulatedUp = 0f
                var triggered = false
                detectVerticalDragGestures(
                    onDragStart = {
                        accumulatedUp = 0f
                        triggered = false
                    },
                    onDragEnd = {
                        accumulatedUp = 0f
                        triggered = false
                        dragScope.launch {
                            dragFollowY.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                        }
                    },
                    onDragCancel = {
                        accumulatedUp = 0f
                        triggered = false
                        dragScope.launch {
                            dragFollowY.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                        }
                    },
                    onVerticalDrag = { _, dragAmount ->
                        if (dragAmount < 0f) {
                            accumulatedUp += -dragAmount
                            dragScope.launch {
                                dragFollowY.snapTo((-accumulatedUp * 0.45f).coerceAtLeast(-maxDragFollowPx))
                            }
                            if (!triggered && accumulatedUp >= dragTriggerPx) {
                                triggered = true
                                latestOnOpen()
                                dragScope.launch {
                                    dragFollowY.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                                }
                            }
                        } else if (accumulatedUp > 0f) {
                            accumulatedUp = (accumulatedUp - dragAmount).coerceAtLeast(0f)
                            dragScope.launch {
                                dragFollowY.snapTo((-accumulatedUp * 0.45f).coerceAtLeast(-maxDragFollowPx))
                            }
                        }
                    }
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onOpenSettings
            )
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.graphicsLayer {
                translationY = dragFollowY.value
            }
        ) {
            Text(
                text = stringResource(R.string.search_filter_settings_title),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    letterSpacing = 0.15.sp
                ),
                color = labelColor,
                modifier = Modifier.graphicsLayer {
                    translationY = textOffsetY.value
                }
            )
            Spacer(modifier = Modifier.height(10.dp))
            Canvas(
                modifier = Modifier
                    .width(50.dp)
                    .height(13.dp)
                    .graphicsLayer {
                        translationY = arrowOffsetY.value
                    }
            ) {
                val strokePx = 2.5.dp.toPx()
                val inset = strokePx / 2f
                val path = Path().apply {
                    moveTo(inset, size.height - inset)
                    lineTo(size.width / 2f, inset)
                    lineTo(size.width - inset, size.height - inset)
                }
                drawPath(
                    path = path,
                    color = arrowColor,
                    style = Stroke(
                        width = strokePx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchFilterSettingsSheet(
    viewModel: SearchViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val isSearchDurationFilterEnabled by viewModel.isSearchDurationFilterEnabled.collectAsStateWithLifecycle()
    val minTrackDurationSeconds by viewModel.minTrackDurationSeconds.collectAsStateWithLifecycle()
    val rememberSearchHistory by viewModel.rememberSearchHistory.collectAsStateWithLifecycle()

    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pillContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    val activePillBgColor = if (isDarkTheme) Color.White else Color.Black
    val activePillContentColor = if (isDarkTheme) Color.Black else Color.White
    val historyClearedMsg = stringResource(R.string.search_history_cleared_msg)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(bottom = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(R.string.search_filter_settings_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // 1. Arama Süre & İçerik Filtresi
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        viewModel.setSearchDurationFilterEnabled(!isSearchDurationFilterEnabled)
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FilterAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.search_duration_filter_setting),
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isSearchDurationFilterEnabled) {
                                    stringResource(R.string.search_duration_filter_enabled)
                                } else {
                                    stringResource(R.string.search_duration_filter_disabled)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = isSearchDurationFilterEnabled,
                        onCheckedChange = { viewModel.setSearchDurationFilterEnabled(it) }
                    )
                }
            }

            // 2. Kısa Sesleri Gizle (Minimum Süre)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.library_min_duration_title),
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val durationDesc = if (minTrackDurationSeconds <= 0) {
                                stringResource(R.string.library_min_duration_off)
                            } else {
                                stringResource(R.string.library_min_duration_seconds, minTrackDurationSeconds)
                            }
                            Text(
                                text = durationDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0, 15, 30, 60).forEach { sec ->
                            val isSelected = minTrackDurationSeconds == sec
                            val label = if (sec == 0) {
                                stringResource(R.string.min_duration_off_short)
                            } else {
                                stringResource(R.string.min_duration_sec_short, sec)
                            }
                            Surface(
                                onClick = { viewModel.setMinTrackDurationSeconds(sec) },
                                shape = CircleShape,
                                color = if (isSelected) activePillBgColor else pillContainerColor,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) activePillContentColor else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Arama Geçmişini Kaydet
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        viewModel.setRememberSearchHistory(!rememberSearchHistory)
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.remember_search_history),
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (rememberSearchHistory) {
                                    stringResource(R.string.setting_enabled)
                                } else {
                                    stringResource(R.string.setting_disabled)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = rememberSearchHistory,
                        onCheckedChange = { viewModel.setRememberSearchHistory(it) }
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                modifier = Modifier.padding(vertical = 2.dp)
            )

            // 4. Arama Geçmişini Temizle
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        viewModel.clearSearchHistory()
                        Toast.makeText(context, historyClearedMsg, Toast.LENGTH_SHORT).show()
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = stringResource(R.string.clear_search_history_setting),
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
