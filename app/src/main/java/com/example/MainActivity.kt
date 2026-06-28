package com.example

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.ui.navigation.Screen
import com.example.ui.screens.alerts.AlertSetupScreen
import com.example.ui.screens.alerts.AlertSetupViewModel
import com.example.ui.screens.alerts.AlertsListScreen
import com.example.ui.screens.alerts.AlertsListViewModel
import com.example.ui.screens.detail.DetailScreen
import com.example.ui.screens.detail.DetailViewModel
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.home.HomeViewModel
import com.example.ui.screens.portfolio.PortfolioScreen
import com.example.ui.screens.portfolio.PortfolioViewModel
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.splash.SplashScreen
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.HADQuantTheme
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.CardBorderDark
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset

class MainActivity : ComponentActivity() {

    // Permission launcher for Android 13+ notifications
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        // Permission evaluation callback
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        // Request notification permission if running on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val appContainer = (application as HADQuantApplication).container

        setContent {
            HADQuantTheme {
                MainAppLayout(appContainer = appContainer, context = this)
            }
        }
    }
}

@Composable
fun MainAppLayout(
    appContainer: com.example.di.DependencyContainer,
    context: Context
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Decide whether to show bottom navigation bar dynamically
    val showBottomBar = currentRoute in listOf(
        Screen.Home.route,
        Screen.AlertsList.route,
        Screen.Portfolio.route,
        Screen.Settings.route
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = BackgroundDark,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = SurfaceDark,
                    tonalElevation = 0.dp,
                    modifier = Modifier.drawBehind {
                        drawLine(
                            color = CardBorderDark,
                            start = Offset(0f, 0f),
                            end = Offset(size.width, 0f),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                ) {
                    val items = listOf(
                        Screen.Home,
                        Screen.AlertsList,
                        Screen.Portfolio,
                        Screen.Settings
                    )
                    
                    items.forEach { screen ->
                        val isSelected = currentRoute == screen.route
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                if (currentRoute != screen.route) {
                                    navController.navigate(screen.route) {
                                        popUpTo(navController.graph.startDestinationId) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = screen.icon!!,
                                    contentDescription = screen.title,
                                    tint = if (isSelected) PrimaryBlue else TextMuted
                                )
                            },
                            label = {
                                Text(
                                    text = screen.title,
                                    color = if (isSelected) Color.White else TextMuted,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = PrimaryBlue.copy(alpha = 0.1f),
                                selectedIconColor = PrimaryBlue,
                                unselectedIconColor = TextMuted,
                                selectedTextColor = Color.White,
                                unselectedTextColor = TextMuted
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundDark)
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = Screen.Splash.route,
                modifier = Modifier.fillMaxSize()
            ) {
                // Route 1: Splash Screen
                composable(Screen.Splash.route) {
                    SplashScreen(
                        onAnimationFinished = {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(Screen.Splash.route) { inclusive = true }
                            }
                        }
                    )
                }

                // Route 2: Home Dashboard
                composable(Screen.Home.route) {
                    val homeViewModel: HomeViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return HomeViewModel(
                                    repository = appContainer.cryptoRepository,
                                    alertDataStore = appContainer.alertDataStore
                                ) as T
                            }
                        }
                    )
                    HomeScreen(
                        viewModel = homeViewModel,
                        onCoinClicked = { coinId ->
                            navController.navigate(Screen.Detail.createRoute(coinId))
                        }
                    )
                }

                // Route 3: Detail Screen
                composable(
                    route = Screen.Detail.route,
                    arguments = listOf(navArgument("coinId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val coinId = backStackEntry.arguments?.getString("coinId") ?: "bitcoin"
                    val detailViewModel: DetailViewModel = viewModel(
                        key = coinId,
                        factory = object : ViewModelProvider.Factory {
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return DetailViewModel(
                                    coinId = coinId,
                                    repository = appContainer.cryptoRepository
                                ) as T
                            }
                        }
                    )
                    DetailScreen(
                        viewModel = detailViewModel,
                        onBack = { navController.popBackStack() },
                        onSetAlert = { id, name, symbol ->
                            navController.navigate(Screen.AlertSetup.createRoute(id, name, symbol))
                        }
                    )
                }

                // Route 4: Alert Setup Form Form
                composable(
                    route = Screen.AlertSetup.route,
                    arguments = listOf(
                        navArgument("coinId") { type = NavType.StringType },
                        navArgument("coinName") { type = NavType.StringType },
                        navArgument("coinSymbol") { type = NavType.StringType }
                    )
                ) { backStackEntry ->
                    val coinId = backStackEntry.arguments?.getString("coinId") ?: ""
                    val coinName = backStackEntry.arguments?.getString("coinName") ?: ""
                    val coinSymbol = backStackEntry.arguments?.getString("coinSymbol") ?: ""
                    
                    val setupViewModel: AlertSetupViewModel = viewModel(
                        key = coinId,
                        factory = object : ViewModelProvider.Factory {
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return AlertSetupViewModel(
                                    coinId = coinId,
                                    coinName = coinName,
                                    coinSymbol = coinSymbol,
                                    repository = appContainer.cryptoRepository,
                                    alertDataStore = appContainer.alertDataStore
                                ) as T
                            }
                        }
                    )
                    AlertSetupScreen(
                        viewModel = setupViewModel,
                        coinName = coinName,
                        coinSymbol = coinSymbol,
                        onBack = { navController.popBackStack() }
                    )
                }

                // Route 5: Alerts List Monitor
                composable(Screen.AlertsList.route) {
                    val listViewModel: AlertsListViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return AlertsListViewModel(
                                    alertDataStore = appContainer.alertDataStore
                                ) as T
                            }
                        }
                    )
                    AlertsListScreen(viewModel = listViewModel)
                }

                // Route 6: Portfolio Balances
                composable(Screen.Portfolio.route) {
                    val portfolioViewModel: PortfolioViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return PortfolioViewModel(
                                    alertDataStore = appContainer.alertDataStore
                                ) as T
                            }
                        }
                    )
                    PortfolioScreen(viewModel = portfolioViewModel)
                }

                // Route 7: App Preferences settings
                composable(Screen.Settings.route) {
                    SettingsScreen(alertDataStore = appContainer.alertDataStore)
                }
            }
        }
    }
}
