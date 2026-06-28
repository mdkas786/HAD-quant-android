package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CryptoAsset
import com.example.data.model.HistoryPoint
import com.example.data.model.PriceAlert
import com.example.domain.SignalAction
import com.example.domain.TradingSignal
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.*
import kotlin.math.abs

// ----------------------------------------------------
// Formatting Utilities
// ----------------------------------------------------
fun formatPrice(price: Double): String {
    return when {
        price <= 0 -> "$0.00"
        price >= 1000 -> NumberFormat.getCurrencyInstance(Locale.US).format(price)
        price >= 1 -> "$%.2f".format(price)
        else -> "$%.6f".format(price) // for cheap coins like SHIB
    }
}

fun formatPct(pct: Double): String {
    return "${if (pct >= 0) "+" else ""}${String.format("%.2f", pct)}%"
}

fun formatBigNumber(n: Double): String {
    return when {
        n >= 1_000_000_000_000 -> "${"%.2f".format(n / 1e12)}T"
        n >= 1_000_000_000 -> "${"%.2f".format(n / 1e9)}B"
        n >= 1_000_000 -> "${"%.2f".format(n / 1e6)}M"
        else -> "${"%.0f".format(n)}"
    }
}

// ----------------------------------------------------
// Component 1: CoinRow
// ----------------------------------------------------
@Composable
fun CoinRow(
    coin: CryptoAsset,
    livePrice: Double?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val price = livePrice ?: coin.priceUsd?.toDoubleOrNull() ?: 0.0
    val pct = coin.changePercent24Hr?.toDoubleOrNull() ?: 0.0
    val isPositive = pct >= 0

    val pctColor = if (isPositive) SecondaryProfitGreen else ErrorLossRed
    val arrowIcon = if (isPositive) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = CardBgDark),
        border = BorderStroke(1.dp, CardBorderDark),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Circle Avatar with Symbol Letters
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(SurfaceVariantDark),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = coin.symbol.take(3),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = PrimaryBlue,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Name & Symbol
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = coin.name,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .background(SurfaceVariantDark, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "#${coin.rank ?: "N/A"}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = TextSecondary,
                                fontSize = 10.sp
                            )
                        )
                    }
                }
                Text(
                    text = coin.symbol,
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                )
            }

            // Price & Percent
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatPrice(price),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = arrowIcon,
                        contentDescription = if (isPositive) "Up" else "Down",
                        tint = pctColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = formatPct(pct),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = pctColor,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------
