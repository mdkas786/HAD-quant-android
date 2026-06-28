package com.example.ui.screens.portfolio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AlertDataStore
import com.example.data.model.PriceAlert
import com.example.service.CryptoBotService
import kotlinx.coroutines.flow.*

class PortfolioViewModel(
    private val alertDataStore: AlertDataStore
) : ViewModel() {

    // List of alerts (acts as assets purchased)
    val alerts: StateFlow<List<PriceAlert>> = alertDataStore.alertsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Live price updates
    val livePrices: StateFlow<Map<String, Double>> = CryptoBotService.livePrices

    // Dynamic Portfolio Summary state
    val portfolioState: StateFlow<PortfolioSummary> = combine(alerts, livePrices) { alertList, currentPrices ->
        var totalInvested = 0.0
        var totalCurrentValue = 0.0
        val items = mutableListOf<PortfolioItem>()

        alertList.forEach { alert ->
            val invested = alert.investedUsd
            val currentPrice = currentPrices[alert.coinId] ?: alert.buyPrice
            val currentVal = alert.currentValue(currentPrice)
            val pnl = currentVal - invested
            val pnlPct = if (invested > 0) (pnl / invested) * 100 else 0.0

            totalInvested += invested
            totalCurrentValue += currentVal

            items.add(
                PortfolioItem(
                    coinId = alert.coinId,
                    coinName = alert.coinName,
                    coinSymbol = alert.coinSymbol,
                    quantity = alert.tokenQuantity,
                    buyPrice = alert.buyPrice,
                    currentPrice = currentPrice,
                    investedValue = invested,
                    currentValue = currentVal,
                    pnl = pnl,
                    pnlPercent = pnlPct
                )
            )
        }

        val overallPnL = totalCurrentValue - totalInvested
        val overallPnLPct = if (totalInvested > 0) (overallPnL / totalInvested) * 100 else 0.0

        PortfolioSummary(
            totalInvested = totalInvested,
            totalCurrentValue = totalCurrentValue,
            overallPnL = overallPnL,
            overallPnLPercent = overallPnLPct,
            items = items
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PortfolioSummary())
}

data class PortfolioSummary(
    val totalInvested: Double = 0.0,
    val totalCurrentValue: Double = 0.0,
    val overallPnL: Double = 0.0,
    val overallPnLPercent: Double = 0.0,
    val items: List<PortfolioItem> = emptyList()
)

data class PortfolioItem(
    val coinId: String,
    val coinName: String,
    val coinSymbol: String,
    val quantity: Double,
    val buyPrice: Double,
    val currentPrice: Double,
    val investedValue: Double,
    val currentValue: Double,
    val pnl: Double,
    val pnlPercent: Double
)
