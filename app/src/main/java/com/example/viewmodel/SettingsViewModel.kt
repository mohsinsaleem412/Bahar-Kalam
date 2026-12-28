package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.preferences.AppTheme
import com.example.data.preferences.ArabicFont
import com.example.data.preferences.QuranTextColor
import com.example.data.preferences.UrduFont
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    val userPreferences: StateFlow<UserPreferences> = preferencesRepository.userPreferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferences()
        )

    fun setTheme(theme: AppTheme) {
        viewModelScope.launch {
            preferencesRepository.setTheme(theme)
        }
    }

    fun setFont(font: ArabicFont) {
        viewModelScope.launch {
            preferencesRepository.setFont(font)
        }
    }

    fun setFontSize(fontSizeSp: Int) {
        viewModelScope.launch {
            preferencesRepository.setFontSize(fontSizeSp)
        }
    }

    fun setUrduTranslationFontSize(fontSizeSp: Int) {
        viewModelScope.launch {
            preferencesRepository.setUrduTranslationFontSize(fontSizeSp)
        }
    }

    fun setUrduTranslationFont(font: UrduFont) {
        viewModelScope.launch {
            preferencesRepository.setUrduTranslationFont(font)
        }
    }

    fun setTextColor(textColor: QuranTextColor) {
        viewModelScope.launch {
            preferencesRepository.setTextColor(textColor)
        }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setKeepScreenOn(enabled)
        }
    }

    fun dismissWelcomeErrorReportDialog() {
        viewModelScope.launch {
            preferencesRepository.setHasSeenWelcomeErrorReportDialog(true)
        }
    }

    class Factory(private val repository: UserPreferencesRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(repository) as T
        }
    }
}
