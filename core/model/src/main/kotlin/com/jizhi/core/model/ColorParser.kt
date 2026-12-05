package com.jizhi.core.model

import java.util.Locale

/**
 * 颜色值解析
 *
 * 供设置页的「自定义颜色」输入框使用。
 */
object ColorParser {

    /**
     * 解析 ARGB 颜色字符串
     *
     * 支持：
     *  - `#AARRGGBB`（8 位，含 alpha）
     *  - `#RRGGBB`（6 位，alpha 视为 FF）
     *  - 可省略 `#` 前缀
     *
     * @return 解析出的颜色值；格式非法时返回 null
     */
    fun parse(input: String): Int? {
        val text = input.trim().removePrefix("#")
        if (text.isEmpty()) return null
        if (text.any { !isHexDigit(it) }) return null

        return when (text.length) {
            6 -> {
                val rgb = text.toLongOrNull(16) ?: return null
                (0xFF000000L or rgb).toInt()
            }

            8 -> text.toLongOrNull(16)?.toInt()
            else -> null
        }
    }

    /**
     * 格式化为 `#AARRGGBB`
     */
    fun format(color: Int): String =
        String.format(Locale.ROOT, "#%08X", color)

    /** 是否为十六进制数字字符 */
    private fun isHexDigit(ch: Char): Boolean =
        ch in '0'..'9' || ch in 'a'..'f' || ch in 'A'..'F'
}
