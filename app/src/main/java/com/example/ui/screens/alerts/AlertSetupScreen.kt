package com.example.ui.screens.alerts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.formatPrice
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertSetupScreen(
    viewModel: AlertSetupViewModel,
    coinName: String,
    coinSymbol: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val buyPrice by viewModel.buyPrice.collectAsState()
    val tokenQuantity by viewModel.tokenQuantity.collectAsState()
    val takeProfitUsd by viewModel.takeProfitUsd.collectAsState()
    val stopLossUsd by viewModel.stopLossUsd.collectAsState()
    val alertSound by viewModel.alertSound.collectAsState()
    val repeatInterval by viewModel.repeatInterval.collectAsState()
    val currentPrice by viewModel.currentPrice.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val isSaveSuccess by viewModel.isSaveSuccess.collectAsState()

    val scrollState = rememberScrollState()

    // Parse values dynamically for live P&L projection
    val buyVal = buyPrice.toDoubleOrNull() ?: 0.0
    val qtyVal = tokenQuantity.toDoubleOrNull() ?: 0.0
    val tpVal = takeProfitUsd.toDoubleOrNull() ?: 0.0
    val slVal = stopLossUsd.toDoubleOrNull() ?: 0.0
    val totalInvestment = buyVal * qtyVal

    LaunchedEffect(isSaveSuccess) {
        if (isSaveSuccess) {
            onBack()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Set Bot Alert: $coinName ($coinSymbol)", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                // Form Fields Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CardBgDark),
                    border = BorderStroke(1.dp, CardBorderDark),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "QUANT ENTRY PARAMETERS",
                            style = MaterialTheme.typography.labelMedium.copy(color = PurpleAIAccent, letterSpacing = 1.5.sp, fontSize = 10.sp),
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        // 1. Entry Buy Price
                        OutlinedTextField(
                            value = buyPrice,
                            onValueChange = { viewModel.setBuyPrice(it) },
                            label = { Text("Buy Price (USD)", color = TextSecondary) },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = PrimaryBlue,
                                unfocusedBorderColor = CardBorderDark
                            ),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // 2. Token Quantity
                        OutlinedTextField(
                            value = tokenQuantity,
                            onValueChange = { viewModel.setTokenQuantity(it) },
                            label = { Text("Tokens I Own", color = TextSecondary) },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = PrimaryBlue,
                                unfocusedBorderColor = CardBorderDark
                            ),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // 3. Investment Total display
                        OutlinedTextField(
                            value = formatPrice(totalInvestment),
                            onValueChange = {},
                            label = { Text("Estimated Total Investment", color = TextSecondary) },
                            modifier = Modifier.fillMaxWidth(),
                            readOnly = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextSecondary,
                                unfocusedTextColor = TextSecondary,
                                focusedBorderColor = CardBorderDark,
                                unfocusedBorderColor = CardBorderDark,
                                focusedContainerColor = SurfaceDark,
                                unfocusedContainerColor = SurfaceDark
                            ),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "MONITORING LIMIT BOUNDS",
                            style = MaterialTheme.typography.labelMedium.copy(color = PurpleAIAccent, letterSpacing = 1.5.sp, fontSize = 10.sp),
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        // 4. Take Profit limit
                        OutlinedTextField(
                            value = takeProfitUsd,
                            onValueChange = { viewModel.setTakeProfitUsd(it) },
                            label = { Text("Take Profit Target (USD)", color = TextSecondary) },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = SecondaryProfitGreen,
                                unfocusedBorderColor = CardBorderDark
                            ),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // 5. Stop Loss limit
                        OutlinedTextField(
                            value = stopLossUsd,
                            onValueChange = { viewModel.setStopLossUsd(it) },
                            label = { Text("Stop Loss Threshold (USD)", color = TextSecondary) },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = ErrorLossRed,
                                unfocusedBorderColor = CardBorderDark
                            ),
                            singleLine = true
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Live Projections Preview Card
                Text(
                    text = "TARGET PROJECTIONS PREVIEW",
                    style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary, letterSpacing = 1.5.sp, fontSize = 10.sp),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    border = BorderStroke(1.dp, CardBorderDark),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Current Asset Price", color = TextSecondary, fontSize = 12.sp)
                            Text(
                                formatPrice(currentPrice),
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp
                            )
                        }

                        Divider(color = CardBorderDark, modifier = Modifier.padding(vertical = 10.dp))

                        // TP projection metrics
                        val tpProfit = if (tpVal > buyVal && qtyVal > 0) (tpVal - buyVal) * qtyVal else 0.0
                        val tpPct = if (buyVal > 0) ((tpVal - buyVal) / buyVal) * 100 else 0.0
                        val tpDist = tpVal - currentPrice
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Profit potential (at TP)", color = TextSecondary, fontSize = 11.sp)
                                Text("+$${String.format("%,.2f", tpProfit)} (+${String.format("%.1f", tpPct)}%)", color = SecondaryProfitGreen, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Distance to TP", color = TextSecondary, fontSize = 11.sp)
                                Text(
                                    if (tpDist > 0) "$${String.format("%,.2f", tpDist)} away" else "Target met",
                                    color = TextPrimary,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // SL projection metrics
                        val slLoss = if (slVal > 0 && slVal < buyVal && qtyVal > 0) (buyVal - slVal) * qtyVal else 0.0
                        val slPct = if (buyVal > 0) ((buyVal - slVal) / buyVal) * 100 else 0.0
                        val slDist = currentPrice - slVal

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Risk Exposure (at SL)", color = TextSecondary, fontSize = 11.sp)
                                Text("-$${String.format("%,.2f", slLoss)} (-${String.format("%.1f", slPct)}%)", color = ErrorLossRed, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Distance to SL", color = TextSecondary, fontSize = 11.sp)
                                Text(
                                    if (slDist > 0) "$${String.format("%,.2f", slDist)} away" else "Limit breached",
                                    color = TextPrimary,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Sound Selector & Repeat Options
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CardBgDark),
                    border = BorderStroke(1.dp, CardBorderDark),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "ALERT BOT TRIGGER PREFERENCES",
                            style = MaterialTheme.typography.labelMedium.copy(color = PurpleAIAccent, letterSpacing = 1.5.sp, fontSize = 10.sp),
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        // Alarm sound selectors
                        Text("Trigger sound profile:", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp))
                        val soundOptions = listOf("ALARM", "SIREN", "CHIME", "DEFAULT")
                        
                        Column(modifier = Modifier.selectableGroup()) {
                            soundOptions.forEach { option ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(36.dp)
                                        .selectable(
                                            selected = (option == alertSound),
                                            onClick = { viewModel.setAlertSound(option) },
                                            role = Role.RadioButton
                                        ),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = (option == alertSound),
                                        onClick = null,
                                        colors = RadioButtonDefaults.colors(selectedColor = PrimaryBlue)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(text = option, color = TextPrimary, fontSize = 13.sp)
                                }
                            }
                        }

                        Divider(color = CardBorderDark, modifier = Modifier.padding(vertical = 12.dp))

                        // Repeat throttle interval
                        Text("Mute duplicate alerts for:", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(bottom = 10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IntervalOption(label = "Once", isSelected = repeatInterval == 0) { viewModel.setRepeatInterval(0) }
                            IntervalOption(label = "1 Min", isSelected = repeatInterval == 1) { viewModel.setRepeatInterval(1) }
                            IntervalOption(label = "5 Min", isSelected = repeatInterval == 5) { viewModel.setRepeatInterval(5) }
                            IntervalOption(label = "10 Min", isSelected = repeatInterval == 10) { viewModel.setRepeatInterval(10) }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Error Display
                errorMessage?.let { error ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ErrorLossRed.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                            .border(1.dp, ErrorLossRed, RoundedCornerShape(8.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Default.Info, contentDescription = "Error", tint = ErrorLossRed)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = error, color = ErrorLossRed, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Start Monitor Button
                Button(
                    onClick = { viewModel.saveAlert(context) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .padding(bottom = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Run", tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Launch HAD Quant Bot", style = MaterialTheme.typography.bodyLarge.copy(color = Color.White, fontWeight = FontWeight.Bold))
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun IntervalOption(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (isSelected) PrimaryBlue else SurfaceDark
    val textColor = if (isSelected) Color.White else TextSecondary

    Box(
        modifier = Modifier
            .background(bgColor, RoundedCornerShape(8.dp))
            .border(1.dp, if (isSelected) PrimaryBlue else CardBorderDark, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, color = textColor, fontWeight = FontWeight.Bold, fontSize = 11.sp)
    }
}
