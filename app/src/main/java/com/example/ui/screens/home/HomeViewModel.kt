package com.example.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AlertDataStore
import com.example.data.model.CryptoAsset
import com.example.data.repository.CryptoRepository
import com.example.service.CryptoBotService
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class HomeViewModel(
    private val repository: CryptoRepository,
    private val alertDataStore: AlertDataStore
) : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _topCoins = MutableStateFlow<List<CryptoAsset>>(emptyList())
    val topCoins: StateFlow<List<CryptoAsset>> = _topCoins.asStateFlow()

    private val _searchResults = MutableStateFlow<List<CryptoAsset>>(emptyList())
    val searchResults: StateFlow<List<CryptoAsset>> = _searchResults.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // Observe live prices from background service
    val livePrices: StateFlow<Map<String, Double>> = CryptoBotService.livePrices
    
    // Observe bot active status
    val isBotActive: StateFlow<Boolean> = CryptoBotService.isBotActive

    private var searchJob: Job? = null

    init {
        fetchTopCoins()
    }

    fun fetchTopCoins() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            val result = repository.getTopAssets(limit = 50)
            result.onSuccess { coins ->
                _topCoins.value = coins
            }.onFailure { exception ->
                _errorMessage.value = "Failed to load crypto market feeds: ${exception.localizedMessage}"
            }
            
            _isLoading.value = false
        }
    }

    @OptIn(FlowPreview::class)
    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        
        if (query.trim().isEmpty()) {
            _isSearching.value = false
            _searchResults.value = emptyList()
            return
        }

        _isSearching.value = true
        searchJob = viewModelScope.launch {
            delay(400) // Debounce delay
            val result = repository.searchAssets(query = query, limit = 15)
            result.onSuccess { coins ->
                _searchResults.value = coins
            }.onFailure {
                _searchResults.value = emptyList()
            }
            _isSearching.value = false
        }
    }

    fun clearSearch() {
        _searchQuery.value = ""
        _isSearching.value = false
        _searchResults.value = emptyList()
    }
}
