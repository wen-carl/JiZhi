package com.jizhi.ui.navigation

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.jizhi.ui.detail.DetailScreen
import com.jizhi.ui.detail.DetailViewModel
import com.jizhi.ui.history.HistoryScreen
import com.jizhi.ui.history.HistoryViewModel
import com.jizhi.ui.main.MainScreen
import com.jizhi.ui.main.MainViewModel
import com.jizhi.ui.setting.SettingScreen
import com.jizhi.ui.setting.SettingViewModel

@Composable
fun JiZhiNavGraph(
    navController: NavHostController,
    startDestination: String = NavRoutes.MAIN,
    mainActivity: com.jizhi.ui.main.MainActivity? = null
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(
            route = NavRoutes.MAIN,
            arguments = listOf()
        ) {
            val viewModel: MainViewModel = hiltViewModel()
            MainScreen(
                viewModel = viewModel,
                mainActivity = mainActivity,
                onNavigateToHistory = {
                    navController.navigate(NavRoutes.HISTORY)
                },
                onNavigateToSettings = {
                    navController.navigate(NavRoutes.SETTING)
                },
                onNavigateToDetail = { sentenceId ->
                    navController.navigate(NavRoutes.detailRoute(sentenceId))
                }
            )
        }

        composable(
            route = "${NavRoutes.MAIN}?fromWidget={fromWidget}",
            arguments = listOf(
                navArgument("fromWidget") {
                    type = NavType.BoolType
                    defaultValue = false
                }
            )
        ) { backStackEntry ->
            val fromWidget = backStackEntry.arguments?.getBoolean("fromWidget") ?: false
            val viewModel: MainViewModel = hiltViewModel()
            MainScreen(
                viewModel = viewModel,
                fromWidget = fromWidget,
                mainActivity = mainActivity,
                onNavigateToHistory = {
                    navController.navigate(NavRoutes.HISTORY)
                },
                onNavigateToSettings = {
                    navController.navigate(NavRoutes.SETTING)
                },
                onNavigateToDetail = { sentenceId ->
                    navController.navigate(NavRoutes.detailRoute(sentenceId))
                }
            )
        }

        composable(NavRoutes.HISTORY) {
            val viewModel: HistoryViewModel = hiltViewModel()
            HistoryScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToDetail = { sentenceId ->
                    navController.navigate(NavRoutes.detailRoute(sentenceId))
                }
            )
        }

        composable(
            route = NavRoutes.detailRoute("{sentenceId}"),
            arguments = listOf(
                navArgument("sentenceId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val sentenceId = backStackEntry.arguments?.getString("sentenceId") ?: ""
            val viewModel: DetailViewModel = hiltViewModel()
            DetailScreen(
                viewModel = viewModel,
                sentenceId = sentenceId,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(NavRoutes.SETTING) {
            val viewModel: SettingViewModel = hiltViewModel()
            SettingScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}