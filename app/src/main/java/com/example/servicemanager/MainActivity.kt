package com.example.servicemanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.servicemanager.navigation.Screen
import com.example.servicemanager.ui.*
import com.example.servicemanager.ui.theme.ServiceManagerTheme
import com.example.servicemanager.viewmodel.DeviceViewModel
import com.example.servicemanager.transfer.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        TransferUtils.checkAndRestore(this)
        
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ServiceManagerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ServiceManagerApp()
                }
            }
        }
    }
}

@Composable
fun ServiceManagerApp() {
    val navController = rememberNavController()
    val viewModel: DeviceViewModel = viewModel()
    val transferViewModel: TransferViewModel = viewModel()
    
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Определяем основные вкладки
    val mainTabs = listOf(
        Screen.Main.route, 
        Screen.Consumables.route, 
        Screen.Report.route
    )
    
    // СТАБИЛИЗАЦИЯ: Чтобы убрать баг с пропаданием экрана и навбара на секунду
    val showBottomBar = remember(currentRoute) {
        currentRoute == null || currentRoute in mainTabs
    }

    val navigateToTab: (String) -> Unit = { route ->
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                CustomBottomBar(
                    currentRoute = currentRoute ?: Screen.Main.route,
                    onMainClick = { navigateToTab(Screen.Main.route) },
                    onConsumablesClick = { navigateToTab(Screen.Consumables.route) },
                    onReportClick = { navigateToTab(Screen.Report.route) }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Main.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {
            composable(route = Screen.Main.route) {
                MainScreen(
                    viewModel = viewModel,
                    onAddDeviceClick = { navController.navigate(Screen.AddDevice.route) },
                    onDeviceClick = { id -> navController.navigate(Screen.DeviceDetail.createRoute(id)) },
                    onTransferClick = { navController.navigate(Screen.TransferHub.route) }
                )
            }

            composable(route = Screen.Consumables.route) {
                ConsumablesScreen(
                    viewModel = viewModel,
                    onAddConsumableClick = { navController.navigate(Screen.AddConsumable.route) },
                    onConsumableClick = { id -> navController.navigate(Screen.ConsumableDetail.createRoute(id)) },
                    onMainClick = { navigateToTab(Screen.Main.route) },
                    onReportClick = { navigateToTab(Screen.Report.route) },
                    onTransferClick = { navController.navigate(Screen.TransferHub.route) }
                )
            }

            composable(route = Screen.Report.route) {
                ReportScreen(
                    viewModel = viewModel,
                    onNavigateMain = { navigateToTab(Screen.Main.route) },
                    onConsumablesClick = { navigateToTab(Screen.Consumables.route) }
                )
            }

            composable(route = Screen.TransferHub.route) {
                TransferHubScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onSendClick = { navController.navigate(Screen.SendData.route) },
                    onReceiveClick = { navController.navigate(Screen.ReceiveData.route) }
                )
            }
            composable(route = Screen.SendData.route) {
                SendDataScreen(viewModel = transferViewModel, onNavigateBack = { navController.popBackStack() })
            }
            composable(route = Screen.ReceiveData.route) {
                ReceiveDataScreen(viewModel = transferViewModel, onNavigateBack = { navController.popBackStack() })
            }
            composable(route = Screen.AddDevice.route) {
                AddDeviceScreen(viewModel = viewModel, onNavigateBack = { navController.popBackStack() })
            }
            composable(
                route = Screen.EditDevice.route,
                arguments = listOf(navArgument("deviceId") { type = NavType.LongType })
            ) { entry ->
                val id = entry.arguments?.getLong("deviceId") ?: return@composable
                EditDeviceScreen(deviceId = id, viewModel = viewModel, onNavigateBack = { navController.popBackStack() })
            }
            composable(
                route = Screen.DeviceDetail.route,
                arguments = listOf(navArgument("deviceId") { type = NavType.LongType })
            ) { entry ->
                val id = entry.arguments?.getLong("deviceId") ?: return@composable
                DeviceDetailScreen(
                    deviceId = id,
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onEditClick = { navController.navigate(Screen.EditDevice.createRoute(id)) }
                )
            }
            composable(route = Screen.AddConsumable.route) {
                AddConsumableScreen(viewModel = viewModel, onNavigateBack = { navController.popBackStack() })
            }
            composable(
                route = Screen.EditConsumable.route,
                arguments = listOf(navArgument("consumableId") { type = NavType.LongType })
            ) { entry ->
                val id = entry.arguments?.getLong("consumableId") ?: return@composable
                EditConsumableScreen(consumableId = id, viewModel = viewModel, onNavigateBack = { navController.popBackStack() })
            }
            composable(
                route = Screen.ConsumableDetail.route,
                arguments = listOf(navArgument("consumableId") { type = NavType.LongType })
            ) { entry ->
                val id = entry.arguments?.getLong("consumableId") ?: return@composable
                ConsumableDetailScreen(
                    consumableId = id,
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onEditClick = { navController.navigate(Screen.EditConsumable.createRoute(id)) }
                )
            }
        }
    }
}
