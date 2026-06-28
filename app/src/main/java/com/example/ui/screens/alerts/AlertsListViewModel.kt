package com.example.ui.screens.alerts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AlertDataStore
import com.example.data.model.BotLogEntry
import com.example.data.model.PriceAlert
import com.example.domain.BotEngine
import com.example.service.CryptoBotService
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AlertsListViewModel(
    private val alertDataStore: AlertDataStore
) : ViewModel() {

    // Observe alerts list dynamically from DataStore
    val alerts: StateFlow<List<PriceAlert>> = alertDataStore.alertsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Observe live prices directly from the running service
    val livePrices: StateFlow<Map<String, Double>> = CryptoBotService.livePrices

    // Observe active logs in memory circular buffer
    val logs: StateFlow<List<BotLogEntry>> = BotEngine.logsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleAlertActive(alertId: String, isActive: Boolean) {
        viewModelScope.launch {
            alertDataStore.toggleAlertActive(alertId, isActive)
        }
    }

    fun deleteAlert(alertId: String) {
        viewModelScope.launch {
            alertDataStore.deleteAlert(alertId)
        }
    }
}
