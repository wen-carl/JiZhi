package com.jizhi.core.model

/**
 * 取色器的固定色盘
 *
 * 两部分：
 * 1. **Material 基础色相** —— 12 个色相 × 4 个明度档，覆盖"想要某个色系"
 * 2. **传统色** —— 取自《中国传统色》，覆盖"想要某个特定的名字"
 */
object ColorPalette {

    /** 传统色（名称 → ARGB） */
    val traditionalColors: List<Pair<String, Int>> = listOf(
        "胭脂" to 0xFF9D2933.toInt(),
        "朱砂" to 0xFFC1352A.toInt(),
        "丹" to 0xFFE05A47.toInt(),
        "缃" to 0xFFF0A08A.toInt(),
        "藕荷" to 0xFFC79BB8.toInt(),
        "洋红" to 0xFFD75B6A.toInt(),
        "海棠" to 0xFFDC6B5B.toInt(),
        "靛蓝" to 0xFF1E5AA8.toInt(),
        "天青" to 0xFFC9DCEF.toInt(),
        "淡青" to 0xFF4A90D9.toInt(),
        "石青" to 0xFF4A6E8A.toInt(),
        "群青" to 0xFF425CC6.toInt(),
        "绀青" to 0xFF124880.toInt(),
        "竹绿" to 0xFF3B7A57.toInt(),
        "豆青" to 0xFFA8C9A0.toInt(),
        "竹青" to 0xFF5E9C73.toInt(),
        "秋香" to 0xFFD8C99B.toInt(),
        "姜黄" to 0xFF8C7A3F.toInt(),
        "缃叶" to 0xFFB5A05A.toInt(),
        "赭石" to 0xFFC56A2A.toInt(),
        "金" to 0xFFD4A24C.toInt(),
        "藤黄" to 0xFFE8C547.toInt(),
        "檀" to 0xFF9C6B4E.toInt(),
        "黛" to 0xFF3A4149.toInt(),
        "墨" to 0xFF1F2328.toInt(),
        "缁" to 0xFF231F20.toInt(),
        "粉" to 0xFFE8A0A8.toInt(),
        "藕" to 0xFFDEE1E3.toInt(),
        "缟" to 0xFFEFEAE0.toInt(),
        "瓷白" to 0xFFF2F5F7.toInt(),
        "象牙白" to 0xFFFFF8E7.toInt(),
        "月白" to 0xFFD6ECF0.toInt(),
        "缥色" to 0xFFA2C4C9.toInt(),
        "苍筤" to 0xFF519A8C.toInt()
    )

    /**
     * Material 基础色相的 12 个色相（HSL 的色相角）
     */
    private val HUES = listOf(
        0.0,    // 红
        30.0,   // 橙
        60.0,   // 黄
        90.0,   // 黄绿
        120.0,  // 绿
        150.0,  // 青绿
        180.0,  // 青
        210.0,  // 天蓝
        240.0,  // 蓝
        270.0,  // 紫
        300.0,  // 品红
        330.0   // 玫红
    )

    /**
     * 生成 Material 基础色板
     *
     * 每个色相取 4 个饱和度/明度档位，共 48 个色块。
     */
    val materialColors: List<Int> = buildList {
        HUES.forEach { hue ->
            // (饱和度, 明度)
            addAll(
                listOf(
                    0.40f to 0.95f,
                    0.60f to 0.80f,
                    0.70f to 0.55f,
                    0.85f to 0.35f
                ).map { (sat, light) -> hslToArgb(hue, sat, light) }
            )
        }
    }

    /** 全部可选颜色 */
    val all: List<Int> = materialColors + traditionalColors.map { it.second }

    /**
     * HSL → ARGB
     *
     * 纯计算，可单测。
     */
    fun hslToArgb(hue: Double, saturation: Float, lightness: Float): Int {
        val c: Float = (1f - kotlin.math.abs(2f * lightness - 1f)) * saturation
        val h: Float = (((hue % 360) + 360) % 360 / 60).toFloat()
        val x: Float = c * (1f - kotlin.math.abs(h % 2f - 1f))
        val m: Float = lightness - c / 2f

        val (r, g, b) = when (h.toInt()) {
            0 -> Triple(c, x, 0f)
            1 -> Triple(x, c, 0f)
            2 -> Triple(0f, c, x)
            3 -> Triple(0f, x, c)
            4 -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }

        val rInt = ((r + m) * 255).toInt().coerceIn(0, 255)
        val gInt = ((g + m) * 255).toInt().coerceIn(0, 255)
        val bInt = ((b + m) * 255).toInt().coerceIn(0, 255)

        return (0xFF shl 24) or (rInt shl 16) or (gInt shl 8) or bInt
    }

    /**
     * ARGB → HSL（hue: 0~360, saturation: 0~1, lightness: 0~1）
     */
    fun argbToHsl(argb: Int): Triple<Double, Float, Float> {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f

        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val l = (max + min) / 2f
        val d = max - min

        if (d == 0f) return Triple(0.0, 0f, l)

        val s = if (l > 0.5f) d / (2f - max - min) else d / (max + min)
        val h = when (max) {
            r -> ((g - b) / d + if (g < b) 6f else 0f)
            g -> ((b - r) / d + 2f)
            else -> ((r - g) / d + 4f)
        } * 60f

        return Triple(h.toDouble(), s, l)
    }

    /**
     * HSL → ARGB（给定 hue/saturation/lightness）
     */
    fun hsl(hue: Double, saturation: Float, lightness: Float): Int =
        hslToArgb(hue, saturation, lightness)
}
