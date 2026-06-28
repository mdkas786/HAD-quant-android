package com.example.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AlertDataStore
import com.example.service.CryptoBotService
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    alertDataStore: AlertDataStore,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    // Observe settings from AlertDataStore flow
    val darkThemePref by alertDataStore.darkThemeFlow.collectAsState(initial = true)
    val defaultSoundPref by alertDataStore.defaultSoundFlow.collectAsState(initial = "ALARM")
    val checkIntervalPref by alertDataStore.checkIntervalFlow.collectAsState(initial = 15)

    var showRestartFeedback by remember { mutableStateOf(false) }

    fun restartBotService() {
        val serviceIntent = Intent(context, CryptoBotService::class.java)
        context.stopService(serviceIntent)
        
        // Wait a small bit and restart
        coroutineScope.launch {
            kotlinx.coroutines.delay(500)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
            showRestartFeedback = true
            kotlinx.coroutines.delay(2000)
            showRestartFeedback = false
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("App Preferences", color = TextPrimary, fontWeight = FontWeight.Bold) },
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(16.dp)
            ) {
                // 1. Theme Configuration Card
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBgDark),
                    border = BorderStroke(1.dp, CardBorderDark),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.LightMode, contentDescription = "Theme", tint = PurpleAIAccent)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Dark Cyber Aesthetic", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Optimize battery & OLED pixels", color = TextSecondary, fontSize = 11.sp)
                            }
                        }
                        Switch(
                            checked = darkThemePref,
                            onCheckedChange = { isDark ->
                                coroutineScope.launch {
                                    alertDataStore.setDarkTheme(isDark)
                                }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = PrimaryBlue)
                        )
                    }
                }

                // 2. Default Alert Sound Card
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBgDark),
                    border = BorderStroke(1.dp, CardBorderDark),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.VolumeUp, contentDescription = "Sound", tint = PurpleAIAccent)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Default Sound Profile", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Trigger tone for system alert logs", color = TextSecondary, fontSize = 11.sp)
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        val sounds = listOf("ALARM", "SIREN", "CHIME", "DEFAULT")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            sounds.forEach { sound ->
                                val isSelected = sound == defaultSoundPref
                                val color = if (isSelected) PrimaryBlue else SurfaceDark
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(color, RoundedCornerShape(8.dp))
                                        .border(1.dp, if (isSelected) PrimaryBlue else CardBorderDark, RoundedCornerShape(8.dp))
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            coroutineScope.launch {
                                                alertDataStore.setDefaultSound(sound)
                                            }
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = sound,
                                        color = if (isSelected) Color.White else TextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Price Polling Interval Card
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBgDark),
                    border = BorderStroke(1.dp, CardBorderDark),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.AccessTime, contentDescription = "Interval", tint = PurpleAIAccent)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("REST Polling Fallback Interval", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Applies when WS connection is interrupted", color = TextSecondary, fontSize = 11.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        val intervals = listOf(15, 30, 60)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            intervals.forEach { interval ->
                                val isSelected = interval == checkIntervalPref
                                val color = if (isSelected) PrimaryBlue else SurfaceDark
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(color, RoundedCornerShape(8.dp))
                                        .border(1.dp, if (isSelected) PrimaryBlue else CardBorderDark, RoundedCornerShape(8.dp))
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            coroutineScope.launch {
                                                alertDataStore.setCheckInterval(interval)
                                            }
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${interval}s",
                                        color = if (isSelected) Color.White else TextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Restart Engine CTA
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBgDark),
                    border = BorderStroke(1.dp, CardBorderDark),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("QUANT DIAGNOSTIC ENGINE", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("If live prices are lagging, click below to re-initiate the background thread and reset the WebSocket connection feeds.", color = TextSecondary, fontSize = 12.sp, lineHeight = 18.sp)
                        
                        Spacer(modifier = Modifier.height(14.dp))
                        
                        Button(
                            onClick = { restartBotService() },
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Refresh, contentDescription = "Restart", tint = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Force Restart Monitoring Bot", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }

                        AnimatedVisibility(visible = showRestartFeedback) {
                            Text(
                                text = "Bot service reconnected successfully.",
                                color = SecondaryProfitGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }
                    }
                }

                // 5. Version Info
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    border = BorderStroke(1.dp, CardBorderDark),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Default.Info, contentDescription = "Version", tint = TextMuted)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("HAD Quant Services", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Version 1.0.0 (Production Build · UTC)", color = TextSecondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
    }
}
