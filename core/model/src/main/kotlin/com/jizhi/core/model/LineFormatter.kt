package com.jizhi.core.model

/**
 * 诗词内容格式化 —— 两套断行实现
 *
 * - [format]：按**字符数**估算每行能放多少字。桌面小组件跑在 Glance 里，
 *   量不到真实像素宽度，只能这样估算。
 * - [breakIntoLines] / [breakIntoRanges]：由调用方给出**真实宽度**来断行。
 *   App 内的主屏 / 详情页 / 历史页用 Compose 的文本测量器提供宽度。
 *
 * 两套的断行规则一致：都在标点处断，标点留在行尾。
 */
object LineFormatter {

    /**
     * 可作为断行点的标点
     *
     * 三档换行规则统一用这一组。此前「智能标点」用 8 个、「强制标点」
     * 只用 3 个，同一段文字在两档下的断点对不上，描述文案也对不上实现。
     */
    const val BREAKABLE = "。？！，、；："

    /** 每行默认估算字符数（仅 [format] 的智能标点档使用） */
    const val DEFAULT_CHARS_PER_LINE = 15

    /**
     * 按字符数估算断行
     *
     * @param content 原始内容
     * @param mode 换行模式
     * @param charsPerLine 每行估算字符数（仅智能标点使用）
     */
    fun format(
        content: String,
        mode: LineBreakMode,
        charsPerLine: Int = DEFAULT_CHARS_PER_LINE
    ): String = when (mode) {
        LineBreakMode.DEFAULT -> content
        LineBreakMode.AUTO_PUNCTUATION -> formatAutoPunctuation(content, charsPerLine)
        LineBreakMode.FORCE_PUNCTUATION -> formatForcePunctuation(content)
    }

    /**
     * 按真实宽度断行
     *
     * 与 [format] 的区别只在于「行满」的判据：这里用调用方量出来的实际宽度，
     * 而不是拍脑袋估的字数。
     *
     * @param text 原始内容
     * @param mode 换行模式
     * @param fits 判断一段文字能否排成一行；第二个参数是它在原文中的区间。
     *   宽度上限由回调自己带着 —— 渲染与判定必须用同一把尺子
     */
    fun breakIntoLines(
        text: String,
        mode: LineBreakMode,
        fits: (String) -> Boolean = { true }
    ): List<String> =
        breakIntoRanges(text, mode) { segment, _ -> fits(segment) }
            .map { text.substring(it.first, it.last + 1) }

    /**
     * 按真实宽度断行，返回每行在原文中的区间
     *
     * 要区间而不是字符串，是因为高亮区间要在同一套坐标系里对齐 ——
     * 断行会把高亮区间切开，每一段都得知道自己落在原文的哪一段。
     */
    fun breakIntoRanges(
        text: String,
        mode: LineBreakMode,
        fits: (String, IntRange) -> Boolean = { _, _ -> true }
    ): List<IntRange> {
        if (text.isEmpty()) return emptyList()
        val ranges = mutableListOf<IntRange>()
        forEachParagraphRange(text) { paragraph ->
            ranges += breakParagraphRange(text, paragraph, mode, fits)
        }
        return ranges
    }

    /**
     * 智能标点断行：放得下就接着放，放不下才在最近的标点处断行
     *
     * 与「强制换行」的区别是——短句不会被拆得稀碎。
     */
    private fun breakParagraphRange(
        text: String,
        range: IntRange,
        mode: LineBreakMode,
        fits: (String, IntRange) -> Boolean
    ): List<IntRange> = when (mode) {
        LineBreakMode.DEFAULT -> listOf(range)
        LineBreakMode.FORCE_PUNCTUATION -> punctuationRanges(text, range)
        LineBreakMode.AUTO_PUNCTUATION -> measuredRanges(text, range, fits)
    }

