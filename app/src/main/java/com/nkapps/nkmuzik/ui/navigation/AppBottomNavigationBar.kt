package com.nkapps.nkmuzik.ui.navigation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.nkapps.nkmuzik.R
import com.nkapps.nkmuzik.ui.common.ShortHandleSearchIcon
import com.nkapps.nkmuzik.ui.common.ShortHandleSearchIconFilled
import com.nkapps.nkmuzik.ui.theme.DeepNightBlue
import com.nkapps.nkmuzik.ui.theme.DeepNightBlueLight
import com.nkapps.nkmuzik.ui.theme.PureBlackBackground
import com.nkapps.nkmuzik.ui.theme.PureBlackSurface
import com.nkapps.nkmuzik.ui.theme.MysticGoldMat

data class BottomNavItem(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val screen: Screen
)

@Composable
fun AppBottomNavigationBar(
    currentRoute: String?,
    onNavigate: (Screen) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        BottomNavItem(
            title = stringResource(R.string.nav_home),
            selectedIcon = Icons.Filled.Home,
            unselectedIcon = Icons.Outlined.Home,
            screen = Screen.Home
        ),
        BottomNavItem(
            title = stringResource(R.string.nav_search),
            selectedIcon = ShortHandleSearchIconFilled,
            unselectedIcon = ShortHandleSearchIcon,
            screen = Screen.Search
        ),
        BottomNavItem(
            title = stringResource(R.string.nav_library),
            selectedIcon = Icons.Filled.LibraryMusic,
            unselectedIcon = Icons.Outlined.LibraryMusic,
            screen = Screen.Library
        ),
        BottomNavItem(
            title = stringResource(R.string.nav_settings),
            selectedIcon = Icons.Filled.Settings,
            unselectedIcon = Icons.Outlined.Settings,
            screen = Screen.Settings
        )
    )

    val navContainerColor = when (MaterialTheme.colorScheme.background) {
        DeepNightBlue -> DeepNightBlueLight.copy(alpha = 0.95f)
        PureBlackBackground -> PureBlackSurface.copy(alpha = 0.95f)
        else -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.95f)
    }

    NavigationBar(
        containerColor = navContainerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
    ) {
        items.forEach { item ->
            val isSelected = when (item.screen) {
                is Screen.Home -> currentRoute?.contains("Home") == true || currentRoute.isNullOrBlank()
                is Screen.Search -> currentRoute?.contains("Search") == true
                is Screen.Library -> currentRoute?.contains("Library") == true
                is Screen.Settings -> currentRoute?.contains("Settings") == true ||
                        currentRoute?.contains("Equalizer") == true ||
                        currentRoute?.contains("About") == true ||
                        currentRoute?.contains("VisualSettings") == true
                else -> false
            }

            NavigationBarItem(
                selected = isSelected,
                onClick = {
                    onNavigate(item.screen)
                },
                icon = {
                    Icon(
                        imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.title
                    )
                },
                label = {
                    Text(
                        text = item.title,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onSurface,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    indicatorColor = Color.White.copy(alpha = 0.12f),
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}
