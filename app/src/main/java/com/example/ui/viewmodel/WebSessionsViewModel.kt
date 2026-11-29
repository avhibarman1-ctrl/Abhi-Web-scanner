package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.AbhiWebScannerApp
import com.example.data.local.WebSessionEntity
import com.example.util.BrowserHelper
import com.example.util.InstalledBrowser
import com.example.util.NetworkStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WebSessionsViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as AbhiWebScannerApp).container
    private val scannerRepository = container.scannerRepository
    private val networkMonitor = container.networkMonitor

    val sessions: StateFlow<List<WebSessionEntity>> =
        scannerRepository.webSessions.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val networkStatus: StateFlow<NetworkStatus> = networkMonitor.networkStatus

    private val _installedBrowsers = MutableStateFlow<List<InstalledBrowser>>(emptyList())
    val installedBrowsers: StateFlow<List<InstalledBrowser>> = _installedBrowsers.asStateFlow()

    private val _eventMessage = MutableStateFlow<String?>(null)
    val eventMessage: StateFlow<String?> = _eventMessage.asStateFlow()

    init {
        refreshInstalledBrowsers()
    }

    fun refreshInstalledBrowsers() {
        _installedBrowsers.value = BrowserHelper.getInstalledBrowsers(getApplication())
    }

    fun createSession(label: String, browser: InstalledBrowser?, accentIndex: Int) {
        viewModelScope.launch {
            scannerRepository.createSession(
                label = label,
                browserPackage = browser?.packageName,
                browserName = browser?.displayName ?: "Custom Tab (Default Browser)",
                accentIndex = accentIndex,
            )
        }
    }

    fun launchSession(session: WebSessionEntity, overrideBrowser: InstalledBrowser? = null) {
        networkMonitor.refresh()
        if (!networkMonitor.networkStatus.value.isConnected) {
            _eventMessage.value = "You are offline. Connect to Wi-Fi or mobile data before opening WhatsApp Web."
            return
        }
        val pkg = overrideBrowser?.packageName ?: session.browserPackage
        val browserName = overrideBrowser?.displayName ?: session.browserName
        val result = BrowserHelper.launchWhatsAppWebSession(getApplication(), pkg)
        result.onSuccess {
            viewModelScope.launch {
                scannerRepository.markSessionLaunched(session.id, pkg, browserName)
            }
            _eventMessage.value = "Opened web.whatsapp.com ($browserName). Enable 'Desktop site' in browser menu if prompted."
        }.onFailure { err ->
            _eventMessage.value = err.localizedMessage ?: "No compatible browser found on this device."
        }
    }

    fun openOfficialWhatsApp(business: Boolean = false) {
        BrowserHelper.openOfficialWhatsAppApp(getApplication(), business).onFailure {
            _eventMessage.value = if (business) {
                "WhatsApp Business is not installed on this device."
            } else {
                "WhatsApp is not installed on this device."
            }
        }
    }

    fun deleteSession(id: Long) {
        viewModelScope.launch { scannerRepository.deleteSession(id) }
    }

    fun clearEventMessage() {
        _eventMessage.value = null
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                WebSessionsViewModel(app)
            }
        }
    }
}
