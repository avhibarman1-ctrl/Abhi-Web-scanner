package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.AbhiWebScannerApp
import com.example.data.local.DirectChatLogEntity
import com.example.data.model.CountryCode
import com.example.data.model.CountryCodes
import com.example.util.BrowserHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DirectChatViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as AbhiWebScannerApp).container
    private val scannerRepository = container.scannerRepository
    private val cryptoStorage = container.cryptoStorage

    val recentLogs: StateFlow<List<DirectChatLogEntity>> =
        scannerRepository.directChatLogs.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    private val _selectedCountry = MutableStateFlow(CountryCodes.all.first())
    val selectedCountry: StateFlow<CountryCode> = _selectedCountry.asStateFlow()

    private val _phoneNumber = MutableStateFlow("")
    val phoneNumber: StateFlow<String> = _phoneNumber.asStateFlow()

    private val _messageText = MutableStateFlow("")
    val messageText: StateFlow<String> = _messageText.asStateFlow()

    private val _errorText = MutableStateFlow<String?>(null)
    val errorText: StateFlow<String?> = _errorText.asStateFlow()

    fun selectCountry(country: CountryCode) {
        _selectedCountry.value = country
    }

    fun updatePhoneNumber(input: String) {
        val filtered = input.filter { it.isDigit() }.take(15)
        _phoneNumber.value = filtered
        _errorText.value = null
    }

    fun updateMessageText(input: String) {
        _messageText.value = input
    }

    fun applyRecentLog(log: DirectChatLogEntity) {
        val matched = CountryCodes.all.firstOrNull { it.dialCode == log.dialCode }
        if (matched != null) {
            _selectedCountry.value = matched
        }
        _phoneNumber.value = log.phoneNumber
        _errorText.value = null
    }

    fun deleteLog(id: Long) {
        viewModelScope.launch { scannerRepository.deleteDirectChatLog(id) }
    }

    fun launchChat(useBusiness: Boolean) {
        val cleanPhone = _phoneNumber.value.trimStart('0')
        if (cleanPhone.length !in 6..15) {
            _errorText.value = "Please enter a valid phone number (6 to 15 digits)."
            return
        }
        val country = _selectedCountry.value
        val fullDigits = "${country.dialCode}$cleanPhone"
        val msg = _messageText.value

        BrowserHelper.openDirectChat(
            context = getApplication(),
            fullDigits = fullDigits,
            message = msg,
            useBusiness = useBusiness,
        ).onSuccess {
            viewModelScope.launch {
                val prefs = cryptoStorage.preferencesFlow.first()
                if (prefs.saveHistoryEnabled) {
                    scannerRepository.logDirectChat(
                        countryName = country.name,
                        dialCode = country.dialCode,
                        phoneNumber = cleanPhone,
                        messagePreview = msg,
                    )
                }
            }
        }.onFailure { err ->
            _errorText.value = err.localizedMessage ?: "Unable to open WhatsApp or browser."
        }
    }

    fun clearError() {
        _errorText.value = null
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                DirectChatViewModel(app)
            }
        }
    }
}
