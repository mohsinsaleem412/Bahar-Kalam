package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.AppDatabase
import com.example.data.local.QuranRepository
import com.example.data.local.ReadingModes
import com.example.data.preferences.UserPreferencesRepository
import com.example.ui.navigation.Screen
import com.example.ui.screens.about.AboutScreen
import com.example.ui.screens.bookmarks.BookmarksScreen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.reader.QuranReaderScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.translation.QuranTranslationScreen
import com.example.ui.screens.translation.TranslationInfoScreen
import com.example.ui.theme.QuranKareemTheme
import com.example.viewmodel.QuranViewModel
import com.example.viewmodel.SettingsViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getInstance(applicationContext)
        val quranRepository = QuranRepository(
            context = applicationContext,
            bookmarkDao = database.bookmarkDao(),
            lastReadDao = database.lastReadDao()
        )
        val preferencesRepository = UserPreferencesRepository(applicationContext)

        setContent {
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.Factory(preferencesRepository)
            )
            val quranViewModel: QuranViewModel = viewModel(
                factory = QuranViewModel.Factory(quranRepository)
            )

            val userPreferences by settingsViewModel.userPreferences.collectAsStateWithLifecycle()

            QuranKareemTheme(appTheme = userPreferences.theme) {
                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = Screen.Home.route
                ) {
                    // Home Screen with Reading (Arabic) and With Translation tabs
                    composable(Screen.Home.route) {
                        HomeScreen(
                            viewModel = quranViewModel,
                            onNavigateToSurah = { surahId, initialAyah ->
                                navController.navigate(Screen.Reader.createRoute(surahId, initialAyah))
                            },
                            onNavigateToTranslationSurah = { surahId, initialAyah ->
                                navController.navigate(Screen.TranslationReader.createRoute(surahId, initialAyah))
                            },
                            onNavigateToBookmarks = {
                                navController.navigate(Screen.Bookmarks.route)
                            },
                            onNavigateToSettings = {
                                navController.navigate(Screen.Settings.route)
                            },
                            onNavigateToAbout = {
                                navController.navigate(Screen.About.route)
                            },
                            onNavigateToTranslationInfo = {
                                navController.navigate(Screen.TranslationInfo.route)
                            },
                            showWelcomeDialog = !userPreferences.hasSeenWelcomeErrorReportDialog,
                            urduFont = userPreferences.urduTranslationFont,
                            onDismissWelcomeDialog = {
                                settingsViewModel.dismissWelcomeErrorReportDialog()
                            }
                        )
                    }

                    // Arabic Continuous Reader Screen
                    composable(
                        route = Screen.Reader.route,
                        arguments = listOf(
                            navArgument("surahId") { type = NavType.IntType },
                            navArgument("initialAyah") {
                                type = NavType.IntType
                                defaultValue = 1
                            }
                        )
                    ) { backStackEntry ->
                        val surahId = backStackEntry.arguments?.getInt("surahId") ?: 1
                        val initialAyah = backStackEntry.arguments?.getInt("initialAyah") ?: 1

                        QuranReaderScreen(
                            surahId = surahId,
                            initialAyah = initialAyah,
                            viewModel = quranViewModel,
                            userPreferences = userPreferences,
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                            onNavigateToSurah = { nextSurahId ->
                                navController.navigate(Screen.Reader.createRoute(nextSurahId, 1)) {
                                    popUpTo(Screen.Reader.route) { inclusive = true }
                                }
                            }
                        )
                    }

                    // Quran With Translation Reader Screen
                    composable(
                        route = Screen.TranslationReader.route,
                        arguments = listOf(
                            navArgument("surahId") { type = NavType.IntType },
                            navArgument("initialAyah") {
                                type = NavType.IntType
                                defaultValue = 1
                            }
                        )
                    ) { backStackEntry ->
                        val surahId = backStackEntry.arguments?.getInt("surahId") ?: 1
                        val initialAyah = backStackEntry.arguments?.getInt("initialAyah") ?: 1

                        QuranTranslationScreen(
                            surahId = surahId,
                            initialAyah = initialAyah,
                            viewModel = quranViewModel,
                            userPreferences = userPreferences,
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                            onNavigateToSurah = { nextSurahId ->
                                navController.navigate(Screen.TranslationReader.createRoute(nextSurahId, 1)) {
                                    popUpTo(Screen.TranslationReader.route) { inclusive = true }
                                }
                            },
                            onNavigateToTranslationInfo = {
                                navController.navigate(Screen.TranslationInfo.route)
                            },
                            onSwitchToArabicReading = { sId, aId ->
                                navController.navigate(Screen.Reader.createRoute(sId, aId)) {
                                    popUpTo(Screen.TranslationReader.route) { inclusive = true }
                                }
                            },
                            onUpdateArabicFontSize = { size -> settingsViewModel.setFontSize(size) },
                            onUpdateArabicFont = { font -> settingsViewModel.setFont(font) },
                            onUpdateUrduFontSize = { size -> settingsViewModel.setUrduTranslationFontSize(size) },
                            onUpdateUrduFont = { font -> settingsViewModel.setUrduTranslationFont(font) }
                        )
                    }

                    // Translation Info Screen
                    composable(Screen.TranslationInfo.route) {
                        TranslationInfoScreen(
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    // Bookmarks Screen
                    composable(Screen.Bookmarks.route) {
                        BookmarksScreen(
                            viewModel = quranViewModel,
                            userPreferences = userPreferences,
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToSurah = { surahId, ayahId, readingMode ->
                                if (readingMode == ReadingModes.READING_WITH_TRANSLATION) {
                                    navController.navigate(Screen.TranslationReader.createRoute(surahId, ayahId))
                                } else {
                                    navController.navigate(Screen.Reader.createRoute(surahId, ayahId))
                                }
                            }
                        )
                    }

                    // Settings Screen
                    composable(Screen.Settings.route) {
                        SettingsScreen(
                            viewModel = settingsViewModel,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    // About Screen
                    composable(Screen.About.route) {
                        AboutScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToTranslationInfo = {
                                navController.navigate(Screen.TranslationInfo.route)
                            }
                        )
                    }
                }
            }
        }
    }
}
