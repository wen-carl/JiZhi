package com.jizhi.core.model

/**
 * 带高亮区间的文本片段
 *
 * @param text 片段文本
 * @param highlightStart 高亮起始下标（含），-1 表示本段无高亮
 * @param highlightEnd 高亮结束下标（含），-1 表示本段无高亮
 */
data class HighlightedSegment(
    val text: String,
    val highlightStart: Int = -1,
    val highlightEnd: Int = -1
) {
    val hasHighlight: Boolean get() = highlightStart >= 0 && highlightEnd >= highlightStart
}

/**
 * 短句高亮的切分
 *
 * 关键点：**必须先在整行上定位短句，再切分**。
 * 若先按标点把行切成片段，再拿短句去片段里找，短句必然比片段长，
 * 永远匹配不上 —— 高亮就完全不出现。
 */
object TextHighlighter {

    /**
     * 把一行文本切成若干片段，标出短句所在的部分
     *
     * @param line 整行原文
     * @param highlight 短句（今日推送的那一句）
     * @param mode 换行模式 —— 决定短句内部是否按标点再断行
     */
    fun splitSegments(
        line: String,
        highlight: String,
        mode: LineBreakMode
    ): List<HighlightedSegment> {
        if (highlight.isEmpty() || line.isEmpty()) {
            return plainSegments(line, mode)
        }

        val range = Highlighter.find(line, highlight)
            ?: return plainSegments(line, mode)

        val before = line.substring(0, range.first)
        val matched = line.substring(range.first, range.last + 1)
        val after = line.substring(range.last + 1)

        val segments = mutableListOf<HighlightedSegment>()

        // 短句之前
        plainSegments(before, mode).forEach { segments.add(it) }

        // 短句本身 —— 整段高亮，内部按模式断行（各行都继承高亮）
        val inner = LineFormatter.split(LineFormatter.format(matched, mode))
        inner.forEach { part ->
            segments.add(HighlightedSegment(part, 0, part.length - 1))
        }

        // 短句之后
        plainSegments(after, mode).forEach { segments.add(it) }

        return segments.filter { it.text.isNotBlank() }
    }

    /**
     * 不含高亮的普通切分
     */
    private fun plainSegments(text: String, mode: LineBreakMode): List<HighlightedSegment> {
        if (text.isEmpty()) return emptyList()
        val lines = LineFormatter.split(LineFormatter.format(text, mode))
        return lines.map { HighlightedSegment(it) }
    }
}
