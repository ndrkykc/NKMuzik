package com.nkapps.nkmuzik.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nkapps.nkmuzik.data.analytics.AnalyticsManager
import com.nkapps.nkmuzik.data.backup.BackupImportSummary
import com.nkapps.nkmuzik.data.backup.PlaylistBackupManager
import com.nkapps.nkmuzik.data.preferences.ThemePreferences
import com.nkapps.nkmuzik.data.repository.PlaylistRepository
import com.nkapps.nkmuzik.data.scanner.LocalMediaScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import com.nkapps.nkmuzik.player.AudioFxManager
import com.nkapps.nkmuzik.player.AudioFxState
import com.nkapps.nkmuzik.player.SleepTimerController
import com.nkapps.nkmuzik.player.SleepTimerMode
import com.nkapps.nkmuzik.ui.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

import com.nkapps.nkmuzik.utils.LanguageManager

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val themePreferences: ThemePreferences,
    private val audioFxManager: AudioFxManager,
    private val sleepTimerController: SleepTimerController,
    private val analyticsManager: AnalyticsManager,
    private val playlistBackupManager: PlaylistBackupManager,
    private val localMediaScanner: LocalMediaScanner,
    private val playlistRepository: PlaylistRepository
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = themePreferences.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = themePreferences.initialThemeMode
    )

    val usageMode: StateFlow<com.nkapps.nkmuzik.data.preferences.AppUsageMode> = themePreferences.usageMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = com.nkapps.nkmuzik.data.preferences.AppUsageMode.PRO
    )

    val isFirstLaunchModeSelected: StateFlow<Boolean?> = themePreferences.isFirstLaunchModeSelected.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val isProOnboardingCompleted: StateFlow<Boolean> = themePreferences.isProOnboardingCompleted.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val isOnlineHomeLayoutEnabled: StateFlow<Boolean> = themePreferences.isOnlineHomeLayoutEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    fun saveProPreferences(
        artists: Set<String>,
        genres: Set<String>,
        isOnlineLayoutEnabled: Boolean
    ) {
        viewModelScope.launch {
            themePreferences.saveProPreferences(artists, genres, isOnlineLayoutEnabled)
        }
    }

    fun setOnlineHomeLayoutEnabled(enabled: Boolean) {
        viewModelScope.launch {
            themePreferences.setOnlineHomeLayoutEnabled(enabled)
        }
    }

    fun setFirstLaunchModeSelected(mode: com.nkapps.nkmuzik.data.preferences.AppUsageMode) {
        viewModelScope.launch {
            themePreferences.setFirstLaunchModeSelected(mode)
        }
    }

    val useBottomNavBar: StateFlow<Boolean> = themePreferences.useBottomNavBar.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = false
    )

    val showTitleSheen: StateFlow<Boolean> = themePreferences.showTitleSheen.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )



    val dynamicColor: StateFlow<Boolean> = themePreferences.dynamicColor.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val isCoverDynamicColorEnabled: StateFlow<Boolean> = themePreferences.isCoverDynamicColorEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val language: StateFlow<String> = themePreferences.language.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LanguageManager.getLanguage()
    )

    val rememberSearchHistory: StateFlow<Boolean> = themePreferences.rememberSearchHistory.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val isSearchDurationFilterEnabled: StateFlow<Boolean> = themePreferences.isSearchDurationFilterEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val showSearchArtistHeroCard: StateFlow<Boolean> = themePreferences.showSearchArtistHeroCard.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val isOnlineUnlocked: StateFlow<Boolean> = MutableStateFlow(true).asStateFlow()

    val audioFxState: StateFlow<AudioFxState> = audioFxManager.fxState

    val sleepTimerMode: StateFlow<SleepTimerMode> = sleepTimerController.timerMode
    val sleepTimerFormatted: StateFlow<String?> = sleepTimerController.formattedRemainingTime

    val homeRefreshInterval: StateFlow<com.nkapps.nkmuzik.data.preferences.HomeRefreshInterval> = themePreferences.homeRefreshInterval.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = com.nkapps.nkmuzik.data.preferences.HomeRefreshInterval.HOURS_6
    )

    fun setHomeRefreshInterval(interval: com.nkapps.nkmuzik.data.preferences.HomeRefreshInterval) {
        viewModelScope.launch {
            themePreferences.setHomeRefreshInterval(interval)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            themePreferences.setThemeMode(mode)
            if (mode == ThemeMode.LIGHT) {
                themePreferences.setCoverDynamicColorEnabled(false)
            } else if (mode == ThemeMode.DARK || mode == ThemeMode.NIGHT_BLUE) {
                themePreferences.setCoverDynamicColorEnabled(true)
            }
        }
    }

    fun setUsageMode(mode: com.nkapps.nkmuzik.data.preferences.AppUsageMode) {
        viewModelScope.launch {
            themePreferences.setUsageMode(mode)
        }
    }

    fun setUseBottomNavBar(enabled: Boolean) {
        viewModelScope.launch {
            themePreferences.setUseBottomNavBar(enabled)
        }
    }

    fun setShowTitleSheen(enabled: Boolean) {
        viewModelScope.launch {
            themePreferences.setShowTitleSheen(enabled)
        }
    }



    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            themePreferences.setDynamicColor(enabled)
        }
    }

    fun setIsCoverDynamicColorEnabled(enabled: Boolean) {
        viewModelScope.launch {
            themePreferences.setCoverDynamicColorEnabled(enabled)
        }
    }

    val miniPlayerFullStyle: StateFlow<Boolean> = themePreferences.miniPlayerFullStyle.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    fun setMiniPlayerFullStyle(enabled: Boolean) {
        viewModelScope.launch {
            themePreferences.setMiniPlayerFullStyle(enabled)
        }
    }

    fun setCoverDynamicColorEnabled(enabled: Boolean) = setIsCoverDynamicColorEnabled(enabled)

    fun setLanguage(lang: String) {
        viewModelScope.launch {
            themePreferences.setLanguage(lang)
        }
    }

    fun setRememberSearchHistory(enabled: Boolean) {
        viewModelScope.launch {
            themePreferences.setRememberSearchHistory(enabled)
        }
    }

    fun setSearchDurationFilterEnabled(enabled: Boolean) {
        viewModelScope.launch {
            themePreferences.setSearchDurationFilterEnabled(enabled)
        }
    }

    fun setShowSearchArtistHeroCard(enabled: Boolean) {
        viewModelScope.launch {
            themePreferences.setShowSearchArtistHeroCard(enabled)
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            themePreferences.clearSearchHistory()
        }
    }

    fun toggleEqualizer(enabled: Boolean) = audioFxManager.setEqualizerEnabled(enabled)
    fun selectPreset(index: Int) = audioFxManager.selectPreset(index)
    fun setBandLevel(bandIndex: Short, levelMilliBel: Short) = audioFxManager.setBandLevel(bandIndex, levelMilliBel)
    fun toggleBassBoost(enabled: Boolean) = audioFxManager.setBassBoostEnabled(enabled)
    fun setBassBoostStrength(strength: Short) = audioFxManager.setBassBoostStrength(strength)

    fun startSleepTimerMinutes(minutes: Int) = sleepTimerController.startTimer(minutes)
    fun startSleepTimerEndTrack() = sleepTimerController.setEndOfTrackMode()
    fun cancelSleepTimer() = sleepTimerController.cancelTimer()

    fun logUsageMode(mode: String) {
        analyticsManager.logUsageMode(mode)
    }

    fun logFeatureUsed(featureName: String) {
        analyticsManager.logFeatureUsed(featureName)
    }

    fun exportBackupToUri(uri: Uri, onComplete: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = playlistBackupManager.exportToUri(uri)
            onComplete(result)
        }
    }

    fun importBackupFromUri(uri: Uri, onComplete: (Result<BackupImportSummary>) -> Unit) {
        viewModelScope.launch {
            val result = playlistBackupManager.importFromUri(uri)
            onComplete(result)
        }
    }

    val minTrackDurationSeconds: StateFlow<Int> = themePreferences.minTrackDurationSeconds.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val excludedFolders: StateFlow<Set<String>> = themePreferences.excludedFolders.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptySet()
    )

    private val _availableAudioFolders = MutableStateFlow<List<String>>(emptyList())
    val availableAudioFolders: StateFlow<List<String>> = _availableAudioFolders.asStateFlow()

    fun setMinTrackDurationSeconds(seconds: Int) {
        viewModelScope.launch {
            themePreferences.setMinTrackDurationSeconds(seconds)
        }
    }

    fun toggleExcludedFolder(folderPath: String) {
        viewModelScope.launch {
            themePreferences.toggleExcludedFolder(folderPath)
        }
    }

    fun clearExcludedFolders() {
        viewModelScope.launch {
            themePreferences.clearExcludedFolders()
        }
    }

    fun loadAvailableAudioFolders() {
        viewModelScope.launch {
            _availableAudioFolders.value = localMediaScanner.scanAudioFolders()
        }
    }

    private val _listeningStats = MutableStateFlow(ListeningStatsUiState())
    val listeningStats: StateFlow<ListeningStatsUiState> = _listeningStats.asStateFlow()

    fun loadListeningStats() {
        viewModelScope.launch {
            _listeningStats.value = _listeningStats.value.copy(isLoading = true)
            val computed = withContext(Dispatchers.IO) {
                val playCounts = themePreferences.playCounts.firstOrNull() ?: emptyMap()
                val recentOnline = themePreferences.recentOnlineTracks.firstOrNull() ?: emptyList()
                val favorites = playlistRepository.getFavoriteTracks().firstOrNull() ?: emptyList()
                val playlists = playlistRepository.getAllPlaylists().firstOrNull() ?: emptyList()
                val localTracks = try {
                    localMediaScanner.scanAudioFiles()
                } catch (_: Exception) {
                    emptyList()
                }

                val knownMetadata = buildList {
                    localTracks.forEach { track ->
                        add(StatsTrackMetadata(id = track.id.toString(), title = track.title, artist = track.artist))
                    }
                    addAll(ListeningStatsCalculator.fromOnlineDtos(recentOnline))
                    addAll(ListeningStatsCalculator.fromOnlineDtos(favorites))
                }

                ListeningStatsCalculator.compute(
                    playCounts = playCounts,
                    knownTracks = knownMetadata,
                    localTrackCount = localTracks.size,
                    favoriteCount = favorites.size,
                    playlistCount = playlists.size
                )
            }
            _listeningStats.value = computed
        }
    }
}
