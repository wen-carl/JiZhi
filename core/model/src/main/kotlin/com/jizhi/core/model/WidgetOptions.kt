package com.jizhi.core.model

/**
 * 字体选项
 */
data class FontOption(
    val id: String,
    val fontFamily: String,
    val fontPath: String? = null
) {
    /**
     * 是否为自定义字体
     *
     * 由 id 判定，不另设标志位 —— 标志位与 id 前缀是两处真相，
     * 两者一旦不一致，自定义字体会被当成系统字体渲染，字形悄悄回退。
     */
    val isCustom: Boolean get() = FontId.isCustom(id)
}

/**
 * 系统字体选项
 */
object FontOptions {
    val systemFonts = listOf(
        FontOption(FontId.DEFAULT, FontFamilyName.DEFAULT),
        FontOption(FontId.SANS_SERIF, FontFamilyName.SANS_SERIF),
        FontOption(FontId.SERIF, FontFamilyName.SERIF),
        FontOption(FontId.MONOSPACE, FontFamilyName.MONOSPACE)
    )

    /**
     * 默认字体选项（衬线）
     *
     * 解析失败、找不到选项时统一回落到它 —— 避免各处各写一份字面量，
     * 改一处漏一处，字体就会静默回退成别的样子。
     */
    val default: FontOption = systemFonts.first { it.id == FontId.SERIF }
}

/**
 * 背景色 / 文字色选项
 */
data class BackgroundColorOption(
    val color: Int
)

/**
 * 常用颜色预设
 *
 * 色值只在这里定义一次 —— 显示名映射（app/ui/theme/ThemeLabels.kt）
 * 按同一批常量反查，改色值不会出现「颜色换了、名字还是旧的」。
 */
object WidgetColors {
    // 背景色预设
    const val TRANSPARENT = 0x00000000.toInt()
    const val WHITE = 0xFFFFFFFF.toInt()
    const val BLACK = 0xFF000000.toInt()
    const val LIGHT_GRAY = 0xFFF5F5F5.toInt()
    const val DARK_GRAY = 0xFF333333.toInt()
    const val LIGHT_BLUE = 0xFFE3F2FD.toInt()
    const val LIGHT_GREEN = 0xFFE8F5E9.toInt()
    const val LIGHT_YELLOW = 0xFFFFFDE7.toInt()
    const val LIGHT_PINK = 0xFFFCE4EC.toInt()
    const val LIGHT_PURPLE = 0xFFF3E5F5.toInt()
    const val SEMI_BLACK = 0x80000000.toInt()
    const val SEMI_WHITE = 0x80FFFFFF.toInt()

    // 文字色预设 —— 与背景色预设不是同一组色值，
    // 但两者共用同一批显示名（浅灰、浅蓝、浅绿），故另起常量名以免混用
    const val LIGHT_GRAY_TEXT = 0xFFE0E0E0.toInt()
    const val LIGHT_BLUE_TEXT = 0xFFBBDEFB.toInt()
    const val LIGHT_GREEN_TEXT = 0xFFC8E6C9.toInt()
    const val LIGHT_RED = 0xFFFFCDD2.toInt()
    const val GOLD = 0xFFFFD54F.toInt()

    val BACKGROUND_COLORS = listOf(
        BackgroundColorOption(TRANSPARENT),
        BackgroundColorOption(WHITE),
        BackgroundColorOption(BLACK),
        BackgroundColorOption(LIGHT_GRAY),
        BackgroundColorOption(DARK_GRAY),
        BackgroundColorOption(LIGHT_BLUE),
        BackgroundColorOption(LIGHT_GREEN),
        BackgroundColorOption(LIGHT_YELLOW),
        BackgroundColorOption(LIGHT_PINK),
        BackgroundColorOption(LIGHT_PURPLE),
        BackgroundColorOption(SEMI_BLACK),
        BackgroundColorOption(SEMI_WHITE)
    )

