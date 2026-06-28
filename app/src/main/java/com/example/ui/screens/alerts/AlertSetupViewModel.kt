package com.example.ui.screens.alerts

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AlertDataStore
import com.example.data.model.PriceAlert
import com.example.data.repository.CryptoRepository
import com.example.service.CryptoBotService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AlertSetupViewModel(
    private val coinId: String,
    private val coinName: String,
    private val coinSymbol: String,
    private val repository: CryptoRepository,
    private val alertDataStore: AlertDataStore
) : ViewModel() {

    private val _buyPrice = MutableStateFlow("")
    val buyPrice: StateFlow<String> = _buyPrice.asStateFlow()

    private val _tokenQuantity = MutableStateFlow("")
    val tokenQuantity: StateFlow<String> = _tokenQuantity.asStateFlow()

    private val _takeProfitUsd = MutableStateFlow("")
    val takeProfitUsd: StateFlow<String> = _takeProfitUsd.asStateFlow()

    private val _stopLossUsd = MutableStateFlow("")
    val stopLossUsd: StateFlow<String> = _stopLossUsd.asStateFlow()

    private val _alertSound = MutableStateFlow("ALARM")
    val alertSound: StateFlow<String> = _alertSound.asStateFlow()

    private val _repeatInterval = MutableStateFlow(5) // Default 5 minutes
    val repeatInterval: StateFlow<Int> = _repeatInterval.asStateFlow()

    private val _currentPrice = MutableStateFlow(0.0)
    val currentPrice: StateFlow<Double> = _currentPrice.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isSaveSuccess = MutableStateFlow(false)
    val isSaveSuccess: StateFlow<Boolean> = _isSaveSuccess.asStateFlow()

    init {
        fetchCurrentPrice()
    }

    private fun fetchCurrentPrice() {
        viewModelScope.launch {
            val result = repository.getAsset(coinId)
            result.onSuccess { asset ->
                val price = asset.priceUsd?.toDoubleOrNull() ?: 0.0
                _currentPrice.value = price
                
                // Pre-fill fields with sensible defaults based on current market price
                _buyPrice.value = "%.4f".format(price)
                _takeProfitUsd.value = "%.4f".format(price * 1.1) // Default TP = +10%
                _stopLossUsd.value = "%.4f".format(price * 0.95) // Default SL = -5%
                _tokenQuantity.value = "1.0"
            }
        }
    }

    fun setBuyPrice(value: String) { _buyPrice.value = value }
    fun setTokenQuantity(value: String) { _tokenQuantity.value = value }
    fun setTakeProfitUsd(value: String) { _takeProfitUsd.value = value }
    fun setStopLossUsd(value: String) { _stopLossUsd.value = value }
    fun setAlertSound(value: String) { _alertSound.value = value }
    fun setRepeatInterval(value: Int) { _repeatInterval.value = value }

    fun saveAlert(context: Context) {
        _errorMessage.value = null
        
        val buy = _buyPrice.value.toDoubleOrNull() ?: 0.0
        val qty = _tokenQuantity.value.toDoubleOrNull() ?: 0.0
        val tp = _takeProfitUsd.value.toDoubleOrNull() ?: 0.0
        val sl = _stopLossUsd.value.toDoubleOrNull() ?: 0.0

        // Input validation
        if (buy <= 0.0 || qty <= 0.0) {
            _errorMessage.value = "Buy Price and Token Quantity must be greater than zero."
            return
        }
        if (tp <= buy) {
            _errorMessage.value = "Take Profit target must be strictly above your Buy Entry Price."
            return
        }
        if (sl >= buy) {
            _errorMessage.value = "Stop Loss threshold must be strictly below your Buy Entry Price."
            return
        }

        viewModelScope.launch {
            try {
                val newAlert = PriceAlert(
                    coinId = coinId,
                    coinName = coinName,
                    coinSymbol = coinSymbol,
                    buyPrice = buy,
                    tokenQuantity = qty,
                    takeProfitUsd = tp,
                    stopLossUsd = sl,
                    alertSound = _alertSound.value,
                    repeatEveryMinutes = _repeatInterval.value,
                    isActive = true
                )
                
                // 1. Save to DataStore
                alertDataStore.saveAlert(newAlert)
                
                // 2. Start Foreground Monitoring Service
                val serviceIntent = Intent(context, CryptoBotService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }

                _isSaveSuccess.value = true
            } catch (e: Exception) {
                _errorMessage.value = "Failed to activate monitoring bot: ${e.localizedMessage}"
            }
        }
    }
}
