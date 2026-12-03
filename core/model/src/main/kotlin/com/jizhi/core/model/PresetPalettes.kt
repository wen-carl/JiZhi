package com.jizhi.core.model

/**
 * 6 套中国传统色预设
 *
 * 色值取自《中国传统色》系列（故宫色），每套含三个色相种子与一个「纸面色」。
 * 亮/暗两套由 tonal 算法从同一组种子派生，保证协调。
 */
object PresetPalettes {

    /** 青花瓷 —— 靛蓝 + 瓷白 */
    val QINGHUA = ThemeSeeds(
        primary = 0xFF1E5AA8.toInt(),
        secondary = 0xFF4A90D9.toInt(),
        tertiary = 0xFFC9DCEF.toInt(),
        background = 0xFFF2F5F7.toInt()
    )

    /** 胭脂 —— 胭脂红 + 米白 */
    val YANZHI = ThemeSeeds(
        primary = 0xFF9D2933.toInt(),
        secondary = 0xFFD75B6A.toInt(),
        tertiary = 0xFFE8A0A8.toInt(),
        background = 0xFFFBF3F0.toInt()
    )

    /** 朱砂 —— 朱砂 + 宣纸 */
    val ZHUANSHA = ThemeSeeds(
        primary = 0xFFC1352A.toInt(),
        secondary = 0xFFE05A47.toInt(),
        tertiary = 0xFFF0A08A.toInt(),
        background = 0xFFFBF4E8.toInt()
    )

    /** 竹青 —— 竹绿 + 素白 */
    val ZHUQING = ThemeSeeds(
        primary = 0xFF3B7A57.toInt(),
        secondary = 0xFF5E9C73.toInt(),
        tertiary = 0xFFA8C9A0.toInt(),
        background = 0xFFF1F6F2.toInt()
    )

    /** 敦煌 —— 赭石 + 石青 + 金 */
    val DUNHUANG = ThemeSeeds(
        primary = 0xFFC56A2A.toInt(),
        secondary = 0xFF4A6E8A.toInt(),
        tertiary = 0xFFD4A24C.toInt(),
        background = 0xFFF7F1E4.toInt()
    )

    /** 秋香 —— 姜黄 + 缃叶 + 陈黄 */
    val QIUXIANG = ThemeSeeds(
        primary = 0xFF8C7A3F.toInt(),
        secondary = 0xFFB5A05A.toInt(),
        tertiary = 0xFFD8C99B.toInt(),
        background = 0xFFF8F4E6.toInt()
    )

    /** 全部预设，按 [PaletteId] 顺序 */
    val all: Map<PaletteId, ThemeSeeds> = mapOf(
        PaletteId.QINGHUA to QINGHUA,
        PaletteId.YANZHI to YANZHI,
        PaletteId.ZHUANSHA to ZHUANSHA,
        PaletteId.ZHUQING to ZHUQING,
        PaletteId.DUNHUANG to DUNHUANG,
        PaletteId.QIUXIANG to QIUXIANG
    )

    /** 取指定预设的种子色；非预设（跟随壁纸/自定义）返回 null */
    fun seedsOf(paletteId: PaletteId): ThemeSeeds? = all[paletteId]
}
