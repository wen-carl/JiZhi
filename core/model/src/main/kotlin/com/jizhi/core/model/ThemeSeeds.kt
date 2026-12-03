package com.jizhi.core.model

/**
 * 4 个种子色
 *
 * 用户只需表达色相意图，其余 ColorScheme 角色由 tonal 算法派生。
 *
 * @param primary 主色
 * @param secondary 次色
 * @param tertiary 第三色
 * @param background 背景色（决定整个 App 的底色）
 */
data class ThemeSeeds(
    val primary: Int,
    val secondary: Int,
    val tertiary: Int,
    val background: Int
) {
    companion object {
        /** 默认取自「青花瓷」 */
        val DEFAULT = ThemeSeeds(
            primary = 0xFF1E5AA8.toInt(),
            secondary = 0xFF4A90D9.toInt(),
            tertiary = 0xFFC56A2A.toInt(),
            background = 0xFFF2F5F7.toInt()
        )
    }
}
