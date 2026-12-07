package com.jizhi.ui.customtheme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jizhi.R
import com.jizhi.core.model.ColorParser
import com.jizhi.ui.components.AppCard
import com.jizhi.ui.theme.AppShapes
import com.jizhi.ui.theme.Spacing
import com.jizhi.ui.theme.description
import com.jizhi.ui.theme.label

/**
 * 自定义主题 —— 四个槽位卡片
 *
 * 每个槽位显示当前色块与色值，点击进入选色页。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomThemeScreen(
    viewModel: CustomThemeViewModel,
    onNavigateBack: () -> Unit,
    onPickColor: (ThemeSlot) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.custom_theme_title)) },
                // 顶栏背景透明 —— 与首页/详情/历史/设置四页保持一致。
                // 否则 M3 默认的 surface 色会延伸到状态栏区域，
                // 翻到本页时状态栏会突然变色，和其它页面不一样。
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                ),
                navigationIcon = {
                    IconButton(onClick = {
                        viewModel.cancel()
                        onNavigateBack()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.content_description_back)
                        )
                    }
                },
                actions = {
                    TextButton(onClick = {
                        viewModel.save()
                        onNavigateBack()
                    }) {
                        Text(stringResource(R.string.confirm_button))
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(ThemeSlot.entries) { slot ->
                SlotCard(
                    slot = slot,
                    color = state.seeds.colorOf(slot),
                    onClick = { onPickColor(slot) }
                )
            }
        }
    }
}

/**
 * 单个槽位卡片
 *
 * 容器用 [AppCard]（20dp 圆角、surfaceContainerHigh 底、1dp outlineVariant 描边）。
 * 行内的 48dp 色块与等宽色值是卡片内容，不归容器管。
 *
 * **点击区放在卡片内容里**，不是卡片外面 —— Card 的圆角裁剪只作用于它内侧的内容，
 * 外层的 clickable 画出的涟漪是直角矩形，会从 20dp 圆角外侧漏出四个方角。
 */
@Composable
private fun SlotCard(
    slot: ThemeSlot,
    color: Int,
    onClick: () -> Unit
) {
    AppCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(Spacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(AppShapes.control)
                    .background(Color(color))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        AppShapes.control
                    )
            )

            Spacer(modifier = Modifier.size(Spacing.md))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = slot.label(),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = slot.description(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = ColorParser.format(color),
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
