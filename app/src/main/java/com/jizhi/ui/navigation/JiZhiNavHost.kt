package com.jizhi.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.jizhi.ui.theme.JiZhiTheme

@Composable
fun JiZhiNavHost(
    modifier: Modifier = Modifier,
    startDestination: String = NavRoutes.MAIN
) {
    val navController = rememberNavController()

    JiZhiTheme {
        Surface(
            modifier = modifier.fillMaxSize()
        ) {
            JiZhiNavGraph(
                navController = navController,
                startDestination = startDestination
            )
        }
    }
}