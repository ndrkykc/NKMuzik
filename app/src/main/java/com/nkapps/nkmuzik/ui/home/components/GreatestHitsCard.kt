package com.nkapps.nkmuzik.ui.home.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import com.nkapps.nkmuzik.R
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.ui.search.MixDetailData
import com.nkapps.nkmuzik.ui.search.SearchViewModel
import com.nkapps.nkmuzik.ui.search.YouTubeMixSection
import com.nkapps.nkmuzik.utils.ArtworkUtils

@Composable
fun GreatestHitCard(
    section: YouTubeMixSection,
    onOpenDetail: () -> Unit,
    onPlayAll: () -> Unit,
    onTrackClick: (OnlineSearchResultDto, Int) -> Unit,
    onTrackOptions: (OnlineSearchResultDto) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cardBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val firstTrack = section.tracks.firstOrNull()
    val coverUrl = section.thumbnailUrl.ifBlank { firstTrack?.thumbnailUrl ?: "" }

    val firstTrackArtModel = remember(firstTrack?.videoId, firstTrack?.thumbnailUrl, coverUrl) {
        if (firstTrack != null) {
            ArtworkUtils.getArtworkModel(
                context,
                firstTrack.thumbnailUrl.ifBlank { coverUrl },
                firstTrack.title,
                firstTrack.videoId,
                firstTrack.durationString,
                firstTrack.uploaderName,
                cropSquare = true
            )
        } else if (coverUrl.isNotBlank()) {
            ArtworkUtils.getArtworkModel(
                context,
                coverUrl,
                section.title,
                "",
                "",
                section.subtitle,
                cropSquare = true
            )
        } else {
            null
        }
    }

    var extractedColor by remember(section.id, firstTrack?.videoId) { mutableStateOf<Color?>(null) }
    LaunchedEffect(firstTrackArtModel, section.id) {
        extractedColor = if (firstTrackArtModel != null) {
            com.nkapps.nkmuzik.utils.ArtworkPaletteCache.extractColor(
                context = context,
                model = firstTrackArtModel,
                cacheKey = "gh:${section.id}:${firstTrack?.videoId ?: coverUrl}"
            )
        } else {
            null
        }
    }

    val animatedTintColor by animateColorAsState(
        targetValue = extractedColor ?: cardBg,
        animationSpec = tween(420),
        label = "greatestHitCardColor"
    )
    val cardGradientBrush = remember(extractedColor, animatedTintColor, cardBg) {
        if (extractedColor != null) {
            Brush.verticalGradient(
                colors = listOf(
                    animatedTintColor.copy(alpha = 0.62f),
                    animatedTintColor.copy(alpha = 0.28f),
                    cardBg
                )
            )
        } else {
            Brush.verticalGradient(listOf(cardBg, cardBg))
        }
    }

    Card(
        modifier = modifier
            .width(310.dp)
            .clickable(onClick = onOpenDetail),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardGradientBrush)
                .padding(14.dp)
        ) {
            // Top Section: Playlist Cover Image (Center aligned)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                val artModel = ArtworkUtils.getArtworkModel(
                    context,
                    coverUrl,
                    section.title,
                    section.tracks.firstOrNull()?.videoId ?: "",
                    section.tracks.firstOrNull()?.durationString ?: "",
                    section.subtitle,
                    cropSquare = true
                )

                AsyncImage(
                    model = artModel,
                    contentDescription = section.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Title, Subtitle and Play Button Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = section.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.5.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = section.subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .size(40.dp)
                        .clickable(onClick = onPlayAll)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Oynat",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Preview Tracks List (3 songs)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                section.tracks.take(3).forEachIndexed { index, track ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onTrackClick(track, index) }
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Small Track Cover Thumbnail
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            val trackArtModel = ArtworkUtils.getArtworkModel(
                                context,
                                track.thumbnailUrl,
                                track.title,
                                track.videoId,
                                track.durationString,
                                track.uploaderName,
                                cropSquare = true
                            )
                            AsyncImage(
                                model = trackArtModel,
                                contentDescription = track.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // Song Title & Artist + Play count Info
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp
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
                                    fontSize = 12.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = { onTrackOptions(track) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Daha Fazla",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GreatestHitsSection(
    viewModel: SearchViewModel,
    modifier: Modifier = Modifier,
    sections: List<YouTubeMixSection> = emptyList()
) {
    if (sections.isEmpty()) return

    var isExpanded by remember { mutableStateOf(true) }

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { isExpanded = !isExpanded }
                .padding(start = 16.dp, end = 12.dp, top = 4.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.greatest_hits_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                ),
                color = MaterialTheme.colorScheme.onBackground
            )

            Icon(
                imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = if (isExpanded) "Daralt" else "Genişlet",
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(26.dp)
            )
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(sections, key = { index, item -> "gh_${index}_${item.id}" }) { _, section ->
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
    }
}
