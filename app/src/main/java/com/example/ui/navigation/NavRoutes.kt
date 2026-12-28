package com.example.ui.navigation

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Reader : Screen("reader/{surahId}?initialAyah={initialAyah}") {
        fun createRoute(surahId: Int, initialAyah: Int = 1): String {
            return "reader/$surahId?initialAyah=$initialAyah"
        }
    }
    data object TranslationReader : Screen("translation_reader/{surahId}?initialAyah={initialAyah}") {
        fun createRoute(surahId: Int, initialAyah: Int = 1): String {
            return "translation_reader/$surahId?initialAyah=$initialAyah"
        }
    }
    data object TranslationInfo : Screen("translation_info")
    data object Bookmarks : Screen("bookmarks")
    data object Settings : Screen("settings")
    data object About : Screen("about")
}
