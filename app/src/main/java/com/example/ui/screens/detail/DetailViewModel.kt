package com.example.ui.screens.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CryptoAsset
import com.example.data.model.HistoryPoint
import com.example.data.repository.CryptoRepository
import com.example.domain.PriceAnalyzer
import com.example.domain.TradingSignal
import com.example.service.CryptoBotService
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class DetailViewModel(
    private val coinId: String,
    private val repository: CryptoRepository
) : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _coinDetails = MutableStateFlow<CryptoAsset?>(null)
    val coinDetails: StateFlow<CryptoAsset?> = _coinDetails.asStateFlow()

    private val _historyPoints = MutableStateFlow<List<HistoryPoint>>(emptyList())
    val historyPoints: StateFlow<List<HistoryPoint>> = _historyPoints.asStateFlow()

    private val _tradingSignal = MutableStateFlow<TradingSignal?>(null)
    val tradingSignal: StateFlow<TradingSignal?> = _tradingSignal.asStateFlow()

    private val _selectedInterval = MutableStateFlow("h1") // Default: 24H
    val selectedInterval: StateFlow<String> = _selectedInterval.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // Observe live prices from background service as stream overrides
    val livePrices: StateFlow<Map<String, Double>> = CryptoBotService.livePrices

    init {
        loadData()
    }

    fun loadData() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            // 1. Fetch asset detail description
            val assetResult = repository.getAsset(coinId)
            assetResult.onSuccess { asset ->
                _coinDetails.value = asset
                
                // 2. Fetch price chart history
                fetchHistory(_selectedInterval.value)
            }.onFailure { exception ->
                _errorMessage.value = "Failed to load coin profile details: ${exception.localizedMessage}"
                _isLoading.value = false
            }
        }
    }

    fun selectInterval(interval: String) {
        if (_selectedInterval.value == interval) return
        _selectedInterval.value = interval
        viewModelScope.launch {
            _isLoading.value = true
            fetchHistory(interval)
        }
    }

    private suspend fun fetchHistory(interval: String) {
        val now = System.currentTimeMillis()
        val start = when (interval) {
            "m5" -> now - 3600000L // 1H (5 min interval)
            "h1" -> now - 86400000L // 24H (1 hr interval)
            "h6" -> now - 604800000L // 7D (6 hr interval)
            "d1" -> now - 2592000000L // 30D (1 day interval)
            else -> now - 86400000L
        }

        val result = repository.getAssetHistory(id = coinId, interval = interval, start = start, end = now)
        result.onSuccess { points ->
            _historyPoints.value = points
            
            // Calculate quantitative signals
            val pricesList = points.mapNotNull { it.priceUsd.toDoubleOrNull() }
            if (pricesList.isNotEmpty()) {
                _tradingSignal.value = PriceAnalyzer.generateSignal(pricesList)
            }
        }.onFailure { exception ->
            _errorMessage.value = "Failed to load historical charts: ${exception.localizedMessage}"
        }
        _isLoading.value = false
    }
}
