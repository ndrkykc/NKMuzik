package com.nkapps.nkmuzik.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.ui.theme.ThemeMode
import com.nkapps.nkmuzik.utils.LanguageManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "theme_settings")

enum class AppUsageMode {
    PRO,
    KOLAY
}

enum class HomeRefreshInterval(val displayName: String, val intervalMillis: Long) {
    HOURS_1("1 Saat", 3600_000L),
    HOURS_6("6 Saat (Varsayılan)", 6 * 3600_000L),
    HOURS_12("12 Saat", 12 * 3600_000L),
    DAYS_1("1 Gün", 24 * 3600_000L),
    WEEKS_1("1 Hafta", 7 * 24 * 3600_000L),
    MANUAL("Yalnızca El İle (Manuel)", Long.MAX_VALUE)
}

data class LastPlayedTrackInfo(
    val trackId: String,
    val title: String,
    val artist: String,
    val artworkUri: String,
    val contentUri: String,
    val position: Long
)

data class SavedAudioFxConfig(
    val isEqualizerEnabled: Boolean = false,
    val selectedPresetIndex: Int = 0,
    val bandLevelsMilliBel: List<Short> = emptyList(),
    val isBassBoostEnabled: Boolean = false,
    val bassBoostStrength: Short = 0
)

@Singleton
class ThemePreferences @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val THEME_MODE_KEY = stringPreferencesKey("theme_mode")
    private val DYNAMIC_COLOR_KEY = booleanPreferencesKey("dynamic_color")
    private val COVER_DYNAMIC_COLOR_KEY = booleanPreferencesKey("cover_dynamic_color")
    private val LANGUAGE_KEY = stringPreferencesKey("app_language")
    private val USAGE_MODE_KEY = stringPreferencesKey("app_usage_mode")
    private val SHOW_TITLE_SHEEN_KEY = booleanPreferencesKey("show_title_sheen")
    private val USE_BOTTOM_NAV_BAR_KEY = booleanPreferencesKey("use_bottom_nav_bar")

    private val LAST_PLAYED_TRACK_ID = stringPreferencesKey("last_played_track_id")
    private val LAST_PLAYED_TITLE = stringPreferencesKey("last_played_title")
    private val LAST_PLAYED_ARTIST = stringPreferencesKey("last_played_artist")
    private val LAST_PLAYED_ARTWORK_URI = stringPreferencesKey("last_played_artwork_uri")
    private val LAST_PLAYED_CONTENT_URI = stringPreferencesKey("last_played_content_uri")
    private val LAST_PLAYED_POSITION = longPreferencesKey("last_played_position")
    private val IS_PLAYING_KEY = booleanPreferencesKey("is_playing_state_v1")
    
    private val HOME_VIEW_MODE_KEY = stringPreferencesKey("home_view_mode")
    private val REMEMBER_SEARCH_HISTORY_KEY = booleanPreferencesKey("remember_search_history")
    private val SEARCH_DURATION_FILTER_KEY = booleanPreferencesKey("search_duration_filter_v1")
    private val HAS_SEEN_SEARCH_SETTINGS_HINT_ANIM_KEY = booleanPreferencesKey("has_seen_search_settings_hint_anim_v1")
    private val SEARCH_HISTORY_KEY = stringPreferencesKey("search_history_json")
    private val RECENT_ONLINE_TRACKS_KEY = stringPreferencesKey("recent_online_tracks_v2")
    private val PLAY_COUNTS_KEY = stringPreferencesKey("play_counts_v2")

    // Pro Onboarding & Çevrim İçi Ana Sayfa Düzen Tercihleri
    private val PREFERRED_ARTISTS_KEY = stringPreferencesKey("preferred_artists_v1")
    private val PREFERRED_GENRES_KEY = stringPreferencesKey("preferred_genres_v1")
    private val IS_PRO_ONBOARDING_COMPLETED_KEY = booleanPreferencesKey("is_pro_onboarding_completed_v1")
    private val IS_ONLINE_HOME_LAYOUT_ENABLED_KEY = booleanPreferencesKey("is_online_home_layout_enabled_v1")
    private val PRO_ONBOARDING_TIMESTAMP_KEY = longPreferencesKey("pro_onboarding_timestamp_v1")
    private val ONLINE_TRACK_PLAY_COUNT_KEY = longPreferencesKey("online_track_play_count_v1")

    // Mağaza güvenliği için Paskalya Yumurtası (Easter Egg) / Gizli Kilit durumu
    private val IS_ONLINE_UNLOCKED = booleanPreferencesKey("is_online_unlocked")

    val initialThemeMode: ThemeMode = ThemeMode.DARK

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        val name = prefs[THEME_MODE_KEY] ?: ThemeMode.DARK.name
        try {
            ThemeMode.valueOf(name)
        } catch (e: Exception) {
            ThemeMode.DARK
        }
    }

    val dynamicColor: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[DYNAMIC_COLOR_KEY] ?: false
    }

    val isCoverDynamicColorEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[COVER_DYNAMIC_COLOR_KEY] ?: true
    }

    private val MINI_PLAYER_FULL_STYLE_KEY = booleanPreferencesKey("mini_player_full_style")
    private val SHOW_SEARCH_ARTIST_HERO_CARD_KEY = booleanPreferencesKey("show_search_artist_hero_card_v1")
    private val FAVORITE_ARTISTS_KEY = stringPreferencesKey("favorite_artists_v1")

    val favoriteArtists: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[FAVORITE_ARTISTS_KEY] ?: ""
        if (raw.isBlank()) emptySet() else raw.split(":::").map { it.trim() }.filter { it.isNotBlank() }.toSet()
    }

    suspend fun toggleFavoriteArtist(artistName: String) {
        if (artistName.isBlank()) return
        context.dataStore.edit { prefs ->
            val currentRaw = prefs[FAVORITE_ARTISTS_KEY] ?: ""
            val currentSet = if (currentRaw.isBlank()) mutableSetOf() else currentRaw.split(":::").map { it.trim() }.filter { it.isNotBlank() }.toMutableSet()
            val normalizedTarget = artistName.trim()
            val existing = currentSet.firstOrNull { it.equals(normalizedTarget, ignoreCase = true) }
            if (existing != null) {
                currentSet.remove(existing)
            } else {
                currentSet.add(normalizedTarget)
            }
            prefs[FAVORITE_ARTISTS_KEY] = currentSet.joinToString(":::")
        }
    }

    val showSearchArtistHeroCard: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[SHOW_SEARCH_ARTIST_HERO_CARD_KEY] ?: true
    }

    suspend fun setShowSearchArtistHeroCard(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[SHOW_SEARCH_ARTIST_HERO_CARD_KEY] = enabled
        }
    }

    val miniPlayerFullStyle: Flow<Boolean> = context.dataStore.data.map { prefs ->
        val usage = prefs[USAGE_MODE_KEY] ?: AppUsageMode.PRO.name
        val useBottomNav = prefs[USE_BOTTOM_NAV_BAR_KEY] ?: true
        if (usage == AppUsageMode.KOLAY.name || useBottomNav) {
            false
        } else {
            prefs[MINI_PLAYER_FULL_STYLE_KEY] ?: false
        }
    }

    suspend fun setMiniPlayerFullStyle(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[MINI_PLAYER_FULL_STYLE_KEY] = enabled
        }
    }

    val lastPlayedTrack: Flow<LastPlayedTrackInfo?> = context.dataStore.data.map { prefs ->
        val id = prefs[LAST_PLAYED_TRACK_ID] ?: return@map null
        val title = prefs[LAST_PLAYED_TITLE] ?: ""
        val artist = prefs[LAST_PLAYED_ARTIST] ?: ""
        val artworkUri = prefs[LAST_PLAYED_ARTWORK_URI] ?: ""
        val contentUri = prefs[LAST_PLAYED_CONTENT_URI] ?: ""
        val position = prefs[LAST_PLAYED_POSITION] ?: 0L
        if (id.isBlank() && title.isBlank()) null
        else LastPlayedTrackInfo(id, title, artist, artworkUri, contentUri, position)
    }

    val isPlayingState: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[IS_PLAYING_KEY] ?: false
    }

    suspend fun setIsPlayingState(isPlaying: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[IS_PLAYING_KEY] = isPlaying
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[THEME_MODE_KEY] = mode.name
        }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[DYNAMIC_COLOR_KEY] = enabled
        }
    }

    suspend fun setCoverDynamicColorEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[COVER_DYNAMIC_COLOR_KEY] = enabled
        }
    }

    val language: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[LANGUAGE_KEY] ?: LanguageManager.getInitialLanguage()
    }

    suspend fun setLanguage(lang: String) {
        context.dataStore.edit { prefs ->
            prefs[LANGUAGE_KEY] = lang
        }
    }
    
    val isOnlineUnlocked: Flow<Boolean> = kotlinx.coroutines.flow.flowOf(true)
    
    suspend fun setOnlineUnlocked(unlocked: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[IS_ONLINE_UNLOCKED] = unlocked
        }
    }

    suspend fun saveLastPlayedTrack(
        trackId: String,
        title: String,
        artist: String,
        artworkUri: String,
        contentUri: String,
        position: Long
    ) {
        context.dataStore.edit { prefs ->
            prefs[LAST_PLAYED_TRACK_ID] = trackId
            prefs[LAST_PLAYED_TITLE] = title
            prefs[LAST_PLAYED_ARTIST] = artist
            prefs[LAST_PLAYED_ARTWORK_URI] = artworkUri
            prefs[LAST_PLAYED_CONTENT_URI] = contentUri
            prefs[LAST_PLAYED_POSITION] = position
        }
    }

    private val IS_FIRST_LAUNCH_MODE_SELECTED_KEY = booleanPreferencesKey("is_first_launch_mode_selected")

    val isFirstLaunchModeSelected: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[IS_FIRST_LAUNCH_MODE_SELECTED_KEY] ?: false
    }

    suspend fun setFirstLaunchModeSelected(mode: AppUsageMode) {
        context.dataStore.edit { prefs ->
            prefs[USAGE_MODE_KEY] = mode.name
            if (mode == AppUsageMode.KOLAY) {
                prefs[USE_BOTTOM_NAV_BAR_KEY] = false
                prefs[IS_ONLINE_HOME_LAYOUT_ENABLED_KEY] = false
                prefs[IS_PRO_ONBOARDING_COMPLETED_KEY] = false
                prefs[IS_FIRST_LAUNCH_MODE_SELECTED_KEY] = true
            } else if (mode == AppUsageMode.PRO) {
                prefs[USE_BOTTOM_NAV_BAR_KEY] = true
                prefs[SHOW_TITLE_SHEEN_KEY] = true
                prefs[MINI_PLAYER_FULL_STYLE_KEY] = false
                prefs[IS_ONLINE_HOME_LAYOUT_ENABLED_KEY] = true
                prefs[IS_PRO_ONBOARDING_COMPLETED_KEY] = false
                // Keep IS_FIRST_LAUNCH_MODE_SELECTED_KEY false until saveProPreferences completes all steps!
            }
        }
    }

    val usageMode: Flow<AppUsageMode> = context.dataStore.data.map { prefs ->
        val name = prefs[USAGE_MODE_KEY] ?: AppUsageMode.PRO.name
        try {
            AppUsageMode.valueOf(name)
        } catch (e: Exception) {
            AppUsageMode.PRO
        }
    }

    val useBottomNavBar: Flow<Boolean> = context.dataStore.data.map { prefs ->
        val usage = prefs[USAGE_MODE_KEY] ?: AppUsageMode.PRO.name
        if (usage == AppUsageMode.KOLAY.name) {
            false
        } else {
            prefs[USE_BOTTOM_NAV_BAR_KEY] ?: true
        }
    }

    suspend fun setUseBottomNavBar(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val usage = prefs[USAGE_MODE_KEY] ?: AppUsageMode.PRO.name
            if (usage != AppUsageMode.KOLAY.name) {
                prefs[USE_BOTTOM_NAV_BAR_KEY] = enabled
                prefs[IS_ONLINE_HOME_LAYOUT_ENABLED_KEY] = enabled
            } else {
                prefs[USE_BOTTOM_NAV_BAR_KEY] = false
                prefs[IS_ONLINE_HOME_LAYOUT_ENABLED_KEY] = false
            }
        }
    }

    val showTitleSheen: Flow<Boolean> = kotlinx.coroutines.flow.flowOf(false)

    suspend fun setShowTitleSheen(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[SHOW_TITLE_SHEEN_KEY] = enabled
        }
    }

    suspend fun setUsageMode(mode: AppUsageMode) {
        context.dataStore.edit { prefs ->
            prefs[USAGE_MODE_KEY] = mode.name
            if (mode == AppUsageMode.KOLAY) {
                prefs[USE_BOTTOM_NAV_BAR_KEY] = false
                prefs[IS_ONLINE_HOME_LAYOUT_ENABLED_KEY] = false
            } else if (mode == AppUsageMode.PRO) {
                prefs[USE_BOTTOM_NAV_BAR_KEY] = true
                prefs[SHOW_TITLE_SHEEN_KEY] = false
                prefs[MINI_PLAYER_FULL_STYLE_KEY] = false
                prefs[IS_ONLINE_HOME_LAYOUT_ENABLED_KEY] = true
                val artists = prefs[PREFERRED_ARTISTS_KEY] ?: ""
                if (artists.isBlank()) {
                    prefs[IS_PRO_ONBOARDING_COMPLETED_KEY] = false
                }
            }
        }
    }

    val isGridViewMode: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[HOME_VIEW_MODE_KEY] == "grid"
    }

    val homeViewMode: Flow<Int> = context.dataStore.data.map { prefs ->
        when (prefs[HOME_VIEW_MODE_KEY]) {
            "grid" -> 1
            "kolay" -> 2
            else -> 0
        }
    }

    suspend fun setGridViewMode(isGrid: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[HOME_VIEW_MODE_KEY] = if (isGrid) "grid" else "list"
        }
    }

    suspend fun setHomeViewMode(mode: Int) {
        context.dataStore.edit { prefs ->
            prefs[HOME_VIEW_MODE_KEY] = when (mode) {
                1 -> "grid"
                2 -> "kolay"
                else -> "list"
            }
        }
    }

    val rememberSearchHistory: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[REMEMBER_SEARCH_HISTORY_KEY] ?: true
    }

    suspend fun setRememberSearchHistory(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[REMEMBER_SEARCH_HISTORY_KEY] = enabled
        }
    }

    val isSearchDurationFilterEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[SEARCH_DURATION_FILTER_KEY] ?: false
    }

    suspend fun setSearchDurationFilterEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[SEARCH_DURATION_FILTER_KEY] = enabled
        }
    }

    val hasSeenSearchSettingsHintAnim: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[HAS_SEEN_SEARCH_SETTINGS_HINT_ANIM_KEY] ?: false
    }

    suspend fun setHasSeenSearchSettingsHintAnim(seen: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[HAS_SEEN_SEARCH_SETTINGS_HINT_ANIM_KEY] = seen
        }
    }

    val searchHistory: Flow<List<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[SEARCH_HISTORY_KEY] ?: ""
        if (raw.isBlank()) emptyList()
        else raw.split("|||").filter { it.isNotBlank() }
    }

    suspend fun addSearchHistoryQuery(query: String) {
        if (query.isBlank()) return
        context.dataStore.edit { prefs ->
            val raw = prefs[SEARCH_HISTORY_KEY] ?: ""
            val currentList = if (raw.isBlank()) mutableListOf() else raw.split("|||").filter { it.isNotBlank() }.toMutableList()
            currentList.remove(query)
            currentList.add(0, query)
            val trimmedList = currentList.take(20)
            prefs[SEARCH_HISTORY_KEY] = trimmedList.joinToString("|||")
        }
    }

    suspend fun removeSearchHistoryQuery(query: String) {
        if (query.isBlank()) return
        context.dataStore.edit { prefs ->
            val raw = prefs[SEARCH_HISTORY_KEY] ?: ""
            if (raw.isNotBlank()) {
                val currentList = raw.split("|||").filter { it.isNotBlank() && it != query }
                prefs[SEARCH_HISTORY_KEY] = currentList.joinToString("|||")
            }
        }
    }

    suspend fun clearSearchHistory() {
        context.dataStore.edit { prefs ->
            prefs[SEARCH_HISTORY_KEY] = ""
        }
    }

    val recentOnlineTracks: Flow<List<OnlineSearchResultDto>> = context.dataStore.data.map { prefs ->
        val raw = prefs[RECENT_ONLINE_TRACKS_KEY] ?: ""
        if (raw.isBlank()) emptyList()
        else {
            raw.split("<<<>>>").mapNotNull { itemStr ->
                val parts = itemStr.split("|||")
                if (parts.size >= 6) {
                    OnlineSearchResultDto(
                        videoId = parts[0],
                        title = parts[1],
                        uploaderName = parts[2],
                        durationString = parts[3],
                        thumbnailUrl = parts[4],
                        url = parts[5]
                    )
                } else null
            }
        }
    }

    suspend fun saveRecentOnlineTracks(tracks: List<OnlineSearchResultDto>) {
        context.dataStore.edit { prefs ->
            val encoded = tracks.take(20).joinToString("<<<>>>") { track ->
                "${track.videoId}|||${track.title}|||${track.uploaderName}|||${track.durationString}|||${track.thumbnailUrl}|||${track.url}"
            }
            prefs[RECENT_ONLINE_TRACKS_KEY] = encoded
        }
    }

    val playCounts: Flow<Map<String, Int>> = context.dataStore.data.map { prefs ->
        val raw = prefs[PLAY_COUNTS_KEY] ?: ""
        if (raw.isBlank()) emptyMap()
        else {
            raw.split("<<<>>>").mapNotNull { itemStr ->
                val parts = itemStr.split("===")
                if (parts.size == 2) {
                    val count = parts[1].toIntOrNull() ?: 0
                    parts[0] to count
                } else null
            }.toMap()
        }
    }

    suspend fun savePlayCounts(counts: Map<String, Int>) {
        context.dataStore.edit { prefs ->
            val encoded = counts.entries.take(100).joinToString("<<<>>>") { (trackId, count) ->
                "$trackId===$count"
            }
            prefs[PLAY_COUNTS_KEY] = encoded
        }
    }

    private val HOME_REFRESH_INTERVAL_KEY = stringPreferencesKey("home_refresh_interval")
    private val HOME_CACHE_TIMESTAMP_KEY = longPreferencesKey("home_cache_timestamp_v4")
    private val HOME_CACHE_SEED_SECTIONS_KEY = stringPreferencesKey("home_cache_seed_sections_v4")
    private val HOME_CACHE_RADIO_SECTIONS_KEY = stringPreferencesKey("home_cache_radio_sections_v4")
    private val HOME_CACHE_ARTIST_SECTIONS_KEY = stringPreferencesKey("home_cache_artist_sections_v4")
    private val HOME_CACHE_GREATEST_HITS_KEY = stringPreferencesKey("home_cache_greatest_hits_sections_v4")
    private val HOME_CACHE_MOOD_SECTIONS_KEY = stringPreferencesKey("home_cache_mood_sections_v4")
    private val LAST_ACTIVE_MIX_DATA_KEY = stringPreferencesKey("last_active_mix_data_v4")

    val lastActiveMixData: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[LAST_ACTIVE_MIX_DATA_KEY] ?: ""
    }

    suspend fun saveLastActiveMixData(rawJson: String) {
        context.dataStore.edit { prefs ->
            prefs[LAST_ACTIVE_MIX_DATA_KEY] = rawJson
        }
    }

    val homeRefreshInterval: Flow<HomeRefreshInterval> = context.dataStore.data.map { prefs ->
        val name = prefs[HOME_REFRESH_INTERVAL_KEY] ?: HomeRefreshInterval.HOURS_6.name
        try {
            HomeRefreshInterval.valueOf(name)
        } catch (_: Exception) {
            HomeRefreshInterval.HOURS_6
        }
    }

    suspend fun setHomeRefreshInterval(interval: HomeRefreshInterval) {
        context.dataStore.edit { prefs ->
            prefs[HOME_REFRESH_INTERVAL_KEY] = interval.name
        }
    }

    val homeCacheTimestamp: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[HOME_CACHE_TIMESTAMP_KEY] ?: 0L
    }

    data class HomeCachedData(
        val seedRaw: String,
        val radioRaw: String,
        val artistRaw: String,
        val greatestHitsRaw: String = "",
        val moodSectionsRaw: String = ""
    )

    val cachedHomeData: Flow<HomeCachedData> = context.dataStore.data.map { prefs ->
        HomeCachedData(
            seedRaw = prefs[HOME_CACHE_SEED_SECTIONS_KEY] ?: "",
            radioRaw = prefs[HOME_CACHE_RADIO_SECTIONS_KEY] ?: "",
            artistRaw = prefs[HOME_CACHE_ARTIST_SECTIONS_KEY] ?: "",
            greatestHitsRaw = prefs[HOME_CACHE_GREATEST_HITS_KEY] ?: "",
            moodSectionsRaw = prefs[HOME_CACHE_MOOD_SECTIONS_KEY] ?: ""
        )
    }

    suspend fun saveHomeContentCache(
        seedRaw: String,
        radioRaw: String,
        artistRaw: String,
        greatestHitsRaw: String = "",
        moodSectionsRaw: String = "",
        timestamp: Long = System.currentTimeMillis()
    ) {
        context.dataStore.edit { prefs ->
            prefs[HOME_CACHE_SEED_SECTIONS_KEY] = seedRaw
            prefs[HOME_CACHE_RADIO_SECTIONS_KEY] = radioRaw
            prefs[HOME_CACHE_ARTIST_SECTIONS_KEY] = artistRaw
            prefs[HOME_CACHE_GREATEST_HITS_KEY] = greatestHitsRaw
            prefs[HOME_CACHE_MOOD_SECTIONS_KEY] = moodSectionsRaw
            prefs[HOME_CACHE_TIMESTAMP_KEY] = timestamp
        }
    }

    val preferredArtists: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[PREFERRED_ARTISTS_KEY] ?: ""
        if (raw.isBlank()) emptySet() else raw.split(",").toSet()
    }

    val preferredGenres: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[PREFERRED_GENRES_KEY] ?: ""
        if (raw.isBlank()) emptySet() else raw.split(",").toSet()
    }

    val isProOnboardingCompleted: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[IS_PRO_ONBOARDING_COMPLETED_KEY] ?: false
    }

    val isOnlineHomeLayoutEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        val usage = prefs[USAGE_MODE_KEY] ?: AppUsageMode.PRO.name
        val useBottomNav = prefs[USE_BOTTOM_NAV_BAR_KEY] ?: true
        if (usage == AppUsageMode.KOLAY.name || !useBottomNav) {
            false
        } else {
            prefs[IS_ONLINE_HOME_LAYOUT_ENABLED_KEY] ?: true
        }
    }

    val proOnboardingTimestamp: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[PRO_ONBOARDING_TIMESTAMP_KEY] ?: System.currentTimeMillis()
    }

    val onlineTrackPlayCount: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[ONLINE_TRACK_PLAY_COUNT_KEY] ?: 0L
    }

    suspend fun incrementOnlineTrackPlayCount() {
        context.dataStore.edit { prefs ->
            val current = prefs[ONLINE_TRACK_PLAY_COUNT_KEY] ?: 0L
            prefs[ONLINE_TRACK_PLAY_COUNT_KEY] = current + 1
        }
    }

    suspend fun saveProPreferences(
        artists: Set<String>,
        genres: Set<String>,
        isOnlineHomeLayoutEnabled: Boolean
    ) {
        context.dataStore.edit { prefs ->
            val currentMode = prefs[USAGE_MODE_KEY] ?: AppUsageMode.PRO.name
            if (currentMode != AppUsageMode.KOLAY.name) {
                prefs[USAGE_MODE_KEY] = AppUsageMode.PRO.name
                prefs[IS_ONLINE_HOME_LAYOUT_ENABLED_KEY] = isOnlineHomeLayoutEnabled
                prefs[USE_BOTTOM_NAV_BAR_KEY] = isOnlineHomeLayoutEnabled
                prefs[IS_PRO_ONBOARDING_COMPLETED_KEY] = true
            } else {
                prefs[IS_ONLINE_HOME_LAYOUT_ENABLED_KEY] = false
                prefs[USE_BOTTOM_NAV_BAR_KEY] = false
                prefs[IS_PRO_ONBOARDING_COMPLETED_KEY] = false
            }
            prefs[IS_FIRST_LAUNCH_MODE_SELECTED_KEY] = true
            prefs[PREFERRED_ARTISTS_KEY] = artists.joinToString(",")
            prefs[PREFERRED_GENRES_KEY] = genres.joinToString(",")
            prefs[PRO_ONBOARDING_TIMESTAMP_KEY] = System.currentTimeMillis()
            // Reset home content cache so home screen regenerates according to new onboarding selections!
            prefs[HOME_CACHE_SEED_SECTIONS_KEY] = ""
            prefs[HOME_CACHE_RADIO_SECTIONS_KEY] = ""
            prefs[HOME_CACHE_ARTIST_SECTIONS_KEY] = ""
            prefs[HOME_CACHE_GREATEST_HITS_KEY] = ""
            prefs[HOME_CACHE_TIMESTAMP_KEY] = 0L
        }
    }

    suspend fun setOnlineHomeLayoutEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val usage = prefs[USAGE_MODE_KEY] ?: AppUsageMode.PRO.name
            if (usage != AppUsageMode.KOLAY.name) {
                prefs[IS_ONLINE_HOME_LAYOUT_ENABLED_KEY] = enabled
                prefs[USE_BOTTOM_NAV_BAR_KEY] = enabled
                if (enabled) {
                    val artists = prefs[PREFERRED_ARTISTS_KEY] ?: ""
                    if (artists.isBlank()) {
                        prefs[IS_PRO_ONBOARDING_COMPLETED_KEY] = false
                    }
                }
            } else {
                prefs[IS_ONLINE_HOME_LAYOUT_ENABLED_KEY] = false
                prefs[USE_BOTTOM_NAV_BAR_KEY] = false
            }
        }
    }

    suspend fun setProOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[IS_PRO_ONBOARDING_COMPLETED_KEY] = completed
        }
    }

    private val AUDIO_FX_EQ_ENABLED_KEY = booleanPreferencesKey("audio_fx_eq_enabled_v1")
    private val AUDIO_FX_EQ_PRESET_KEY = intPreferencesKey("audio_fx_eq_preset_v1")
    private val AUDIO_FX_EQ_BANDS_KEY = stringPreferencesKey("audio_fx_eq_bands_v1")
    private val AUDIO_FX_BASS_ENABLED_KEY = booleanPreferencesKey("audio_fx_bass_enabled_v1")
    private val AUDIO_FX_BASS_STRENGTH_KEY = intPreferencesKey("audio_fx_bass_strength_v1")

    val savedAudioFxConfig: Flow<SavedAudioFxConfig> = context.dataStore.data.map { prefs ->
        val rawBands = prefs[AUDIO_FX_EQ_BANDS_KEY] ?: ""
        val parsedBands = if (rawBands.isBlank()) {
            emptyList()
        } else {
            rawBands.split(",").mapNotNull { it.trim().toShortOrNull() }
        }
        SavedAudioFxConfig(
            isEqualizerEnabled = prefs[AUDIO_FX_EQ_ENABLED_KEY] ?: false,
            selectedPresetIndex = prefs[AUDIO_FX_EQ_PRESET_KEY] ?: 0,
            bandLevelsMilliBel = parsedBands,
            isBassBoostEnabled = prefs[AUDIO_FX_BASS_ENABLED_KEY] ?: false,
            bassBoostStrength = (prefs[AUDIO_FX_BASS_STRENGTH_KEY] ?: 0).coerceIn(0, 1000).toShort()
        )
    }

    suspend fun saveAudioFxConfig(config: SavedAudioFxConfig) {
        context.dataStore.edit { prefs ->
            prefs[AUDIO_FX_EQ_ENABLED_KEY] = config.isEqualizerEnabled
            prefs[AUDIO_FX_EQ_PRESET_KEY] = config.selectedPresetIndex
            prefs[AUDIO_FX_EQ_BANDS_KEY] = config.bandLevelsMilliBel.joinToString(",")
            prefs[AUDIO_FX_BASS_ENABLED_KEY] = config.isBassBoostEnabled
            prefs[AUDIO_FX_BASS_STRENGTH_KEY] = config.bassBoostStrength.toInt().coerceIn(0, 1000)
        }
    }

    private val MIN_TRACK_DURATION_SECONDS_KEY = intPreferencesKey("min_track_duration_seconds_v1")
    private val EXCLUDED_FOLDERS_KEY = stringPreferencesKey("excluded_folders_v1")

    val minTrackDurationSeconds: Flow<Int> = context.dataStore.data.map { prefs ->
        (prefs[MIN_TRACK_DURATION_SECONDS_KEY] ?: 0).coerceAtLeast(0)
    }

    suspend fun setMinTrackDurationSeconds(seconds: Int) {
        context.dataStore.edit { prefs ->
            prefs[MIN_TRACK_DURATION_SECONDS_KEY] = seconds.coerceAtLeast(0)
        }
    }

    val excludedFolders: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[EXCLUDED_FOLDERS_KEY] ?: ""
        if (raw.isBlank()) {
            emptySet()
        } else {
            raw.split(":::").map { it.trim() }.filter { it.isNotBlank() }.toSet()
        }
    }

    suspend fun toggleExcludedFolder(folderPath: String) {
        val normalized = folderPath.trim().trimEnd('/', '\\')
        if (normalized.isBlank()) return
        context.dataStore.edit { prefs ->
            val currentRaw = prefs[EXCLUDED_FOLDERS_KEY] ?: ""
            val currentSet = if (currentRaw.isBlank()) {
                mutableSetOf()
            } else {
                currentRaw.split(":::").map { it.trim() }.filter { it.isNotBlank() }.toMutableSet()
            }
            val existing = currentSet.firstOrNull { it.equals(normalized, ignoreCase = true) }
            if (existing != null) {
                currentSet.remove(existing)
            } else {
                currentSet.add(normalized)
            }
            prefs[EXCLUDED_FOLDERS_KEY] = currentSet.joinToString(":::")
        }
    }

    suspend fun clearExcludedFolders() {
        context.dataStore.edit { prefs ->
            prefs[EXCLUDED_FOLDERS_KEY] = ""
        }
    }
}
