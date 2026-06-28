package com.example.ui.screens.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CryptoAsset
import com.example.ui.components.PriceChart
import com.example.ui.components.SignalCard
import com.example.ui.components.formatBigNumber
import com.example.ui.components.formatPct
import com.example.ui.components.formatPrice
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    viewModel: DetailViewModel,
    onBack: () -> Unit,
    onSetAlert: (String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isLoading by viewModel.isLoading.collectAsState()
    val coinDetails by viewModel.coinDetails.collectAsState()
    val historyPoints by viewModel.historyPoints.collectAsState()
    val tradingSignal by viewModel.tradingSignal.collectAsState()
    val selectedInterval by viewModel.selectedInterval.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val livePrices by viewModel.livePrices.collectAsState()

    val scrollState = rememberScrollState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    coinDetails?.let { coin ->
                        Column {
                            Text(
                                text = coin.name,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    fontSize = 18.sp
                                )
                            )
                            Text(
                                text = coin.symbol,
                                style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary, fontSize = 12.sp)
                            )
                        }
                    } ?: Text("Analytics Feed", color = TextPrimary)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Default.ArrowBackIosNew, contentDescription = "Back", tint = TextPrimary)
                    }
                },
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
            if (coinDetails == null && isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PrimaryBlue)
                }
            } else if (coinDetails == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Failed to load coin details. Click back and retry.", color = TextSecondary)
                }
            } else {
                val coin = coinDetails!!
                val livePrice = livePrices[coin.id] ?: coin.priceUsd?.toDoubleOrNull() ?: 0.0
                val pct24h = coin.changePercent24Hr?.toDoubleOrNull() ?: 0.0
                val isPositive = pct24h >= 0
                val pnlColor = if (isPositive) SecondaryProfitGreen else ErrorLossRed

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(bottom = 80.dp) // Leave room for set alert button
                ) {
                    // Header Live price section
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = "LIVE QUANT MARKET FEED",
                            style = MaterialTheme.typography.labelMedium.copy(color = PurpleAIAccent, letterSpacing = 2.sp, fontSize = 10.sp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatPrice(livePrice),
                            style = MaterialTheme.typography.displayLarge.copy(
                                color = TextPrimary,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 36.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        
                        // 24h change badge
                        Box(
                            modifier = Modifier
                                .background(pnlColor.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
                                .border(1.dp, pnlColor, RoundedCornerShape(20.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isPositive) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                                    contentDescription = null,
                                    tint = pnlColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${formatPct(pct24h)} (24H)",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = pnlColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }

                    // Metric cards row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val cap = coin.marketCapUsd?.toDoubleOrNull() ?: 0.0
                        val vol = coin.volumeUsd24Hr?.toDoubleOrNull() ?: 0.0
                        val supply = coin.supply?.toDoubleOrNull() ?: 0.0

                        MetricCard(title = "Market Cap", value = "$${formatBigNumber(cap)}", modifier = Modifier.weight(1f))
                        MetricCard(title = "24h Volume", value = "$${formatBigNumber(vol)}", modifier = Modifier.weight(1f))
                        MetricCard(title = "Circ. Supply", value = formatBigNumber(supply), modifier = Modifier.weight(1f))
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Time range selector
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TimePill(label = "1H", isSelected = selectedInterval == "m5") { viewModel.selectInterval("m5") }
                        TimePill(label = "24H", isSelected = selectedInterval == "h1") { viewModel.selectInterval("h1") }
                        TimePill(label = "7D", isSelected = selectedInterval == "h6") { viewModel.selectInterval("h6") }
                        TimePill(label = "1M", isSelected = selectedInterval == "d1") { viewModel.selectInterval("d1") }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Manual Canvas Trendline PriceChart
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        PriceChart(points = historyPoints)
                    }

                    // AI Signal Analysis details
                    tradingSignal?.let { signal ->
                        SignalCard(signal = signal)
                    }
                }

                // Bottom floating set alert CTA
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(BackgroundDark)
                        .padding(16.dp)
                ) {
                    Button(
                        onClick = { onSetAlert(coin.id, coin.name, coin.symbol) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.AddAlert, contentDescription = "Alert", tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Configure Price Alert Bot",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = CardBgDark),
        border = BorderStroke(1.dp, CardBorderDark),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary, fontSize = 9.sp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp
                )
            )
        }
    }
}

@Composable
fun TimePill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (isSelected) PrimaryBlue else SurfaceVariantDark
    val textColor = if (isSelected) Color.White else TextSecondary
    
    Box(
        modifier = Modifier
            .background(bgColor, RoundedCornerShape(20.dp))
            .border(
                width = 1.dp,
                color = if (isSelected) PrimaryBlue else CardBorderDark,
                shape = RoundedCornerShape(20.dp)
            )
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = textColor,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
        )
    }
}
