package com.jizhi.ui.setting

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jizhi.R
import com.jizhi.ui.findActivity
import kotlinx.coroutines.flow.collectLatest

/**
 * 设置页
 *
 * 页面结构在 [SettingContent]，这里只做装配：
 * 订阅状态、收副作用、摆顶栏、把弹层挂上。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingScreen(
    viewModel: SettingViewModel,
    onNavigateBack: () -> Unit = {},
    onNavigateToCustomTheme: () -> Unit = {},
    onNavigateToAbout: () -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.processIntent(SettingIntent.LoadSettings)
    }

    LaunchedEffect(Unit) {
        viewModel.sideEffect.collectLatest { effect ->
            when (effect) {
                is SettingSideEffect.NavigateBack -> onNavigateBack()
                is SettingSideEffect.RecreateActivity -> context.findActivity()?.recreate()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                ),
                navigationIcon = {
                    IconButton(onClick = { viewModel.processIntent(SettingIntent.NavigateBack) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.content_description_back_alt)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        SettingContent(
            state = state,
            onIntent = viewModel::processIntent,
            onNavigateToAbout = onNavigateToAbout,
            modifier = Modifier.padding(paddingValues)
        )
    }

    SettingSheets(
        state = state,
        onIntent = viewModel::processIntent,
        onNavigateToCustomTheme = onNavigateToCustomTheme
    )
    ColorAndFontSheets(state = state, onIntent = viewModel::processIntent)
}
