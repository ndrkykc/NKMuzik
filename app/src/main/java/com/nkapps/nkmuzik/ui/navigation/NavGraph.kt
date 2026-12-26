package com.nkapps.nkmuzik.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.nkapps.nkmuzik.ui.equalizer.EqualizerScreen
import com.nkapps.nkmuzik.ui.home.HomeScreen
import com.nkapps.nkmuzik.ui.library.LibraryScreen
import com.nkapps.nkmuzik.ui.search.OnlineSearchScreen
import com.nkapps.nkmuzik.ui.search.SearchViewModel
import com.nkapps.nkmuzik.ui.settings.SettingsScreen

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue

@Composable
fun AppNavHost(
    navController: NavHostController,
    viewModel: SearchViewModel,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home,
        modifier = modifier
    ) {
        composable<Screen.Home> {
            val useBottomNavBar by viewModel.useBottomNavBar.collectAsStateWithLifecycle()
            if (useBottomNavBar) {
                HomeScreen(
                    viewModel = viewModel,
                    onNavigateToCategoryDetail = { categoryName ->
                        navController.navigate(Screen.CategoryDetail(categoryName))
                    },
                    onNavigateToExploreCategories = {
                        navController.navigate(Screen.ExploreCategories)
                    },
                    onNavigateToSettings = {
                        navController.navigate(Screen.Settings)
                    }
                )
            } else {
                LibraryScreen(
                    searchViewModel = viewModel,
                    onPlayTrack = { localTrack ->
                        viewModel.playLocalTrack(localTrack)
                    },
                    onNavigateToSettings = {
                        navController.navigate(Screen.Settings)
                    }
                )
            }
        }
        composable<Screen.ExploreCategories> {
            com.nkapps.nkmuzik.ui.home.ExploreCategoriesScreen(
                onBack = { navController.popBackStack() },
                onSelectCategory = { categoryName ->
                    navController.navigate(Screen.CategoryDetail(categoryName))
                }
            )
        }
        composable<Screen.CategoryDetail> { backStackEntry ->
            val route: Screen.CategoryDetail = backStackEntry.toRoute()
            com.nkapps.nkmuzik.ui.home.CategoryDetailScreen(
                categoryName = route.categoryName,
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable<Screen.Search> {
            OnlineSearchScreen(
                viewModel = viewModel,
                onNavigateToCategoryDetail = { artistName ->
                    navController.navigate(Screen.CategoryDetail(artistName))
                }
            )
        }
        composable<Screen.Settings> {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onNavigateToProSettings = {
                    navController.navigate(Screen.ProSettings)
                },
                onNavigateToEqualizer = {
                    navController.navigate(Screen.Equalizer)
                },
                onNavigateToAdvancedSettings = {
                    navController.navigate(Screen.AdvancedSettings)
                },
                onNavigateToAbout = {
                    navController.navigate(Screen.About)
                },
                onNavigateToStats = {
                    navController.navigate(Screen.Stats)
                }
            )
        }
        composable<Screen.Stats> {
            com.nkapps.nkmuzik.ui.settings.StatsScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable<Screen.Equalizer> {
            EqualizerScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable<Screen.ProSettings> {
            com.nkapps.nkmuzik.ui.settings.ProSettingsScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable<Screen.AdvancedSettings> {
            com.nkapps.nkmuzik.ui.settings.AdvancedSettingsScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable<Screen.About> {
            com.nkapps.nkmuzik.ui.settings.AboutScreen(
                onBack = { navController.popBackStack() },
                onCheckForUpdates = {
                    val activity = navController.context as? com.nkapps.nkmuzik.MainActivity
                    activity?.checkUpdatesManually()
                }
            )
        }
        composable<Screen.Library> {
            LibraryScreen(
                searchViewModel = viewModel,
                onPlayTrack = { localTrack ->
                    viewModel.playLocalTrack(localTrack)
                },
                onNavigateToCategoryDetail = { artistName ->
                    navController.navigate(Screen.CategoryDetail(artistName))
                }
            )
        }
    }
}
