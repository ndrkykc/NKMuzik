package com.nkapps.nkmuzik.ui.home.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nkapps.nkmuzik.R

enum class TrackSortOption(@param:StringRes val labelRes: Int) {
    NAME(R.string.sort_by_name),
    DATE_ADDED(R.string.sort_by_date_added),
    PLAY_COUNT(R.string.sort_by_play_count)
}

enum class TrackFilterOption(@param:StringRes val labelRes: Int) {
    SONG(R.string.tab_songs),
    ARTIST(R.string.tab_artists),
    ALBUM(R.string.tab_albums),
    FOLDER(R.string.tab_folders)
}

@Composable
fun SortAndFilterBar(
    selectedSort: TrackSortOption,
    onSortSelected: (TrackSortOption) -> Unit,
    selectedFilter: TrackFilterOption,
    onFilterSelected: (TrackFilterOption) -> Unit,
    viewMode: Int = 0,
    onViewModeChanged: ((Int) -> Unit)? = null,
    showSortButton: Boolean = true,
    showFilterButton: Boolean = true,
    modifier: Modifier = Modifier
) {
    var showSortMenu by remember { mutableStateOf(false) }
    var showFilterMenu by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 0.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showSortButton) {
            Box {
                IconButton(
                    onClick = { showSortMenu = true },
                    modifier = Modifier.offset(x = (-8).dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = stringResource(R.string.sort_title),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false }
                ) {
                    TrackSortOption.entries.forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(option.labelRes),
                                    fontWeight = if (selectedSort == option) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier.size(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selectedSort == option) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            onClick = {
                                onSortSelected(option)
                                showSortMenu = false
                            }
                        )
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.width(1.dp))
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.offset(x = 8.dp)
        ) {
            if (showFilterButton) {
                Box {
                    IconButton(onClick = { showFilterMenu = true }) {
                        Icon(
                            imageVector = Icons.Rounded.FilterList,
                            contentDescription = stringResource(R.string.filter_title),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    DropdownMenu(
                        expanded = showFilterMenu,
                        onDismissRequest = { showFilterMenu = false }
                    ) {
                        TrackFilterOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(option.labelRes),
                                        fontWeight = if (selectedFilter == option) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier.size(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selectedFilter == option) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    onFilterSelected(option)
                                    showFilterMenu = false
                                }
                            )
                        }
                    }
                }
            }

            if (onViewModeChanged != null) {
                IconButton(onClick = {
                    val nextMode = (viewMode + 1) % 3
                    onViewModeChanged(nextMode)
                }) {
                    Icon(
                        imageVector = when (viewMode) {
                            0 -> Icons.AutoMirrored.Rounded.ViewList
                            1 -> Icons.Rounded.GridView
                            else -> Icons.Rounded.ViewStream
                        },
                        contentDescription = when (viewMode) {
                            0 -> stringResource(R.string.view_mode_list)
                            1 -> stringResource(R.string.view_mode_grid)
                            else -> stringResource(R.string.view_mode_kolay)
                        },
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
