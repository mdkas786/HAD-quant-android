package com.example.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log
import com.example.HADQuantApplication
import com.example.data.model.LogType
import com.example.data.model.PriceAlert
import com.example.domain.BotEngine
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ConcurrentHashMap

class CryptoBotService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    
    private lateinit var appContainer: com.example.di.DependencyContainer
    private var webSocket: WebSocket? = null
    
    // Shared state of live prices, accessible by ViewModels
    companion object {
        private val _livePrices = MutableStateFlow<Map<String, Double>>(emptyMap())
        val livePrices: StateFlow<Map<String, Double>> = _livePrices.asStateFlow()
        
        private val _isBotActive = MutableStateFlow(false)
        val isBotActive: StateFlow<Boolean> = _isBotActive.asStateFlow()
    }

    private val currentPrices = ConcurrentHashMap<String, Double>()
    private var activeAlerts = listOf<PriceAlert>()
    
    private var wsJob: Job? = null
    private var fallbackPollJob: Job? = null
    private var isWebSocketConnected = false

    override fun onCreate() {
        super.onCreate()
        Log.d("CryptoBotService", "onCreate called")
        appContainer = (application as HADQuantApplication).container
        _isBotActive.value = true
        
        // 1. Start foreground immediately to satisfy OS rules
        val initialNotification = appContainer.notificationManager.buildBotNotification(0, "Initializing...")
        startForeground(com.example.notification.AlertNotificationManager.NOTIFICATION_ID_BOT, initialNotification)
        
        // 2. Observe active alerts from DataStore and manage WebSocket
        serviceScope.launch {
            appContainer.alertDataStore.alertsFlow.collectLatest { alerts ->
                val newActiveAlerts = alerts.filter { it.isActive }
                val oldActiveIds = activeAlerts.map { it.coinId }.toSet()
                val newActiveIds = newActiveAlerts.map { it.coinId }.toSet()
                
                activeAlerts = newActiveAlerts
                
                // If the set of monitored coins changed, reconnect WebSocket
                if (oldActiveIds != newActiveIds) {
                    Log.d("CryptoBotService", "Monitored set changed from $oldActiveIds to $newActiveIds. Reconnecting WS.")
                    reconnectWebSocket(newActiveIds)
                }
                
                updateForegroundNotification()
            }
        }

        // 3. Start a fallback REST polling timer in case WebSocket is disconnected or silent
        startFallbackPolling()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("CryptoBotService", "onStartCommand called")
        updateForegroundNotification()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun reconnectWebSocket(coinIds: Set<String>) {
        wsJob?.cancel()
        webSocket?.close(1000, "Reconnecting with new assets")
        isWebSocketConnected = false
        
        if (coinIds.isEmpty()) {
            BotEngine.logSystem("No active alerts to monitor via WebSocket.", LogType.INFO)
            return
        }

        wsJob = serviceScope.launch {
            var attempt = 0
            while (isActive) {
                val joinedIds = coinIds.joinToString(",")
                val url = "wss://ws.coincap.io/prices?assets=$joinedIds"
                
                BotEngine.logSystem("Connecting to Live WebSocket...", LogType.INFO)
                
                val request = Request.Builder().url(url).build()
                val listener = object : WebSocketListener() {
                    override fun onOpen(webSocket: WebSocket, response: Response) {
                        isWebSocketConnected = true
                        attempt = 0
                        BotEngine.logSystem("WebSocket Connected. Real-time stream active.", LogType.INFO)
                        updateForegroundNotification()
                    }

                    override fun onMessage(webSocket: WebSocket, text: String) {
                        serviceScope.launch {
                            try {
                                val json = JSONObject(text)
                                json.keys().forEach { coinId ->
                                    val price = json.getString(coinId).toDoubleOrNull()
                                    if (price != null) {
                                        onPriceReceived(coinId, price)
                                    }
                                }
                            } catch (e: Exception) {
                                Log.e("CryptoBotService", "Error parsing WebSocket frame", e)
                            }
                        }
                    }

                    override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                        isWebSocketConnected = false
                        BotEngine.logSystem("WebSocket Closed: $reason ($code)", LogType.WARNING)
                        updateForegroundNotification()
                    }

                    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                        isWebSocketConnected = false
                        BotEngine.logSystem("WebSocket Connection Failure: ${t.localizedMessage}", LogType.ERROR)
                        updateForegroundNotification()
                    }
                }
                
                webSocket = appContainer.okHttpClient.newWebSocket(request, listener)
                
                // Exponential backoff delay for connection retries
                attempt++
                val delayMs = (Math.pow(2.0, attempt.toDouble()) * 1000.0).toLong().coerceAtMost(60_000L)
                delay(delayMs)
            }
        }
    }

    private fun startFallbackPolling() {
        fallbackPollJob?.cancel()
        fallbackPollJob = serviceScope.launch {
            while (isActive) {
                delay(30_000) // Poll every 30 seconds as fallback
                
                if (activeAlerts.isEmpty()) continue
                
                if (!isWebSocketConnected) {
                    BotEngine.logSystem("WebSocket is inactive. Performing REST Fallback polling...", LogType.WARNING)
                    
                    activeAlerts.map { alert ->
                        launch {
                            val result = appContainer.cryptoRepository.getAsset(alert.coinId)
                            result.onSuccess { asset ->
                                val price = asset.priceUsd?.toDoubleOrNull()
                                if (price != null) {
                                    onPriceReceived(alert.coinId, price)
                                }
                            }.onFailure {
                                Log.e("CryptoBotService", "Fallback polling failed for ${alert.coinId}", it)
                            }
                        }
                    }
                }
            }
        }
    }

    private suspend fun onPriceReceived(coinId: String, price: Double) {
        currentPrices[coinId] = price
        
        // Push price to UI Flow
        _livePrices.value = currentPrices.toMap()
        
        // Perform alert verification scans
        BotEngine.checkAlerts(activeAlerts, currentPrices) { alert, triggeredPrice, isProfit ->
            // Trigger system notifications
            if (isProfit) {
                appContainer.notificationManager.fireProfitNotification(alert, triggeredPrice)
            } else {
                appContainer.notificationManager.fireLossNotification(alert, triggeredPrice)
            }
            
            // Mark last triggered and save back to store
            val updatedAlert = alert.copy(
                lastTriggeredAt = System.currentTimeMillis()
            )
            appContainer.alertDataStore.saveAlert(updatedAlert)
        }
        
        // Update notification occasionally or if price updates
        updateForegroundNotification()
    }

    private fun updateForegroundNotification() {
        val count = activeAlerts.size
        val timeStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        
        val statusText = if (currentPrices.isEmpty()) {
            "Waiting for live feed... Last check: $timeStr"
        } else {
            val summary = activeAlerts.take(2).joinToString(" | ") { alert ->
                val price = currentPrices[alert.coinId]
                val formattedPrice = if (price != null) "$${String.format("%,.2f", price)}" else "N/A"
                "${alert.coinSymbol}: $formattedPrice"
            }
            if (activeAlerts.size > 2) "$summary +${activeAlerts.size - 2} more" else summary
        }
        
        val notification = appContainer.notificationManager.buildBotNotification(count, statusText)
        val manager = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
        manager.notify(com.example.notification.AlertNotificationManager.NOTIFICATION_ID_BOT, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d("CryptoBotService", "onDestroy called")
        _isBotActive.value = false
        wsJob?.cancel()
        fallbackPollJob?.cancel()
        webSocket?.close(1000, "Service destroyed")
        serviceScope.cancel()
        
        // Restart bot via work manager or schedule if desired
        BotEngine.logSystem("HAD Quant Bot Offline.", LogType.WARNING)
    }
}
