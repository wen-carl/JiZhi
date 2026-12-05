package com.jizhi.core.model

/**
 * 诗词内容换行模式
 */
enum class LineBreakMode(val value: Int) {
    /** 按系统默认规则显示 */
    DEFAULT(0),

    /** 行满时在标点处换行 */
    AUTO_PUNCTUATION(1),

    /** 强制在标点后换行 */
    FORCE_PUNCTUATION(2);

    companion object {
        fun fromValue(value: Int): LineBreakMode =
            entries.firstOrNull { it.value == value } ?: DEFAULT
    }
}
