package com.jizhi.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.jizhi.ui.about.AboutScreen
import com.jizhi.ui.about.AboutViewModel
import com.jizhi.ui.customtheme.ColorPickerScreen
import com.jizhi.ui.customtheme.CustomThemeScreen
import com.jizhi.ui.customtheme.CustomThemeViewModel
import com.jizhi.ui.customtheme.ThemeSlot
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
    startDestination: String = NavRoutes.MAIN
) {
    // 自定义主题的 ViewModel 作用域覆盖整个导航图。
    // 若在各自的 composable 内用 hiltViewModel()，会解析到所在 back stack
    // entry 的 ViewModelStore —— 选色页与槽位页将拿到不同实例，选中的颜色会丢。
    val customThemeViewModel: CustomThemeViewModel = hiltViewModel()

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
            route = NavRoutes.DETAIL_PATTERN,
            arguments = listOf(
                navArgument("sentenceId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            // 参数在拼路由时转义过，这里解回来
            val sentenceId = Uri.decode(
                backStackEntry.arguments?.getString("sentenceId").orEmpty()
            )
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
                onNavigateBack = { navController.popBackStack() },
                onNavigateToCustomTheme = {
                    // 在跳转时载入当前生效的配色 ——
                    // 若放在 CUSTOM_THEME 的 composable 内，从选色页返回时会被重置
                    customThemeViewModel.loadCurrentPalette()
                    navController.navigate(NavRoutes.CUSTOM_THEME)
                },
                onNavigateToAbout = { navController.navigate(NavRoutes.ABOUT) }
            )
        }

        composable(NavRoutes.ABOUT) {
            val viewModel: AboutViewModel = hiltViewModel()
            AboutScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(NavRoutes.CUSTOM_THEME) {
            CustomThemeScreen(
                viewModel = customThemeViewModel,
                onNavigateBack = { navController.popBackStack() },
                onPickColor = { slot ->
                    navController.navigate(NavRoutes.colorPickerRoute(slot.key))
                }
            )
        }

        composable(
            route = NavRoutes.COLOR_PICKER_PATTERN,
            arguments = listOf(
                navArgument("slot") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val slotKey = Uri.decode(
                backStackEntry.arguments?.getString("slot").orEmpty()
            )
            ColorPickerScreen(
                viewModel = customThemeViewModel,
                slot = ThemeSlot.fromKey(slotKey),
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