// Component 2: Manual Canvas PriceChart
// ----------------------------------------------------
@Composable
fun PriceChart(
    points: List<HistoryPoint>,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .background(CardBgDark, RoundedCornerShape(12.dp))
                .border(1.dp, CardBorderDark, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = PrimaryBlue)
        }
        return;
    }

    val prices = points.map { it.priceUsd.toDoubleOrNull() ?: 0.0 }
    val maxPrice = prices.maxOrNull() ?: 1.0
    val minPrice = prices.minOrNull() ?: 0.0
    val lastPrice = prices.last()
    val firstPrice = prices.first()
    
    val isUp = lastPrice >= firstPrice
    val lineColor = if (isUp) SecondaryProfitGreen else ErrorLossRed

    // Animated path expansion
    val transitionState = remember { MutableTransitionState(0f) }
    transitionState.targetState = 1f
    val transition = updateTransition(transitionState, label = "ChartReveal")
    val animProgress by transition.animateFloat(
        transitionSpec = { tween(1200, easing = LinearOutSlowInEasing) },
        label = "RevealVal"
    ) { it }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CardBgDark, RoundedCornerShape(12.dp))
            .border(1.dp, CardBorderDark, RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        // Range indicator row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "MAX: ${formatPrice(maxPrice)}",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = TextSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            )
            Text(
                text = "MIN: ${formatPrice(minPrice)}",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = TextSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val width = size.width
                val height = size.height
                val totalPoints = prices.size
                
                val priceRange = if (maxPrice - minPrice == 0.0) 1.0 else maxPrice - minPrice

                val path = Path()
                val fillPath = Path()

                prices.forEachIndexed { index, price ->
                    // Limit drawing to match animation progress
                    val relativeProgress = index.toFloat() / (totalPoints - 1)
                    if (relativeProgress <= animProgress) {
                        val x = (index.toFloat() / (totalPoints - 1)) * width
                        val normalizedPrice = (price - minPrice) / priceRange
                        val y = height - (normalizedPrice.toFloat() * height * 0.85f) - (height * 0.07f) // Margin padding

                        if (index == 0) {
                            path.moveTo(x, y)
                            fillPath.moveTo(x, height)
                            fillPath.lineTo(x, y)
                        } else {
                            path.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }

                        if (index == (totalPoints * animProgress).toInt().coerceAtMost(totalPoints - 1)) {
                            fillPath.lineTo(x, height)
                        }
                    }
                }

                // Draw background grid lines
                val gridCount = 4
                for (i in 0..gridCount) {
                    val gridY = (height / gridCount) * i
                    drawLine(
                        color = GridLine,
                        start = Offset(0f, gridY),
                        end = Offset(width, gridY),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Complete and draw fill path (gradient brush)
                if (prices.isNotEmpty()) {
                    val lastIndex = (prices.size * animProgress).toInt().coerceAtMost(prices.size - 1)
                    val lastX = (lastIndex.toFloat() / (totalPoints - 1)) * width
                    fillPath.lineTo(lastX, height)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(lineColor.copy(alpha = 0.25f), Color.Transparent),
                            startY = 0f,
                            endY = height
                        )
                    )

                    // Draw main trend line
                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(width = 2.dp.toPx())
                    )

                    // Draw last price dot
                    val lastPriceVal = prices[lastIndex]
                    val lastNormalized = (lastPriceVal - minPrice) / priceRange
                    val lastY = height - (lastNormalized.toFloat() * height * 0.85f) - (height * 0.07f)
                    
                    drawCircle(
                        color = lineColor,
                        radius = 5.dp.toPx(),
                        center = Offset(lastX, lastY)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 2.dp.toPx(),
                        center = Offset(lastX, lastY)
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------
// Component 3: SignalCard (AI Signal Analytics)
// ----------------------------------------------------
@Composable
fun SignalCard(
    signal: TradingSignal,
    modifier: Modifier = Modifier
) {
    val actionColor = when (signal.action) {
        SignalAction.BUY -> SecondaryProfitGreen
        SignalAction.SELL -> ErrorLossRed
        SignalAction.HOLD -> WarningAmber
    }
    
    val pulseTransition = rememberInfiniteTransition(label = "Pulse")
    val glowScale by pulseTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = EaseInOutQuad),
            repeatMode = RepeatMode.Reverse
        ),
        label = "GlowScale"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBgDark),
        border = BorderStroke(1.dp, CardBorderDark),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
            // Title Header with purple AI accent
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Analytics,
                    contentDescription = "Analytics",
                    tint = PurpleAIAccent,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "HAD Quantitative Signals",
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = Modifier.weight(1f))
                
                // Active Pulse Badge
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(SecondaryProfitGreen.copy(alpha = 0.4f * glowScale), CircleShape)
                        .padding(2.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize().background(SecondaryProfitGreen, CircleShape))
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "LIVE SIGNAL",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = SecondaryProfitGreen,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Divider(color = CardBorderDark, modifier = Modifier.padding(vertical = 12.dp))

            // Main Signal Indicator Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "RECOMMENDED ACTION",
                        style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary, fontSize = 10.sp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = signal.action.name,
                        style = MaterialTheme.typography.displayLarge.copy(
                            color = actionColor,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 26.sp
                        )
                    )
                }

                // Confidence gauge
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(70.dp)
                ) {
                    CircularProgressIndicator(
                        progress = signal.confidence / 100f,
                        color = actionColor,
                        strokeWidth = 6.dp,
                        trackColor = SurfaceVariantDark,
                        modifier = Modifier.fillMaxSize()
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${signal.confidence}%",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 14.sp
                            )
                        )
                        Text(
                            text = "CONFIDENCE",
                            style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary, fontSize = 7.sp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Technical Indicators Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Indicator 1: RSI
                val rsiStatus = when {
                    signal.rsi < 30 -> "Oversold"
                    signal.rsi > 70 -> "Overbought"
                    else -> "Neutral"
                }
                val rsiColor = when {
                    signal.rsi < 30 -> SecondaryProfitGreen
                    signal.rsi > 70 -> ErrorLossRed
                    else -> TextPrimary
                }
                IndicatorBadge(title = "RSI (14)", value = "%.1f".format(signal.rsi), label = rsiStatus, labelColor = rsiColor)

                // Indicator 2: MACD
                val macdText = if (signal.macdBullish) "Bullish Cross" else if (signal.macdBearish) "Bearish Cross" else "Consolidation"
                val macdColor = if (signal.macdBullish) SecondaryProfitGreen else if (signal.macdBearish) ErrorLossRed else TextPrimary
                IndicatorBadge(title = "MACD Histogram", value = if (signal.macdBullish || signal.macdBearish) "Crossover" else "Holding", label = macdText, labelColor = macdColor)

                // Indicator 3: Bollinger
                IndicatorBadge(title = "Bollinger Bands", value = "Standard", label = "Tracking Bounds", labelColor = TextPrimary)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Detailed Reasoning paragraph
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceVariantDark, RoundedCornerShape(8.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = signal.reasoning,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                )
            }
        }
    }
}

