package com.jizhi.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jizhi.ui.theme.AppShapes

/**
 * 应用卡片
 *
 * 规格来自 2026-12-04 的 UI 改造设计：20dp 圆角、1dp outlineVariant 描边、无阴影。
 *
 * 底色用 surfaceContainerHigh：原定的 surfaceContainerLow 与页面背景的对比度只有
 * 1.04–1.09，卡片实际只剩一根描边，层次全靠描边撑着 —— 2026-12-06 的六套传统色
 * 走查确认后上调一档，卡片才真正从背景上浮起来。
 *
 * 只有设置页、关于页与自定义主题页用这个组件；
 * 首页、详情页、历史页各有自己的卡片样式，不受这里影响。
 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = AppShapes.card,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        content = content
    )
}