    val TEXT_COLORS = listOf(
        BackgroundColorOption(WHITE),
        BackgroundColorOption(BLACK),
        BackgroundColorOption(LIGHT_GRAY_TEXT),
        BackgroundColorOption(DARK_GRAY),
        BackgroundColorOption(LIGHT_RED),
        BackgroundColorOption(LIGHT_BLUE_TEXT),
        BackgroundColorOption(LIGHT_GREEN_TEXT),
        BackgroundColorOption(GOLD)
    )
}

/**
 * 更新周期选项（小时）
 *
 * 注意：WorkManager 周期任务下限为 15 分钟，0.25f 与 0.5f 均合法，
 * 换算时须按分钟而非直接取整小时。
 *
 * 这里只保留数值 —— 显示名属于本地化文案，由 app 层映射
 * （见 app/ui/theme/ThemeLabels.kt 的 updateIntervalLabel）。
 */
object UpdateIntervalOptions {
    /** 15 分钟 */
    const val FIFTEEN_MINUTES = 0.25f

    /** 30 分钟 */
    const val THIRTY_MINUTES = 0.5f

    /** 1 小时 */
    const val ONE_HOUR = 1f

    /** 2 小时 */
    const val TWO_HOURS = 2f

    /** 3 小时 */
    const val THREE_HOURS = 3f

    /** 6 小时 */
    const val SIX_HOURS = 6f

    /** 8 小时 */
    const val EIGHT_HOURS = 8f

    /** 24 小时 */
    const val ONE_DAY = 24f

    /** 「永不自动更新」的取值 */
    const val NEVER = -1f

    /** 默认更新周期（小时） */
    const val DEFAULT_HOURS = ONE_HOUR

    val options = listOf(
        FIFTEEN_MINUTES,
        THIRTY_MINUTES,
        ONE_HOUR,
        TWO_HOURS,
        THREE_HOURS,
        SIX_HOURS,
        EIGHT_HOURS,
        ONE_DAY,
        NEVER
    )

    /**
     * 小时换算为 WorkManager 可用的分钟数
     *
     * WorkManager 周期任务最短 15 分钟；此前直接把小时取整（0.25f → 0）
     * 会触发 IllegalArgumentException。
     */
    fun toMinutes(intervalHours: Float): Int =
        (intervalHours * 60).toInt().coerceAtLeast(MIN_INTERVAL_MINUTES)

    /** WorkManager 周期任务的最短间隔（分钟） */
    const val MIN_INTERVAL_MINUTES = 15
}

/**
 * 小组件句子数据类（带标题、作者信息）
 *
 * 标题 / 朝代 / 作者的缺省值为空串 —— 缺失即为空，
 * 具体显示什么由 app 层按当前语言补齐（core:model 不持有本地化文案）。
 */
data class WidgetSentence(
    val content: String,
    val title: String = "",
    val dynasty: String = "",
    val author: String = ""
)

/**
 * 历史记录保留条数选项
 *
 * 只保留数值 —— 显示名属于本地化文案，由 app 层映射
 * （见 app/ui/theme/ThemeLabels.kt 的 keepCountLabel）。
 */
object HistoryKeepCountOptions {
    /** 保留 100 条 */
    const val HUNDRED = 100

    /** 保留 200 条 */
    const val TWO_HUNDRED = 200

    /** 保留 500 条 */
    const val FIVE_HUNDRED = 500

    /** 保留 1000 条 */
    const val ONE_THOUSAND = 1000

    /** 0 表示永久保留 */
    const val FOREVER = 0

    /** 默认保留条数 */
    const val DEFAULT = FIVE_HUNDRED

    val options = listOf(
        HUNDRED,
        TWO_HUNDRED,
        FIVE_HUNDRED,
        ONE_THOUSAND,
        FOREVER
    )

    /**
     * 实际应保留的条数
     *
     * 0 表示永久保留，返回 Int.MAX_VALUE 以便一次查询完成清理。
     */
    fun effectiveCount(keepCount: Int): Int =
        if (keepCount <= 0) Int.MAX_VALUE else keepCount
}
