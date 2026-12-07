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

    /** 回退命中后，后续至少还要对上这么多个字母 */
    private const val MIN_CONTINUATION = 2

    /**
     * 在 [text] 中定位 [highlight] 对应的精确区间
     *
     * @return 命中的字符区间；未命中返回 null
     */
    fun find(text: String, highlight: String): IntRange? {
        if (text.isEmpty() || highlight.isEmpty()) return null

        val pattern = buildPattern(highlight) ?: return null

        val match = pattern.find(text) ?: run {
            // 回退：用短句开头若干字匹配。
            //
            // 但只对上开头几个字太松 ——「峨眉山月」这样的四字组合在古诗里
            // 随处可见，会把毫不相干的句子也标成高亮（详情页里表现为
            // 某一句被莫名其妙拆成三行）。所以回退命中之后还要核对
            // 后续字母能否继续对上，对不上就宁可不高亮。
            //
            // 取的是短句的**前 FALLBACK_LENGTH 个字**，不是前几个字符：
            // 前几个字符里若夹着标点，匹配到的字就不足 FALLBACK_LENGTH 个，
            // 续接核对却按「已经对上 FALLBACK_LENGTH 个字」往后数，
            // 会漏掉一个字 —— 该高亮的不高亮。
            val letters = highlight.filter { it.isLetterOrDigit() }
            if (letters.length < FALLBACK_LENGTH) return null
            val shortened = buildPattern(letters.take(FALLBACK_LENGTH)) ?: return null
            val candidate = shortened.find(text) ?: return null
            if (!continuesAfter(text, candidate.range.last + 1, letters)) return null
            candidate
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
     * 回退命中之后，核对短句的后续字母能否继续对上
     *
     * [letters] 是短句里去掉标点后的字母序列；前 [FALLBACK_LENGTH] 个已经
     * 由回退模式对上，从第 FALLBACK_LENGTH 个继续往后核对。
     *
     * 只允许跳过标点与空白 —— 遇到别的字母就说明这里不是短句的落点。
     */
    private fun continuesAfter(text: String, from: Int, letters: String): Boolean {
        if (letters.length <= FALLBACK_LENGTH) return true

        var index = from
        var matched = 0
        for (i in FALLBACK_LENGTH until letters.length) {
            val expected = letters[i]
            while (index < text.length && text[index] != expected) {
                if (!text[index].isLetterOrDigit()) {
                    index++
                    continue
                }
                return false
            }
            if (index >= text.length) return false
            index++
            matched++
            if (matched >= MIN_CONTINUATION) return true
        }
        return matched >= MIN_CONTINUATION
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