@Composable
private fun IndicatorBadge(
    title: String,
    value: String,
    label: String,
    labelColor: Color
) {
    Column(
        modifier = Modifier
            .background(SurfaceVariantDark, RoundedCornerShape(8.dp))
            .padding(10.dp)
            .width(90.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary, fontSize = 9.sp),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace
            ),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                color = labelColor,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            ),
            textAlign = TextAlign.Center
        )
    }
}

// ----------------------------------------------------
// Component 4: AlertCard (Monitored Alerts)
// ----------------------------------------------------
@Composable
fun AlertCard(
    alert: PriceAlert,
    livePrice: Double?,
    onToggleActive: (Boolean) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentPrice = livePrice ?: alert.buyPrice
    val pnl = alert.pnl(currentPrice)
    val pnlPct = alert.pnlPercent(currentPrice)
    val isProfit = pnl >= 0
    val pnlColor = if (isProfit) SecondaryProfitGreen else ErrorLossRed

    val progressRange = alert.takeProfitUsd - alert.stopLossUsd
    val progress = if (progressRange > 0) {
        ((currentPrice - alert.stopLossUsd) / progressRange).toFloat().coerceIn(0f, 1f)
    } else {
        0.5f
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = CardBgDark),
        border = BorderStroke(1.dp, CardBorderDark),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(SurfaceVariantDark, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = alert.coinSymbol,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = PrimaryBlue,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = alert.coinName,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = "Qty: ${alert.tokenQuantity}",
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary, fontSize = 11.sp)
                    )
                }
                
                // Toggle active status
                Switch(
                    checked = alert.isActive,
                    onCheckedChange = onToggleActive,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SecondaryProfitGreen,
                        checkedTrackColor = SecondaryProfitGreen.copy(alpha = 0.3f),
                        uncheckedThumbColor = TextMuted,
                        uncheckedTrackColor = SurfaceVariantDark
                    )
                )

                Spacer(modifier = Modifier.width(8.dp))
                
                // Delete Button
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete Alert",
                        tint = ErrorLossRed.copy(alpha = 0.8f)
                    )
                }
            }

            Divider(color = CardBorderDark, modifier = Modifier.padding(vertical = 10.dp))

            // Limits description row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "STOP LOSS LIMIT",
                        style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary, fontSize = 8.sp)
                    )
                    Text(
                        text = formatPrice(alert.stopLossUsd),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = ErrorLossRed,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "ENTRY BUY",
                        style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary, fontSize = 8.sp)
                    )
                    Text(
                        text = formatPrice(alert.buyPrice),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace
                        )
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "TAKE PROFIT LIMIT",
                        style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary, fontSize = 8.sp)
                    )
                    Text(
                        text = formatPrice(alert.takeProfitUsd),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = SecondaryProfitGreen,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Live progress track bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SL",
                    style = MaterialTheme.typography.labelMedium.copy(color = ErrorLossRed, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.width(6.dp))
                LinearProgressIndicator(
                    progress = progress,
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = pnlColor,
                    trackColor = SurfaceVariantDark
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "TP",
                    style = MaterialTheme.typography.labelMedium.copy(color = SecondaryProfitGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Live P&L summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row {
                    Text(
                        text = "LIVE PRICE: ",
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary, fontSize = 11.sp)
                    )
                    Text(
                        text = formatPrice(currentPrice),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    )
                }
                Row {
                    Text(
                        text = "P&L: ",
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary, fontSize = 11.sp)
                    )
                    Text(
                        text = "${formatPrice(pnl)} (${formatPct(pnlPct)})",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = pnlColor,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    )
                }
            }
        }
    }
}
