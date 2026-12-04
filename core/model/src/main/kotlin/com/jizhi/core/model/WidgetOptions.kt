package com.jizhi.core.model

/**
 * 字体选项
 */
data class FontOption(
    val id: String,
    val fontFamily: String,
    val isCustom: Boolean = false,
    val fontPath: String? = null
)

/**
 * 系统字体选项
 */
object FontOptions {
    val systemFonts = listOf(
        FontOption("default", "default"),
        FontOption("sans_serif", "sans-serif"),
        FontOption("serif", "serif"),
        FontOption("monospace", "monospace")
    )
}

/**
 * 背景色 / 文字色选项
 */
data class BackgroundColorOption(
    val color: Int
)

/**
 * 常用颜色预设
 */
object WidgetColors {
    val BACKGROUND_COLORS = listOf(
        BackgroundColorOption(0x00000000.toInt()),
        BackgroundColorOption(0xFFFFFFFF.toInt()),
        BackgroundColorOption(0xFF000000.toInt()),
        BackgroundColorOption(0xFFF5F5F5.toInt()),
        BackgroundColorOption(0xFF333333.toInt()),
        BackgroundColorOption(0xFFE3F2FD.toInt()),
        BackgroundColorOption(0xFFE8F5E9.toInt()),
        BackgroundColorOption(0xFFFFFDE7.toInt()),
        BackgroundColorOption(0xFFFCE4EC.toInt()),
        BackgroundColorOption(0xFFF3E5F5.toInt()),
        BackgroundColorOption(0x80000000.toInt()),
        BackgroundColorOption(0x80FFFFFF.toInt())
    )

    val TEXT_COLORS = listOf(
        BackgroundColorOption(0xFFFFFFFF.toInt()),
        BackgroundColorOption(0xFF000000.toInt()),
        BackgroundColorOption(0xFFE0E0E0.toInt()),
        BackgroundColorOption(0xFF333333.toInt()),
        BackgroundColorOption(0xFFFFCDD2.toInt()),
        BackgroundColorOption(0xFFBBDEFB.toInt()),
        BackgroundColorOption(0xFFC8E6C9.toInt()),
        BackgroundColorOption(0xFFFFD54F.toInt())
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
    val options = listOf(
        0.25f,
        0.5f,
        1f,
        2f,
        3f,
        6f,
        8f,
        24f,
        NEVER
    )

    /** 「永不自动更新」的取值 */
    const val NEVER = -1f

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
    val options = listOf(
        100,
        200,
        500,
        1000,
        0
    )

    /** 默认保留条数 */
    const val DEFAULT = 500

    /**
     * 实际应保留的条数
     *
     * 0 表示永久保留，返回 Int.MAX_VALUE 以便一次查询完成清理。
     */
    fun effectiveCount(keepCount: Int): Int =
        if (keepCount <= 0) Int.MAX_VALUE else keepCount
}
