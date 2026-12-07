package com.jizhi.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * 形状令牌
 *
 * 刻意**不**接进 MaterialTheme.shapes —— 改了它会连带改变 Button / TextField /
 * AlertDialog 的默认圆角，波及已验收的首页、详情页与历史页。
 * 这里只作显式引用，不动全局。
 */
object AppShapes {
    /** 卡片圆角，与 12-04 既定规范一致 */
    val card = RoundedCornerShape(20.dp)

    /** 卡片内的次级控件（色块、行内按钮） */
    val control = RoundedCornerShape(12.dp)
}
