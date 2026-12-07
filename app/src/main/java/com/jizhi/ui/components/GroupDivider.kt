package com.jizhi.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.jizhi.ui.theme.Spacing

/** 卡片内的分隔线 —— 两侧各缩进 16dp，不顶到卡片边缘 */
@Composable
fun GroupDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(horizontal = Spacing.md),
        color = MaterialTheme.colorScheme.outlineVariant
    )
}
