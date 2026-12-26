package com.nkapps.nkmuzik.ui.navigation

import kotlinx.serialization.Serializable

sealed class Screen {
    @Serializable
    data object Home : Screen()

    @Serializable
    data object ExploreCategories : Screen()

    @Serializable
    data class CategoryDetail(val categoryName: String) : Screen()

    @Serializable
    data object Search : Screen()

    @Serializable
    data object Library : Screen()

    @Serializable
    data object Settings : Screen()

    @Serializable
    data object Equalizer : Screen()

    @Serializable
    data object VisualSettings : Screen()

    @Serializable
    data object ProSettings : Screen()

    @Serializable
    data object AdvancedSettings : Screen()

    @Serializable
    data object About : Screen()

    @Serializable
    data object Stats : Screen()
}
