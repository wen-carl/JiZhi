package com.jizhi.core.model

/**
 * 短句精确高亮
 *
 * 场景：全文里找出「今日短句」所在的那几个字，只把它们标出来。
 *
 * 难点在于标点错位——短句 "帘外五更风，消受晓寒时节。" 出现在全文行
 * "帘外五更风，消受晓寒时节。刚剩秋辇一半，拥透帘残月。" 中时，
 * 去掉标点后的字符索引与原文并不一一对应。
 *
 * 解法：把短句的字符序列用「允许标点/空白插入」的正则串起来再匹配，
 * 从而拿到原文中精确的区间。
 */
object Highlighter {

    /** 允许出现在字符之间的标点与空白 */
    private const val SEPARATOR = "[\\p{P}\\p{Z}\\s]*"

    /** 回退匹配时使用的最短字符数 */
    private const val FALLBACK_LENGTH = 4

    /**
     * 在 [text] 中定位 [highlight] 对应的精确区间
     *
     * @return 命中的字符区间；未命中返回 null
     */
    fun find(text: String, highlight: String): IntRange? {
        if (text.isEmpty() || highlight.isEmpty()) return null

        val pattern = buildPattern(highlight) ?: return null

        val match = pattern.find(text) ?: run {
            // 回退：用短句开头若干字匹配，命中范围仍为精确区间
            if (highlight.length < FALLBACK_LENGTH) return null
            val shortened = buildPattern(highlight.take(FALLBACK_LENGTH)) ?: return null
            shortened.find(text) ?: return null
        }

        // 正则构造时过滤掉了标点，因此匹配区间不含短句末尾的标点。
        // 向后扩展把紧随其后的标点纳入区间 ——
        // 否则短句会被切成「高亮段 + 单独的标点段」，换行时断开。
        var end = match.range.last
        while (end + 1 < text.length && !text[end + 1].isLetterOrDigit()) {
            end++
        }
        return match.range.first..end
    }

    /**
     * 由短句构造匹配正则
     *
     * 只保留字母与数字（中文属于 letter），标点在原文中被当作可插入的分隔符。
     */
    private fun buildPattern(highlight: String): Regex? {
        val chars = highlight.filter { it.isLetterOrDigit() }
        if (chars.isEmpty()) return null
        val body = chars.map { Regex.escape(it.toString()) }.joinToString(SEPARATOR)
        return Regex(body)
    }
}
