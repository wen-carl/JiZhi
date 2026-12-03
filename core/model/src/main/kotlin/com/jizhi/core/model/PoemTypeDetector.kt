package com.jizhi.core.model

/**
 * 词牌库数据
 *
 * @param titles 唯一裸词牌名（含别体本身作为独立词牌名）
 * @param variants 别名 -> 规范词牌名
 */
data class CiTitles(
    val titles: Set<String>,
    val variants: Map<String, String>
) {
    /** 所有可触发「词」判定的词牌名：规范名 + 别名 */
    val allNames: Set<String> = titles + variants.keys

    /** 规范名 -> 别名集合 */
    val aliases: Map<String, Set<String>> = buildMap {
        variants.forEach { (alias, canonical) ->
            getOrPut(canonical) { emptySet() }.let { existing ->
                put(canonical, existing + alias)
            }
        }
    }

    companion object {
        val EMPTY = CiTitles(emptySet(), emptyMap())
    }
}

/**
 * 诗 / 词 判定器
 *
 * 判定优先级：
 *  1. 标题以「词牌名 + 分隔符」开头 → 词
 *     API 对词一律返回「词牌·首句」形态，这是最可靠的判据
 *  2. 正文句长参差（极差 > 2）且行数 ≥ 2 → 词
 *  3. 标题完全等于词牌名 → 词
 *     但正文句式整齐时不生效：部分词牌名与诗名同形
 *     （如「春晓」「相思」「出塞」「梅花」「春风」「塞下曲」「长歌行」），
 *     整齐的正文更能说明它是诗
 *  4. 其余 → 诗
 */
class PoemTypeDetector(private val ciTitles: CiTitles = CiTitles.EMPTY) {

    /**
     * @param title 标题，如「好事近·帘外五更风」或「好事近」
     * @param content 正文（换行分行）
     */
    fun detect(title: String, content: String = ""): PoemType {
        val clean = title.trim()
        if (matchesCiTitleWithSeparator(clean)) return PoemType.CI
        if (hasVaryingLineLength(content)) return PoemType.CI
        if (clean in ciTitles.allNames && !hasUniformLineLength(content)) return PoemType.CI
        return PoemType.POEM
    }

    /**
     * 标题是否以「词牌名 + 分隔符」开头
     *
     * 例如「好事近·帘外五更风」命中「好事近」。
     */
    fun matchesCiTitleWithSeparator(cleanTitle: String): Boolean {
        if (cleanTitle.isEmpty()) return false
        for (len in 1..minOf(cleanTitle.length, MAX_TITLE_LENGTH)) {
            val prefix = cleanTitle.substring(0, len)
            if (prefix !in ciTitles.allNames) continue
            if (cleanTitle.length > len && cleanTitle[len] in TITLE_SEPARATORS) return true
        }
        return false
    }

    /**
     * 标题是否**完全等于**某个词牌名
     */
    fun matchesCiTitle(cleanTitle: String): Boolean = cleanTitle in ciTitles.allNames

    /**
     * 正文句长是否参差
     *
     * 诗的特征是每句字数相同；词句长短不一。
     */
    fun hasVaryingLineLength(content: String): Boolean {
        val lengths = lineLengths(content)
        if (lengths.size < 2) return false
        val range = (lengths.max() - lengths.min())
        return range > VARYING_LENGTH_THRESHOLD
    }

    /**
     * 正文句长是否整齐
     *
     * 行数 ≥ 2 且所有行字数相同。
     */
    fun hasUniformLineLength(content: String): Boolean {
        val lengths = lineLengths(content)
        if (lengths.size < 2) return false
        return lengths.distinct().size == 1
    }

    private fun lineLengths(content: String): List<Int> =
        content.split('\n')
            .filter { it.isNotBlank() }
            .map { it.trim().length }

    companion object {
        /** 标题分隔符：词牌名与副标题之间可能出现的字符 */
        private const val TITLE_SEPARATORS = "· （(【《「『\"'"

        /** 词牌名最大长度（超过即不可能命中） */
        private const val MAX_TITLE_LENGTH = 12

        /** 句长极差超过该值即判定为词 */
        private const val VARYING_LENGTH_THRESHOLD = 2
    }
}
