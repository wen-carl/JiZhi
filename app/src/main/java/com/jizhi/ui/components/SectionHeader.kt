package com.jizhi.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.jizhi.ui.theme.Spacing

/** 分组标题 —— 用弱一档的 onSurfaceVariant，不与内容抢注意力 */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(
            start = Spacing.xs,
            top = Spacing.lg,
            bottom = Spacing.sm
        )
    )
}
