package com.nkapps.nkmuzik.ui.home

import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.ui.search.ArtistMixItem
import com.nkapps.nkmuzik.ui.search.SearchViewModel
import com.nkapps.nkmuzik.ui.search.YouTubeMixSection
import com.nkapps.nkmuzik.utils.ArtworkUtils

@Composable
fun MostPlayedCard(
    track: OnlineSearchResultDto,
    viewModel: SearchViewModel,
    onClick: () -> Unit,
    onArtistClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val showTitleSheen by viewModel.showTitleSheen.collectAsState()
    val cardBg = if (showTitleSheen) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent

    Column(
        modifier = Modifier.width(110.dp)
    ) {
        Box(
            modifier = Modifier
                .size(110.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(cardBg)
                .clickable(onClick = onClick)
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
            AsyncImage(
                model = artModel,
                contentDescription = track.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = track.title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clickable(onClick = onClick)
        )
        Text(
            text = track.uploaderName,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.sp,
                textDecoration = if (onArtistClick != null) TextDecoration.Underline else TextDecoration.None
            ),
            color = if (onArtistClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clickable {
                if (onArtistClick != null) onArtistClick() else onClick()
            }
        )
    }
}

@Composable
fun MixSectionCard(
    section: YouTubeMixSection,
    viewModel: SearchViewModel,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val cardBg = MaterialTheme.colorScheme.surfaceContainer
    val displayArt = section.thumbnailUrl.ifBlank {
        section.tracks.firstOrNull { it.thumbnailUrl.isNotBlank() }?.thumbnailUrl ?: ""
    }

    Column(
        modifier = Modifier
            .width(120.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(cardBg)
        ) {
            val artModel = ArtworkUtils.getArtworkModel(
                context,
                displayArt,
                section.title,
                section.seedTrack?.videoId ?: section.tracks.firstOrNull { ArtworkUtils.isYouTubeVideoId(it.videoId) }?.videoId ?: "",
                section.seedTrack?.durationString ?: "",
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

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = section.title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = section.subtitle,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ArtistMixCard(
    mix: ArtistMixItem,
    viewModel: SearchViewModel,
    onClick: () -> Unit,
    onPlay: () -> Unit
) {
    val context = LocalContext.current
    val cardBg = MaterialTheme.colorScheme.surfaceContainer
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val isFavorite = remember(favorites, mix.seedTrack) {
        val videoId = mix.seedTrack.videoId
        val url = mix.seedTrack.url
        favorites.any { fav ->
            (videoId.isNotBlank() && fav.videoId == videoId) ||
                (url.isNotBlank() && fav.url == url)
        }
    }

    Card(
        modifier = Modifier
            .width(195.dp)
            .height(110.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg)
    ) {
        Row(
            modifier = Modifier.fillMaxSize()
        ) {
            // Sol Taraf: Kapak Görseli (dikey büyüklük diğer mikslerle aynı: 110.dp)
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(0.42f)
                    .clip(RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                val displayArt = mix.thumbnailUrl.ifBlank {
                    mix.tracks.firstOrNull { it.thumbnailUrl.isNotBlank() }?.thumbnailUrl ?: ""
                }
                val artModel = ArtworkUtils.getArtworkModel(
                    context,
                    displayArt,
                    mix.title,
                    mix.seedTrack.videoId,
                    mix.seedTrack.durationString,
                    mix.artistName,
                    cropSquare = true
                )
                AsyncImage(
                    model = artModel,
                    contentDescription = mix.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            // Sağ Taraf: Üstte Sanatçı Mix Adı (daha büyük), Altta Beğen ve Oynat İkonları
            Column(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight()
                    .padding(8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Üst Alan: Sanatçı Mix Adı (Büyük ve Belirgin)
                Text(
                    text = mix.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        lineHeight = 18.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Alt Alan: Beğen (Kalp) ve Oynat İkon Butonları (Dairesel dolgu yok, aralarında 10.dp boşluk var)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.toggleFavorite(mix.seedTrack) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Beğen",
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    IconButton(
                        onClick = onPlay,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Oynat",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}
