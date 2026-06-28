package com.example.data.model

import java.util.UUID

// CoinCap API response wrappers
data class CoinCapResponse(
    val data: List<CryptoAsset>,
    val timestamp: Long
)

data class SingleAssetResponse(
    val data: CryptoAsset,
    val timestamp: Long
)

data class HistoryResponse(
    val data: List<HistoryPoint>,
    val timestamp: Long
)

// Main coin model — all fields are nullable Strings from API
data class CryptoAsset(
    val id: String,
    val rank: String?,
    val symbol: String,
    val name: String,
    val priceUsd: String?,         // parse with .toDoubleOrNull() ?: 0.0
    val changePercent24Hr: String?, // parse with .toDoubleOrNull() ?: 0.0
    val marketCapUsd: String?,
    val volumeUsd24Hr: String?,
    val supply: String?,
    val maxSupply: String?          // can be null for coins like ETH
)

data class HistoryPoint(
    val priceUsd: String,
    val time: Long,
    val date: String
)

// Extension functions for safe parsing
fun String?.toPrice(): Double = this?.toDoubleOrNull() ?: 0.0
fun String?.toPct(): Double = this?.toDoubleOrNull() ?: 0.0
fun CryptoAsset.price(): Double = priceUsd.toPrice()
fun CryptoAsset.change24h(): Double = changePercent24Hr.toPct()

// User's alert model (stored locally in DataStore)
data class PriceAlert(
    val id: String = UUID.randomUUID().toString(),
    val coinId: String,           // e.g. "bitcoin"
    val coinName: String,         // e.g. "Bitcoin"
    val coinSymbol: String,       // e.g. "BTC"
    val buyPrice: Double,         // user's entry price in USD
    val tokenQuantity: Double,    // how many tokens user bought
    val takeProfitUsd: Double,    // alert fires when price >= this
    val stopLossUsd: Double,      // alert fires when price <= this
    val alertSound: String,       // "ALARM", "SIREN", "CHIME", "DEFAULT"
    val repeatEveryMinutes: Int,  // 0=once, 1, 5, 10
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val lastTriggeredAt: Long = 0L
) {
    val investedUsd: Double get() = buyPrice * tokenQuantity
    fun currentValue(currentPrice: Double) = currentPrice * tokenQuantity
    fun pnl(currentPrice: Double) = currentValue(currentPrice) - investedUsd
    fun pnlPercent(currentPrice: Double) = if (investedUsd > 0) (pnl(currentPrice) / investedUsd) * 100 else 0.0
}

enum class LogType { INFO, WARNING, PROFIT, LOSS, ERROR }

data class BotLogEntry(
    val timestamp: Long = System.currentTimeMillis(),
    val coinSymbol: String,
    val message: String,
    val type: LogType
)
