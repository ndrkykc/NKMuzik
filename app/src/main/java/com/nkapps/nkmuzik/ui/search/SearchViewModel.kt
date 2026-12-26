package com.nkapps.nkmuzik.ui.search

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.result.IntentSenderRequest
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.nkapps.nkmuzik.data.analytics.AnalyticsManager
import com.nkapps.nkmuzik.data.db.entity.PlaylistEntity
import com.nkapps.nkmuzik.data.db.entity.PlaylistTrackEntity
import com.nkapps.nkmuzik.data.model.LocalTrack
import com.nkapps.nkmuzik.data.model.LyricsData
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.utils.MediaTitleParser
import android.media.MediaScannerConnection
import android.util.Log
import androidx.media3.common.Timeline
import com.nkapps.nkmuzik.data.preferences.DeletedTracksStore
import com.nkapps.nkmuzik.data.preferences.ThemePreferences
import com.nkapps.nkmuzik.utils.LanguageManager
import com.nkapps.nkmuzik.data.repository.LocalMediaRepository
import com.nkapps.nkmuzik.data.repository.LyricsRepository
import com.nkapps.nkmuzik.data.repository.PlaylistRepository
import com.nkapps.nkmuzik.data.repository.OnlineSearchRepository
import com.nkapps.nkmuzik.downloader.DownloadProgressInfo
import com.nkapps.nkmuzik.downloader.DownloadRepository
import com.nkapps.nkmuzik.downloader.DownloadStatus
import com.nkapps.nkmuzik.utils.ArtworkUtils
import com.nkapps.nkmuzik.player.AudioFxManager
import com.nkapps.nkmuzik.player.AudioFxState
import com.nkapps.nkmuzik.player.PlaybackService
import com.nkapps.nkmuzik.player.SleepTimerController
import com.nkapps.nkmuzik.player.SleepTimerMode
import com.nkapps.nkmuzik.ui.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

fun String.toTurkishLowercase(): String {
    return this.lowercase(Locale.forLanguageTag("tr-TR"))
}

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
    val officialAlbums: List<YouTubeMixSection> = emptyList()
)

fun String.toNormalizedSearchQuery(): String {
    return this.toTurkishLowercase()
        .replace('ı', 'i')
        .replace('ç', 'c')
        .replace('ş', 's')
        .replace('ğ', 'g')
        .replace('ü', 'u')
        .replace('ö', 'o')
}

fun sanitizeIndividualTrackTitle(rawTitle: String, artistName: String): String {
    if (rawTitle.isBlank()) return "$artistName Popüler Şarkısı"
    var clean = rawTitle.trim()

    val noiseRegexes = listOf(
        Regex("(?i)\\[official\\s*(video|audio|music\\s*video)\\]"),
        Regex("(?i)\\(official\\s*(video|audio|music\\s*video)\\)"),
        Regex("(?i)official\\s*(video|audio|music\\s*video)"),
        Regex("(?i)\\bhd\\b"),
        Regex("(?i)\\b4k\\b"),
        Regex("(?i)\\blyric\\s*video\\b"),
        Regex("(?i)\\bsözleriyle\\b"),
        Regex("(?i)\\bklip\\b"),
        Regex("(?i)\\borijinal\\s*klip\\b")
    )

    noiseRegexes.forEach { regex ->
        clean = clean.replace(regex, "").trim()
    }

    clean = clean.removePrefix("-").removeSuffix("-").trim()

    val isCompilation = clean.endsWith(" Mix", ignoreCase = true) ||
            clean.endsWith("- Mix", ignoreCase = true) ||
            clean.contains("Full Album", ignoreCase = true)

    if (isCompilation) {
        val stripped = clean
            .replace(Regex("(?i)\\b$artistName\\b"), "")
            .replace(Regex("(?i)\\bmix\\b"), "")
            .replace(Regex("(?i)\\bhitleri\\b"), "")
            .replace(Regex("(?i)\\ben\\s*iyi\\b"), "")
            .replace(Regex("(?i)\\bseçmeler\\b"), "")
            .removePrefix("-").removeSuffix("-").trim()

        if (stripped.isNotBlank()) {
            clean = stripped
        }
    }

    if (clean.isBlank()) {
        clean = "$artistName Popüler Şarkısı"
    }

    return clean
}

fun String.matchesSearchQuery(query: String): Boolean {
    if (query.isBlank()) return true
    val trLowerSelf = this.toTurkishLowercase()
    val trLowerQuery = query.toTurkishLowercase()
    if (trLowerSelf.contains(trLowerQuery)) return true

    val normSelf = this.toNormalizedSearchQuery()
    val normQuery = query.toNormalizedSearchQuery()
    return normSelf.contains(normQuery)
}

fun isFieldMatch(field: String?, query: String): Boolean {
    if (field.isNullOrBlank() || query.isBlank()) return false
    return field.matchesSearchQuery(query)
}

fun calculateLocalTrackSearchScore(track: LocalTrack, query: String): Int {
    if (query.isBlank()) return 0
    var score = 0
    if (isFieldMatch(track.title, query)) score += 100
    if (isFieldMatch(track.artist, query)) score += 60
    if (isFieldMatch(track.album, query)) score += 30
    val path = track.filePath ?: track.uri
    if (isFieldMatch(path, query)) score += 10
    return score
}

fun calculateOnlineTrackSearchScore(
    track: OnlineSearchResultDto,
    query: String,
    localTracks: List<LocalTrack> = emptyList()
): Int {
    if (query.isBlank()) return 0
    var score = 0
    val matchingLocal = localTracks.find {
        it.id.toString() == track.videoId ||
        it.uri == track.url ||
        (it.videoId != null && it.videoId == track.videoId)
    }

    val songTitle = track.title
    val artistName = track.uploaderName.ifBlank { matchingLocal?.artist ?: "" }
    val albumName = matchingLocal?.album ?: track.description
    val folderPath = matchingLocal?.filePath ?: track.url

    if (isFieldMatch(songTitle, query)) score += 100
    if (isFieldMatch(artistName, query)) score += 60
    if (isFieldMatch(albumName, query)) score += 30
    if (isFieldMatch(folderPath, query)) score += 10
    return score
}

fun calculatePlaylistTrackSearchScore(
    track: PlaylistTrackEntity,
    query: String,
    localTracks: List<LocalTrack> = emptyList()
): Int {
    if (query.isBlank()) return 0
    var score = 0
    val matchingLocal = localTracks.find {
        it.id.toString() == track.trackId ||
        it.uri == track.mediaUri ||
        (it.videoId != null && it.videoId == track.trackId)
    }

    val songTitle = track.title
    val artistName = track.artist.ifBlank { matchingLocal?.artist ?: "" }
    val albumName = matchingLocal?.album ?: ""
    val folderPath = matchingLocal?.filePath ?: track.mediaUri

    if (isFieldMatch(songTitle, query)) score += 100
    if (isFieldMatch(artistName, query)) score += 60
    if (isFieldMatch(albumName, query)) score += 30
    if (isFieldMatch(folderPath, query)) score += 10
    return score
}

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

