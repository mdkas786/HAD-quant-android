package com.example.ui.screens.portfolio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.formatPrice
import com.example.ui.theme.*
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortfolioScreen(
    viewModel: PortfolioViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.portfolioState.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Quantitative Portfolio", color = TextPrimary, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BackgroundDark)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundDark)
                .padding(innerPadding)
        ) {
            if (state.items.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = Icons.Default.Wallet, contentDescription = "Empty", tint = TextMuted, modifier = Modifier.size(56.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("No active investments tracked.", color = TextSecondary, fontWeight = FontWeight.Bold)
                        Text("Set price alerts to build your custom portfolio feed.", color = TextMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    // Summary Header Card
                    item {
                        PortfolioSummaryCard(state = state)
                    }

                    // Canvas Performance Chart
                    item {
                        PortfolioPerformanceChart(items = state.items)
                    }

                    // Section Title
                    item {
                        Text(
                            "QUANT POSITION BREAKDOWN",
                            style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary, letterSpacing = 1.5.sp, fontSize = 10.sp),
                            modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp)
                        )
                    }

                    // List of item breakdowns
                    items(state.items) { item ->
                        PortfolioItemCard(item = item)
                    }
                }
            }
        }
    }
}

@Composable
fun PortfolioSummaryCard(state: PortfolioSummary) {
    val isProfit = state.overallPnL >= 0
    val pnlColor = if (isProfit) SecondaryProfitGreen else ErrorLossRed

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        PrimaryBlue.copy(alpha = 0.25f),
                        Color(0xFF1E293B).copy(alpha = 0.45f)
                    )
                ),
                shape = RoundedCornerShape(32.dp)
            )
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(32.dp))
            .padding(24.dp)
    ) {
        Column {
            Text(
                text = "PORTFOLIO INDEX",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = TextSecondary,
                    letterSpacing = 1.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = formatPrice(state.totalCurrentValue),
                style = MaterialTheme.typography.displayLarge.copy(
                    color = TextPrimary,
                    fontWeight = FontWeight.Light,
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 36.sp,
                    letterSpacing = (-1).sp
                )
            )
            
            Row(
                modifier = Modifier
                    .padding(top = 16.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(pnlColor.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                            .border(1.dp, pnlColor.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${if (isProfit) "+" else ""}${String.format("%.2f", state.overallPnLPercent)}%",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = pnlColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Total Yield",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = TextMuted,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp
                        )
                    )
                }
                
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Net P&L: ${if (isProfit) "+" else ""}${formatPrice(state.overallPnL)}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = pnlColor,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp
                        )
                    )
                    Text(
                        text = "Invested: ${formatPrice(state.totalInvested)}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun PortfolioPerformanceChart(items: List<PortfolioItem>) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBgDark),
        border = BorderStroke(1.dp, CardBorderDark),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.PieChart, contentDescription = "Pie", tint = PurpleAIAccent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Quantitative Performance Yields (%)", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            
            Spacer(modifier = Modifier.height(16.dp))

            // Canvas drawing positive/negative yield columns
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val width = size.width
                    val height = size.height
                    val centerY = height / 2

                    // Draw baseline indicator
                    drawLine(
                        color = GridLine,
                        start = Offset(0f, centerY),
                        end = Offset(width, centerY),
                        strokeWidth = 1.dp.toPx()
                    )

                    val totalItems = items.size
                    val barSpacing = 16.dp.toPx()
                    val totalSpacing = barSpacing * (totalItems + 1)
                    val barWidth = (width - totalSpacing) / totalItems

                    items.forEachIndexed { index, item ->
                        val x = barSpacing + index * (barWidth + barSpacing)
                        
                        // Scale percentage to fit vertical axis nicely
                        val maxPercentScale = 50.0 // Clamp range around 50% max yield visually
                        val ratio = (item.pnlPercent / maxPercentScale).coerceIn(-1.0, 1.0)
                        val barHeight = (ratio * (height / 2)).toFloat()
                        
                        val isPos = item.pnlPercent >= 0
                        val color = if (isPos) SecondaryProfitGreen else ErrorLossRed

                        // Draw Bar
                        drawRect(
                            color = color,
                            topLeft = Offset(x, if (isPos) centerY - barHeight else centerY),
                            size = Size(barWidth, abs(barHeight))
                        )

                        // Draw little symbol badge text underneath/above center
                        val symbolY = if (isPos) centerY + 14.dp.toPx() else centerY - 6.dp.toPx()
                        
                        // Since text drawing in canvas is heavy, we can render the bar and let labeling be minimal
                    }
                }
            }
            
            // Render labels row under the chart
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                items.forEach { item ->
                    Text(
                        text = item.coinSymbol,
                        color = if (item.pnlPercent >= 0) SecondaryProfitGreen else ErrorLossRed,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp
                    )
                }
            }
        }
    }
}

@Composable
fun PortfolioItemCard(item: PortfolioItem) {
    val isProfit = item.pnl >= 0
    val pnlColor = if (isProfit) SecondaryProfitGreen else ErrorLossRed

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = CardBgDark),
        border = BorderStroke(1.dp, CardBorderDark),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = item.coinName, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "x${item.quantity}", color = TextSecondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row {
                    Text(text = "Entry: ", color = TextSecondary, fontSize = 11.sp)
                    Text(text = formatPrice(item.buyPrice), color = TextPrimary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(text = "Current: ", color = TextSecondary, fontSize = 11.sp)
                    Text(text = formatPrice(item.currentPrice), color = TextPrimary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatPrice(item.currentValue),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "${if (isProfit) "+" else ""}${formatPrice(item.pnl)} (${String.format("%.2f", item.pnlPercent)}%)",
                    color = pnlColor,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            }
        }
    }
}
