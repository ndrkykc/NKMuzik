package com.nkapps.nkmuzik.ui.search

import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import java.util.UUID

data class YouTubeMixSection(
    val id: String,
    val title: String,
    val subtitle: String = "NK Müzik • Miks",
    val thumbnailUrl: String = "",
    val seedTrack: OnlineSearchResultDto? = null,
    val tracks: List<OnlineSearchResultDto>
)

data class ArtistMixItem(
    val id: String,
    val artistName: String,
    val title: String,
    val thumbnailUrl: String,
    val seedTrack: OnlineSearchResultDto,
    val tracks: List<OnlineSearchResultDto>
)

data class MixDetailData(
    val title: String,
    val subtitle: String = "NK Müzik • Miks",
    val thumbnailUrl: String,
    val seedTrack: OnlineSearchResultDto? = null,
    val tracks: List<OnlineSearchResultDto>
)

data class CategoryDetailData(
    val categoryName: String,
    val songs: List<OnlineSearchResultDto>,
    val featuredPlaylists: List<YouTubeMixSection>,
    val officialAlbums: List<YouTubeMixSection> = emptyList(),
    val artistHeroCard: com.nkapps.nkmuzik.data.repository.ArtistHeroCardData? = null
)

data class Playlist(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val tracks: List<OnlineSearchResultDto> = emptyList()
)

sealed interface SearchUiState {
    object Idle : SearchUiState
    object Loading : SearchUiState
    data class Success(val results: List<OnlineSearchResultDto>) : SearchUiState
    data class Error(val message: String) : SearchUiState
}
