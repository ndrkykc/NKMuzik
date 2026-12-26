package com.nkapps.nkmuzik.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nkapps.nkmuzik.R
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.ui.theme.MysticGoldMat

data class RankedTrackStat(
    val trackId: String,
    val title: String,
    val artist: String,
    val playCount: Int
)

data class RankedArtistStat(
    val artist: String,
    val totalPlays: Int
)

data class StatsTrackMetadata(
    val id: String,
    val title: String,
    val artist: String
)

data class ListeningStatsUiState(
    val isLoading: Boolean = true,
    val totalPlays: Int = 0,
    val localTrackCount: Int = 0,
    val favoriteCount: Int = 0,
    val playlistCount: Int = 0,
    val topTracks: List<RankedTrackStat> = emptyList(),
    val topArtists: List<RankedArtistStat> = emptyList()
)

object ListeningStatsCalculator {

    fun compute(
        playCounts: Map<String, Int>,
        knownTracks: List<StatsTrackMetadata>,
        localTrackCount: Int,
        favoriteCount: Int,
        playlistCount: Int
    ): ListeningStatsUiState {
        val validCounts = playCounts.filterValues { it > 0 }
        val totalPlays = validCounts.values.sum()
        val metadataById = knownTracks.associateBy { it.id }

        val topTracks = validCounts.entries
            .sortedByDescending { it.value }
            .mapNotNull { (trackId, count) ->
                val meta = metadataById[trackId] ?: return@mapNotNull null
                RankedTrackStat(
                    trackId = trackId,
                    title = meta.title.ifBlank { "Bilinmeyen Parça" },
                    artist = meta.artist.ifBlank { "Sanatçı" },
                    playCount = count
                )
            }
            .take(10)

        val artistTotals = mutableMapOf<String, Int>()
        for ((trackId, count) in validCounts) {
            val meta = metadataById[trackId] ?: continue
            val artist = meta.artist.trim()
            if (artist.isNotBlank() &&
                !artist.equals("Sanatçı", ignoreCase = true) &&
                !artist.equals("Bilinmeyen Sanatçı", ignoreCase = true) &&
                !artist.equals("<unknown>", ignoreCase = true)
            ) {
                val existingKey = artistTotals.keys.firstOrNull { it.equals(artist, ignoreCase = true) } ?: artist
                artistTotals[existingKey] = (artistTotals[existingKey] ?: 0) + count
            }
        }

        val topArtists = artistTotals.entries
            .sortedByDescending { it.value }
            .take(8)
            .map { RankedArtistStat(artist = it.key, totalPlays = it.value) }

        return ListeningStatsUiState(
            isLoading = false,
            totalPlays = totalPlays,
            localTrackCount = localTrackCount,
            favoriteCount = favoriteCount,
            playlistCount = playlistCount,
            topTracks = topTracks,
            topArtists = topArtists
        )
    }

    fun fromOnlineDtos(dtos: List<OnlineSearchResultDto>): List<StatsTrackMetadata> {
        return dtos.map { StatsTrackMetadata(id = it.videoId, title = it.title, artist = it.uploaderName) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val stats by viewModel.listeningStats.collectAsStateWithLifecycle()
    val dynamicColor by viewModel.dynamicColor.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.loadListeningStats()
    }

    val accentColor = if (dynamicColor) MaterialTheme.colorScheme.primary else MysticGoldMat

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.stats_screen_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.statusBarsPadding(),
                windowInsets = WindowInsets(0.dp)
            )
        }
    ) { innerPadding ->
        if (stats.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = accentColor)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Spacer(modifier = Modifier.height(4.dp))

                // 2x2 Summary Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatSummaryCard(
                        icon = Icons.Rounded.PlayCircle,
                        label = stringResource(R.string.stats_total_plays),
                        value = stats.totalPlays.toString(),
                        accentColor = accentColor,
                        modifier = Modifier.weight(1f)
                    )
                    StatSummaryCard(
                        icon = Icons.Rounded.LibraryMusic,
                        label = stringResource(R.string.stats_local_tracks),
                        value = stats.localTrackCount.toString(),
                        accentColor = accentColor,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatSummaryCard(
                        icon = Icons.Rounded.Favorite,
                        label = stringResource(R.string.stats_favorites),
                        value = stats.favoriteCount.toString(),
                        accentColor = accentColor,
                        modifier = Modifier.weight(1f)
                    )
                    StatSummaryCard(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        label = stringResource(R.string.stats_playlists),
                        value = stats.playlistCount.toString(),
                        accentColor = accentColor,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (stats.topTracks.isEmpty() && stats.topArtists.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = stringResource(R.string.stats_empty_message),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    if (stats.topTracks.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.stats_top_tracks),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            stats.topTracks.forEachIndexed { index, item ->
                                RankedStatRow(
                                    rank = index + 1,
                                    icon = Icons.Rounded.MusicNote,
                                    title = item.title,
                                    subtitle = item.artist,
                                    countText = stringResource(R.string.stats_play_count, item.playCount),
                                    accentColor = accentColor
                                )
                            }
                        }
                    }

                    if (stats.topArtists.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.stats_top_artists),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            stats.topArtists.forEachIndexed { index, item ->
                                RankedStatRow(
                                    rank = index + 1,
                                    icon = Icons.Rounded.Person,
                                    title = item.artist,
                                    subtitle = null,
                                    countText = stringResource(R.string.stats_play_count, item.totalPlays),
                                    accentColor = accentColor
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun StatSummaryCard(
    icon: ImageVector,
    label: String,
    value: String,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RankedStatRow(
    rank: Int,
    icon: ImageVector,
    title: String,
    subtitle: String?,
    countText: String,
    accentColor: androidx.compose.ui.graphics.Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "#$rank",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
                modifier = Modifier.width(34.dp)
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accentColor.copy(alpha = 0.16f)
            ) {
                Text(
                    text = countText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}
