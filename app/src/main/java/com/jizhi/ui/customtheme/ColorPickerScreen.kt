package com.jizhi.ui.customtheme

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jizhi.R
import com.jizhi.ui.theme.Spacing
import com.jizhi.ui.theme.label

/**
 * 选色页
 *
 * 三个页签：色盘 / 取色器 / RGB。
 * 选色即时预览（不落盘），返回时若未保存则回滚。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorPickerScreen(
    viewModel: CustomThemeViewModel,
    slot: ThemeSlot,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentColor = state.seeds.colorOf(slot)

    var tab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(slot.label()) },
                // 顶栏背景透明 —— 与其它四页保持一致，
                // 否则 M3 默认的 surface 色会延伸到状态栏区域，翻页时状态栏变色。
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                ),
                navigationIcon = {
                    // 返回时**不**回滚 —— 用户可能还要继续调其它槽位。
                    // 整个编辑的取消由自定义主题页的返回箭头负责。
                    IconButton(onClick = { onNavigateBack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.content_description_back)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    text = { Text(stringResource(R.string.picker_tab_palette)) }
                )
                Tab(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    text = { Text(stringResource(R.string.picker_tab_hsv)) }
                )
                Tab(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    text = { Text(stringResource(R.string.picker_tab_rgb)) }
                )
            }

            when (tab) {
                0 -> ColorGrid(
                    selected = currentColor,
                    onSelect = { viewModel.previewColor(slot, it) },
                    modifier = Modifier.padding(Spacing.md)
                )

                1 -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(Spacing.md)
                ) {
                    HsvPicker(
                        initial = currentColor,
                        onColorChanged = { viewModel.previewColor(slot, it) }
                    )
                }

                else -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(Spacing.md)
                ) {
                    RgbEditor(
                        initial = currentColor,
                        onColorChanged = { viewModel.previewColor(slot, it) }
                    )
                }
            }
        }
    }
}
