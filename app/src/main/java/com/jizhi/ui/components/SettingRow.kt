package com.jizhi.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.jizhi.ui.theme.Spacing

/** 图标尺寸 —— 副标题按它缩进才能与标题左对齐 */
private val ICON_SIZE = 24.dp

/** 副标题缩进 = 图标宽 + 图标与文字的间距 */
private val TEXT_INDENT = ICON_SIZE + Spacing.md

/**
 * 设置行
 *
 * - 行高**最小** 60dp：没有说明文字的行是 60dp，带说明的行会更高 ——
 *   卡片内各行不必等高，但都不低于 60dp
 * - 图标 24dp、单色 onSurfaceVariant —— 只作扫读定位，不与强调色争夺；
 *   与标题首行**同一条中线**。标题的盒子比图标矮（实测 19dp vs 24dp），
 *   所以二者必须居中对齐，图标挂到标题盒子的顶边就会比标题低半格
 * - 标题与副标题左边缘对齐（有图标时副标题缩进一个图标位）
 * - 当前值与尾部控件和「标题+副标题」是**同一级别**：始终相对这一整组文字
 *   垂直居中，而不是绑在标题那一行的基线上 —— 标题折行或有副标题时都不跑偏
 * - 没有副标题、也没有内联控件时，标题在行内**垂直居中** ——
 *   内容只有一行，最小高度撑出的余量要上下各分一半，而不是全堆在下面
 * - 当前值在右侧，**不加箭头** —— 会打开选择器的行靠右侧的当前值说明，
 *   箭头只留给真正会换页的行
 * - [control] 非空时，控件渲染在标题下方（用于内联的分段按钮、单选列表）
 * - [value] 与 [trailing] 都占右侧：**二者只用其一** ——
 *   纯文本的当前值用 [value]，控件（色块、箭头、按钮）用 [trailing]
 * - [enabled] 为 false 时整行变淡且不可点 ——
 *   禁用必须有视觉表现，否则行看起来正常却静默吞掉点击
 */
// 参数个数正好等于 detekt 的阈值 —— 但每一项都是设置行真实需要的语义槽位，
// 硬拆成数据类反而更难读，这里显式豁免。
@Suppress("LongParameterList")
@Composable
fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    subtitle: String? = null,
    value: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    control: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(enabled = enabled, onClick = onClick)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 60.dp)
            .then(clickableModifier)
            .padding(horizontal = Spacing.md, vertical = 12.dp)
            // 禁用时整行变淡 —— 否则行看起来完全正常，却静默吞掉点击，
            // 用户只会以为界面卡住了。
            .alpha(if (enabled) 1f else 0.38f),
        // 内容只有一行（标题 24dp）时，最小高度撑出的内容区是 36dp，
        // 默认的 Top 排列会把多出的 12dp 全堆在下面，标题就往上飘了 6dp。
        // 居中排列让余量上下各分一半；内容超过最小高度时两者结果一致。
        verticalArrangement = Arrangement.Center
    ) {
        // 外层 Row：当前值与尾部控件和「标题+副标题」整组同级别 ——
        // 整组在左、它们在右，二者相对这一整组文字垂直居中。
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                // 内层 Row：图标与标题首行同一条中线。
                // 标题的盒子实测只有 19dp，比 24dp 的图标矮 ——
                // 挂到顶边图标就会比标题低半格，所以这里必须居中对齐。
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(ICON_SIZE)
                        )
                        Spacer(modifier = Modifier.width(Spacing.md))
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        // 副标题与标题左对齐 —— 有图标时缩进一个图标位
                        modifier = if (icon != null) {
                            Modifier.padding(start = TEXT_INDENT)
                        } else {
                            Modifier
                        }
                    )
                }
            }
            // 不绑在标题那一行的基线上：标题折行、有没有副标题，
            // 当前值都相对「标题+副标题」整组垂直居中（外层 Row 默认居中）。
            if (value != null) {
                Spacer(modifier = Modifier.width(Spacing.sm))
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (trailing != null) {
                Spacer(modifier = Modifier.width(Spacing.sm))
                trailing()
            }
        }
        if (control != null) {
            Spacer(modifier = Modifier.height(Spacing.sm))
            control()
        }
    }
}
