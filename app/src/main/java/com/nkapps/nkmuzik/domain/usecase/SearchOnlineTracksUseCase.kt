package com.nkapps.nkmuzik.domain.usecase

import com.nkapps.nkmuzik.data.model.LocalTrack
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.data.preferences.AppUsageMode
import com.nkapps.nkmuzik.data.preferences.ThemePreferences
import com.nkapps.nkmuzik.data.repository.OnlineSearchRepository
import com.nkapps.nkmuzik.ui.search.calculateOnlineTrackSearchScore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class SearchOnlineTracksUseCase @Inject constructor(
    private val onlineSearchRepository: OnlineSearchRepository,
    private val themePreferences: ThemePreferences
) {

    fun execute(query: String, localTracks: List<LocalTrack> = emptyList()): Flow<List<OnlineSearchResultDto>> {
        return combine(
            themePreferences.usageMode,
            themePreferences.isSearchDurationFilterEnabled
        ) { usageMode, enableFilter ->
            usageMode == AppUsageMode.PRO && enableFilter
        }.flatMapLatest { effectiveFilter ->
            onlineSearchRepository.searchOnline(query, effectiveFilter).map { results ->
                if (query.isBlank()) return@map results
                results
                    .map { dto -> dto to calculateOnlineTrackSearchScore(dto, query, localTracks) }
                    .sortedByDescending { (_, score) -> score }
                    .map { (dto, _) -> dto }
            }
        }
    }
}
