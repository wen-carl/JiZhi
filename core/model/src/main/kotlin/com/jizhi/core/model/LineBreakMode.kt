package com.jizhi.core.model

/**
 * 诗词内容换行模式
 */
enum class LineBreakMode(val value: Int, val displayName: String, val description: String) {
    /** 按系统默认规则显示 */
    DEFAULT(0, "默认", "按系统默认规则显示"),

    /** 行满时在标点处换行 */
    AUTO_PUNCTUATION(1, "智能标点换行", "一行显示不下时，根据「。」或「，」换行"),

    /** 强制在标点后换行 */
    FORCE_PUNCTUATION(2, "强制标点换行", "强制在「。」或「，」后换行（「。」后不换行）");

    companion object {
        fun fromValue(value: Int): LineBreakMode =
            entries.firstOrNull { it.value == value } ?: DEFAULT
    }
}
