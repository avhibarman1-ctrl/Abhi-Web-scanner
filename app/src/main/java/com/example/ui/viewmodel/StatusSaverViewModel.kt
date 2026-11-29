package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.AbhiWebScannerApp
import com.example.data.local.SavedMediaEntity
import com.example.data.repository.StatusMediaItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StatusSaverViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as AbhiWebScannerApp).container
    private val cryptoStorage = container.cryptoStorage
    private val statusRepo = container.statusMediaRepository

    val savedMedia: StateFlow<List<SavedMediaEntity>> =
        statusRepo.savedMediaFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    private val _folderUri = MutableStateFlow<String?>(null)
    val folderUri: StateFlow<String?> = _folderUri.asStateFlow()

    private val _statusItems = MutableStateFlow<List<StatusMediaItem>>(emptyList())
    val statusItems: StateFlow<List<StatusMediaItem>> = _statusItems.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _savingUriSet = MutableStateFlow<Set<String>>(emptySet())
    val savingUriSet: StateFlow<Set<String>> = _savingUriSet.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val suggestedInitialUri: Uri?
        get() = statusRepo.suggestedWhatsAppStatusInitialUri()

    init {
        viewModelScope.launch {
            cryptoStorage.preferencesFlow.collect { prefs ->
                _folderUri.value = prefs.statusFolderUri
                if (!prefs.statusFolderUri.isNullOrBlank()) {
                    refreshStatuses(prefs.statusFolderUri)
                } else {
                    _statusItems.value = emptyList()
                }
            }
        }
    }

    fun onFolderPicked(treeUri: Uri) {
        viewModelScope.launch {
            statusRepo.persistFolderPermission(treeUri)
            cryptoStorage.setStatusFolderUri(treeUri.toString())
            refreshStatuses(treeUri.toString())
        }
    }

    fun refreshStatuses(uriOverride: String? = _folderUri.value) {
        viewModelScope.launch {
            _isLoading.value = true
            _statusItems.value = statusRepo.loadAccessibleStatusMedia(uriOverride)
            _isLoading.value = false
        }
    }

    fun saveStatusItem(item: StatusMediaItem) {
        val key = item.uri.toString()
        if (_savingUriSet.value.contains(key)) return
        viewModelScope.launch {
            _savingUriSet.value = _savingUriSet.value + key
            val result = statusRepo.saveMediaToDevice(
                sourceUri = item.uri,
                displayName = item.displayName,
                mimeType = item.mimeType,
            )
            result.onSuccess {
                _statusItems.value = _statusItems.value.map {
                    if (it.uri == item.uri) it.copy(isAlreadySaved = true) else it
                }
                _statusMessage.value = "Saved ${item.displayName} to gallery."
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to save media."
            }
            _savingUriSet.value = _savingUriSet.value - key
        }
    }

    fun importViaPhotoPicker(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            var count = 0
            val resolver = getApplication<Application>().contentResolver
            uris.forEachIndexed { idx, uri ->
                val mime = resolver.getType(uri) ?: "image/jpeg"
                val ext = if (mime.startsWith("video/")) "mp4" else "jpg"
                val name = "Imported_${System.currentTimeMillis()}_$idx.$ext"
                val res = statusRepo.saveMediaToDevice(uri, name, mime)
                if (res.isSuccess) count++
            }
            _statusMessage.value = if (count > 0) {
                "Imported $count item(s) into Download Manager."
            } else {
                "Could not import selected media."
            }
        }
    }

    fun deleteSavedMedia(entity: SavedMediaEntity) {
        viewModelScope.launch {
            statusRepo.deleteSavedMedia(entity).onSuccess {
                _statusMessage.value = "Deleted ${entity.displayName}."
                refreshStatuses()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Unable to delete file."
            }
        }
    }

    fun reconcileSavedFiles() {
        viewModelScope.launch {
            statusRepo.reconcileSavedMedia()
        }
    }

    fun clearMessage() {
        _statusMessage.value = null
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                StatusSaverViewModel(app)
            }
        }
    }
}
