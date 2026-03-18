package com.receiptscan.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.receiptscan.ui.screens.camera.CameraScreen
import com.receiptscan.ui.screens.dashboard.DashboardScreen
import com.receiptscan.ui.screens.detail.ReceiptDetailScreen
import com.receiptscan.ui.screens.home.HomeScreen
import com.receiptscan.ui.screens.settings.SettingsScreen

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Camera : Screen("camera")
    object ReceiptDetail : Screen("receipt/{receiptId}") {
        fun createRoute(receiptId: Long) = "receipt/$receiptId"
    }
    object Dashboard : Screen("dashboard")
    object Settings : Screen("settings")
}

@Composable
fun NavGraph(
    navController: NavHostController,
    startDestination: String = Screen.Home.route
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToCamera = { navController.navigate(Screen.Camera.route) },
                onNavigateToReceipt = { id -> navController.navigate(Screen.ReceiptDetail.createRoute(id)) },
                onNavigateToDashboard = { navController.navigate(Screen.Dashboard.route) },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
            )
        }

        composable(Screen.Camera.route) {
            CameraScreen(
                onNavigateBack = { navController.popBackStack() },
                onReceiptCaptured = { id ->
                    navController.popBackStack()
                    navController.navigate(Screen.ReceiptDetail.createRoute(id))
                }
            )
        }

        composable(
            route = Screen.ReceiptDetail.route,
            arguments = listOf(navArgument("receiptId") { type = NavType.LongType })
        ) { backStackEntry ->
            val receiptId = backStackEntry.arguments?.getLong("receiptId") ?: 0L
            ReceiptDetailScreen(
                receiptId = receiptId,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Dashboard.route) {
            DashboardScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToReceipt = { id -> navController.navigate(Screen.ReceiptDetail.createRoute(id)) }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
