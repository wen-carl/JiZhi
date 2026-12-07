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
     * @param mode 换行模式 —— 决定短句内部怎么断行
     * @param fits 判断一段文字能否排成一行；第二个参数是它在**这一段**里
     *   被加粗高亮的区间（null 表示无高亮）
     */
    fun splitSegments(
        line: String,
        highlight: String,
        mode: LineBreakMode,
        fits: (String, IntRange?) -> Boolean = { _, _ -> true }
    ): List<HighlightedSegment> {
        if (line.isEmpty()) return emptyList()

        val highlightRange = if (highlight.isEmpty()) null else Highlighter.find(line, highlight)

        // 先按换行模式把整行断好，再在每一行内部算高亮区间。
        //
        // 高亮是**着色**，不该影响断行 —— 此前先按高亮边界把行切成
        // 「高亮前 / 高亮 / 高亮后」三段，再各自断行，
        // 于是高亮一旦落在句中某个字上，这一行就被拆成了三行。
        val ranges = LineFormatter.breakIntoRanges(line, mode) { segment, range ->
            // 把高亮在**这一段**里的区间交给调用方 ——
            // 高亮是加粗的，更宽，判定「放不放下得下」时必须按加粗后的样子量，
            // 否则判定说放得下、渲染却折了行。
            fits(segment, highlightRange?.let { localHighlight(range, it) })
        }

        return ranges.mapNotNull { range ->
            val text = line.substring(range.first, range.last + 1)
            if (text.isBlank()) return@mapNotNull null
            val local = localHighlight(range, highlightRange)
            HighlightedSegment(
                text = text,
                highlightStart = local?.first ?: -1,
                highlightEnd = local?.last ?: -1
            )
        }
    }

    /**
     * 把高亮区间换算成行内下标
     *
     * 断行可能把高亮区间切成几段，每一段都要知道自己落在本行的哪里。
     */
    private fun localHighlight(
        range: IntRange,
        highlight: IntRange?
    ): IntRange? {
        if (highlight == null) return null
        val start = maxOf(highlight.first, range.first)
        val end = minOf(highlight.last, range.last)
        if (start > end) return null
        return (start - range.first)..(end - range.first)
    }
}
