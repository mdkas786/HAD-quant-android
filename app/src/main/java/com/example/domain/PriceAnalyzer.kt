package com.example.domain

import com.example.data.model.HistoryPoint
import kotlin.math.min

object PriceAnalyzer {

    // RSI — Relative Strength Index
    fun computeRSI(prices: List<Double>, period: Int = 14): Double {
        if (prices.size < period + 1) return 50.0
        var gains = 0.0
        var losses = 0.0
        for (i in prices.size - period until prices.size) {
            val change = prices[i] - prices[i - 1]
            if (change > 0) {
                gains += change
            } else {
                losses -= change
            }
        }
        val avgGain = gains / period
        val avgLoss = losses / period
        if (avgLoss == 0.0) return 100.0
        val rs = avgGain / avgLoss
        return 100.0 - (100.0 / (1.0 + rs))
    }

    // EMA — Exponential Moving Average
    fun computeEMA(prices: List<Double>, period: Int): List<Double> {
        if (prices.isEmpty()) return emptyList()
        val k = 2.0 / (period + 1)
        val ema = mutableListOf(prices[0])
        for (i in 1 until prices.size) {
            ema.add(prices[i] * k + ema[i - 1] * (1 - k))
        }
        return ema
    }

    // MACD
    fun computeMACD(prices: List<Double>): Triple<List<Double>, List<Double>, List<Double>> {
        val ema12 = computeEMA(prices, 12)
        val ema26 = computeEMA(prices, 26)
        val minSize = min(ema12.size, ema26.size)
        
        val macdLine = (0 until minSize).map { ema12[it] - ema26[it] }
        val signalLine = computeEMA(macdLine, 9)
        
        val histSize = min(macdLine.size, signalLine.size)
        val histogram = (0 until histSize).map { macdLine[it] - signalLine[it] }
        
        return Triple(macdLine, signalLine, histogram)
    }

    // Bollinger Bands
    fun computeBollingerBands(prices: List<Double>, period: Int = 20): Triple<List<Double>, List<Double>, List<Double>> {
        if (prices.size < period) {
            val middle = List(prices.size) { prices.average() }
            return Triple(middle, middle, middle)
        }
        
        val middle = prices.windowed(period) { it.average() }
        val upper = prices.windowed(period) { window ->
            val avg = window.average()
            val stdDev = Math.sqrt(window.sumOf { (it - avg) * (it - avg) } / period)
            avg + 2 * stdDev
        }
        val lower = prices.windowed(period) { window ->
            val avg = window.average()
            val stdDev = Math.sqrt(window.sumOf { (it - avg) * (it - avg) } / period)
            avg - 2 * stdDev
        }
        
        // Pad the start with average to keep the same size as input prices
        val paddedMiddle = List(period - 1) { prices.take(period).average() } + middle
        val paddedUpper = List(period - 1) { prices.take(period).average() } + upper
        val paddedLower = List(period - 1) { prices.take(period).average() } + lower
        
        return Triple(paddedUpper, paddedMiddle, paddedLower)
    }

    // Combined signal generator
    fun generateSignal(prices: List<Double>): TradingSignal {
        if (prices.size < 5) {
            return TradingSignal(
                action = SignalAction.HOLD,
                confidence = 50,
                rsi = 50.0,
                macdBullish = false,
                macdBearish = false,
                reasoning = "Insufficient price history data to generate custom signals. HAD Quant needs more data points."
            )
        }
        
        val rsi = computeRSI(prices)
        val (macdLine, signalLine, histogram) = computeMACD(prices)
        
        val macdBull = histogram.size >= 2 && histogram.last() > 0 && histogram[histogram.size - 2] < 0
        val macdBear = histogram.size >= 2 && histogram.last() < 0 && histogram[histogram.size - 2] > 0
        
        val currentPrice = prices.last()
        val (_, middleBands, _) = computeBollingerBands(prices)
        val middleBand = middleBands.lastOrNull() ?: currentPrice
        
        var score = 50
        when {
            rsi < 30 && macdBull -> score = 90  // Strong BUY
            rsi < 40 && macdBull -> score = 75  // BUY
            rsi < 30 -> score = 65              // Oversold bounce
            rsi > 70 && macdBear -> score = 15  // Strong SELL (represented as low buy confidence, or high sell confidence)
            rsi > 60 && macdBear -> score = 25  // SELL
            rsi > 70 -> score = 35              // Overbought caution
        }
        
        val action = when {
            score >= 65 -> SignalAction.BUY
            score <= 35 -> SignalAction.SELL
            else -> SignalAction.HOLD
        }
        
        // Map confidence to 0..100 scale correctly
        val finalConfidence = if (action == SignalAction.SELL) {
            100 - score
        } else if (action == SignalAction.BUY) {
            score
        } else {
            50
        }
        
        val reasoning = buildReasoning(rsi, macdBull, macdBear, currentPrice, middleBand)
        
        return TradingSignal(
            action = action,
            confidence = finalConfidence,
            rsi = rsi,
            macdBullish = macdBull,
            macdBearish = macdBear,
            reasoning = reasoning
        )
    }

    private fun buildReasoning(
        rsi: Double,
        macdBull: Boolean,
        macdBear: Boolean,
        currentPrice: Double,
        middleBand: Double
    ): String {
        val rsiLabel = when {
            rsi < 30 -> "Oversold ($%.1f)".format(rsi)
            rsi > 70 -> "Overbought ($%.1f)".format(rsi)
            else -> "Neutral ($%.1f)".format(rsi)
        }
        
        val macdLabel = when {
            macdBull -> "Bullish Golden Crossover detected"
            macdBear -> "Bearish Death Crossover detected"
            else -> "No clear crossover"
        }
        
        val bandPosition = if (currentPrice > middleBand) {
            "trading in upper bullish channel"
        } else {
            "trading in lower bearish channel"
        }
        
        val signalDecision = when {
            rsi < 30 && macdBull -> "HAD Quant indicates a highly powerful BUY window. Oversold condition combined with Bullish MACD crossover gives strong bullish momentum confirmation."
            rsi < 40 -> "RSI shows positive accumulation in the discount zone. Under-value signal indicates long positions could be initiated safely."
            rsi > 70 && macdBear -> "HAD Quant indicates extreme Overbought levels. Coupled with Bearish MACD momentum, risk is highly elevated. Profit-taking is strongly advised."
            rsi > 60 -> "Price is pushing near high resistance zone. Warning signals trigger potential pullback in the short term."
            else -> "Market remains in solid consolidation stage. Current price of $%.2f is %s. Maintain standard holding strategies.".format(currentPrice, bandPosition)
        }
        
        return "RSI is currently %s. MACD indicates: %s. The asset is %s. %s".format(
            rsiLabel, macdLabel, bandPosition, signalDecision
        )
    }
}

enum class SignalAction { BUY, SELL, HOLD }

data class TradingSignal(
    val action: SignalAction,
    val confidence: Int,
    val rsi: Double,
    val macdBullish: Boolean,
    val macdBearish: Boolean,
    val reasoning: String
)