@OptIn(FlowPreview::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val searchRepository: OnlineSearchRepository,
    private val downloadRepository: DownloadRepository,
    private val playlistRepository: PlaylistRepository,
    private val lyricsRepository: LyricsRepository,
    private val audioFxManager: AudioFxManager,
    private val sleepTimerController: SleepTimerController,
    private val themePreferences: ThemePreferences,
    private val localMediaRepository: LocalMediaRepository,
    private val deletedTracksStore: DeletedTracksStore,
    private val analyticsManager: AnalyticsManager,
    private val searchLocalTracksUseCase: com.nkapps.nkmuzik.domain.usecase.SearchLocalTracksUseCase,
    private val searchOnlineTracksUseCase: com.nkapps.nkmuzik.domain.usecase.SearchOnlineTracksUseCase,
    private val getSearchSuggestionsUseCase: com.nkapps.nkmuzik.domain.usecase.GetSearchSuggestionsUseCase,
    private val rankSearchResultsUseCase: com.nkapps.nkmuzik.domain.usecase.RankSearchResultsUseCase,
    private val networkConnectivityObserver: com.nkapps.nkmuzik.utils.NetworkConnectivityObserver,
    private val innerTubeRepository: com.nkapps.nkmuzik.data.repository.InnerTubeRepository
) : AndroidViewModel(context as Application) {

    val enableOnlineFeatures: StateFlow<Boolean> = MutableStateFlow(true).asStateFlow()
    val onlineTabLabel: StateFlow<String> = MutableStateFlow("YT Online").asStateFlow()
    val isOnlineSearchSource: StateFlow<Boolean> = MutableStateFlow(true).asStateFlow()

    val isNetworkAvailable: StateFlow<Boolean> = networkConnectivityObserver.isConnected.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = networkConnectivityObserver.isCurrentlyConnected()
    )

    private var cachedDeletedIds = emptySet<String>()
    private var cachedDeletedPaths = emptySet<String>()

    private val activeDownloadDtos = ConcurrentHashMap<String, OnlineSearchResultDto>()

    private val _localTracks = MutableStateFlow<List<LocalTrack>>(emptyList())
    val localTracks: StateFlow<List<LocalTrack>> = _localTracks.asStateFlow()

    val downloadStates: StateFlow<Map<String, DownloadProgressInfo>> = downloadRepository.downloadStates

    val activeDownloadInfo: StateFlow<DownloadProgressInfo?> = downloadRepository.downloadStates
        .map { states ->
            states.values.firstOrNull { it.status == com.nkapps.nkmuzik.downloader.DownloadStatus.DOWNLOADING }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val themeMode: StateFlow<ThemeMode> = themePreferences.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), themePreferences.initialThemeMode)

    val dynamicColor: StateFlow<Boolean> = themePreferences.dynamicColor
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val isCoverDynamicColorEnabled: StateFlow<Boolean> = themePreferences.isCoverDynamicColorEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val miniPlayerFullStyle: StateFlow<Boolean> = themePreferences.miniPlayerFullStyle
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val isGridViewMode: StateFlow<Boolean> = themePreferences.isGridViewMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val homeViewMode: StateFlow<Int> = themePreferences.homeViewMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val usageMode: StateFlow<com.nkapps.nkmuzik.data.preferences.AppUsageMode> = themePreferences.usageMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, com.nkapps.nkmuzik.data.preferences.AppUsageMode.PRO)

    val showTitleSheen: StateFlow<Boolean> = themePreferences.showTitleSheen
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val useBottomNavBar: StateFlow<Boolean> = themePreferences.useBottomNavBar
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val showSearchArtistHeroCard: StateFlow<Boolean> = themePreferences.showSearchArtistHeroCard
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val isSearchArtistHeroCardEnabled: StateFlow<Boolean> = combine(
        usageMode,
        useBottomNavBar,
        showSearchArtistHeroCard
    ) { mode, useBottomNav, showHero ->
        mode == com.nkapps.nkmuzik.data.preferences.AppUsageMode.PRO && useBottomNav && showHero
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _artistHeroCardData = MutableStateFlow<com.nkapps.nkmuzik.data.repository.ArtistHeroCardData?>(null)
    val artistHeroCardData: StateFlow<com.nkapps.nkmuzik.data.repository.ArtistHeroCardData?> = _artistHeroCardData.asStateFlow()

    val isProOnboardingCompleted: StateFlow<Boolean> = themePreferences.isProOnboardingCompleted
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val proOnboardingTimestamp: StateFlow<Long> = themePreferences.proOnboardingTimestamp
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), System.currentTimeMillis())

    val onlineTrackPlayCount: StateFlow<Long> = themePreferences.onlineTrackPlayCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val favoriteArtists: StateFlow<Set<String>> = themePreferences.favoriteArtists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private val _favoriteArtistImages = MutableStateFlow<Map<String, String>>(emptyMap())
    val favoriteArtistImages: StateFlow<Map<String, String>> = _favoriteArtistImages.asStateFlow()

    init {
        viewModelScope.launch {
            favoriteArtists.collect { artists ->
                val currentMap = _favoriteArtistImages.value.toMutableMap()
                val missing = artists.filter { !currentMap.containsKey(it) || currentMap[it].isNullOrBlank() }
                if (missing.isNotEmpty()) {
                    missing.forEach { artistName ->
                        try {
                            val heroData = innerTubeRepository.fetchDeezerArtistHeroCard(artistName)
                            if (heroData != null && heroData.imageUrl.isNotBlank()) {
                                currentMap[artistName] = heroData.imageUrl
                            }
                        } catch (_: Exception) {}
                    }
                    _favoriteArtistImages.value = currentMap.toMap()
                }
            }
        }
    }

    fun isFavoriteArtist(artistName: String): Boolean {
        if (artistName.isBlank()) return false
        val normalized = artistName.trim()
        return favoriteArtists.value.any { it.equals(normalized, ignoreCase = true) }
    }

    fun toggleFavoriteArtist(artistName: String) {
        if (artistName.isBlank()) return
        val currentlyFav = isFavoriteArtist(artistName)
        viewModelScope.launch {
            themePreferences.toggleFavoriteArtist(artistName)
            _toastMessage.value = if (currentlyFav) {
                "$artistName beğenilenlerden çıkarıldı"
            } else {
                "$artistName beğenilenlere eklendi"
            }
        }
    }

    val isOnlineHomeLayoutEnabled: StateFlow<Boolean> = themePreferences.isOnlineHomeLayoutEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    private val _activePlayer = MutableStateFlow<Player?>(null)
    val activePlayer: StateFlow<Player?> = _activePlayer.asStateFlow()

    private val _seedMixSections = MutableStateFlow<List<YouTubeMixSection>>(emptyList())
    val seedMixSections: StateFlow<List<YouTubeMixSection>> = _seedMixSections.asStateFlow()

    private val _radioMixSections = MutableStateFlow<List<YouTubeMixSection>>(emptyList())
    val radioMixSections: StateFlow<List<YouTubeMixSection>> = _radioMixSections.asStateFlow()

    private val _artistMixSections = MutableStateFlow<List<ArtistMixItem>>(emptyList())
    val artistMixSections: StateFlow<List<ArtistMixItem>> = _artistMixSections.asStateFlow()

    private val _greatestHitsSections = MutableStateFlow<List<YouTubeMixSection>>(emptyList())
    val greatestHitsSections: StateFlow<List<YouTubeMixSection>> = _greatestHitsSections.asStateFlow()

    val youTubeMixSections: StateFlow<List<YouTubeMixSection>> = kotlinx.coroutines.flow.combine(_seedMixSections, _radioMixSections) { seed, radio ->
        seed + radio
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedMixDetail = MutableStateFlow<MixDetailData?>(null)
    val selectedMixDetail: StateFlow<MixDetailData?> = _selectedMixDetail.asStateFlow()

    private val _isMixHeroExpanded = MutableStateFlow(false)
    val isMixHeroExpanded: StateFlow<Boolean> = _isMixHeroExpanded.asStateFlow()

    private val _openFullPlayerEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val openFullPlayerEvent: SharedFlow<Unit> = _openFullPlayerEvent.asSharedFlow()

    private val _openCategoryDetailEvent = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val openCategoryDetailEvent: SharedFlow<String> = _openCategoryDetailEvent.asSharedFlow()

    fun toggleMixHeroExpand() {
        _isMixHeroExpanded.value = !_isMixHeroExpanded.value
    }

    fun setMixHeroExpand(expanded: Boolean) {
        _isMixHeroExpanded.value = expanded
    }

    private var activeMixData: MixDetailData? = null

    private fun encodeMixDetailData(mix: MixDetailData?): String {
        if (mix == null) return ""
        val seedStr = encodeDto(mix.seedTrack)
        val tracksStr = mix.tracks.joinToString(":::TRACK:::") { encodeDto(it) }
        return "${mix.title}===FIELD===${mix.subtitle}===FIELD===${mix.thumbnailUrl}===FIELD===$seedStr===FIELD===$tracksStr"
    }

    private fun decodeMixDetailData(raw: String): MixDetailData? {
        if (raw.isBlank()) return null
        val parts = raw.split("===FIELD===")
        if (parts.size >= 5) {
            val title = parts[0]
            val subtitle = parts[1]
            val thumbnailUrl = parts[2]
            val seedTrack = decodeDto(parts[3])
            val tracksRaw = parts[4]
            val tracks = if (tracksRaw.isBlank()) emptyList() else {
                tracksRaw.split(":::TRACK:::").mapNotNull { decodeDto(it) }
            }
            return MixDetailData(title = title, subtitle = subtitle, thumbnailUrl = thumbnailUrl, seedTrack = seedTrack, tracks = tracks)
        }
        return null
    }

    fun openMixDetailWithLazyFetch(mixDetail: MixDetailData) {
        val hasNonYouTubeTracks = mixDetail.tracks.any { !ArtworkUtils.isYouTubeVideoId(it.videoId) }
        if (mixDetail.tracks.isNotEmpty() && !hasNonYouTubeTracks) {
            openMixDetail(mixDetail)
            return
        }

        val playlistUrl = mixDetail.seedTrack?.url ?: ""
        val browseId = mixDetail.seedTrack?.videoId ?: playlistUrl

        if (playlistUrl.isBlank() && browseId.isBlank() && mixDetail.tracks.isEmpty()) {
            openMixDetail(mixDetail)
            return
        }

        viewModelScope.launch {
            _isLoadingCategoryDetail.value = true
            try {
                var fetchedTracks = if (mixDetail.tracks.isNotEmpty()) {
                    mixDetail.tracks
                } else {
                    innerTubeRepository.fetchAlbumTracksViaInnerTube(
                        browseId = browseId,
                        albumTitle = mixDetail.title,
                        artistName = mixDetail.seedTrack?.uploaderName ?: mixDetail.title,
                        coverUrl = mixDetail.thumbnailUrl
                    )
                }

                if (fetchedTracks.isEmpty() && playlistUrl.isNotBlank()) {
                    fetchedTracks = searchRepository.fetchPlaylistTracks(playlistUrl)
                }

                if (fetchedTracks.isNotEmpty()) {
                    val resolvedTracks = kotlinx.coroutines.coroutineScope {
                        fetchedTracks.map { track ->
                            async(Dispatchers.IO) {
                                if (ArtworkUtils.isYouTubeVideoId(track.videoId)) {
                                    track
                                } else {
                                    val query = "${track.uploaderName} ${track.title} official audio"
                                    try {
                                        val searchResults = searchRepository.searchOnline(query).first()
                                        
                                        val cleanTargetTitle = track.title.toNormalizedSearchQuery()

                                        // Akıllı Doğrulama: Başlığı eşleşen ve Remix/Live/Cover olmayan resmi kaydı önceliklendir
                                        val matching = searchResults.firstOrNull { result ->
                                            if (!ArtworkUtils.isYouTubeVideoId(result.videoId)) return@firstOrNull false
                                            val resTitle = result.title.toNormalizedSearchQuery()
                                            val isTitleMatch = resTitle.contains(cleanTargetTitle) || cleanTargetTitle.contains(resTitle)
                                            val isNotNoise = !resTitle.contains("remix") && !resTitle.contains("live") && 
                                                             !resTitle.contains("cover") && !resTitle.contains("reaction") && !resTitle.contains("karaoke")
                                            isTitleMatch && isNotNoise
                                        } ?: searchResults.firstOrNull { result ->
                                            if (!ArtworkUtils.isYouTubeVideoId(result.videoId)) return@firstOrNull false
                                            val resTitle = result.title.toNormalizedSearchQuery()
                                            resTitle.contains(cleanTargetTitle) || cleanTargetTitle.contains(resTitle)
                                        } ?: searchResults.firstOrNull { ArtworkUtils.isYouTubeVideoId(it.videoId) }

                                        if (matching != null) {
                                            track.copy(
                                                videoId = matching.videoId,
                                                url = "https://www.youtube.com/watch?v=${matching.videoId}",
                                                thumbnailUrl = matching.thumbnailUrl.ifBlank { track.thumbnailUrl }
                                            )
                                        } else track
                                    } catch (_: Exception) {
                                        track
                                    }
                                }
                            }
                        }.awaitAll()
                    }

                    val updatedDetail = mixDetail.copy(
                        subtitle = "Albüm • ${resolvedTracks.size} şarkı",
                        seedTrack = resolvedTracks.first(),
                        tracks = resolvedTracks
                    )
                    openMixDetail(updatedDetail)
                } else {
                    openMixDetail(mixDetail)
                }
            } catch (_: Exception) {
                openMixDetail(mixDetail)
            } finally {
                _isLoadingCategoryDetail.value = false
            }
        }
    }

    fun navigateToTrackArtist(track: OnlineSearchResultDto) {
        closeMixDetail()
        val cleanArtist = track.uploaderName.ifBlank { "" }
            .replace("VEVO", "", ignoreCase = true)
            .replace("Official", "", ignoreCase = true)
            .trim()

        val artistName = if (cleanArtist.isNotBlank() && !cleanArtist.contains("Bilinmeyen", ignoreCase = true)) {
            cleanArtist
        } else {
            if (track.title.contains("-")) {
                track.title.substringBefore("-").trim()
            } else {
                track.title.trim()
            }
        }

        if (artistName.isBlank()) return

        loadCategoryDetail(artistName)
        _openCategoryDetailEvent.tryEmit(artistName)
    }

    fun navigateToTrackAlbum(track: OnlineSearchResultDto) {
        val artist = track.uploaderName.trim()
        val title = track.title.trim()

        if (artist.isBlank() && title.isBlank()) return

        android.widget.Toast.makeText(getApplication(), "Albüm aranıyor...", android.widget.Toast.LENGTH_SHORT).show()

        viewModelScope.launch {
            _isLoadingCategoryDetail.value = true
            try {
                // 1. Primary: Deezer Official Album lookup for exact track
                val dzAlbum = innerTubeRepository.fetchDeezerTrackAlbum(artist, title)
                if (dzAlbum != null && dzAlbum.tracks.isNotEmpty()) {
                    openMixDetail(dzAlbum)
                    return@launch
                }

                // 2. Secondary Fallback: Playlist search
                val query = if (artist.isNotBlank()) "$artist $title album" else "$title album"
                val fetchedTracks = searchRepository.searchAndFetchOfficialPlaylist(query)
                val finalTracks = if (fetchedTracks.isNotEmpty()) fetchedTracks else listOf(track)

                val albumName = finalTracks.firstOrNull()?.description?.ifBlank { null }
                    ?: if (artist.isNotBlank()) "$artist - Albüm" else "$title Albümü"

                val albumDetail = MixDetailData(
                    title = albumName,
                    subtitle = "Albüm • ${finalTracks.size} şarkı",
                    thumbnailUrl = finalTracks.firstOrNull()?.thumbnailUrl?.ifBlank { track.thumbnailUrl } ?: track.thumbnailUrl,
                    seedTrack = finalTracks.firstOrNull { it.title.contains(title, ignoreCase = true) } ?: finalTracks.firstOrNull() ?: track,
                    tracks = finalTracks
                )

                openMixDetail(albumDetail)
            } catch (_: Exception) {
                val fallbackDetail = MixDetailData(
                    title = "$title Albümü",
                    subtitle = "Albüm • 1 şarkı",
                    thumbnailUrl = track.thumbnailUrl,
                    seedTrack = track,
                    tracks = listOf(track)
                )
                openMixDetail(fallbackDetail)
            } finally {
                _isLoadingCategoryDetail.value = false
            }
        }
    }

    fun openMixDetail(mix: MixDetailData) {
        _isMixHeroExpanded.value = false
        _selectedMixDetail.value = mix
        activeMixData = mix
        viewModelScope.launch {
            try {
                themePreferences.saveLastActiveMixData(encodeMixDetailData(mix))
            } catch (_: Exception) {}
        }
    }

    fun closeMixDetail() {
        _isMixHeroExpanded.value = false
        _selectedMixDetail.value = null
    }

    fun openFullPlayer() {
        val mix = activeMixData ?: _selectedMixDetail.value
        if (mix != null && mix.tracks.isNotEmpty()) {
            val playingTrack = _currentPlayingTrack.value
            val isAlreadyPlayingMixTrack = playingTrack != null && mix.tracks.any { it.videoId == playingTrack.videoId }
            if (!isAlreadyPlayingMixTrack) {
                playStreamQueue(mix.tracks, 0, isFromMix = true, openFullPlayer = true)
                return
            }
        }
        _openFullPlayerEvent.tryEmit(Unit)
    }

    suspend fun searchOnline(query: String): List<OnlineSearchResultDto> {
        return try {
            searchRepository.searchOnline(query).first()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun handleMiniPlayerClick(): Boolean {
        val playingTrack = _currentPlayingTrack.value ?: return false
        val isLocal = playingTrack.url.startsWith("content://") ||
                playingTrack.url.startsWith("file://") ||
                playingTrack.url.startsWith("/")

        if (isLocal) return false

        // 1. Check activeMixData in memory or restored on startup
        var currentMix = activeMixData
        if (currentMix != null && currentMix.tracks.any { it.videoId == playingTrack.videoId }) {
            openMixDetail(currentMix)
            return true
        }

        // 2. Search seedMixSections directly
        val seedMatch = _seedMixSections.value.firstOrNull { section ->
            section.tracks.any { it.videoId == playingTrack.videoId }
        }
        if (seedMatch != null) {
            val foundMix = MixDetailData(
                title = seedMatch.title,
                subtitle = seedMatch.subtitle,
                thumbnailUrl = seedMatch.thumbnailUrl,
                seedTrack = seedMatch.seedTrack,
                tracks = seedMatch.tracks
            )
            openMixDetail(foundMix)
            return true
        }

        // 3. Search radioMixSections directly
        val radioMatch = _radioMixSections.value.firstOrNull { section ->
            section.tracks.any { it.videoId == playingTrack.videoId }
        }
        if (radioMatch != null) {
            val foundMix = MixDetailData(
                title = radioMatch.title,
                subtitle = radioMatch.subtitle,
                thumbnailUrl = radioMatch.thumbnailUrl,
                seedTrack = radioMatch.seedTrack,
                tracks = radioMatch.tracks
            )
            openMixDetail(foundMix)
            return true
        }

        // 4. Search artistMixSections directly
        val artistMatch = _artistMixSections.value.firstOrNull { item ->
            item.tracks.any { it.videoId == playingTrack.videoId }
        }
        if (artistMatch != null) {
            val foundMix = MixDetailData(
                title = "${artistMatch.artistName} Mix",
                subtitle = "NK Müzik • Sanatçı Miksi",
                thumbnailUrl = artistMatch.thumbnailUrl,
                seedTrack = artistMatch.seedTrack,
                tracks = artistMatch.tracks
            )
            openMixDetail(foundMix)
            return true
        }

        return false
    }

    fun playMixQueue(mix: MixDetailData, startIndex: Int = 0) {
        activeMixData = mix
        viewModelScope.launch {
            try {
                themePreferences.saveLastActiveMixData(encodeMixDetailData(mix))
            } catch (_: Exception) {}
        }
        playStreamQueue(mix.tracks, startIndex, isFromMix = true, openFullPlayer = false)
    }

    fun playMixTrackAndOpenFullPlayer(tracks: List<OnlineSearchResultDto>, index: Int) {
        playStreamQueue(tracks, index, isFromMix = true, openFullPlayer = true)
    }

    fun playMixShuffledAndOpenFullPlayer(tracks: List<OnlineSearchResultDto>) {
        if (tracks.isEmpty()) return
        val shuffled = tracks.shuffled()
        playStreamQueue(shuffled, 0, isFromMix = true, openFullPlayer = true)
    }

    private val _isLoadingProHomeContent = MutableStateFlow(false)
    val isLoadingProHomeContent: StateFlow<Boolean> = _isLoadingProHomeContent.asStateFlow()

    private fun encodeDto(dto: OnlineSearchResultDto?): String {
        if (dto == null) return ""
        return "${dto.videoId}___PROP___${dto.title}___PROP___${dto.uploaderName}___PROP___${dto.durationString}___PROP___${dto.thumbnailUrl}___PROP___${dto.url}"
    }

    private fun decodeDto(str: String): OnlineSearchResultDto? {
        if (str.isBlank()) return null
        val parts = str.split("___PROP___")
        if (parts.size >= 6) {
            return OnlineSearchResultDto(
                videoId = parts[0],
                title = parts[1],
                uploaderName = parts[2],
                durationString = parts[3],
                thumbnailUrl = parts[4],
                url = parts[5]
            )
        }
        return null
    }

    private fun encodeYouTubeMixSections(sections: List<YouTubeMixSection>): String {
        return sections.joinToString("###SECTION###") { sec ->
            val seedStr = encodeDto(sec.seedTrack)
            val tracksStr = sec.tracks.joinToString(":::TRACK:::") { encodeDto(it) }
            "${sec.id}===FIELD===${sec.title}===FIELD===${sec.subtitle}===FIELD===${sec.thumbnailUrl}===FIELD===$seedStr===FIELD===$tracksStr"
        }
    }

    private fun decodeYouTubeMixSections(raw: String): List<YouTubeMixSection> {
        if (raw.isBlank()) return emptyList()
        return raw.split("###SECTION###").mapNotNull { secStr ->
            val parts = secStr.split("===FIELD===")
            if (parts.size >= 6) {
                val id = parts[0]
                val title = parts[1]
                val subtitle = parts[2]
                val thumbnailUrl = parts[3]
                val seedTrack = decodeDto(parts[4])
                val tracksRaw = parts[5]
                val tracks = if (tracksRaw.isBlank()) emptyList() else {
                    tracksRaw.split(":::TRACK:::").mapNotNull { decodeDto(it) }
                }
                YouTubeMixSection(
                    id = id,
                    title = title,
                    subtitle = subtitle,
                    thumbnailUrl = thumbnailUrl,
                    seedTrack = seedTrack,
                    tracks = tracks
                )
            } else null
        }
    }

    private fun encodeArtistMixItems(items: List<ArtistMixItem>): String {
        return items.joinToString("###ARTISTMIX###") { item ->
            val seedStr = encodeDto(item.seedTrack)
            val tracksStr = item.tracks.joinToString(":::TRACK:::") { encodeDto(it) }
            "${item.id}===FIELD===${item.artistName}===FIELD===${item.title}===FIELD===${item.thumbnailUrl}===FIELD===$seedStr===FIELD===$tracksStr"
        }
    }

    private fun decodeArtistMixItems(raw: String): List<ArtistMixItem> {
        if (raw.isBlank()) return emptyList()
        return raw.split("###ARTISTMIX###").mapNotNull { itemStr ->
            val parts = itemStr.split("===FIELD===")
            if (parts.size >= 6) {
                val id = parts[0]
                val artistName = parts[1]
                val title = parts[2]
                val thumbnailUrl = parts[3]
                val seedTrack = decodeDto(parts[4]) ?: OnlineSearchResultDto(videoId = "", title = "", uploaderName = "", durationString = "", thumbnailUrl = "", url = "")
                val tracksRaw = parts[5]
                val tracks = if (tracksRaw.isBlank()) emptyList() else {
                    tracksRaw.split(":::TRACK:::").mapNotNull { decodeDto(it) }
                }
                ArtistMixItem(
                    id = id,
                    artistName = artistName,
                    title = title,
                    thumbnailUrl = thumbnailUrl,
                    seedTrack = seedTrack,
                    tracks = tracks
                )
            } else null
        }
    }

    private fun encodeMoodSectionsMap(map: Map<String, List<YouTubeMixSection>>): String {
        return map.entries.joinToString("###MOODGROUP###") { (mood, sections) ->
            val encodedSections = encodeYouTubeMixSections(sections)
            "$mood===MOODKEY===$encodedSections"
        }
    }

    private fun decodeMoodSectionsMap(raw: String): Map<String, List<YouTubeMixSection>> {
        if (raw.isBlank()) return emptyMap()
        val result = mutableMapOf<String, List<YouTubeMixSection>>()
        raw.split("###MOODGROUP###").forEach { entryStr ->
            val parts = entryStr.split("===MOODKEY===")
            if (parts.size >= 2) {
                val mood = parts[0]
                val sections = decodeYouTubeMixSections(parts[1])
                if (mood.isNotBlank() && sections.isNotEmpty()) {
                    result[mood] = sections
                }
            }
        }
        return result
    }

    private fun buildRadioTrackList(seedArtist: String, results: List<OnlineSearchResultDto>): List<OnlineSearchResultDto> {
        if (results.isEmpty()) return emptyList()
        val cleanSeed = seedArtist.trim().lowercase(Locale.ROOT)

        val (seedArtistTracks, otherTracks) = results.partition { track ->
            val uploader = track.uploaderName.trim().lowercase(Locale.ROOT)
            uploader.contains(cleanSeed) || cleanSeed.contains(uploader)
        }

        if (seedArtistTracks.isEmpty() || otherTracks.isEmpty()) {
            return results.distinctBy { it.videoId }.take(20)
        }

        val radioList = mutableListOf<OnlineSearchResultDto>()
        val seedIterator = seedArtistTracks.iterator()
        val otherIterator = otherTracks.iterator()

        while (seedIterator.hasNext() || otherIterator.hasNext()) {
            if (seedIterator.hasNext()) {
                radioList.add(seedIterator.next())
            }
            if (otherIterator.hasNext()) {
                radioList.add(otherIterator.next())
            }
            if (otherIterator.hasNext()) {
                radioList.add(otherIterator.next())
            }
        }

        return radioList.distinctBy { it.videoId }.take(20)
    }

    fun loadProHomeContent(seedTrack: OnlineSearchResultDto? = null, forceRefresh: Boolean = false) {
        viewModelScope.launch {
            try {
                if (!themePreferences.isFirstLaunchModeSelected.first()) {
                    _isLoadingProHomeContent.value = false
                    return@launch
                }

                val isOnlineHomeEnabled = themePreferences.isOnlineHomeLayoutEnabled.first()
                if (!isOnlineHomeEnabled) {
                    _seedMixSections.value = emptyList()
                    _radioMixSections.value = emptyList()
                    _artistMixSections.value = emptyList()
                    _greatestHitsSections.value = emptyList()
                    _isLoadingProHomeContent.value = false
                    return@launch
                }

                val refreshInterval = themePreferences.homeRefreshInterval.first()
                val cachedTimestamp = themePreferences.homeCacheTimestamp.first()
                val cachedData = themePreferences.cachedHomeData.first()

                val elapsed = System.currentTimeMillis() - cachedTimestamp
                val isExpired = when (refreshInterval) {
                    com.nkapps.nkmuzik.data.preferences.HomeRefreshInterval.MANUAL -> cachedData.seedRaw.isBlank() && cachedData.radioRaw.isBlank() && cachedData.greatestHitsRaw.isBlank()
                    else -> elapsed >= refreshInterval.intervalMillis || (cachedData.seedRaw.isBlank() && cachedData.radioRaw.isBlank() && cachedData.greatestHitsRaw.isBlank())
                }

                if (!forceRefresh && !isExpired && (cachedData.seedRaw.isNotBlank() || cachedData.radioRaw.isNotBlank() || cachedData.artistRaw.isNotBlank() || cachedData.greatestHitsRaw.isNotBlank())) {
                    if (_seedMixSections.value.isEmpty() && cachedData.seedRaw.isNotBlank()) {
                        _seedMixSections.value = decodeYouTubeMixSections(cachedData.seedRaw)
                    }
                    if (_radioMixSections.value.isEmpty() && cachedData.radioRaw.isNotBlank()) {
                        _radioMixSections.value = decodeYouTubeMixSections(cachedData.radioRaw)
                    }
                    if (_artistMixSections.value.isEmpty() && cachedData.artistRaw.isNotBlank()) {
                        _artistMixSections.value = decodeArtistMixItems(cachedData.artistRaw)
                    }
                    if (_greatestHitsSections.value.isEmpty() && cachedData.greatestHitsRaw.isNotBlank()) {
                        _greatestHitsSections.value = decodeYouTubeMixSections(cachedData.greatestHitsRaw)
                    }
                    if (_seedMixSections.value.isNotEmpty() || _radioMixSections.value.isNotEmpty() || _artistMixSections.value.isNotEmpty() || _greatestHitsSections.value.isNotEmpty()) {
                        return@launch
                    }
                }

                _isLoadingProHomeContent.value = true

                // Always start loading Greatest Hits in parallel
                launch { loadGreatestHitsContent(forceRefresh) }

                // Read preferred artists & genres from onboarding preferences
                val prefArtists = themePreferences.preferredArtists.first()
                val prefGenres = themePreferences.preferredGenres.first()

                // 1. Collect top/recent candidate tracks/artists for Sana Özel Şarkı Mix'leri
                val candidates = mutableListOf<OnlineSearchResultDto>()
                if (seedTrack != null) {
                    candidates.add(seedTrack)
                }

                val topOnlineCandidates = (recentTracks.value + favorites.value)
                    .distinctBy { it.videoId }
                    .map { it to getPlayCount(it.videoId) }
                    .sortedByDescending { it.second }
                    .map { it.first }

                candidates.addAll(topOnlineCandidates)

                val topLocalTracks = _localTracks.value
                    .map { it to getPlayCount(it.id.toString()) }
                    .sortedByDescending { it.second }
                    .map { it.first }

                topLocalTracks.forEach { local ->
                    val dto = OnlineSearchResultDto(
                        videoId = local.id.toString(),
                        title = local.title,
                        uploaderName = local.artist,
                        durationString = local.duration,
                        thumbnailUrl = local.artworkUri ?: "",
                        url = local.uri
                    )
                    candidates.add(dto)
                }

                // Map preferred artists from onboarding with fair equal distribution
                val resolvedPrefArtists = prefArtists.mapNotNull { artistId ->
                    val foundSample = com.nkapps.nkmuzik.ui.home.components.sampleArtists.find { it.id == artistId }
                    foundSample?.name ?: artistId.removePrefix("a_").removePrefix("online_").replace('_', ' ').takeIf { it.isNotBlank() }
                }.distinct()

                val historyArtists = (recentTracks.value + favorites.value)
                    .map { it.uploaderName.trim() }
                    .filter { it.isNotBlank() && !it.contains("VEVO", ignoreCase = true) && !it.contains("Bilinmeyen", ignoreCase = true) }
                    .distinct()

                // Fair interleaved artist pool ensuring equal representation for all onboarding choices
                val fairArtistList = (resolvedPrefArtists + historyArtists).distinct()

                // Map preferred artists into seed candidates (without dummy track titles)
                resolvedPrefArtists.forEach { artistName ->
                    candidates.add(
                        OnlineSearchResultDto(
                            videoId = "pref_${artistName.toNormalizedSearchQuery()}",
                            title = "$artistName Hitleri",
                            uploaderName = artistName,
                            durationString = "3:30",
                            thumbnailUrl = "",
                            url = "https://www.youtube.com/watch?v=1"
                        )
                    )
                }

                // Map preferred genres from onboarding into seed candidates
                val genreQueryMap = mapOf(
                    "g_turku" to ("Musa Eroğlu" to "Mihriban"),
                    "g_sanat" to ("Zeki Müren" to "Ah Bu Şarkıların Gözü Kör Olsun"),
                    "g_pop" to ("Tarkan" to "Yolla"),
                    "g_rock" to ("Duman" to "Seni Kendime Sakladım"),
                    "g_rap" to ("Ezhel" to "Geceler"),
                    "g_arabesk" to ("Müslüm Gürses" to "Seni Yazdım"),
                    "g_akustik" to ("Ahmet Kaya" to "Kum Gibi"),
                    "g_indie" to ("Yüzyüzeyken Konuşuruz" to "Dinle Beni Bi"),
                    "g_yoresel" to ("Volkan Konak" to "Mimosa"),
                    "g_elektronik" to ("Daft Punk" to "Get Lucky"),
                    "g_90lar" to ("Sezen Aksu" to "Sen Ağlama")
                )

                prefGenres.forEach { genreId ->
                    val pair = genreQueryMap[genreId]
                    if (pair != null) {
                        candidates.add(
                            OnlineSearchResultDto(
                                videoId = "pref_genre_$genreId",
                                title = pair.second,
                                uploaderName = pair.first,
                                durationString = "3:30",
                                thumbnailUrl = "",
                                url = "https://www.youtube.com/watch?v=1"
                            )
                        )
                    }
                }

                val combinedSeeds = candidates.distinctBy {
                    val cleanArtist = it.uploaderName.ifBlank { "" }.replace("VEVO", "", ignoreCase = true).trim()
                    if (cleanArtist.isNotBlank() && !cleanArtist.contains("Bilinmeyen", ignoreCase = true)) cleanArtist else it.title.trim()
                }.take(10)

                kotlinx.coroutines.coroutineScope {
                    val seedJob = async {
                        val newSeedSections = mutableListOf<YouTubeMixSection>()
                        for ((idx, seed) in combinedSeeds.withIndex()) {
                            val cleanArtist = seed.uploaderName.ifBlank { "" }.replace("VEVO", "", ignoreCase = true).trim()
                            val cleanTitle = seed.title.trim()

                            val mixTitle = if (cleanArtist.isNotBlank() && !cleanArtist.contains("Bilinmeyen", ignoreCase = true)) {
                                if (cleanTitle.endsWith("Mix") || cleanTitle.endsWith("Hitleri")) {
                                    "$cleanArtist Mix"
                                } else {
                                    "$cleanArtist - $cleanTitle"
                                }
                            } else {
                                cleanTitle
                            }

                            val mixSubtitle = "Şarkıya Özel Mix"
                            val mixQuery = if (cleanArtist.isNotBlank()) "$cleanArtist şarkıları" else "$cleanTitle official audio"

                            try {
                                val results = searchRepository.searchOnline(mixQuery).first()
                                if (results.isNotEmpty()) {
                                    // Derleme videolarını temizleyip gerçek tekil şarkı isimlerini süzme
                                    val sanitizedTracks = results
                                        .filter { it.videoId.isNotBlank() }
                                        .filterNot { tr ->
                                            val t = tr.title.lowercase(java.util.Locale.ROOT)
                                            t.contains("full album") || t.contains("non stop mix") || t.contains("tüm şarkıları") || t.endsWith(" mix")
                                        }
                                        .map { tr ->
                                            val cleanT = sanitizeIndividualTrackTitle(tr.title, cleanArtist)
                                            tr.copy(title = cleanT)
                                        }
                                        .distinctBy { it.videoId }

                                    val finalTracks = if (sanitizedTracks.isNotEmpty()) sanitizedTracks else results

                                    if (finalTracks.isNotEmpty()) {
                                        val firstRealTrack = finalTracks.first()
                                        newSeedSections.add(
                                            YouTubeMixSection(
                                                id = "seed_mix_${idx}_${firstRealTrack.videoId}",
                                                title = mixTitle,
                                                subtitle = mixSubtitle,
                                                thumbnailUrl = firstRealTrack.thumbnailUrl,
                                                seedTrack = firstRealTrack,
                                                tracks = finalTracks.take(20)
                                            )
                                        )
                                    }
                                }
                            } catch (_: Exception) {}
                        }
                        newSeedSections
                    }

                    val radioJob = async {
                        val targetRadioArtists = fairArtistList.take(10)
                        val newRadioSections = mutableListOf<YouTubeMixSection>()

                        for ((idx, artist) in targetRadioArtists.withIndex()) {
                            try {
                                val query = "$artist radio mix"
                                val results = searchRepository.searchOnline(query).first()
                                if (results.isNotEmpty()) {
                                    val radioTitle = "$artist Radyosu ve Benzerleri"
                                    val radioSubtitle = "$artist & Benzer Tarzlar"
                                    val radioTracks = buildRadioTrackList(artist, results)
                                    val seed = radioTracks.firstOrNull() ?: results.first()
                                    newRadioSections.add(
                                        YouTubeMixSection(
                                            id = "radio_mix_${idx}_$artist",
                                            title = radioTitle,
                                            subtitle = radioSubtitle,
                                            thumbnailUrl = seed.thumbnailUrl,
                                            seedTrack = seed,
                                            tracks = radioTracks.take(20)
                                        )
                                    )
                                }
                            } catch (_: Exception) {}
                        }
                        newRadioSections
                    }

                    val artistJob = async {
                        val targetBannerArtists = fairArtistList.take(10)
                        val newArtistMixes = mutableListOf<ArtistMixItem>()

                        for (artist in targetBannerArtists) {
                            try {
                                val query = "$artist mix"
                                val results = searchRepository.searchOnline(query).first()
                                if (results.isNotEmpty()) {
                                    val seed = results.first()
                                    newArtistMixes.add(
                                        ArtistMixItem(
                                            id = "artist_mix_$artist",
                                            artistName = artist,
                                            title = "$artist Mix'i",
                                            thumbnailUrl = seed.thumbnailUrl,
                                            seedTrack = seed,
                                            tracks = results.take(20)
                                        )
                                    )
                                }
                            } catch (_: Exception) {}
                        }
                        newArtistMixes
                    }

                    val newSeedSections = seedJob.await()
                    val newRadioSections = radioJob.await()
                    val newArtistMixes = artistJob.await()

                    _seedMixSections.value = newSeedSections
                    _radioMixSections.value = newRadioSections
                    _artistMixSections.value = newArtistMixes

                    // Save to Cache
                    val encodedSeed = encodeYouTubeMixSections(newSeedSections)
                    val encodedRadio = encodeYouTubeMixSections(newRadioSections)
                    val encodedArtist = encodeArtistMixItems(newArtistMixes)
                    val encodedHits = encodeYouTubeMixSections(_greatestHitsSections.value)
                    themePreferences.saveHomeContentCache(encodedSeed, encodedRadio, encodedArtist, encodedHits)
                }

            } catch (_: Exception) {
            } finally {
                _isLoadingProHomeContent.value = false
            }
        }
    }

    fun loadGreatestHitsContent(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            if (!themePreferences.isFirstLaunchModeSelected.first()) return@launch
            if (!forceRefresh && _greatestHitsSections.value.isNotEmpty()) return@launch

            data class HitCollectionConfig(
                val id: String,
                val title: String,
                val playlistId: String,
                val fallbackQuery: String
            )

            val hitCollectionsConfig = listOf(
                HitCollectionConfig("anadolu_rock", "Anadolu Rock Klasikleri", "RDCLAK5uy_kX86Imsl2aKkOa_fQ84u3d8k0xL9Q", "Anadolu Rock Klasikleri YouTube Music"),
                HitCollectionConfig("turkce_2010lar", "Türkçe 2010'lar", "RDCLAK5uy_n6S_U_z5Q6X_Y5a7GgK", "Türkçe 2010'lar YouTube Music"),
                HitCollectionConfig("dunden_bugune_pop", "Dünden Bugüne Türkçe Pop", "RDCLAK5uy_kZ1Oa_G8X_Y5a7GgK", "Dünden Bugüne Türkçe Pop YouTube Music"),
                HitCollectionConfig("90lar_pop", "90'lar Türkçe Pop Klasikleri", "RDCLAK5uy_m2a_H1Y5a7GgK", "90'lar Türkçe Pop YouTube Music"),
                HitCollectionConfig("yabanci_hitler", "Tüm Zamanların Yabancı Hitleri", "RDCLAK5uy_I2Z5a7GgK", "Greatest Hits of All Time YouTube Music")
            )

            val newSections = mutableListOf<YouTubeMixSection>()

            for (config in hitCollectionsConfig) {
                try {
                    // Extract 1:1 official YouTube Music Playlist
                    var results = searchRepository.searchAndFetchOfficialPlaylist(config.title)

                    if (results.isEmpty()) {
                        results = searchRepository.searchOnline(config.fallbackQuery).first()
                    }

                    if (results.isNotEmpty()) {
                        val uniqueTracks = results.filter { it.videoId.isNotBlank() }.distinctBy { it.videoId }
                        if (uniqueTracks.isNotEmpty()) {
                            val firstTrack = uniqueTracks.first()
                            newSections.add(
                                YouTubeMixSection(
                                    id = "greatest_hit_${config.id}",
                                    title = config.title,
                                    subtitle = "YouTube Music • ${uniqueTracks.size} şarkı",
                                    thumbnailUrl = firstTrack.thumbnailUrl,
                                    seedTrack = firstTrack,
                                    tracks = uniqueTracks.take(20)
                                )
                            )
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.e("GreatestHits", "Failed to load ${config.title}: ${e.message}")
                }
            }

            if (newSections.isNotEmpty()) {
                _greatestHitsSections.value = newSections
                val encodedSeed = encodeYouTubeMixSections(_seedMixSections.value)
                val encodedRadio = encodeYouTubeMixSections(_radioMixSections.value)
                val encodedArtist = encodeArtistMixItems(_artistMixSections.value)
                val encodedHits = encodeYouTubeMixSections(newSections)
                themePreferences.saveHomeContentCache(encodedSeed, encodedRadio, encodedArtist, encodedHits)
            }
        }
    }

    private val _categoryDetailData = MutableStateFlow<CategoryDetailData?>(null)
    val categoryDetailData: StateFlow<CategoryDetailData?> = _categoryDetailData.asStateFlow()

    private val _isLoadingCategoryDetail = MutableStateFlow(false)
    val isLoadingCategoryDetail: StateFlow<Boolean> = _isLoadingCategoryDetail.asStateFlow()

    fun loadCategoryDetail(categoryName: String, forceRefresh: Boolean = false) {
        if (!forceRefresh && _categoryDetailData.value?.categoryName == categoryName && _categoryDetailData.value?.songs?.isNotEmpty() == true) {
            return
        }

        _categoryDetailData.value = null
        _artistHeroCardData.value = null

        _isLoadingCategoryDetail.value = true
        viewModelScope.launch {
            try {
                val cleanCategory = categoryName

                val parsed = com.nkapps.nkmuzik.utils.MediaTitleParser.parse(categoryName, "")
                val targetArtist = if (parsed.artist.isNotBlank() && parsed.artist != "Sanatçı") parsed.artist else categoryName
                launch {
                    try {
                        _artistHeroCardData.value = innerTubeRepository.fetchDeezerArtistHeroCard(targetArtist)
                    } catch (_: Exception) {}
                }

                val (songQuery, playlistQuery, fallbackSongQuery, albumCategory) = arrayOf(
                    "$categoryName official audio",
                    categoryName,
                    "$categoryName şarkıları",
                    categoryName
                )

                val playlistDeferred = async {
                    kotlinx.coroutines.withTimeoutOrNull(5000L) {
                        runCatching { searchRepository.searchAndFetchOfficialPlaylist(playlistQuery) }.getOrDefault(emptyList())
                    } ?: emptyList()
                }
                val searchDeferred = async {
                    kotlinx.coroutines.withTimeoutOrNull(5000L) {
                        runCatching { searchRepository.searchOnline(songQuery).first() }.getOrDefault(emptyList())
                    } ?: emptyList()
                }
                val albumsDeferred = async {
                    kotlinx.coroutines.withTimeoutOrNull(5000L) {
                        runCatching { innerTubeRepository.fetchOfficialAlbumsViaInnerTube(albumCategory) }.getOrDefault(emptyList())
                    } ?: emptyList()
                }

                val officialPlaylistTracks = playlistDeferred.await()
                var searchTracks = searchDeferred.await()
                if (searchTracks.isEmpty()) {
                    searchTracks = kotlinx.coroutines.withTimeoutOrNull(4000L) {
                        runCatching { searchRepository.searchOnline(fallbackSongQuery).first() }.getOrDefault(emptyList())
                    } ?: emptyList()
                }
                val officialAlbums = albumsDeferred.await()

                val featuredSections = mutableListOf<YouTubeMixSection>()
                if (officialPlaylistTracks.isNotEmpty()) {
                    val uniquePlaylistTracks = officialPlaylistTracks.filter { it.videoId.isNotBlank() }.distinctBy { it.videoId }
                    if (uniquePlaylistTracks.isNotEmpty()) {
                        featuredSections.add(
                            YouTubeMixSection(
                                id = "cat_playlist_1",
                                title = "$categoryName - Seçme Listeler",
                                subtitle = "YouTube Music • ${uniquePlaylistTracks.size} şarkı",
                                thumbnailUrl = uniquePlaylistTracks.first().thumbnailUrl,
                                seedTrack = uniquePlaylistTracks.first(),
                                tracks = uniquePlaylistTracks.take(30)
                            )
                        )
                    }
                }

                val combinedCandidates = mutableListOf<OnlineSearchResultDto>()
                if (officialPlaylistTracks.isNotEmpty()) {
                    combinedCandidates.addAll(officialPlaylistTracks)
                }
                if (searchTracks.isNotEmpty()) {
                    combinedCandidates.addAll(searchTracks)
                }

                val uniqueSongs = combinedCandidates.filter { it.videoId.isNotBlank() }.distinctBy { it.videoId }

                // Ensure artist diversity so no single artist/channel dominates the list
                val diverseSongs = mutableListOf<OnlineSearchResultDto>()
                val artistCountMap = mutableMapOf<String, Int>()

                for (track in uniqueSongs) {
                    val artistKey = track.uploaderName.lowercase().trim()
                    if (artistKey.isBlank() || artistKey == "youtube" || artistKey == "various artists") {
                        diverseSongs.add(track)
                    } else {
                        val count = artistCountMap.getOrDefault(artistKey, 0)
                        if (count < 2) {
                            diverseSongs.add(track)
                            artistCountMap[artistKey] = count + 1
                        }
                    }
                }

                val finalSongs = if (diverseSongs.size >= 12) diverseSongs else uniqueSongs

                _categoryDetailData.value = CategoryDetailData(
                    categoryName = categoryName,
                    songs = finalSongs.take(24),
                    featuredPlaylists = featuredSections,
                    officialAlbums = officialAlbums
                )
            } catch (e: Exception) {
                android.util.Log.e("SearchViewModel", "loadCategoryDetail failed for $categoryName: ${e.message}")
            } finally {
                _isLoadingCategoryDetail.value = false
            }
        }
    }

    private val _isVideoMode = MutableStateFlow(false)
    val isVideoMode: StateFlow<Boolean> = kotlinx.coroutines.flow.combine(_isVideoMode, usageMode) { videoMode, usage ->
        if (usage == com.nkapps.nkmuzik.data.preferences.AppUsageMode.KOLAY) false else videoMode
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    private var isVideoModeManuallySet = false

    private val _selectedMood = MutableStateFlow("Tümü")
    val selectedMood: StateFlow<String> = _selectedMood.asStateFlow()

    private val _moodMap = MutableStateFlow<Map<String, List<YouTubeMixSection>>>(emptyMap())

    private val _moodContentSections = MutableStateFlow<List<YouTubeMixSection>>(emptyList())
    val moodContentSections: StateFlow<List<YouTubeMixSection>> = _moodContentSections.asStateFlow()

    private val _moodAlbums = MutableStateFlow<List<YouTubeMixSection>>(emptyList())
    val moodAlbums: StateFlow<List<YouTubeMixSection>> = _moodAlbums.asStateFlow()

    private val _isLoadingMoodContent = MutableStateFlow(false)
    val isLoadingMoodContent: StateFlow<Boolean> = _isLoadingMoodContent.asStateFlow()

    private fun saveAllHomeSectionsToDisk() {
        viewModelScope.launch {
            val encodedSeed = encodeYouTubeMixSections(_seedMixSections.value)
            val encodedRadio = encodeYouTubeMixSections(_radioMixSections.value)
            val encodedArtist = encodeArtistMixItems(_artistMixSections.value)
            val encodedHits = encodeYouTubeMixSections(_greatestHitsSections.value)
            val encodedMoods = encodeMoodSectionsMap(_moodMap.value)
            themePreferences.saveHomeContentCache(encodedSeed, encodedRadio, encodedArtist, encodedHits, encodedMoods)
        }
    }

    fun selectMood(mood: String) {
        _selectedMood.value = mood

        if (mood == "Tümü") {
            _moodContentSections.value = emptyList()
            _moodAlbums.value = emptyList()
            return
        }

        // Fast 0 ms instant check from RAM/Disk Cache
        val cachedForMood = _moodMap.value[mood]
        if (!cachedForMood.isNullOrEmpty()) {
            _moodContentSections.value = cachedForMood
        }

        viewModelScope.launch {
            _isLoadingMoodContent.value = true
            try {
                val albumsDeferred = async { innerTubeRepository.fetchOfficialAlbumsViaInnerTube(mood) }

                val queries = when (mood) {
                    "Enerjik" -> listOf(
                        "Enerjik Türkçe Pop Hitleri",
                        "Enerjik Hareketli Şarkılar YouTube Music",
                        "Spor ve Antrenman Enerji Müzikleri"
                    )
                    "Keyifli" -> listOf(
                        "Keyifli Türkçe Şarkılar YouTube Music",
                        "Neşeli Pozitif Pop Şarkılar",
                        "Yol Yolculuk Keyifli Müzikler"
                    )
                    "Rahatlama" -> listOf(
                        "Dinlendirici Rahatlatıcı Türkçe Şarkılar",
                        "Sakinleştiren Akustik Müzikler",
                        "Lofi Chill Rahatlama Müzikleri"
                    )
                    "Parti" -> listOf(
                        "Parti Dans Şarkıları Türkçe Hit",
                        "Türkçe Remix Dans Hitleri",
                        "Gece Partisi Yabancı Pop Hitleri"
                    )
                    "Hüzünlü" -> listOf(
                        "Hüzünlü Duygusal Türkçe Şarkılar",
                        "Gece Dinlenecek Aşk ve Ayrılık Şarkıları",
                        "Dramatik Yavaş Akustik Müzikler"
                    )
                    "Antrenman" -> listOf(
                        "Antrenman Fitness Motivation Music",
                        "Girişimci ve Spor Rap Rock Hitleri",
                        "Yüksek Tempolu Antrenman Şarkıları"
                    )
                    else -> listOf("$mood Şarkılar YouTube Music")
                }

                val sections = mutableListOf<YouTubeMixSection>()
                for ((idx, q) in queries.withIndex()) {
                    val results = searchRepository.searchAndFetchOfficialPlaylist(q)
                    if (results.isNotEmpty()) {
                        val unique = results.filter { it.videoId.isNotBlank() }.distinctBy { it.videoId }
                        if (unique.isNotEmpty()) {
                            sections.add(
                                YouTubeMixSection(
                                    id = "mood_${mood}_$idx",
                                    title = "$mood Listesi #${idx + 1}",
                                    subtitle = "YouTube Music • ${unique.size} şarkı",
                                    thumbnailUrl = unique.first().thumbnailUrl,
                                    seedTrack = unique.first(),
                                    tracks = unique.take(20)
                                )
                            )
                        }
                    }
                }

                val fetchedAlbums = albumsDeferred.await()
                _moodAlbums.value = fetchedAlbums

                if (sections.isNotEmpty()) {
                    val updatedMap = _moodMap.value.toMutableMap()
                    updatedMap[mood] = sections
                    _moodMap.value = updatedMap
                    _moodContentSections.value = sections
                    saveAllHomeSectionsToDisk()
                }
            } catch (e: Exception) {
                android.util.Log.e("SearchViewModel", "selectMood failed: ${e.message}")
            } finally {
                _isLoadingMoodContent.value = false
            }
        }
    }

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    fun toggleVideoMode(track: OnlineSearchResultDto, isVideo: Boolean, isManual: Boolean = true) {
        if (usageMode.value == com.nkapps.nkmuzik.data.preferences.AppUsageMode.KOLAY) {
            _isVideoMode.value = false
            return
        }
        if (isManual) {
            isVideoModeManuallySet = true
        }
        _isVideoMode.value = isVideo

        viewModelScope.launch {
            val videoId = track.videoId
            if (videoId.isBlank()) return@launch

            val streamRes = searchRepository.getAudioStreamUrl(videoId)
            val info = streamRes.getOrNull() ?: return@launch

            val qualities = info.availableVideoQualities
            _availableQualities.value = qualities

            val category = _videoQualityCategory.value
            val chosenQuality = when (category) {
                "Yüksek Görüntü Kalitesi" -> qualities.find { it.resolution.contains("1080") } ?: qualities.find { it.resolution.contains("720") } ?: qualities.firstOrNull()
                "Gelişmiş" -> {
                    qualities.find { it.resolution == _selectedResolution.value }
                        ?: qualities.filter { q -> (q.resolution.filter { c -> c.isDigit() }.toIntOrNull() ?: 9999) <= 360 }.maxByOrNull { q -> q.resolution.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 }
                        ?: qualities.firstOrNull()
                }
                else -> {
                    qualities.filter { q ->
                        val h = q.resolution.filter { char -> char.isDigit() }.toIntOrNull() ?: 9999
                        h <= 360
                    }.maxByOrNull { q ->
                        q.resolution.filter { char -> char.isDigit() }.toIntOrNull() ?: 0
                    } ?: qualities.find { it.resolution.contains("360") || it.resolution.contains("240") || it.resolution.contains("144") }
                      ?: qualities.lastOrNull()
                }
            }

            if (chosenQuality != null) {
                _selectedResolution.value = chosenQuality.resolution
            }

            val rawVideoUrl = chosenQuality?.url ?: info.videoUrl
            val urlToPlay = if (isVideo && rawVideoUrl.isNotBlank()) {
                if (info.audioUrl.isNotBlank() && !rawVideoUrl.contains("nk_audio_url")) {
                    Uri.parse(rawVideoUrl).buildUpon().appendQueryParameter("nk_audio_url", info.audioUrl).toString()
                } else {
                    rawVideoUrl
                }
            } else {
                info.audioUrl
            }
            if (urlToPlay.isBlank()) return@launch

            mediaController?.let { controller ->
                val currentIndex = controller.currentMediaItemIndex
                if (currentIndex >= 0 && currentIndex < controller.mediaItemCount) {
                    val currentPos = controller.currentPosition
                    val wasPlaying = controller.isPlaying

                    val updatedMediaItem = buildMediaItemForTrackFast(
                        track.copy(url = urlToPlay),
                        resolvedAudioUrl = urlToPlay
                    )

                    controller.replaceMediaItem(currentIndex, updatedMediaItem)
                    controller.seekTo(currentIndex, currentPos)
                    if (wasPlaying) {
                        controller.play()
                    }
                }
            }
        }
    }

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _videoQualityCategory = MutableStateFlow("Otomatik")
    val videoQualityCategory: StateFlow<String> = _videoQualityCategory.asStateFlow()

    private val _selectedResolution = MutableStateFlow("360p")
    val selectedResolution: StateFlow<String> = _selectedResolution.asStateFlow()

    private val _availableQualities = MutableStateFlow<List<com.nkapps.nkmuzik.data.model.VideoStreamQualityDto>>(emptyList())
    val availableQualities: StateFlow<List<com.nkapps.nkmuzik.data.model.VideoStreamQualityDto>> = _availableQualities.asStateFlow()

    private var customVideoUrl: String? = null

    fun setPlaybackSpeed(speed: Float) {
        _playbackSpeed.value = speed
        mediaController?.setPlaybackSpeed(speed)
    }

    fun selectVideoQualityCategory(category: String, track: OnlineSearchResultDto) {
        _videoQualityCategory.value = category
        viewModelScope.launch {
            val videoId = track.videoId
            if (videoId.isBlank()) return@launch

            val streamRes = searchRepository.getAudioStreamUrl(videoId)
            val info = streamRes.getOrNull() ?: return@launch

            val qualities = info.availableVideoQualities
            _availableQualities.value = qualities

            val chosenQuality = when (category) {
                "Yüksek Görüntü Kalitesi" -> qualities.find { it.resolution.contains("1080") } ?: qualities.find { it.resolution.contains("720") } ?: qualities.firstOrNull()
                "Gelişmiş" -> {
                    qualities.find { it.resolution == _selectedResolution.value }
                        ?: qualities.filter { q -> (q.resolution.filter { c -> c.isDigit() }.toIntOrNull() ?: 9999) <= 360 }.maxByOrNull { q -> q.resolution.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 }
                        ?: qualities.firstOrNull()
                }
                else -> {
                    qualities.filter { q ->
                        val h = q.resolution.filter { char -> char.isDigit() }.toIntOrNull() ?: 9999
                        h <= 360
                    }.maxByOrNull { q ->
                        q.resolution.filter { char -> char.isDigit() }.toIntOrNull() ?: 0
                    } ?: qualities.find { it.resolution.contains("360") || it.resolution.contains("240") || it.resolution.contains("144") }
                      ?: qualities.lastOrNull()
                }
            }

            val rawTargetUrl = chosenQuality?.url ?: info.videoUrl
            val targetUrl = if (info.audioUrl.isNotBlank() && !rawTargetUrl.contains("nk_audio_url")) {
                Uri.parse(rawTargetUrl).buildUpon().appendQueryParameter("nk_audio_url", info.audioUrl).toString()
            } else {
                rawTargetUrl
            }
            customVideoUrl = targetUrl
            if (chosenQuality != null) {
                _selectedResolution.value = chosenQuality.resolution
            }

            if (targetUrl.isNotBlank()) {
                mediaController?.let { controller ->
                    val currentIndex = controller.currentMediaItemIndex
                    if (currentIndex >= 0 && currentIndex < controller.mediaItemCount) {
                        val currentPos = controller.currentPosition
                        val wasPlaying = controller.isPlaying
                        val updatedMediaItem = buildMediaItemForTrackFast(track.copy(url = targetUrl), resolvedAudioUrl = targetUrl)
                        controller.replaceMediaItem(currentIndex, updatedMediaItem)
                        controller.seekTo(currentIndex, currentPos)
                        if (wasPlaying) {
                            controller.play()
                        }
                    }
                }
            }
        }
    }

    fun selectSpecificResolution(quality: com.nkapps.nkmuzik.data.model.VideoStreamQualityDto, track: OnlineSearchResultDto) {
        _videoQualityCategory.value = "Gelişmiş"
        _selectedResolution.value = quality.resolution
        viewModelScope.launch {
            val videoId = track.videoId
            val streamRes = searchRepository.getAudioStreamUrl(videoId)
            val info = streamRes.getOrNull()
            val audioUrl = info?.audioUrl ?: ""
            val rawUrl = quality.url
            val targetUrl = if (audioUrl.isNotBlank() && !rawUrl.contains("nk_audio_url")) {
                Uri.parse(rawUrl).buildUpon().appendQueryParameter("nk_audio_url", audioUrl).toString()
            } else {
                rawUrl
            }
            customVideoUrl = targetUrl

            mediaController?.let { controller ->
                val currentIndex = controller.currentMediaItemIndex
                if (currentIndex >= 0 && currentIndex < controller.mediaItemCount) {
                    val currentPos = controller.currentPosition
                    val wasPlaying = controller.isPlaying
                    val updatedMediaItem = buildMediaItemForTrackFast(track.copy(url = targetUrl), resolvedAudioUrl = targetUrl)
                    controller.replaceMediaItem(currentIndex, updatedMediaItem)
                    controller.seekTo(currentIndex, currentPos)
                    if (wasPlaying) {
                        controller.play()
                    }
                }
            }
        }
    }

    val rememberSearchHistory: StateFlow<Boolean> = themePreferences.rememberSearchHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val searchHistory: StateFlow<List<String>> = themePreferences.searchHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setGridViewMode(isGrid: Boolean) {
        viewModelScope.launch {
            themePreferences.setGridViewMode(isGrid)
        }
    }

    fun setHomeViewMode(mode: Int) {
        viewModelScope.launch {
            themePreferences.setHomeViewMode(mode)
        }
    }

    fun setUsageMode(mode: com.nkapps.nkmuzik.data.preferences.AppUsageMode) {
        viewModelScope.launch {
            themePreferences.setUsageMode(mode)
        }
    }

    fun setRememberSearchHistory(enabled: Boolean) {
        viewModelScope.launch {
            themePreferences.setRememberSearchHistory(enabled)
        }
    }

    fun addSearchHistoryQuery(query: String) {
        if (rememberSearchHistory.value && query.isNotBlank()) {
            viewModelScope.launch {
                themePreferences.addSearchHistoryQuery(query)
            }
        }
    }

    fun removeSearchHistoryQuery(query: String) {
        viewModelScope.launch {
            themePreferences.removeSearchHistoryQuery(query)
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            themePreferences.clearSearchHistory()
        }
    }

    val language: StateFlow<String> = themePreferences.language
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LanguageManager.getInitialLanguage())

    val audioFxState: StateFlow<AudioFxState> = audioFxManager.fxState
    val sleepTimerMode: StateFlow<SleepTimerMode> = sleepTimerController.timerMode
    val sleepTimerFormatted: StateFlow<String?> = sleepTimerController.formattedRemainingTime

    private val _lyricsData = MutableStateFlow(LyricsData())
    val lyricsData: StateFlow<LyricsData> = _lyricsData.asStateFlow()

    private val _isFetchingLyrics = MutableStateFlow(false)
    val isFetchingLyrics: StateFlow<Boolean> = _isFetchingLyrics.asStateFlow()

    private val _onlineQuery = MutableStateFlow("")
    val onlineQuery: StateFlow<String> = _onlineQuery.asStateFlow()

    private val _searchCompletions = MutableStateFlow<List<String>>(emptyList())
    val searchCompletions: StateFlow<List<String>> = _searchCompletions.asStateFlow()

    private val _showSuggestions = MutableStateFlow(false)
    val showSuggestions: StateFlow<Boolean> = _showSuggestions.asStateFlow()

    private val _onlineResults = MutableStateFlow<List<OnlineSearchResultDto>>(emptyList())
    val onlineResults: StateFlow<List<OnlineSearchResultDto>> = _onlineResults.asStateFlow()

    private val _isSearchingOnline = MutableStateFlow(false)
    val isSearchingOnline: StateFlow<Boolean> = _isSearchingOnline.asStateFlow()

    val searchQuery: StateFlow<String> = _onlineQuery.asStateFlow()

    private val _uiState = MutableStateFlow<SearchUiState>(SearchUiState.Idle)
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private val _selectedTrack = MutableStateFlow<OnlineSearchResultDto?>(null)
    val selectedTrack: StateFlow<OnlineSearchResultDto?> = _selectedTrack.asStateFlow()

    private val _currentPlayingTrack = MutableStateFlow<OnlineSearchResultDto?>(null)
    val currentPlayingTrack: StateFlow<OnlineSearchResultDto?> = _currentPlayingTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _deleteIntentSender = MutableStateFlow<IntentSenderRequest?>(null)
    val deleteIntentSender: StateFlow<IntentSenderRequest?> = _deleteIntentSender.asStateFlow()

    fun clearDeleteIntentSender() {
        _deleteIntentSender.value = null
    }

    private val _editIntentSender = MutableStateFlow<IntentSenderRequest?>(null)
    val editIntentSender: StateFlow<IntentSenderRequest?> = _editIntentSender.asStateFlow()

    fun clearEditIntentSender() {
        _editIntentSender.value = null
    }

    data class PendingEditTrackData(
        val track: LocalTrack,
        val newTitle: String,
        val newArtist: String,
        val newAlbum: String,
        val newArtworkUri: Uri?,
        val onComplete: (() -> Unit)?
    )

    private var pendingEditTrackData: PendingEditTrackData? = null

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()

    private val _isShuffleEnabled = MutableStateFlow(false)
    val isShuffleEnabled: StateFlow<Boolean> = _isShuffleEnabled.asStateFlow()

    private val _repeatMode = MutableStateFlow(Player.REPEAT_MODE_OFF)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

    private val _queueItems = MutableStateFlow<List<OnlineSearchResultDto>>(emptyList())
    val queueItems: StateFlow<List<OnlineSearchResultDto>> = _queueItems.asStateFlow()

    private val _currentQueueIndex = MutableStateFlow(0)
    val currentQueueIndex: StateFlow<Int> = _currentQueueIndex.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val favorites: StateFlow<List<OnlineSearchResultDto>> = playlistRepository.getFavoriteTracks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentTracks: StateFlow<List<OnlineSearchResultDto>> = themePreferences.recentOnlineTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playCounts: StateFlow<Map<String, Int>> = themePreferences.playCounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _selectedTrackIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedTrackIds: StateFlow<Set<Long>> = _selectedTrackIds.asStateFlow()

    private val _selectedFavoriteVideoIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedFavoriteVideoIds: StateFlow<Set<String>> = _selectedFavoriteVideoIds.asStateFlow()

    val dbPlaylists: StateFlow<List<PlaylistEntity>> = playlistRepository.getAllPlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    private var mediaController: MediaController? = null
    private val controllerFuture: ListenableFuture<MediaController>
    private var queueInsertionCounter = 0

    fun updateQueueFromController() {
        val controller = mediaController ?: return
        val count = controller.mediaItemCount
        val items = mutableListOf<OnlineSearchResultDto>()
        for (i in 0 until count) {
            val item = controller.getMediaItemAt(i)
            val meta = item.mediaMetadata
            val videoId = item.mediaId
            val rawTitle = meta.title?.toString()
            val rawArtist = meta.artist?.toString()
            val parsed = MediaTitleParser.parse(rawTitle, rawArtist)
            val title = parsed.title
            val artist = parsed.artist
            val rawArt = meta.artworkUri?.toString()
            val resolvedArt = ArtworkUtils.getArtworkModel(context, rawArt, title, videoId)?.data?.toString()
                ?: if (videoId.isNotBlank()) ArtworkUtils.getDirectOnlineThumbnailUrl(videoId) else ""

            val dto = OnlineSearchResultDto(
                videoId = videoId,
                title = title,
                uploaderName = artist,
                durationString = "",
                thumbnailUrl = resolvedArt,
                url = item.localConfiguration?.uri?.toString() ?: ""
            )
            items.add(dto)
        }
        _queueItems.value = items
        _currentQueueIndex.value = controller.currentMediaItemIndex
    }

    private var isFetchingAutoplayQueue = false

    private fun checkAndTriggerAutoplay(currentMediaItem: MediaItem?) {
        if (mediaController == null) return
        if (isFetchingAutoplayQueue) return
        if (!enableOnlineFeatures.value) return

        val meta = currentMediaItem?.mediaMetadata
        val videoId = currentMediaItem?.mediaId ?: ""
        val rawTitle = meta?.title?.toString() ?: ""
        val rawArtist = meta?.artist?.toString() ?: ""
        val parsed = MediaTitleParser.parse(rawTitle, rawArtist)
        val title = parsed.title.trim()
        val artist = parsed.artist.trim()

        if (title.isBlank() && videoId.isBlank()) return

        isFetchingAutoplayQueue = true
        viewModelScope.launch {
            try {
                val searchQuery = when {
                    artist.isNotBlank() && !artist.equals("Unknown", ignoreCase = true) && !artist.contains("Bilinmeyen", ignoreCase = true) -> "$artist $title mix"
                    title.isNotBlank() -> "$title mix"
                    else -> "Popüler Türkçe Mix"
                }

                val results = searchRepository.searchOnline(searchQuery).first()
                if (results.isNotEmpty()) {
                    val activeController = mediaController ?: return@launch

                    val existingIds = (0 until activeController.mediaItemCount).mapNotNull { idx ->
                        activeController.getMediaItemAt(idx).mediaId.ifBlank { null }
                    }.toSet()

                    val newItems = results
                        .filter { it.videoId !in existingIds && it.videoId != videoId }
                        .take(12)
                        .map { track -> buildMediaItemForTrackFast(track, null) }

                    if (newItems.isNotEmpty()) {
                        activeController.addMediaItems(newItems)
                        updateQueueFromController()
                    }
                }
            } catch (_: Exception) {
            } finally {
                isFetchingAutoplayQueue = false
            }
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            _isBuffering.value = (playbackState == Player.STATE_BUFFERING)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
            if (!isPlaying) {
                saveLastPlayedTrackInfo()
            }
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            updateQueueFromController()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            queueInsertionCounter = 0
            updateQueueFromController()

            mediaController?.let { controller ->
                val currentIndex = controller.currentMediaItemIndex
                val totalCount = controller.mediaItemCount
                val currentUri = mediaItem?.localConfiguration?.uri?.toString() ?: ""
                val isLocal = currentUri.startsWith("content://") || currentUri.startsWith("file://") || currentUri.startsWith("/")
                
                if (!isLocal && totalCount > 0 && currentIndex >= (totalCount - 3).coerceAtLeast(0)) {
                    checkAndTriggerAutoplay(mediaItem)
                }
            }

            mediaItem?.let { item ->
                val meta = item.mediaMetadata
                val videoId = item.mediaId
                val rawTitle = meta.title?.toString()
                val rawArtist = meta.artist?.toString()
                val parsed = MediaTitleParser.parse(rawTitle, rawArtist)
                val title = parsed.title
                val artist = parsed.artist
                val rawArt = meta.artworkUri?.toString()
                val resolvedArt = ArtworkUtils.getArtworkModel(context, rawArt, title, videoId)?.data?.toString()
                    ?: if (videoId.isNotBlank()) ArtworkUtils.getDirectOnlineThumbnailUrl(videoId) else ""

                val currentUri = item.localConfiguration?.uri?.toString() ?: ""
                val dto = OnlineSearchResultDto(
                    videoId = videoId,
                    title = title,
                    uploaderName = artist,
                    durationString = "",
                    thumbnailUrl = resolvedArt,
                    url = currentUri
                )
                setCurrentPlayingTrackInternal(dto)

                // Lazy resolution for online queue items that do not have direct stream URLs yet
                val isLocal = currentUri.startsWith("content://") || currentUri.startsWith("file://") || currentUri.startsWith("/")

                if (!isLocal && videoId.isNotBlank() && (currentUri.contains("youtube.com/watch") || currentUri.isBlank())) {
                    viewModelScope.launch {
                        val streamRes = searchRepository.getAudioStreamUrl(videoId)
                        val streamInfo = streamRes.getOrNull()
                        if (streamInfo != null) {
                            val defaultVideoUrl = if (streamInfo.videoUrl.isNotBlank()) streamInfo.videoUrl else streamInfo.audioUrl
                            val rawVideoUrl = customVideoUrl ?: defaultVideoUrl
                            val urlToPlay = if (_isVideoMode.value && rawVideoUrl.isNotBlank()) {
                                if (streamInfo.audioUrl.isNotBlank() && !rawVideoUrl.contains("nk_audio_url")) {
                                    Uri.parse(rawVideoUrl).buildUpon().appendQueryParameter("nk_audio_url", streamInfo.audioUrl).toString()
                                } else {
                                    rawVideoUrl
                                }
                            } else {
                                streamInfo.audioUrl
                            }
                            if (urlToPlay.isNotBlank()) {
                                mediaController?.let { controller ->
                                    val currentIndex = controller.currentMediaItemIndex
                                    if (currentIndex >= 0 && currentIndex < controller.mediaItemCount) {
                                        val updatedMediaItem = buildMediaItemForTrackFast(
                                            OnlineSearchResultDto(
                                                videoId = videoId,
                                                title = title,
                                                uploaderName = artist,
                                                durationString = "",
                                                thumbnailUrl = resolvedArt,
                                                url = urlToPlay
                                            ),
                                            resolvedAudioUrl = urlToPlay
                                        )
                                        val currentPos = controller.currentPosition
                                        val wasPlaying = controller.isPlaying
                                        controller.replaceMediaItem(currentIndex, updatedMediaItem)
                                        controller.seekTo(currentIndex, currentPos)
                                        if (wasPlaying) {
                                            controller.play()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _isShuffleEnabled.value = shuffleModeEnabled
            updateQueueFromController()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _repeatMode.value = repeatMode
            updateQueueFromController()
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            Log.e("SearchViewModel", "ExoPlayer error: ${error.errorCodeName} (${error.errorCode})", error)
            mediaController?.currentMediaItem?.let { item ->
                val videoId = item.mediaId
                if (videoId.isNotBlank()) {
                    val title = item.mediaMetadata.title?.toString() ?: ""
                    val artist = item.mediaMetadata.artist?.toString() ?: ""
                    viewModelScope.launch {
                        var urlToPlay: String? = null
                        try {
                            val freshRes = searchRepository.getAudioStreamUrl(videoId, forceRefresh = true)
                            val freshInfo = freshRes.getOrNull()
                            if (freshInfo != null) {
                                val rawVideoUrl = freshInfo.videoUrl
                                urlToPlay = if (_isVideoMode.value && rawVideoUrl.isNotBlank()) {
                                    if (freshInfo.audioUrl.isNotBlank() && !rawVideoUrl.contains("nk_audio_url")) {
                                        Uri.parse(rawVideoUrl).buildUpon().appendQueryParameter("nk_audio_url", freshInfo.audioUrl).toString()
                                    } else {
                                        rawVideoUrl
                                    }
                                } else {
                                    freshInfo.audioUrl
                                }
                            }
                            if (urlToPlay.isNullOrBlank()) {
                                val fallbackSearch = searchRepository.searchOnline("$artist $title").first()
                                val fallbackTrack = fallbackSearch.firstOrNull()
                                if (fallbackTrack != null) {
                                    val fbRes = searchRepository.getAudioStreamUrl(fallbackTrack.videoId)
                                    urlToPlay = fbRes.getOrNull()?.audioUrl
                                }
                            }
                        } catch (_: Exception) {}

                        if (!urlToPlay.isNullOrBlank()) {
                            mediaController?.let { controller ->
                                val index = controller.currentMediaItemIndex
                                val wasPlaying = controller.isPlaying || controller.playWhenReady
                                val updatedMediaItem = buildMediaItemForTrackFast(
                                    OnlineSearchResultDto(
                                        videoId = videoId,
                                        title = title,
                                        uploaderName = artist,
                                        durationString = "",
                                        thumbnailUrl = "",
                                        url = urlToPlay
                                    ),
                                    resolvedAudioUrl = urlToPlay
                                )
                                controller.replaceMediaItem(index, updatedMediaItem)
                                controller.seekTo(index, 0L)
                                controller.prepare()
                                if (wasPlaying) {
                                    controller.play()
                                }
                                return@launch
                            }
                        }
                    }
                    return
                }
            }
        }
    }

    init {
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture.addListener({
            try {
                val controller = controllerFuture.get()
                mediaController = controller
                _activePlayer.value = controller
                controller.addListener(playerListener)
                _isShuffleEnabled.value = controller.shuffleModeEnabled
                _repeatMode.value = controller.repeatMode
                updateQueueFromController()
                restorePlayerQueueOnStartup()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, MoreExecutors.directExecutor())

        viewModelScope.launch {
            try {
                val lastMixRaw = themePreferences.lastActiveMixData.first()
                if (lastMixRaw.isNotBlank() && activeMixData == null) {
                    val restoredMix = decodeMixDetailData(lastMixRaw)
                    if (restoredMix != null) {
                        activeMixData = restoredMix
                    }
                }
            } catch (_: Exception) {}
            try {
                val cachedData = themePreferences.cachedHomeData.first()
                if (cachedData.seedRaw.isNotBlank()) {
                    _seedMixSections.value = decodeYouTubeMixSections(cachedData.seedRaw)
                }
                if (cachedData.radioRaw.isNotBlank()) {
                    _radioMixSections.value = decodeYouTubeMixSections(cachedData.radioRaw)
                }
                if (cachedData.artistRaw.isNotBlank()) {
                    _artistMixSections.value = decodeArtistMixItems(cachedData.artistRaw)
                }
                if (cachedData.greatestHitsRaw.isNotBlank()) {
                    _greatestHitsSections.value = decodeYouTubeMixSections(cachedData.greatestHitsRaw)
                }
                if (cachedData.moodSectionsRaw.isNotBlank()) {
                    val decodedMoods = decodeMoodSectionsMap(cachedData.moodSectionsRaw)
                    _moodMap.value = decodedMoods
                }
            } catch (_: Exception) {}
            if (themePreferences.isFirstLaunchModeSelected.first()) {
                loadGreatestHitsContent()
            }
        }

        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(
                themePreferences.isFirstLaunchModeSelected,
                themePreferences.isOnlineHomeLayoutEnabled
            ) { isFirstSelected, isEnabled ->
                Pair(isFirstSelected, isEnabled)
            }.collect { (isFirstSelected, isEnabled) ->
                if (isFirstSelected && isEnabled) {
                    if (_seedMixSections.value.isEmpty() && _radioMixSections.value.isEmpty() && _artistMixSections.value.isEmpty()) {
                        loadProHomeContent(forceRefresh = false)
                    }
                } else if (!isEnabled) {
                    _seedMixSections.value = emptyList()
                    _radioMixSections.value = emptyList()
                    _artistMixSections.value = emptyList()
                    _greatestHitsSections.value = emptyList()
                }
            }
        }

        viewModelScope.launch {
            while (true) {
                mediaController?.let { controller ->
                    _isBuffering.value = (controller.playbackState == Player.STATE_BUFFERING)
                    if (controller.isPlaying) {
                        _currentPosition.value = controller.currentPosition
                        _duration.value = controller.duration.coerceAtLeast(0L)
                        _isPlaying.value = true
                    } else {
                        _isPlaying.value = controller.playbackState == Player.STATE_BUFFERING || controller.isPlaying
                    }
                }
                delay(200)
            }
        }

        viewModelScope.launch {
            themePreferences.lastPlayedTrack.firstOrNull()?.let { restored ->
                if (_currentPlayingTrack.value == null && restored.trackId.isNotBlank()) {
                    val parsed = MediaTitleParser.parse(restored.title, restored.artist)
                    val dto = OnlineSearchResultDto(
                        videoId = restored.trackId,
                        title = parsed.title,
                        uploaderName = parsed.artist,
                        durationString = "",
                        thumbnailUrl = restored.artworkUri,
                        url = restored.contentUri
                    )
                    _currentPlayingTrack.value = dto
                    _currentPosition.value = restored.position
                    restorePlayerQueueOnStartup()
                }
            }
        }

        viewModelScope.launch {
            deletedTracksStore.deletedTrackIds.collect { cachedDeletedIds = it }
        }
        viewModelScope.launch {
            deletedTracksStore.deletedFilePaths.collect { cachedDeletedPaths = it }
        }

        observeDownloadStates()
        loadLocalTracks()
    }

    fun loadLocalTracks() {
        viewModelScope.launch {
            try {
                val scannedList = withContext(Dispatchers.IO) {
                    val scanned = localMediaRepository.scanLocalMedia()
                    val mapped = scanned.map { audioTrack ->
                        LocalTrack(
                            id = audioTrack.id,
                            title = audioTrack.title,
                            artist = audioTrack.artist,
                            album = if (audioTrack.album.isNotBlank()) audioTrack.album else "Bilinmeyen Albüm",
                            duration = audioTrack.durationFormatted,
                            uri = audioTrack.contentUri.toString(),
                            artworkUri = audioTrack.artworkUri?.toString(),
                            filePath = audioTrack.filePath
                        )
                    }

                    val trackPaths = mapped.mapNotNull { it.filePath }.toSet()
                    val musicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
                    val appDirs = listOfNotNull(musicDir, File(musicDir, "NK Müzik"), File(musicDir, "NK Muzik"))
                    val downloadedList = mutableListOf<LocalTrack>()
                    for (appDir in appDirs) {
                        if (appDir.exists() && appDir.isDirectory) {
                            val deletedIds = deletedTracksStore.getDeletedTrackIds()
                            val deletedPaths = deletedTracksStore.getDeletedFilePaths()

                            appDir.listFiles { file ->
                                file.extension.equals("m4a", true) ||
                                        file.extension.equals("webm", true) ||
                                        file.extension.equals("mp3", true)
                            }?.forEach { file ->
                                if (trackPaths.contains(file.absolutePath)) return@forEach
                                if (file.exists() && !deletedTracksStore.isDeleted(
                                        trackId = file.hashCode().toLong().toString(),
                                        filePath = file.absolutePath,
                                        contentUri = Uri.fromFile(file).toString(),
                                        deletedIds = deletedIds,
                                        deletedPaths = deletedPaths
                                    )
                                ) {
                                    var durationStr = "0:00"
                                    try {
                                        val retriever = MediaMetadataRetriever()
                                        retriever.setDataSource(file.absolutePath)
                                        val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                                        retriever.release()
                                        if (dur > 0) {
                                            val totalSeconds = dur / 1000
                                            val minutes = totalSeconds / 60
                                            val seconds = totalSeconds % 60
                                            durationStr = String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
                                        }
                                    } catch (_: Exception) {}

                                    val artworkUriStr = ArtworkUtils.extractEmbeddedArtwork(context, file.absolutePath)?.toString()
                                        ?: ArtworkUtils.findArtworkForTrack(context, file.nameWithoutExtension)?.toString()
                                    val parsed = MediaTitleParser.parse(file.nameWithoutExtension, null)
                                    val extractedVideoId = artworkUriStr?.let { art ->
                                        val regex = Regex("(?:art_|vi/)([a-zA-Z0-9_-]{11})")
                                        regex.find(art)?.groupValues?.get(1)
                                    }

                                    downloadedList.add(
                                        LocalTrack(
                                            id = file.hashCode().toLong(),
                                            title = parsed.title,
                                            artist = parsed.artist,
                                            album = "İndirilenler",
                                            duration = durationStr,
                                            uri = Uri.fromFile(file).toString(),
                                            artworkUri = artworkUriStr,
                                            filePath = file.absolutePath,
                                            videoId = extractedVideoId
                                        )
                                    )
                                }
                            }
                        }
                    }

                    mapped + downloadedList
                }

                val currentTracks = _localTracks.value
                val combined = if (currentTracks.isEmpty()) {
                    scannedList
                } else {
                    val scannedUris = scannedList.map { it.uri }.toSet()
                    val preserved = currentTracks.filter { it.uri !in scannedUris }
                    scannedList + preserved
                }

                _localTracks.value = combined
                restorePlayerQueueOnStartup()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun observeDownloadStates() {
        viewModelScope.launch {
            var previousCompletedIds = downloadRepository.downloadStates.value
                .filter { it.value.status == DownloadStatus.COMPLETED }
                .keys.toSet()

            downloadRepository.downloadStates.collect { statesMap ->
                val currentCompleted = statesMap.filter { it.value.status == DownloadStatus.COMPLETED }
                for ((videoId, info) in currentCompleted) {
                    if (!previousCompletedIds.contains(videoId)) {
                        handleDownloadCompleted(videoId, info)
                    }
                }
                previousCompletedIds = currentCompleted.keys.toSet()
            }
        }
    }

    private fun handleDownloadCompleted(videoId: String, info: DownloadProgressInfo) {
        Log.d("SearchViewModel", "handleDownloadCompleted triggered for videoId=$videoId, title=${info.title}")

        // 1. Immediately call loadLocalTracks() to re-scan Music/NK Muzik storage and refresh local tracks
        loadLocalTracks()

        // 2. Add the downloaded track directly to _localTracks and _recentTracks StateFlow lists
        val cachedDto = activeDownloadDtos.remove(videoId)
            ?: _onlineResults.value.find { it.videoId == videoId }
            ?: recentTracks.value.find { it.videoId == videoId }
            ?: favorites.value.find { it.videoId == videoId }
            ?: queueItems.value.find { it.videoId == videoId }

        val rawTitle = cachedDto?.title ?: info.title
        val rawArtist = cachedDto?.uploaderName ?: ""
        val parsed = MediaTitleParser.parse(rawTitle, rawArtist.ifBlank { null })

        val sanitizedTitle = rawTitle.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val musicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
        val appDirs = listOfNotNull(musicDir, File(musicDir, "NK Müzik"), File(musicDir, "NK Muzik"))

        val formattedName = if (parsed.artist.isNotBlank() && !parsed.title.lowercase().startsWith(parsed.artist.lowercase())) {
            "${parsed.artist} - ${parsed.title}"
        } else {
            parsed.title
        }
        val formattedTitle = formattedName.replace(Regex("[\\\\/:*?\"<>|]"), "_")

        var downloadedFile: File? = null
        for (appDir in appDirs) {
            if (appDir.exists() && appDir.isDirectory) {
                val exts = listOf("m4a", "webm", "mp3")
                for (ext in exts) {
                    val candidate1 = File(appDir, "$formattedTitle.$ext")
                    val candidate2 = File(appDir, "$sanitizedTitle.$ext")
                    if (candidate1.exists()) {
                        downloadedFile = candidate1
                        break
                    } else if (candidate2.exists()) {
                        downloadedFile = candidate2
                        break
                    }
                }
            }
            if (downloadedFile != null) break
        }

        val actualFile = downloadedFile ?: return
        val targetFilePath = actualFile.absolutePath
        val targetUri = Uri.fromFile(actualFile).toString()
        val trackId = actualFile.hashCode().toLong()

        var durationStr = cachedDto?.durationString?.ifBlank { null } ?: "0:00"
        try {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(actualFile.absolutePath)
            val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            retriever.release()
            if (dur > 0) {
                val totalSeconds = dur / 1000
                val minutes = totalSeconds / 60
                val seconds = totalSeconds % 60
                durationStr = String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
            }
        } catch (_: Exception) {}

        val artworkUriStr = ArtworkUtils.extractEmbeddedArtwork(context, actualFile.absolutePath)?.toString()
            ?: ArtworkUtils.findArtworkForTrack(context, actualFile.nameWithoutExtension)?.toString()
            ?: cachedDto?.thumbnailUrl?.ifBlank { null }
            ?: ArtworkUtils.getDirectOnlineThumbnailUrl(videoId)

        val newLocalTrack = LocalTrack(
            id = trackId,
            title = parsed.title,
            artist = parsed.artist,
            album = "İndirilenler",
            duration = durationStr,
            uri = targetUri,
            artworkUri = artworkUriStr,
            filePath = targetFilePath,
            videoId = videoId
        )

        val currentLocal = _localTracks.value.toMutableList()
        val existingIdx = currentLocal.indexOfFirst {
            (it.videoId != null && it.videoId == videoId) ||
            it.id == newLocalTrack.id ||
            (it.filePath != null && it.filePath == newLocalTrack.filePath) ||
            (it.uri.isNotBlank() && it.uri == newLocalTrack.uri)
        }
        if (existingIdx >= 0) {
            currentLocal[existingIdx] = newLocalTrack
        } else {
            currentLocal.add(0, newLocalTrack)
        }
        _localTracks.value = currentLocal

        val dtoToRecent = (cachedDto ?: OnlineSearchResultDto(
            videoId = videoId,
            title = parsed.title,
            uploaderName = parsed.artist,
            durationString = durationStr,
            thumbnailUrl = artworkUriStr,
            url = targetUri
        )).copy(url = targetUri)

        addToRecent(dtoToRecent)
    }

    fun isDownloaded(track: OnlineSearchResultDto): Boolean {
        if (track.videoId.isBlank()) return false

        // 1. Direct check in downloadStates by unique videoId
        val info = downloadStates.value[track.videoId]
        if (info?.status == DownloadStatus.COMPLETED) {
            return true
        }

        // 2. Exact match in localTracks by unique videoId or content/file URI containing videoId
        val matchingLocal = _localTracks.value.find { local ->
            (local.videoId != null && local.videoId == track.videoId) ||
            local.id.toString() == track.videoId ||
            (local.uri.isNotBlank() && local.uri.contains(track.videoId)) ||
            (local.filePath != null && local.filePath.contains(track.videoId))
        }

        if (matchingLocal != null) {
            val path = matchingLocal.filePath
            val file = if (!path.isNullOrBlank()) File(path) else null
            val exists = file?.exists() == true || matchingLocal.uri.isNotBlank()
            val isDeleted = deletedTracksStore.isDeleted(
                trackId = matchingLocal.id.toString(),
                filePath = path,
                contentUri = matchingLocal.uri,
                deletedIds = cachedDeletedIds,
                deletedPaths = cachedDeletedPaths
            ) || deletedTracksStore.isDeleted(
                trackId = track.videoId,
                filePath = path,
                contentUri = track.url,
                deletedIds = cachedDeletedIds,
                deletedPaths = cachedDeletedPaths
            )

            if (exists && !isDeleted) {
                return true
            }
        }

        return false
    }

    fun getDownloadStatus(track: OnlineSearchResultDto): DownloadStatus? {
        if (track.videoId.isBlank()) return null

        val info = downloadStates.value[track.videoId]
        if (info?.status == DownloadStatus.DOWNLOADING) {
            return DownloadStatus.DOWNLOADING
        }
        if (info?.status == DownloadStatus.COMPLETED) {
            return DownloadStatus.COMPLETED
        }

        val downloaded = isDownloaded(track)
        if (downloaded) {
            return DownloadStatus.COMPLETED
        }
        return null
    }

    fun dtoToLocalTrack(dto: OnlineSearchResultDto): LocalTrack {
        return LocalTrack(
            id = dto.videoId.hashCode().toLong(),
            title = dto.title,
            artist = dto.uploaderName,
            album = "Çevrimiçi Yayın",
            duration = dto.durationString,
            uri = dto.url,
            artworkUri = dto.thumbnailUrl.ifBlank { null },
            filePath = null,
            videoId = dto.videoId,
            isOnlineStream = true
        )
    }

    fun localTrackToDto(localTrack: LocalTrack): OnlineSearchResultDto {
        val parsed = MediaTitleParser.parse(localTrack.title, localTrack.artist)
        return OnlineSearchResultDto(
            videoId = if (!localTrack.videoId.isNullOrBlank()) localTrack.videoId else localTrack.id.toString(),
            title = parsed.title,
            uploaderName = parsed.artist,
            durationString = localTrack.duration,
            thumbnailUrl = localTrack.artworkUri ?: "",
            url = localTrack.uri
        )
    }

    private fun setCurrentPlayingTrackInternal(track: OnlineSearchResultDto) {
        _currentPlayingTrack.value = track
        incrementPlayCount(track.videoId)
        loadLyricsForTrack(track)
        saveLastPlayedTrackInfo()
    }

    fun saveLastPlayedTrackInfo() {
        val track = _currentPlayingTrack.value ?: return
        val pos = mediaController?.currentPosition?.coerceAtLeast(0L) ?: _currentPosition.value
        viewModelScope.launch {
            themePreferences.saveLastPlayedTrack(
                trackId = track.videoId,
                title = track.title,
                artist = track.uploaderName,
                artworkUri = track.thumbnailUrl,
                contentUri = track.url,
                position = pos
            )
        }
    }

    fun loadLyricsForTrack(track: OnlineSearchResultDto, source: String = "musixmatch") {
        analyticsManager.logFeatureUsed("lyrics")
        viewModelScope.launch {
            _isFetchingLyrics.value = true
            _lyricsData.value = LyricsData(plainText = "Şarkı sözleri yükleniyor ($source)...")
            val fetchedData = lyricsRepository.getLyrics(track.title, track.uploaderName, source)
            _lyricsData.value = fetchedData
            _isFetchingLyrics.value = false
        }
    }

    fun setEqualizerEnabled(enabled: Boolean) = audioFxManager.setEqualizerEnabled(enabled)
    fun selectEqualizerPreset(presetIndex: Int) = audioFxManager.selectPreset(presetIndex)
    fun setEqualizerBandLevel(bandIndex: Short, levelMilliBel: Short) = audioFxManager.setBandLevel(bandIndex, levelMilliBel)
    fun setBassBoostEnabled(enabled: Boolean) = audioFxManager.setBassBoostEnabled(enabled)
    fun setBassBoostStrength(strength: Short) = audioFxManager.setBassBoostStrength(strength)

    fun startSleepTimer(minutes: Int) {
        analyticsManager.logFeatureUsed("sleep_timer")
        sleepTimerController.startTimer(minutes) {
            mediaController?.pause()
            _isPlaying.value = false
            _toastMessage.value = "Uyku Zamanlayıcısı: Müzik durduruldu."
        }
        _toastMessage.value = "$minutes dakika sonra uyku zamanlayıcı çalışacak"
    }

    fun setSleepTimerEndOfTrack() {
        analyticsManager.logFeatureUsed("sleep_timer")
        sleepTimerController.setEndOfTrackMode {
            mediaController?.pause()
            _isPlaying.value = false
            _toastMessage.value = "Uyku Zamanlayıcısı: Şarkı sonunda müzik durduruldu."
        }
        _toastMessage.value = "Şarkı sonunda müzik durdurulacak"
    }

    fun cancelSleepTimer() {
        sleepTimerController.cancelTimer()
        _toastMessage.value = "Uyku zamanlayıcı iptal edildi"
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            themePreferences.setThemeMode(mode)
        }
    }

    fun saveProPreferences(artists: Set<String>, genres: Set<String>, isOnlineLayoutEnabled: Boolean) {
        viewModelScope.launch {
            themePreferences.saveProPreferences(artists, genres, isOnlineLayoutEnabled)
            loadProHomeContent(forceRefresh = true)
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            themePreferences.setDynamicColor(enabled)
        }
    }

    fun setCoverDynamicColorEnabled(enabled: Boolean) {
        viewModelScope.launch {
            themePreferences.setCoverDynamicColorEnabled(enabled)
        }
    }

    fun setLanguage(lang: String) {
        analyticsManager.logLanguageChanged(if (lang == "tr") "tr" else "en")
        viewModelScope.launch {
            themePreferences.setLanguage(lang)
            LanguageManager.setLanguage(lang)
        }
    }

    fun logUsageMode(mode: String) {
        analyticsManager.logUsageMode(mode)
    }

    fun logTrackPlay(mediaType: String, durationSeconds: Long) {
        analyticsManager.logTrackPlay(mediaType, durationSeconds)
        if (mediaType == "online" || mediaType == "stream") {
            viewModelScope.launch {
                themePreferences.incrementOnlineTrackPlayCount()
            }
        }
    }

    fun logTrackDownload(title: String) {
        analyticsManager.logTrackDownload(title)
    }

    fun logFeatureUsed(featureName: String) {
        analyticsManager.logFeatureUsed(featureName)
    }

    fun logLanguageChanged(language: String) {
        analyticsManager.logLanguageChanged(language)
    }

    fun logFilterUsed(filterName: String) {
        analyticsManager.logFilterUsed(filterName)
    }

    fun logSortUsed(sortName: String) {
        analyticsManager.logSortUsed(sortName)
    }

    fun dismissSuggestions() {
        searchCompletionsJob?.cancel()
        _showSuggestions.value = false
        _searchCompletions.value = emptyList()
    }

    fun openSuggestions() {
        _showSuggestions.value = true
    }

    fun searchLocalTracks(
        query: String,
        tracks: List<LocalTrack> = _localTracks.value
    ): List<LocalTrack> {
        return searchLocalTracksUseCase.execute(tracks, query)
    }

    fun searchFavorites(
        query: String,
        favs: List<OnlineSearchResultDto> = favorites.value,
        localTracksList: List<LocalTrack> = _localTracks.value
    ): List<OnlineSearchResultDto> {
        return rankSearchResultsUseCase.rankOnline(favs, query, localTracksList)
    }

    fun searchRecents(
        query: String,
        recents: List<OnlineSearchResultDto> = recentTracks.value,
        localTracksList: List<LocalTrack> = _localTracks.value
    ): List<OnlineSearchResultDto> {
        return rankSearchResultsUseCase.rankOnline(recents, query, localTracksList)
    }

    fun searchPlaylistTracks(
        query: String,
        playlistTracks: List<PlaylistTrackEntity>,
        localTracksList: List<LocalTrack> = _localTracks.value
    ): List<PlaylistTrackEntity> {
        if (query.isBlank()) return playlistTracks
        return playlistTracks
            .map { track -> track to calculatePlaylistTrackSearchScore(track, query, localTracksList) }
            .filter { (_, score) -> score > 0 }
            .sortedByDescending { (_, score) -> score }
            .map { (track, _) -> track }
    }

    fun hideSuggestions() {
        dismissSuggestions()
    }

    private fun logDebug(tag: String, message: String) {
        try {
            Log.d(tag, message)
        } catch (_: Throwable) {
            // Ignored in unit test environment
        }
    }

    private var searchCompletionsJob: Job? = null

    fun onOnlineQueryChanged(query: String) {
        _onlineQuery.value = query
        searchCompletionsJob?.cancel()
        if (query.isBlank()) {
            _onlineResults.value = emptyList()
            _isSearchingOnline.value = false
            _uiState.value = SearchUiState.Idle
            logDebug("OnlineSearch", "SearchViewModel -> UI state transition: Idle")
            dismissSuggestions()
        } else {
            _showSuggestions.value = true
            searchCompletionsJob = viewModelScope.launch {
                val completions = getSearchSuggestionsUseCase.execute(query)
                if (_onlineQuery.value == query) {
                    _searchCompletions.value = completions
                    if (query.isNotBlank() && completions.isNotEmpty()) {
                        _showSuggestions.value = true
                    }
                }
            }
        }
    }

    fun selectCompletion(completion: String) {
        _onlineQuery.value = completion
        dismissSuggestions()
        performSearch(completion)
    }

    private var searchJob: Job? = null

    fun onQueryChanged(query: String) {
        onOnlineQueryChanged(query)
    }

    fun performSearch(query: String) {
        logDebug("OnlineSearch", "SearchViewModel -> executing search query: '$query'")
        dismissSuggestions()
        if (query.isNotBlank()) {
            addSearchHistoryQuery(query)
        }

        if (!networkConnectivityObserver.isCurrentlyConnected()) {
            _isSearchingOnline.value = false
            _onlineResults.value = emptyList()
            _artistHeroCardData.value = null
            _uiState.value = SearchUiState.Error("İnternet bağlantısı yok")
            logDebug("OnlineSearch", "SearchViewModel -> UI state transition: Error(msg='İnternet bağlantısı yok')")
            return
        }

        _artistHeroCardData.value = null
        viewModelScope.launch {
            try {
                _artistHeroCardData.value = innerTubeRepository.fetchDeezerArtistHeroCard(query)
            } catch (_: Exception) {
                _artistHeroCardData.value = null
            }
        }

        searchJob?.cancel()
        _isSearchingOnline.value = true
        _uiState.value = SearchUiState.Loading
        logDebug("OnlineSearch", "SearchViewModel -> UI state transition: Loading")
        searchJob = viewModelScope.launch {
            searchOnlineTracksUseCase.execute(query, _localTracks.value)
                .catch { e ->
                    _isSearchingOnline.value = false
                    _onlineResults.value = emptyList()
                    val errorMsg = e.localizedMessage ?: e.message ?: "Arama sırasında bir hata oluştu."
                    _uiState.value = SearchUiState.Error(errorMsg)
                    logDebug("OnlineSearch", "SearchViewModel -> UI state transition: Error(msg='$errorMsg')")
                    _toastMessage.value = errorMsg
                }
                .collect { results ->
                    _isSearchingOnline.value = false
                    if (results.isNotEmpty()) {
                        _onlineResults.value = results
                        _uiState.value = SearchUiState.Success(results)
                        logDebug("OnlineSearch", "SearchViewModel -> UI state transition: Success(count=${results.size})")

                        // 3-Tier Optimization: Extract dominant artist from track results
                        val dominantArtist = results.take(8)
                            .map { it.uploaderName.replace("VEVO", "", ignoreCase = true).replace("Official", "", ignoreCase = true).trim() }
                            .filter { it.isNotBlank() && !it.contains("Bilinmeyen", ignoreCase = true) && !it.contains("Various", ignoreCase = true) }
                            .groupingBy { it }
                            .eachCount()
                            .maxByOrNull { it.value }
                            ?.key

                        viewModelScope.launch {
                            try {
                                _artistHeroCardData.value = innerTubeRepository.fetchDeezerArtistHeroCard(query, dominantArtist)
                            } catch (_: Exception) {
                                _artistHeroCardData.value = null
                            }
                        }
                    } else {
                        _onlineResults.value = emptyList()
                        val errorMsg = "Sonuç bulunamadı."
                        _uiState.value = SearchUiState.Error(errorMsg)
                        logDebug("OnlineSearch", "SearchViewModel -> UI state transition: Error(msg='$errorMsg')")
                        _toastMessage.value = errorMsg
                    }
                }
        }
    }

    fun selectTrack(track: OnlineSearchResultDto?) {
        dismissSuggestions()
        _selectedTrack.value = track
    }

    fun onPlayStreamClicked(track: OnlineSearchResultDto) {
        if (!enableOnlineFeatures.value) {
            _toastMessage.value = "Çevrimiçi dinleme şu an devre dışı."
            return
        }
        val favIndex = favorites.value.indexOfFirst { it.videoId == track.videoId || it.url == track.url }
        if (favIndex != -1) {
            playStreamQueue(favorites.value, favIndex)
            return
        }
        val onlineIndex = _onlineResults.value.indexOfFirst { it.videoId == track.videoId || it.url == track.url }
        if (onlineIndex != -1) {
            playStreamQueue(_onlineResults.value, onlineIndex)
            return
        }
        val recIndex = recentTracks.value.indexOfFirst { it.videoId == track.videoId || it.url == track.url }
        if (recIndex != -1) {
            playStreamQueue(recentTracks.value, recIndex)
            return
        }
        playStreamQueue(listOf(track), 0)
    }

    private fun getValidMediaUri(uriString: String, filePath: String? = null): Uri {
        if (uriString.startsWith("content://") || uriString.startsWith("file://") || uriString.startsWith("http://") || uriString.startsWith("https://")) {
            return Uri.parse(uriString)
        }
        if (!filePath.isNullOrBlank()) {
            val file = File(filePath)
            if (file.exists()) {
                return Uri.fromFile(file)
            }
        }
        if (uriString.startsWith("/")) {
            val file = File(uriString)
            if (file.exists()) {
                return Uri.fromFile(file)
            }
        }
        return Uri.parse(uriString)
    }

    private fun inferMimeType(
        uriString: String,
        filePath: String? = null,
        format: String? = null
    ): String? {
        val target = (filePath ?: uriString).lowercase()
        val lowerUrl = uriString.lowercase()
        val lowerFormat = format?.lowercase().orEmpty()

        return when {
            lowerFormat.contains("webm") || lowerFormat.contains("opus") ||
                    lowerUrl.contains("mime=audio%2fwebm") || lowerUrl.contains("mime=audio/webm") ||
                    target.endsWith(".webm") -> MimeTypes.AUDIO_WEBM

            lowerFormat.contains("mp3") || lowerFormat.contains("mpeg") ||
                    lowerUrl.contains("mime=audio%2fmpeg") || lowerUrl.contains("mime=audio/mp3") ||
                    target.endsWith(".mp3") -> MimeTypes.AUDIO_MPEG

            lowerFormat.contains("m4a") || lowerFormat.contains("mp4") ||
                    lowerUrl.contains("mime=audio%2fmp4") || lowerUrl.contains("mime=audio/mp4") ||
                    target.endsWith(".m4a") || target.endsWith(".mp4") -> MimeTypes.AUDIO_MP4

            target.endsWith(".ogg") || target.endsWith(".opus") -> MimeTypes.AUDIO_OGG
            target.endsWith(".aac") -> MimeTypes.AUDIO_AAC
            target.endsWith(".flac") -> MimeTypes.AUDIO_FLAC
            target.endsWith(".wav") -> MimeTypes.AUDIO_WAV

            uriString.startsWith("http://") || uriString.startsWith("https://") -> MimeTypes.AUDIO_MP4
            else -> null
        }
    }

    fun playLocalTrack(localTrack: LocalTrack) {
        val tracks = _localTracks.value
        val index = tracks.indexOfFirst { it.id == localTrack.id || it.uri == localTrack.uri }
        if (index != -1) {
            playLocalQueue(tracks, index)
        } else {
            playLocalQueue(listOf(localTrack), 0)
        }
    }

    fun addToQueue(localTrack: LocalTrack) {
        val mediaUri = getValidMediaUri(localTrack.uri, localTrack.filePath)
        val mimeType = inferMimeType(localTrack.uri, localTrack.filePath)

        val builder = MediaItem.Builder()
            .setUri(mediaUri)
            .setMediaId(localTrack.id.toString())
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(localTrack.title)
                    .setArtist(localTrack.artist)
                    .setArtworkUri(ArtworkUtils.parseArtworkUri(localTrack.artworkUri))
                    .build()
            )
        if (mimeType != null) {
            builder.setMimeType(mimeType)
        }

        val mediaItem = builder.build()

        mediaController?.let { controller ->
            if (controller.mediaItemCount > 0) {
                val currentIndex = controller.currentMediaItemIndex
                val insertIndex = (currentIndex + 1 + queueInsertionCounter).coerceAtMost(controller.mediaItemCount)
                controller.addMediaItem(insertIndex, mediaItem)
                queueInsertionCounter++
                _toastMessage.value = "${localTrack.title} sıraya eklendi"
            } else {
                queueInsertionCounter = 0
                playLocalTrack(localTrack)
            }
        } ?: run {
            queueInsertionCounter = 0
            playLocalTrack(localTrack)
        }
    }

    fun addToQueue(track: OnlineSearchResultDto) {
        viewModelScope.launch {
            searchRepository.getAudioStreamUrl(track.videoId).onSuccess { audioInfo ->
                val mediaItem = MediaItem.Builder()
                    .setUri(audioInfo.audioUrl)
                    .setMediaId(track.videoId)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(track.title)
                            .setArtist(track.uploaderName)
                            .setArtworkUri(ArtworkUtils.parseArtworkUri(track.thumbnailUrl))
                            .build()
                    )
                    .build()

                mediaController?.let { controller ->
                    if (controller.mediaItemCount > 0) {
                        val currentIndex = controller.currentMediaItemIndex
                        val insertIndex = (currentIndex + 1 + queueInsertionCounter).coerceAtMost(controller.mediaItemCount)
                        controller.addMediaItem(insertIndex, mediaItem)
                        queueInsertionCounter++
                        _toastMessage.value = "${track.title} sıraya eklendi"
                    } else {
                        queueInsertionCounter = 0
                        onPlayStreamClicked(track)
                    }
                } ?: run {
                    queueInsertionCounter = 0
                    onPlayStreamClicked(track)
                }
            }.onFailure {
                _toastMessage.value = "Ses akışı alınamadı."
            }
        }
    }

    fun playNextLocalTrack(localTrack: LocalTrack) = addToQueue(localTrack)

    fun playNextTrack(track: OnlineSearchResultDto) = addToQueue(track)

    private fun deleteArtworkFiles(videoId: String) {
        if (videoId.isBlank()) return
        try {
            val candidates = listOf("art_$videoId.jpg", "art_$videoId.png", "$videoId.jpg", "$videoId.png")
            val musicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
            val dirs = listOfNotNull(
                File(musicDir, "NK Müzik"),
                File(musicDir, "NK Muzik")
            )
            for (dir in dirs) {
                if (!dir.exists()) continue
                for (candidate in candidates) {
                    val f = File(dir, candidate)
                    if (f.exists()) f.delete()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun deleteTrack(trackId: String, uriString: String, filePath: String?, onComplete: (() -> Unit)? = null) {
        viewModelScope.launch {
            try {
                val actualPath = filePath ?: if (uriString.startsWith("/")) uriString else if (uriString.startsWith("file://")) Uri.parse(uriString).path else null

                // Clear from DownloadRepository cache
                val matchingLocal = _localTracks.value.find { it.id.toString() == trackId || it.uri == uriString || (actualPath != null && it.filePath == actualPath) }
                val matchingDto = _onlineResults.value.find { it.videoId == trackId || it.url == uriString }
                val titleToClear = matchingLocal?.title ?: matchingDto?.title
                downloadRepository.clearDownloadState(trackId, titleToClear)
                matchingDto?.videoId?.let { if (it != trackId) downloadRepository.clearDownloadState(it, titleToClear) }

                // Blacklist track persistently
                deletedTracksStore.addDeletedTrack(
                    trackId = trackId,
                    filePath = actualPath,
                    contentUri = uriString
                )

                if (uriString.startsWith("content://")) {
                    val uri = Uri.parse(uriString)
                    try {
                        context.contentResolver.delete(uri, null, null)
                    } catch (securityException: Exception) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            try {
                                val pendingIntent = MediaStore.createDeleteRequest(context.contentResolver, listOf(uri))
                                _deleteIntentSender.value = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
                            val recoverableException = securityException as? android.app.RecoverableSecurityException
                            if (recoverableException != null) {
                                val intentSender = recoverableException.userAction.actionIntent.intentSender
                                _deleteIntentSender.value = IntentSenderRequest.Builder(intentSender).build()
                            }
                        }
                    }
                } else if (uriString.startsWith("file://")) {
                    try {
                        val file = File(Uri.parse(uriString).path ?: "")
                        if (file.exists()) file.delete()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                if (!actualPath.isNullOrBlank()) {
                    val file = File(actualPath)
                    if (file.exists()) {
                        file.delete()
                    }
                    try {
                        MediaScannerConnection.scanFile(context, arrayOf(actualPath), null, null)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                deleteArtworkFiles(trackId)

                playlistRepository.deleteTrackFromAllPlaylists(trackId, uriString)

                _localTracks.value = _localTracks.value.filter {
                    it.id.toString() != trackId &&
                    it.uri != uriString &&
                    (filePath.isNullOrBlank() || it.filePath != filePath) &&
                    (actualPath.isNullOrBlank() || it.filePath != actualPath)
                }
                // favorites state updates automatically via Room DB flow
                val filteredRecents = recentTracks.value.filter { it.videoId != trackId && it.url != uriString }
                viewModelScope.launch { themePreferences.saveRecentOnlineTracks(filteredRecents) }
                _onlineResults.value = _onlineResults.value.filter { it.videoId != trackId && it.url != uriString }

                mediaController?.let { controller ->
                    val currentItem = controller.currentMediaItem
                    val isCurrentPlayingDeleted = (currentItem?.mediaId == trackId) ||
                            (_currentPlayingTrack.value?.videoId == trackId) ||
                            (_currentPlayingTrack.value?.url == uriString)

                    val queueSize = controller.mediaItemCount
                    var deletedIndex = -1
                    for (i in 0 until queueSize) {
                        val item = controller.getMediaItemAt(i)
                        if (item.mediaId == trackId || item.localConfiguration?.uri?.toString() == uriString) {
                            deletedIndex = i
                            break
                        }
                    }

                    if (isCurrentPlayingDeleted) {
                        if (controller.hasNextMediaItem()) {
                            controller.seekToNextMediaItem()
                        } else {
                            controller.pause()
                            _isPlaying.value = false
                            _currentPlayingTrack.value = null
                        }
                    }

                    if (deletedIndex != -1) {
                        controller.removeMediaItem(deletedIndex)
                    }
                } ?: run {
                    if (_currentPlayingTrack.value?.videoId == trackId || _currentPlayingTrack.value?.url == uriString) {
                        _isPlaying.value = false
                        _currentPlayingTrack.value = null
                    }
                }

                _toastMessage.value = "Medya silindi."
                loadLocalTracks()
                onComplete?.invoke()
            } catch (e: Exception) {
                e.printStackTrace()
                _toastMessage.value = "Silme işlemi başarısız oldu."
            }
        }
    }

    fun updateLocalTrackMetaData(
        track: LocalTrack,
        newTitle: String,
        newArtist: String,
        newAlbum: String,
        newArtworkUri: Uri?,
        newComposer: String? = null,
        newYear: String? = null,
        newGenre: String? = null,
        newTrackNumber: String? = null,
        newComment: String? = null,
        newLyrics: String? = null,
        onComplete: (() -> Unit)? = null
    ) {
        var actualPath = track.filePath ?: if (track.uri.startsWith("/")) track.uri else if (track.uri.startsWith("file://")) Uri.parse(track.uri).path else null

        if (actualPath.isNullOrBlank() && track.uri.startsWith("content://")) {
            try {
                val cursor = context.contentResolver.query(
                    Uri.parse(track.uri),
                    arrayOf(MediaStore.Audio.Media.DATA),
                    null, null, null
                )
                cursor?.use {
                    if (it.moveToFirst()) {
                        val idx = it.getColumnIndex(MediaStore.Audio.Media.DATA)
                        if (idx != -1) {
                            actualPath = it.getString(idx)
                        }
                    }
                }
            } catch (_: Exception) {}
        }
        
        if (actualPath.isNullOrBlank()) {
            _toastMessage.value = "Dosya yolu bulunamadı"
            onComplete?.invoke()
            return
        }

        viewModelScope.launch {
            try {
                val file = File(actualPath)
                if (!file.exists()) {
                    _toastMessage.value = "Dosya mevcut değil"
                    onComplete?.invoke()
                    return@launch
                }

                val tempArtworkFile = newArtworkUri?.let { uri ->
                    val inputStream = context.contentResolver.openInputStream(uri)
                    val tempFile = File(context.cacheDir, "temp_edit_artwork_${System.currentTimeMillis()}.jpg")
                    inputStream?.use { input ->
                        tempFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    tempFile
                }

                try {
                    com.nkapps.nkmuzik.downloader.ArtworkEmbedder.embedArtwork(
                        audioFile = file,
                        artworkFile = tempArtworkFile,
                        title = newTitle,
                        artist = newArtist,
                        album = newAlbum,
                        composer = newComposer,
                        year = newYear,
                        genre = newGenre,
                        trackNumber = newTrackNumber,
                        comment = newComment,
                        lyrics = newLyrics
                    )
                } catch (securityException: SecurityException) {
                    tempArtworkFile?.delete()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        try {
                            val uri = Uri.parse(track.uri)
                            val pendingIntent = MediaStore.createWriteRequest(context.contentResolver, listOf(uri))
                            pendingEditTrackData = PendingEditTrackData(track, newTitle, newArtist, newAlbum, newArtworkUri, onComplete)
                            _editIntentSender.value = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                        } catch (e: Exception) {
                            e.printStackTrace()
                            onComplete?.invoke()
                        }
                    } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
                        val recoverableException = securityException as? android.app.RecoverableSecurityException
                        if (recoverableException != null) {
                            val intentSender = recoverableException.userAction.actionIntent.intentSender
                            pendingEditTrackData = PendingEditTrackData(track, newTitle, newArtist, newAlbum, newArtworkUri, onComplete)
                            _editIntentSender.value = IntentSenderRequest.Builder(intentSender).build()
                        } else {
                            onComplete?.invoke()
                        }
                    } else {
                        onComplete?.invoke()
                    }
                    return@launch
                }

                tempArtworkFile?.delete()

                val updatedArtworkStr = newArtworkUri?.toString() ?: track.artworkUri

                _localTracks.value = _localTracks.value.map { item ->
                    if (item.id == track.id || item.uri == track.uri || (actualPath != null && item.filePath == actualPath)) {
                        item.copy(
                            title = newTitle.ifBlank { item.title },
                            artist = newArtist.ifBlank { item.artist },
                            album = newAlbum.ifBlank { item.album },
                            artworkUri = updatedArtworkStr
                        )
                    } else {
                        item
                    }
                }

                val playing = _currentPlayingTrack.value
                if (playing != null && (playing.videoId == track.id.toString() || playing.url == track.uri)) {
                    _currentPlayingTrack.value = playing.copy(
                        title = newTitle.ifBlank { playing.title },
                        uploaderName = newArtist.ifBlank { playing.uploaderName },
                        thumbnailUrl = updatedArtworkStr ?: playing.thumbnailUrl
                    )
                }

                _toastMessage.value = "Şarkı bilgileri güncellendi"

                try {
                    MediaScannerConnection.scanFile(context, arrayOf(actualPath), null) { _, _ ->
                        loadLocalTracks()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    loadLocalTracks()
                }

                onComplete?.invoke()
            } catch (e: Exception) {
                e.printStackTrace()
                _toastMessage.value = "Hata: ${e.message}"
                onComplete?.invoke()
            }
        }
    }

    fun deleteTrack(localTrack: LocalTrack, onComplete: (() -> Unit)? = null) {
        deleteTrack(
            trackId = localTrack.id.toString(),
            uriString = localTrack.uri,
            filePath = localTrack.filePath,
            onComplete = onComplete
        )
    }

    fun deleteTrack(dto: OnlineSearchResultDto, onComplete: (() -> Unit)? = null) {
        val matchingLocal = _localTracks.value.find { it.id.toString() == dto.videoId || it.uri == dto.url }
        deleteTrack(
            trackId = dto.videoId,
            uriString = dto.url,
            filePath = matchingLocal?.filePath ?: if (dto.url.startsWith("/")) dto.url else null,
            onComplete = onComplete
        )
    }

    private fun buildMediaItemForTrackFast(track: OnlineSearchResultDto, resolvedAudioUrl: String? = null): MediaItem {
        val rawArt = ArtworkUtils.getRawArtworkModel(context, track.thumbnailUrl, track.title, track.videoId, track.durationString, track.uploaderName)?.toString()
        val resolvedArt = rawArt ?: ArtworkUtils.getDirectOnlineThumbnailUrl(track.videoId)

        val isLocal = track.url.startsWith("content://") || track.url.startsWith("file://") || track.url.startsWith("/")
        val audioUrl = when {
            isLocal -> track.url
            !resolvedAudioUrl.isNullOrBlank() -> resolvedAudioUrl
            else -> track.url
        }

        val validUri = if (isLocal) {
            val actualPath = if (audioUrl.startsWith("file://")) Uri.parse(audioUrl).path else if (audioUrl.startsWith("/")) audioUrl else null
            getValidMediaUri(audioUrl, actualPath)
        } else {
            getValidMediaUri(audioUrl, null)
        }
        val mimeType = if (isLocal) inferMimeType(audioUrl, track.url, null) else null

        val builder = MediaItem.Builder()
            .setUri(validUri)
            .setMediaId(track.videoId)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.uploaderName)
                    .setArtworkUri(ArtworkUtils.parseArtworkUri(resolvedArt))
                    .build()
            )
        if (mimeType != null) {
            builder.setMimeType(mimeType)
        }
        return builder.build()
    }

    fun playStreamQueue(
        tracks: List<OnlineSearchResultDto>,
        startIndex: Int = 0,
        isFromMix: Boolean = false,
        openFullPlayer: Boolean = !isFromMix
    ) {
        if (tracks.isEmpty()) return
        if (!enableOnlineFeatures.value) {
            _toastMessage.value = "Çevrimiçi dinleme şu an devre dışı."
            return
        }

        if (!isFromMix) {
            activeMixData = null
            viewModelScope.launch {
                try { themePreferences.saveLastActiveMixData("") } catch (_: Exception) {}
            }
        }

        if (openFullPlayer) {
            _openFullPlayerEvent.tryEmit(Unit)
        }

        queueInsertionCounter = 0
        val safeIndex = startIndex.coerceIn(0, (tracks.size - 1).coerceAtLeast(0))
        val startTrack = tracks[safeIndex]

        analyticsManager.logUsageMode("online")
        analyticsManager.logTrackPlay(mediaType = "online", durationSeconds = ArtworkUtils.parseDurationSeconds(startTrack.durationString))

        viewModelScope.launch {
            val isLocal = startTrack.url.startsWith("content://") || startTrack.url.startsWith("file://") || startTrack.url.startsWith("/")
            var resolvedStartAudioUrl: String? = null
            if (!isLocal) {
                val streamRes = searchRepository.getAudioStreamUrl(startTrack.videoId)
                val streamInfo = streamRes.getOrNull()
                if (streamInfo == null || (streamInfo.audioUrl.isBlank() && streamInfo.videoUrl.isBlank())) {
                    val errText = streamRes.exceptionOrNull()?.message ?: "Ses akışı başlatılamadı."
                    _toastMessage.value = errText
                    _isPlaying.value = false
                    return@launch
                }
                val rawVideoUrl = streamInfo.videoUrl
                resolvedStartAudioUrl = if (_isVideoMode.value && rawVideoUrl.isNotBlank()) {
                    if (streamInfo.audioUrl.isNotBlank() && !rawVideoUrl.contains("nk_audio_url")) {
                        Uri.parse(rawVideoUrl).buildUpon().appendQueryParameter("nk_audio_url", streamInfo.audioUrl).toString()
                    } else {
                        rawVideoUrl
                    }
                } else {
                    streamInfo.audioUrl
                }
            }

            setCurrentPlayingTrackInternal(startTrack)
            _isPlaying.value = true
            addToRecent(startTrack)

            val mediaItems = tracks.mapIndexed { index, track ->
                if (index == safeIndex && !resolvedStartAudioUrl.isNullOrBlank()) {
                    buildMediaItemForTrackFast(track, resolvedStartAudioUrl)
                } else {
                    buildMediaItemForTrackFast(track, null)
                }
            }

            mediaController?.let { controller ->
                controller.setMediaItems(mediaItems, safeIndex, 0L)
                controller.prepare()
                controller.play()
            }
        }
    }

    fun playLocalQueue(tracks: List<LocalTrack>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        queueInsertionCounter = 0
        val safeIndex = startIndex.coerceIn(0, (tracks.size - 1).coerceAtLeast(0))
        val firstTrack = tracks[safeIndex]

        _isVideoMode.value = false
        isVideoModeManuallySet = false

        analyticsManager.logUsageMode("local")
        analyticsManager.logTrackPlay(mediaType = "local", durationSeconds = ArtworkUtils.parseDurationSeconds(firstTrack.duration))

        val items = tracks.map { localTrack ->
            val mediaUri = getValidMediaUri(localTrack.uri, localTrack.filePath)
            val mimeType = inferMimeType(localTrack.uri, localTrack.filePath)

            val builder = MediaItem.Builder()
                .setUri(mediaUri)
                .setMediaId(localTrack.id.toString())
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(localTrack.title)
                        .setArtist(localTrack.artist)
                        .setArtworkUri(ArtworkUtils.parseArtworkUri(localTrack.artworkUri))
                        .build()
                )
            if (mimeType != null) {
                builder.setMimeType(mimeType)
            }
            builder.build()
        }
        mediaController?.let { controller ->
            controller.setMediaItems(items, safeIndex, 0L)
            controller.prepare()
            controller.play()
        }
        val firstDto = OnlineSearchResultDto(
            videoId = firstTrack.id.toString(),
            title = firstTrack.title,
            uploaderName = firstTrack.artist,
            durationString = firstTrack.duration,
            thumbnailUrl = firstTrack.artworkUri ?: "",
            url = firstTrack.uri
        )
        setCurrentPlayingTrackInternal(firstDto)
        _isPlaying.value = true
    }

    fun playPlaylistTracks(tracks: List<PlaylistTrackEntity>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        queueInsertionCounter = 0
        val safeIndex = startIndex.coerceIn(0, (tracks.size - 1).coerceAtLeast(0))
        val firstTrack = tracks[safeIndex]
        if (firstTrack.isLocal || firstTrack.mediaUri.startsWith("content://") || firstTrack.mediaUri.startsWith("file://") || firstTrack.mediaUri.startsWith("/")) {
            _isVideoMode.value = false
            isVideoModeManuallySet = false
        }
        val firstDto = OnlineSearchResultDto(
            videoId = firstTrack.trackId,
            title = firstTrack.title,
            uploaderName = firstTrack.artist,
            durationString = firstTrack.duration,
            thumbnailUrl = firstTrack.artworkUri ?: "",
            url = firstTrack.mediaUri
        )

        analyticsManager.logFeatureUsed("playlist")
        analyticsManager.logTrackPlay(
            mediaType = if (firstTrack.isLocal) "local" else "online",
            durationSeconds = ArtworkUtils.parseDurationSeconds(firstDto.durationString)
        )

        setCurrentPlayingTrackInternal(firstDto)
        _isPlaying.value = true

        viewModelScope.launch {
            val mediaItems = coroutineScope {
                tracks.map { track ->
                    async(Dispatchers.IO) {
                        val rawUri = track.mediaUri
                        val isOnline = !track.isLocal && !rawUri.startsWith("content://") && !rawUri.startsWith("file://") && !rawUri.startsWith("/")
                        val mediaUriStr = if (isOnline) {
                            val streamRes = searchRepository.getAudioStreamUrl(track.trackId)
                            streamRes.getOrNull()?.audioUrl ?: rawUri
                        } else {
                            rawUri
                        }
                        val validUri = getValidMediaUri(mediaUriStr)
                        val mimeType = if (!isOnline) inferMimeType(rawUri) else null

                        val builder = MediaItem.Builder()
                            .setUri(validUri)
                            .setMediaId(track.trackId)
                            .setMediaMetadata(
                                MediaMetadata.Builder()
                                    .setTitle(track.title)
                                    .setArtist(track.artist)
                                    .setArtworkUri(ArtworkUtils.parseArtworkUri(track.artworkUri))
                                    .build()
                            )
                        if (mimeType != null) {
                            builder.setMimeType(mimeType)
                        }
                        builder.build()
                    }
                }.awaitAll()
            }
            mediaController?.let { controller ->
                controller.setMediaItems(mediaItems, safeIndex, 0L)
                controller.prepare()
                controller.play()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        mediaController?.seekTo(positionMs)
    }

    fun skipToNext() {
        mediaController?.let { controller ->
            if ((controller.mediaItemCount <= 1 || !controller.hasNextMediaItem()) && _localTracks.value.size > 1 && !controller.isPlaying) {
                restorePlayerQueueOnStartup()
            }
            if (controller.hasNextMediaItem() || controller.repeatMode == Player.REPEAT_MODE_ALL) {
                controller.seekToNext()
            } else if (controller.mediaItemCount > 0) {
                controller.seekTo(0, 0L)
            }
        }
    }

    fun skipToPrevious() {
        mediaController?.let { controller ->
            if ((controller.mediaItemCount <= 1 || !controller.hasPreviousMediaItem()) && _localTracks.value.size > 1 && !controller.isPlaying) {
                restorePlayerQueueOnStartup()
            }
            if (controller.hasPreviousMediaItem()) {
                controller.seekToPrevious()
            } else if (controller.mediaItemCount > 0) {
                controller.seekTo(0, 0L)
            }
        }
    }

    fun toggleShuffle() {
        mediaController?.let { controller ->
            val nextState = !controller.shuffleModeEnabled
            controller.shuffleModeEnabled = nextState
            _isShuffleEnabled.value = nextState
            _toastMessage.value = if (nextState) "Karışık Oynat" else "Sıralı Oynat"
        }
    }

    fun toggleRepeat() {
        mediaController?.let { controller ->
            val nextMode = when (controller.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
            controller.repeatMode = nextMode
            _repeatMode.value = nextMode
            _toastMessage.value = when (nextMode) {
                Player.REPEAT_MODE_ALL -> "Tümünü Tekrar Et"
                Player.REPEAT_MODE_ONE -> "Tek Şarkı Tekrarı"
                else -> "Sıralı Oynat"
            }
        }
        updateQueueFromController()
    }

    fun skipToQueueItem(index: Int) {
        mediaController?.let { controller ->
            if (index in 0 until controller.mediaItemCount) {
                controller.seekToDefaultPosition(index)
                controller.play()
                _isPlaying.value = true
            }
        }
    }

    fun reorderQueue(fromIndex: Int, toIndex: Int) {
        val currentList = _queueItems.value.toMutableList()
        if (fromIndex in currentList.indices && toIndex in currentList.indices && fromIndex != toIndex) {
            val item = currentList.removeAt(fromIndex)
            currentList.add(toIndex, item)
            _queueItems.value = currentList

            mediaController?.let { controller ->
                if (fromIndex in 0 until controller.mediaItemCount && toIndex in 0 until controller.mediaItemCount) {
                    try {
                        controller.moveMediaItem(fromIndex, toIndex)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }
    }

    fun removeFromQueue(index: Int) {
        mediaController?.let { controller ->
            if (index in 0 until controller.mediaItemCount) {
                controller.removeMediaItem(index)
                updateQueueFromController()
                _toastMessage.value = "Sıradan kaldırıldı"
            }
        }
    }

    fun cyclePlaybackMode() {
        val controller = mediaController ?: return
        val isShuffle = controller.shuffleModeEnabled
        val repeat = controller.repeatMode

        when {
            !isShuffle && repeat == Player.REPEAT_MODE_OFF -> {
                // 1. Sequential -> 2. Repeat All
                controller.shuffleModeEnabled = false
                controller.repeatMode = Player.REPEAT_MODE_ALL
                _isShuffleEnabled.value = false
                _repeatMode.value = Player.REPEAT_MODE_ALL
                _toastMessage.value = "Tümünü Tekrar Et"
            }
            !isShuffle && repeat == Player.REPEAT_MODE_ALL -> {
                // 2. Repeat All -> 3. Repeat One
                controller.shuffleModeEnabled = false
                controller.repeatMode = Player.REPEAT_MODE_ONE
                _isShuffleEnabled.value = false
                _repeatMode.value = Player.REPEAT_MODE_ONE
                _toastMessage.value = "Tek Şarkı Tekrarı"
            }
            !isShuffle && repeat == Player.REPEAT_MODE_ONE -> {
                // 3. Repeat One -> 4. Shuffle
                controller.repeatMode = Player.REPEAT_MODE_OFF
                controller.shuffleModeEnabled = true
                _repeatMode.value = Player.REPEAT_MODE_OFF
                _isShuffleEnabled.value = true
                _toastMessage.value = "Karışık Oynat"
            }
            else -> {
                // 4. Shuffle -> 1. Sequential
                controller.shuffleModeEnabled = false
                controller.repeatMode = Player.REPEAT_MODE_OFF
                _isShuffleEnabled.value = false
                _repeatMode.value = Player.REPEAT_MODE_OFF
                _toastMessage.value = "Sıralı Oynat"
            }
        }
        updateQueueFromController()
    }

    fun toggleFavorite(track: OnlineSearchResultDto) {
        viewModelScope.launch {
            val currentlyFav = isFavorite(track)
            playlistRepository.toggleFavorite(track)
            if (currentlyFav) {
                _toastMessage.value = "Beğenilerden çıkarıldı"
            } else {
                _toastMessage.value = "Beğenilere eklendi"
            }
        }
    }

    fun toggleFavorite(track: LocalTrack) {
        val dto = OnlineSearchResultDto(
            videoId = if (!track.videoId.isNullOrBlank()) track.videoId!! else track.id.toString(),
            title = track.title,
            uploaderName = track.artist,
            durationString = track.duration,
            thumbnailUrl = track.artworkUri ?: "",
            url = track.uri
        )
        toggleFavorite(dto)
    }

    fun isFavorite(track: OnlineSearchResultDto): Boolean {
        val videoId = track.videoId
        val url = track.url
        return favorites.value.any { fav ->
            (videoId.isNotBlank() && fav.videoId == videoId) ||
            (url.isNotBlank() && fav.url == url)
        }
    }

    fun isFavorite(track: LocalTrack): Boolean {
        val videoId = track.videoId ?: track.id.toString()
        val url = track.uri
        return favorites.value.any { fav ->
            (fav.videoId.isNotBlank() && fav.videoId == videoId) ||
            (fav.url.isNotBlank() && fav.url == url)
        }
    }

    fun createPlaylist(name: String) {
        analyticsManager.logFeatureUsed("playlist")
        viewModelScope.launch {
            if (name.isNotBlank()) {
                playlistRepository.createPlaylist(name)
                _toastMessage.value = "Oynatma listesi oluşturuldu: $name"
            }
        }
    }

    fun updatePlaylistName(playlistId: Long, newName: String) {
        viewModelScope.launch {
            if (newName.isNotBlank()) {
                playlistRepository.updatePlaylistName(playlistId, newName)
                _toastMessage.value = "Oynatma listesi adı güncellendi"
            }
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            playlistRepository.deletePlaylist(playlistId)
            _toastMessage.value = "Oynatma listesi silindi"
        }
    }

    fun addTrackToPlaylist(playlistId: Long, track: OnlineSearchResultDto) {
        analyticsManager.logFeatureUsed("playlist")
        viewModelScope.launch {
            playlistRepository.addTrackToPlaylist(playlistId, track)
            _toastMessage.value = "Oynatma listesine eklendi"
        }
    }

    fun addLocalTrackToPlaylist(playlistId: Long, track: LocalTrack) {
        analyticsManager.logFeatureUsed("playlist")
        viewModelScope.launch {
            playlistRepository.addLocalTrackToPlaylist(playlistId, track)
            _toastMessage.value = "Oynatma listesine eklendi"
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        viewModelScope.launch {
            playlistRepository.removeTrackFromPlaylist(playlistId, trackId)
            _toastMessage.value = "Şarkı oynatma listesinden çıkarıldı"
        }
    }

    fun toggleTrackSelection(trackId: Long) {
        val current = _selectedTrackIds.value
        if (current.contains(trackId)) {
            _selectedTrackIds.value = current - trackId
        } else {
            _selectedTrackIds.value = current + trackId
        }
    }

    fun toggleFavoriteSelection(videoId: String) {
        val current = _selectedFavoriteVideoIds.value
        if (current.contains(videoId)) {
            _selectedFavoriteVideoIds.value = current - videoId
        } else {
            _selectedFavoriteVideoIds.value = current + videoId
        }
    }

    fun clearSelection() {
        _selectedTrackIds.value = emptySet()
        _selectedFavoriteVideoIds.value = emptySet()
    }

    fun clearFavoriteSelection() {
        _selectedFavoriteVideoIds.value = emptySet()
    }

    fun selectAllTracks(ids: List<Long>) {
        _selectedTrackIds.value = ids.toSet()
    }

    fun selectAllFavorites(videoIds: List<String>) {
        _selectedFavoriteVideoIds.value = videoIds.toSet()
    }

    fun incrementPlayCount(trackId: String) {
        if (trackId.isBlank()) return
        viewModelScope.launch {
            val current = playCounts.value.toMutableMap()
            val count = (current[trackId] ?: 0) + 1
            current[trackId] = count
            themePreferences.savePlayCounts(current)
        }
    }

    fun getPlayCount(trackId: String): Int {
        return playCounts.value[trackId] ?: 0
    }

    fun playSelectedTracks(selectedIds: Set<Long>) {
        val tracksToPlay = _localTracks.value.filter { it.id in selectedIds }
        if (tracksToPlay.isNotEmpty()) {
            playLocalQueue(tracksToPlay, 0)
            clearSelection()
            _toastMessage.value = "${tracksToPlay.size} parça oynatılıyor"
        }
    }

    fun addSelectedToFavorites(selectedIds: Set<Long>) {
        val tracks = _localTracks.value.filter { it.id in selectedIds }
        if (tracks.isNotEmpty()) {
            tracks.forEach { track ->
                val dto = localTrackToDto(track)
                if (!isFavorite(dto)) {
                    toggleFavorite(dto)
                }
            }
            clearSelection()
            _toastMessage.value = "${tracks.size} parça beğenilenlere eklendi"
        }
    }

    fun addSelectedToPlaylist(playlistId: Long, selectedIds: Set<Long>) {
        val tracks = _localTracks.value.filter { it.id in selectedIds }
        if (tracks.isNotEmpty()) {
            viewModelScope.launch {
                tracks.forEach { track ->
                    playlistRepository.addLocalTrackToPlaylist(playlistId, track)
                }
                clearSelection()
                _toastMessage.value = "${tracks.size} parça oynatma listesine eklendi"
            }
        }
    }

    fun deleteSelectedTracks(selectedIds: Set<Long>, onComplete: (() -> Unit)? = null) {
        viewModelScope.launch {
            val tracksToDelete = _localTracks.value.filter { it.id in selectedIds }
            tracksToDelete.forEach { track ->
                deleteTrack(
                    trackId = track.id.toString(),
                    uriString = track.uri,
                    filePath = track.filePath
                )
            }
            clearSelection()
            _toastMessage.value = "${tracksToDelete.size} parça silindi"
            onComplete?.invoke()
        }
    }

    fun playSelectedFavorites(selectedVideoIds: Set<String>) {
        val favsToPlay = favorites.value.filter { it.videoId in selectedVideoIds }
        if (favsToPlay.isNotEmpty()) {
            playStreamQueue(favsToPlay, 0)
            clearFavoriteSelection()
            _toastMessage.value = "${favsToPlay.size} beğenilen parça oynatılıyor"
        }
    }

    fun removeSelectedFromFavorites(selectedVideoIds: Set<String>) {
        val favsToRemove = favorites.value.filter { it.videoId in selectedVideoIds }
        if (favsToRemove.isNotEmpty()) {
            favsToRemove.forEach { track ->
                if (isFavorite(track)) {
                    toggleFavorite(track)
                }
            }
            clearFavoriteSelection()
            _toastMessage.value = "${favsToRemove.size} parça beğenilerden çıkarıldı"
        }
    }

    fun addSelectedFavoritesToPlaylist(playlistId: Long, selectedVideoIds: Set<String>) {
        val favs = favorites.value.filter { it.videoId in selectedVideoIds }
        if (favs.isNotEmpty()) {
            viewModelScope.launch {
                favs.forEach { track ->
                    playlistRepository.addTrackToPlaylist(playlistId, track)
                }
                clearFavoriteSelection()
                _toastMessage.value = "${favs.size} parça oynatma listesine eklendi"
            }
        }
    }

    fun deleteSelectedFavorites(selectedVideoIds: Set<String>, onComplete: (() -> Unit)? = null) {
        viewModelScope.launch {
            val favsToDelete = favorites.value.filter { it.videoId in selectedVideoIds }
            favsToDelete.forEach { dto ->
                deleteTrack(dto)
            }
            clearFavoriteSelection()
            _toastMessage.value = "${favsToDelete.size} parça silindi"
            onComplete?.invoke()
        }
    }

    fun getPlaylistTracks(playlistId: Long): Flow<List<PlaylistTrackEntity>> {
        return playlistRepository.getPlaylistTracks(playlistId)
    }

    private fun addToRecent(track: OnlineSearchResultDto) {
        viewModelScope.launch {
            val current = recentTracks.value.toMutableList()
            current.removeAll { it.videoId == track.videoId }
            current.add(0, track)
            themePreferences.saveRecentOnlineTracks(current.take(20))
        }
    }

    fun startDownload(track: OnlineSearchResultDto, streamUrl: String = "") {
        if (!enableOnlineFeatures.value) {
            _toastMessage.value = "İndirme özelliği devre dışı"
            return
        }

        activeDownloadDtos[track.videoId] = track

        analyticsManager.logTrackDownload(track.title)

        Log.d("SearchViewModel", "startDownload called for track: ${track.title} (videoId: ${track.videoId})")
        viewModelScope.launch {
            deletedTracksStore.removeDeletedTrack(
                trackId = track.videoId,
                filePath = null,
                contentUri = track.url,
                title = track.title
            )
            val urlToUse = if (streamUrl.isNotBlank()) streamUrl else track.url.ifBlank { track.videoId }

            val uuid = downloadRepository.startDownload(track, urlToUse)
            if (uuid != null) {
                Log.i("SearchViewModel", "Download worker enqueued instantly with UUID: $uuid for track: ${track.title}")
            } else {
                Log.i("SearchViewModel", "Track already downloaded: ${track.title}")
            }
        }
    }

    fun onDownloadClicked(track: OnlineSearchResultDto) {
        if (!enableOnlineFeatures.value) {
            _toastMessage.value = "İndirme özelliği devre dışı"
            return
        }
        viewModelScope.launch {
            val streamRes = searchRepository.getAudioStreamUrl(track.videoId)
            val audioInfo = streamRes.getOrNull()
            if (audioInfo != null && audioInfo.audioUrl.isNotBlank()) {
                startDownload(track, audioInfo.audioUrl)
            } else {
                _toastMessage.value = "Şarkı indirme bağlantısı alınamadı"
            }
        }
    }

    fun cancelDownload(videoId: String) {
        downloadRepository.cancelDownload(videoId)
    }

    fun clearToastMessage() {
        _toastMessage.value = null
    }

    private fun buildMediaItemFromLocalTrack(localTrack: LocalTrack): MediaItem {
        val mediaUri = getValidMediaUri(localTrack.uri, localTrack.filePath)
        val mimeType = inferMimeType(localTrack.uri, localTrack.filePath)

        val builder = MediaItem.Builder()
            .setUri(mediaUri)
            .setMediaId(localTrack.id.toString())
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(localTrack.title)
                    .setArtist(localTrack.artist)
                    .setArtworkUri(ArtworkUtils.parseArtworkUri(localTrack.artworkUri))
                    .build()
            )
        if (mimeType != null) {
            builder.setMimeType(mimeType)
        }
        return builder.build()
    }

    fun restorePlayerQueueOnStartup() {
        val controller = mediaController ?: return
        val localTracksList = _localTracks.value
        val restoredTrack = _currentPlayingTrack.value

        if (controller.mediaItemCount > 1) return
        if (controller.mediaItemCount == 1 && controller.isPlaying) return

        controller.playWhenReady = false

        val currentMix = activeMixData
        val startPosition = _currentPosition.value.coerceAtLeast(0L)

        // Case 1: The last played track belongs to a restored Mix or Radio!
        if (currentMix != null && currentMix.tracks.isNotEmpty()) {
            val mixTracks = currentMix.tracks
            val matchedIndex = if (restoredTrack != null) {
                mixTracks.indexOfFirst { it.videoId == restoredTrack.videoId }
            } else -1

            if (matchedIndex != -1) {
                val mediaItems = mixTracks.map { track -> buildMediaItemForTrackFast(track, null) }
                controller.setMediaItems(mediaItems, matchedIndex, startPosition)
                updateQueueFromController()
                return
            } else {
                activeMixData = null
                viewModelScope.launch {
                    try { themePreferences.saveLastActiveMixData("") } catch (_: Exception) {}
                }
            }
        }

        // Case 2: Restored track is an online track (non-mix, non-local)
        if (restoredTrack != null && restoredTrack.videoId.isNotBlank() &&
            !restoredTrack.url.startsWith("content://") &&
            !restoredTrack.url.startsWith("file://") &&
            !restoredTrack.url.startsWith("/")
        ) {
            viewModelScope.launch {
                var streamUrl: String? = null
                try {
                    val streamRes = searchRepository.getAudioStreamUrl(restoredTrack.videoId)
                    streamUrl = streamRes.getOrNull()?.audioUrl
                    if (streamUrl.isNullOrBlank()) {
                        val fallbackSearch = searchRepository.searchOnline("${restoredTrack.uploaderName} ${restoredTrack.title}").first()
                        val fallbackTrack = fallbackSearch.firstOrNull()
                        if (fallbackTrack != null) {
                            val fbStreamRes = searchRepository.getAudioStreamUrl(fallbackTrack.videoId)
                            streamUrl = fbStreamRes.getOrNull()?.audioUrl
                        }
                    }
                } catch (_: Exception) {}

                val startMediaItem = buildMediaItemForTrackFast(restoredTrack, streamUrl)
                controller.setMediaItems(listOf(startMediaItem), 0, startPosition)
                if (!streamUrl.isNullOrBlank()) {
                    controller.prepare()
                }
                updateQueueFromController()
            }
            return
        }

        // Case 3: Restored track is a local track from device storage
        if (restoredTrack != null && localTracksList.isNotEmpty()) {
            val matchedIndex = localTracksList.indexOfFirst { local ->
                local.id.toString() == restoredTrack.videoId ||
                local.uri == restoredTrack.url ||
                (local.filePath != null && local.filePath == restoredTrack.url)
            }
            if (matchedIndex != -1) {
                val items = localTracksList.map { buildMediaItemFromLocalTrack(it) }
                controller.setMediaItems(items, matchedIndex, startPosition)
                controller.prepare()
                updateQueueFromController()
                return
            }
        }

        // Fallback: If local tracks available
        if (localTracksList.isNotEmpty()) {
            val items = localTracksList.map { buildMediaItemFromLocalTrack(it) }
            controller.setMediaItems(items, 0, startPosition)
            controller.prepare()
            updateQueueFromController()
        }
    }

    fun togglePlayPause() {
        mediaController?.let { controller ->
            if (controller.currentMediaItem == null && _currentPlayingTrack.value != null) {
                restorePlayerQueueOnStartup()
                if (controller.currentMediaItem != null) {
                    controller.play()
                    _isPlaying.value = true
                } else {
                    val track = _currentPlayingTrack.value!!
                    if (track.url.isNotBlank() && !track.url.startsWith("content://") && !track.url.startsWith("file://") && !track.url.startsWith("/")) {
                        onPlayStreamClicked(track)
                    }
                }
            } else if (controller.isPlaying) {
                controller.pause()
                _isPlaying.value = false
                saveLastPlayedTrackInfo()
            } else {
                controller.play()
                _isPlaying.value = true
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        mediaController?.removeListener(playerListener)
        MediaController.releaseFuture(controllerFuture)
    }
}
