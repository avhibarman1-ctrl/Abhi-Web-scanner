package com.example.ui.viewmodel

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.AbhiWebScannerApp
import com.example.data.security.SecurityAndAppPreferences
import com.example.data.security.ThemePreference
import com.example.util.BiometricHelper
import com.example.util.NetworkStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import androidx.lifecycle.viewModelScope

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as AbhiWebScannerApp).container
    private val cryptoStorage = container.cryptoStorage
    private val scannerRepository = container.scannerRepository
    private val statusMediaRepository = container.statusMediaRepository

    val preferences: StateFlow<SecurityAndAppPreferences> =
        cryptoStorage.preferencesFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = SecurityAndAppPreferences(),
        )

    val networkStatus: StateFlow<NetworkStatus> = container.networkMonitor.networkStatus

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _lockError = MutableStateFlow<String?>(null)
    val lockError: StateFlow<String?> = _lockError.asStateFlow()

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    val isBiometricHardwareReady: Boolean
        get() = BiometricHelper.canAuthenticate(getApplication())

    init {
        viewModelScope.launch {
            val prefs = cryptoStorage.preferencesFlow.first()
            _isLocked.value = prefs.isPinEnabled
            scannerRepository.ensureDefaultSessions()
            statusMediaRepository.reconcileSavedMedia()
            _isInitialized.value = true
        }
    }

    fun onAppBackgrounded() {
        val prefs = preferences.value
        if (prefs.isPinEnabled && prefs.isAutoLockEnabled) {
            _isLocked.value = true
            _lockError.value = null
        }
    }

    fun verifyPin(pin: String) {
        viewModelScope.launch {
            val ok = cryptoStorage.verifyPin(pin)
            if (ok) {
                _isLocked.value = false
                _lockError.value = null
            } else {
                _lockError.value = "Incorrect PIN. Try again."
            }
        }
    }

    fun unlockWithBiometrics() {
        _isLocked.value = false
        _lockError.value = null
    }

    fun clearLockError() {
        _lockError.value = null
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch { cryptoStorage.setThemePreference(theme) }
    }

    fun setLanguage(tag: String) {
        viewModelScope.launch {
            cryptoStorage.setLanguageTag(tag)
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
        }
    }

    fun enablePin(pin: String) {
        viewModelScope.launch {
            cryptoStorage.savePin(pin)
        }
    }

    fun disablePin() {
        viewModelScope.launch {
            cryptoStorage.disablePin()
            _isLocked.value = false
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            cryptoStorage.setBiometricEnabled(enabled)
        }
    }

    fun setScreenshotBlocked(blocked: Boolean) {
        viewModelScope.launch {
            cryptoStorage.setScreenshotBlocked(blocked)
        }
    }

    fun setAutoLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            cryptoStorage.setAutoLockEnabled(enabled)
        }
    }

    fun setSaveHistoryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            cryptoStorage.setSaveHistoryEnabled(enabled)
        }
    }

    fun clearSessionsAndLogout(onComplete: () -> Unit) {
        viewModelScope.launch {
            scannerRepository.clearAllSessionsAndHistory(preferences.value.statusFolderUri)
            onComplete()
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                MainViewModel(app)
            }
        }
    }
}
