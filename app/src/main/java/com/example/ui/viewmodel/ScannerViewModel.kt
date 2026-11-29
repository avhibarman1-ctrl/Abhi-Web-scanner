package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.AbhiWebScannerApp
import com.example.data.local.ScanHistoryEntity
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class QrCategory {
    WHATSAPP_LINK,
    WHATSAPP_WEB_TOKEN,
    WEB_URL,
    TEXT_OR_OTHER,
}

data class ScannedQrResult(
    val rawValue: String,
    val category: QrCategory,
)

class ScannerViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as AbhiWebScannerApp).container
    private val scannerRepository = container.scannerRepository
    private val cryptoStorage = container.cryptoStorage

    val scanHistory: StateFlow<List<ScanHistoryEntity>> =
        scannerRepository.scanHistory.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    private val _scannedResult = MutableStateFlow<ScannedQrResult?>(null)
    val scannedResult: StateFlow<ScannedQrResult?> = _scannedResult.asStateFlow()

    private val _imageScanMessage = MutableStateFlow<String?>(null)
    val imageScanMessage: StateFlow<String?> = _imageScanMessage.asStateFlow()

    fun onQrDetected(rawValue: String) {
        if (rawValue.isBlank()) return
        if (_scannedResult.value?.rawValue == rawValue) return

        val category = classifyQr(rawValue)
        _scannedResult.value = ScannedQrResult(rawValue = rawValue, category = category)

        viewModelScope.launch {
            val prefs = cryptoStorage.preferencesFlow.first()
            if (prefs.saveHistoryEnabled) {
                scannerRepository.logScan(rawValue, category.name)
            }
        }
    }

    fun decodeFromImageUri(uri: Uri) {
        val context = getApplication<Application>()
        runCatching {
            val image = InputImage.fromFilePath(context, uri)
            val options = BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build()
            val scanner = BarcodeScanning.getClient(options)
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    val raw = barcodes.firstOrNull()?.rawValue
                    if (!raw.isNullOrBlank()) {
                        onQrDetected(raw)
                    } else {
                        _imageScanMessage.value = "No QR code detected in the selected image."
                    }
                }
                .addOnFailureListener { e ->
                    _imageScanMessage.value = e.localizedMessage ?: "Failed to decode image."
                }
        }.onFailure { e ->
            _imageScanMessage.value = e.localizedMessage ?: "Unable to read selected image."
        }
    }

    fun clearScannedResult() {
        _scannedResult.value = null
    }

    fun clearImageScanMessage() {
        _imageScanMessage.value = null
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { scannerRepository.deleteScan(id) }
    }

    private fun classifyQr(raw: String): QrCategory {
        val trimmed = raw.trim()
        return when {
            trimmed.contains("wa.me/", ignoreCase = true) ||
                trimmed.contains("chat.whatsapp.com/", ignoreCase = true) ||
                trimmed.startsWith("whatsapp://", ignoreCase = true) -> QrCategory.WHATSAPP_LINK

            trimmed.startsWith("1@") || trimmed.startsWith("2@") -> QrCategory.WHATSAPP_WEB_TOKEN

            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) -> QrCategory.WEB_URL

            else -> QrCategory.TEXT_OR_OTHER
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                ScannerViewModel(app)
            }
        }
    }
}
