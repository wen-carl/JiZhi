package com.jizhi.core.model

/**
 * 诗词内容格式化 —— 三档换行规则的**唯一实现**
 *
 * 原有实现分散在 PoemFormatter 与 DetailScreen 两处且逻辑不一致，
 * 现统一到此处，主屏与详情页共用。
 */
object LineFormatter {

    /** 可作为断行点的标点 */
    private const val BREAKABLE = "。？！，、；："

    /**
     * 按换行模式格式化内容
     *
     * @param content 原始内容
     * @param mode 换行模式
     * @param charsPerLine 每行估算字符数（仅智能换行使用）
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
     * 智能标点换行：行满时才在最近的标点处断行
     *
     * 与「强制换行」的区别是——短句不会被拆得稀碎。
     */
    private fun formatAutoPunctuation(content: String, charsPerLine: Int): String {
        if (content.length <= charsPerLine) return content

        val segments = splitAtPunctuation(content)
        if (segments.size <= 1) return content

        val builder = StringBuilder()
        var lineLength = 0
        segments.forEachIndexed { index, segment ->
            builder.append(segment)
            lineLength += segment.length
            val isLast = index == segments.lastIndex
            if (!isLast && lineLength >= charsPerLine) {
                builder.append('\n')
                lineLength = 0
            }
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
            if (ch in "，。；" && !isLastChar) {
                builder.append('\n')
            }
        }
        return builder.toString().trim()
    }

    /**
     * 按标点切分为若干段（标点保留在段尾）
     */
    private fun splitAtPunctuation(content: String): List<String> {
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
     * 将内容按行分割，丢弃空行
     */
    fun split(content: String): List<String> =
        content.split('\n').filter { it.isNotBlank() }

    /**
     * 按标点分段（标点保留在段尾）
     *
     * 「词」的传统排版方式：长短句以标点为界分行。
     */
    fun splitByPunctuation(content: String): List<String> {
        val segments = mutableListOf<String>()
        val current = StringBuilder()
        content.forEach { ch ->
            current.append(ch)
            if (ch in BREAKABLE) {
                segments.add(current.toString().trim())
                current.clear()
            }
        }
        if (current.isNotEmpty()) segments.add(current.toString().trim())
        return segments.filter { it.isNotEmpty() }
    }

    /** 每行默认估算字符数 */
    const val DEFAULT_CHARS_PER_LINE = 15
}
