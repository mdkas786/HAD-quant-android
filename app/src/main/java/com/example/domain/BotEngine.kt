package com.example.domain

import com.example.data.model.BotLogEntry
import com.example.data.model.LogType
import com.example.data.model.PriceAlert
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentLinkedQueue

object BotEngine {

    private val _logs = ConcurrentLinkedQueue<BotLogEntry>()
    private val _logsFlow = MutableStateFlow<List<BotLogEntry>>(emptyList())
    val logsFlow: StateFlow<List<BotLogEntry>> = _logsFlow.asStateFlow()

    init {
        logSystem("HAD Quant Engine Initialized", LogType.INFO)
    }

    fun logSystem(message: String, type: LogType, symbol: String = "SYS") {
        val entry = BotLogEntry(
            timestamp = System.currentTimeMillis(),
            coinSymbol = symbol,
            message = message,
            type = type
        )
        _logs.add(entry)
        
        // Keep last 100 items
        while (_logs.size > 100) {
            _logs.poll()
        }
        
        _logsFlow.value = _logs.toList().reversed()
    }

    suspend fun checkAlerts(
        alerts: List<PriceAlert>,
        prices: Map<String, Double>,
        onTrigger: suspend (PriceAlert, Double, Boolean) -> Unit // Boolean: true = profit, false = loss
    ) {
        val now = System.currentTimeMillis()
        
        for (alert in alerts) {
            if (!alert.isActive) continue
            
            val currentPrice = prices[alert.coinId] ?: continue
            
            // Check Take Profit
            if (currentPrice >= alert.takeProfitUsd) {
                // Check throttle limit
                val throttleMs = alert.repeatEveryMinutes * 60 * 1000L
                if (alert.lastTriggeredAt == 0L || (throttleMs > 0 && now - alert.lastTriggeredAt >= throttleMs)) {
                    logSystem(
                        "TAKE PROFIT HIT! Price: $${String.format("%,.2f", currentPrice)} is above target $${String.format("%,.2f", alert.takeProfitUsd)}",
                        LogType.PROFIT,
                        alert.coinSymbol
                    )
                    onTrigger(alert, currentPrice, true)
                }
            }
            
            // Check Stop Loss
            if (currentPrice <= alert.stopLossUsd) {
                val throttleMs = alert.repeatEveryMinutes * 60 * 1000L
                if (alert.lastTriggeredAt == 0L || (throttleMs > 0 && now - alert.lastTriggeredAt >= throttleMs)) {
                    logSystem(
                        "STOP LOSS TRIGGERED! Price: $${String.format("%,.2f", currentPrice)} is below stop limit $${String.format("%,.2f", alert.stopLossUsd)}",
                        LogType.LOSS,
                        alert.coinSymbol
                    )
                    onTrigger(alert, currentPrice, false)
                }
            }
        }
    }
}
