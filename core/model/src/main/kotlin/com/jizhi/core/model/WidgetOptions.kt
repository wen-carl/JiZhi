package com.jizhi.core.model

/**
 * 字体选项
 */
data class FontOption(
    val id: String,
    val name: String,
    val fontFamily: String,
    val isCustom: Boolean = false,
    val fontPath: String? = null
)

/**
 * 系统字体选项
 */
object FontOptions {
    val systemFonts = listOf(
        FontOption("default", "系统默认", "default"),
        FontOption("sans_serif", "无衬线体", "sans-serif"),
        FontOption("serif", "衬线体", "serif"),
        FontOption("monospace", "等宽体", "monospace")
    )
}

/**
 * 背景色 / 文字色选项
 */
data class BackgroundColorOption(
    val name: String,
    val color: Int
)

/**
 * 常用颜色预设
 */
object WidgetColors {
    val BACKGROUND_COLORS = listOf(
        BackgroundColorOption("透明", 0x00000000.toInt()),
        BackgroundColorOption("纯白", 0xFFFFFFFF.toInt()),
        BackgroundColorOption("纯黑", 0xFF000000.toInt()),
        BackgroundColorOption("浅灰", 0xFFF5F5F5.toInt()),
        BackgroundColorOption("深灰", 0xFF333333.toInt()),
        BackgroundColorOption("淡蓝", 0xFFE3F2FD.toInt()),
        BackgroundColorOption("淡绿", 0xFFE8F5E9.toInt()),
        BackgroundColorOption("淡黄", 0xFFFFFDE7.toInt()),
        BackgroundColorOption("淡粉", 0xFFFCE4EC.toInt()),
        BackgroundColorOption("淡紫", 0xFFF3E5F5.toInt()),
        BackgroundColorOption("半透明黑", 0x80000000.toInt()),
        BackgroundColorOption("半透明白", 0x80FFFFFF.toInt())
    )

    val TEXT_COLORS = listOf(
        BackgroundColorOption("纯白", 0xFFFFFFFF.toInt()),
        BackgroundColorOption("纯黑", 0xFF000000.toInt()),
        BackgroundColorOption("浅灰", 0xFFE0E0E0.toInt()),
        BackgroundColorOption("深灰", 0xFF333333.toInt()),
        BackgroundColorOption("淡红", 0xFFFFCDD2.toInt()),
        BackgroundColorOption("淡蓝", 0xFFBBDEFB.toInt()),
        BackgroundColorOption("淡绿", 0xFFC8E6C9.toInt()),
        BackgroundColorOption("金色", 0xFFFFD54F.toInt())
    )
}

/**
 * 更新周期选项（小时）
 *
 * 注意：WorkManager 周期任务下限为 15 分钟，0.25f 与 0.5f 均合法，
 * 换算时须按分钟而非直接取整小时。
 */
object UpdateIntervalOptions {
    val options = listOf(
        0.25f to "15分钟",
        0.5f to "30分钟",
        1f to "1小时",
        2f to "2小时",
        3f to "3小时",
        6f to "6小时",
        8f to "8小时",
        24f to "1天",
        -1f to "永不自动更新"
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
 */
data class WidgetSentence(
    val content: String,
    val title: String = "诗词",
    val dynasty: String = "未知",
    val author: String = "未知"
)

/**
 * 默认句子列表（带完整信息）
 */
fun getDefaultSentencesWithInfo(): List<WidgetSentence> = listOf(
    WidgetSentence("今天也要加油哦！", "励志", "现代", "匿名")
)

/**
 * 默认句子列表
 */
fun getDefaultSentences(): List<String> = listOf("今天也要加油哦！")

/**
 * 历史记录保留条数选项
 */
object HistoryKeepCountOptions {
    val options = listOf(
        100 to "保留最近 100 条",
        200 to "保留最近 200 条",
        500 to "保留最近 500 条",
        1000 to "保留最近 1000 条",
        0 to "永久保留"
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
