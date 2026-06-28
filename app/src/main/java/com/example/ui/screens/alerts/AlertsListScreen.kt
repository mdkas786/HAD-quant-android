package com.example.ui.screens.alerts

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import com.example.data.model.BotLogEntry
import com.example.data.model.LogType
import com.example.ui.components.AlertCard
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertsListScreen(
    viewModel: AlertsListViewModel,
    modifier: Modifier = Modifier
) {
    val alerts by viewModel.alerts.collectAsState()
    val livePrices by viewModel.livePrices.collectAsState()
    val logs by viewModel.logs.collectAsState()

    var showLogs by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Active Quant Monitors", color = TextPrimary, fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { showLogs = !showLogs }) {
                        Icon(
                            imageVector = if (showLogs) Icons.Default.Close else Icons.Default.Terminal,
                            contentDescription = "Logs Terminal",
                            tint = PurpleAIAccent
                        )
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
            Column(modifier = Modifier.fillMaxSize()) {
                
                // Real-time terminal log section (expandable)
                AnimatedVisibility(
                    visible = showLogs,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .padding(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Black),
                        border = BorderStroke(1.dp, CardBorderDark),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(8.dp).background(SecondaryProfitGreen, CircleShape))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "HAD_QUANT_MONITOR_SHELL // LOG_STREAM",
                                        color = SecondaryProfitGreen,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                }
                                Text("Circular Buf: 100", color = TextSecondary, fontFamily = FontFamily.Monospace, fontSize = 9.sp)
                            }
                            
                            Divider(color = Color(0xFF222222), modifier = Modifier.padding(vertical = 8.dp))

                            if (logs.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("Waiting for engine metrics output...", color = TextMuted, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                                }
                            } else {
                                LazyColumn(modifier = Modifier.fillMaxSize()) {
                                    items(logs) { log ->
                                        LogConsoleRow(log = log)
                                    }
                                }
                            }
                        }
                    }
                }

                // Alerts list core
                if (alerts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.NotificationsNone,
                                contentDescription = "Empty",
                                tint = TextMuted,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "No active monitoring bots.",
                                color = TextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Go to Watchlist, choose a coin, and set parameters.",
                                color = TextMuted,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(alerts, key = { it.id }) { alert ->
                            val livePrice = livePrices[alert.coinId]
                            AlertCard(
                                alert = alert,
                                livePrice = livePrice,
                                onToggleActive = { active ->
                                    viewModel.toggleAlertActive(alert.id, active)
                                },
                                onDelete = {
                                    viewModel.deleteAlert(alert.id)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LogConsoleRow(log: BotLogEntry) {
    val typeColor = when (log.type) {
        LogType.INFO -> TextSecondary
        LogType.WARNING -> WarningAmber
        LogType.PROFIT -> SecondaryProfitGreen
        LogType.LOSS -> ErrorLossRed
        LogType.ERROR -> ErrorLossRed
    }

    val timeStr = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(Date(log.timestamp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = "[$timeStr]",
            color = TextMuted,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = log.coinSymbol,
            color = PurpleAIAccent,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = log.message,
            color = typeColor,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            modifier = Modifier.weight(1f)
        )
    }
}