    /**
     * 按断行标点切分区间（标点留在段尾）
     */
    private fun punctuationRanges(text: String, range: IntRange): List<IntRange> {
        val ranges = mutableListOf<IntRange>()
        var start = range.first
        for (i in range) {
            if (text[i] in BREAKABLE) {
                ranges += start..i
                start = i + 1
            }
        }
        if (start <= range.last) ranges += start..range.last
        return ranges
    }

    /**
     * 智能标点断行（真实宽度版）
     *
     * 判定是「放得下才断」而不是「断了才放」—— 后者会让每行都超出上限一整段，
     * 行长忽长忽短。
     */
    private fun measuredRanges(
        text: String,
        range: IntRange,
        fits: (String, IntRange) -> Boolean
    ): List<IntRange> {
        val segments = punctuationRanges(text, range)
        // 整段没有可用断点：交给 Compose 的软换行，不要把词硬切开
        if (segments.size <= 1) return listOf(range)

        val lines = mutableListOf<IntRange>()
        var lineStart = range.first
        segments.forEach { segment ->
            if (lineStart < segment.first) {
                // 判定「这一行放不放下得下」时，量的是**候选整行** ——
                // 量整行而不是把各段宽度相加：相加会漏掉字间距，
                // 于是判定说放得下、渲染却折了行，断点就错位了。
                val candidate = text.substring(lineStart, segment.last + 1)
                if (!fits(candidate, lineStart..segment.last)) {
                    lines += lineStart until segment.first
                    lineStart = segment.first
                }
            }
        }
        lines += lineStart..range.last
        return lines
    }

    /**
     * 智能标点换行（字符数估算版）
     *
     * 与 [measuredRanges] 同一套规则，只是把宽度换成字数。
     */
    private fun formatAutoPunctuation(content: String, charsPerLine: Int): String {
        if (content.length <= charsPerLine) return content

        val segments = splitAtBreakable(content)
        if (segments.size <= 1) return content

        val builder = StringBuilder()
        var lineLength = 0
        segments.forEach { segment ->
            if (lineLength > 0 && lineLength + segment.length > charsPerLine) {
                builder.append('\n')
                lineLength = 0
            }
            builder.append(segment)
            lineLength += segment.length
        }
        return builder.toString().trim()
    }

    /**
     * 强制标点换行：每个标点后都换行（末尾不换）
     */
    private fun formatForcePunctuation(content: String): String {
        val builder = StringBuilder()
        content.forEachIndexed { index, ch ->
            builder.append(ch)
            val isLastChar = index == content.length - 1
            if (ch in BREAKABLE && !isLastChar) {
                builder.append('\n')
            }
        }
        return builder.toString().trim()
    }

    /**
     * 按断行标点切分为若干段（标点保留在段尾）
     *
     * 段内不做 trim —— 拼回去必须与原文逐字相同，否则高亮区间会错位。
     */
    fun splitAtBreakable(content: String): List<String> {
        val segments = mutableListOf<String>()
        val current = StringBuilder()
        content.forEach { ch ->
            current.append(ch)
            if (ch in BREAKABLE) {
                segments.add(current.toString())
                current.clear()
            }
        }
        if (current.isNotEmpty()) segments.add(current.toString())
        return segments
    }

    /**
     * 逐段遍历「按换行符切出的段落」，跳过空段
     *
     * 给出的是区间而不是文本 —— 区间才能和原文的坐标对齐。
     */
    private fun forEachParagraphRange(text: String, action: (IntRange) -> Unit) {
        var start = 0
        var i = 0
        while (i <= text.length) {
            if (i == text.length || text[i] == '\n') {
                emitParagraph(text, start, i, action)
                start = i + 1
            }
            i++
        }
    }

    /**
     * 抛出一个非空段落
     */
    private fun emitParagraph(text: String, start: Int, end: Int, action: (IntRange) -> Unit) {
        if (end <= start) return
        val range = start until end
        if (text.substring(range.first, range.last + 1).isNotBlank()) {
            action(range)
        }
    }
}
