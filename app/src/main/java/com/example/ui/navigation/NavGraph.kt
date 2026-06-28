package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String, val icon: ImageVector? = null) {
    object Splash : Screen("splash", "HAD Quant")
    object Home : Screen("home", "Watchlist", Icons.Default.ShowChart)
    object AlertsList : Screen("alerts_list", "Alerts", Icons.Default.Notifications)
    object Portfolio : Screen("portfolio", "Portfolio", Icons.Default.AccountBalanceWallet)
    object Settings : Screen("settings", "Settings", Icons.Default.Settings)
    
    object Detail : Screen("detail/{coinId}", "Detail") {
        fun createRoute(coinId: String) = "detail/$coinId"
    }
    
    object AlertSetup : Screen("alert_setup/{coinId}/{coinName}/{coinSymbol}", "Setup Alert") {
        fun createRoute(coinId: String, name: String, symbol: String) = 
            "alert_setup/$coinId/$name/$symbol"
    }
}
