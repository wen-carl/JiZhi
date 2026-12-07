package com.jizhi.ui.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import com.jizhi.core.model.HighlightedSegment
import com.jizhi.core.model.LineBreakMode
import com.jizhi.core.model.LineFormatter
import com.jizhi.core.model.TextHighlighter
import kotlin.math.roundToInt

/**
 * 诗词排版 —— 按**真实测量宽度**断行
 *
 * 换行此前是按「每行 15 个字」估算的，而首页正文是 32sp —— 15 个字根本放不下。
 * 于是先按估算插一道硬换行，再被 Compose 的软换行折一次，
 * 断点错位、行长忽长忽短，这就是「智能折行效果不符合预期」的由来。
 *
 * 这里改成用 Compose 的文本测量器量出每一段的真实宽度，放得下才接着放。
 * 断行规则本身仍在 [LineFormatter] 里，与小组件用的字符数估算版共用同一套。
 */

/**
 * 判断一段文字能否在给定宽度内排成一行
 *
 * 关键是用与渲染**完全相同**的条件去测：同样的样式、同样的高亮加粗、
 * 同样的宽度上限、同样的软换行。测出来的折行数才是渲染的真实结果。
 *
 * 此前是按「各段单行宽度累加」来判定的 —— 累加会漏掉字间距，
 * 于是判定说放得下、渲染却折了行，断点就错位了。
 *
 * @param highlightRange 这一段里被加粗高亮的区间；null 表示无高亮
 */
fun TextMeasurer.fitsOnOneLine(
    text: String,
    style: TextStyle,
    highlightRange: IntRange?,
    maxWidthPx: Float
): Boolean {
    if (maxWidthPx <= 0f) return true

    val annotated = if (highlightRange == null) {
        AnnotatedString(text)
    } else {
        AnnotatedString.Builder(text).apply {
            addStyle(
                SpanStyle(fontWeight = FontWeight.Bold),
                highlightRange.first,
                highlightRange.last + 1
            )
        }.toAnnotatedString()
    }

    val layout = measure(
        text = annotated,
        style = style,
        overflow = TextOverflow.Clip,
        softWrap = true,
        constraints = Constraints(maxWidth = maxWidthPx.roundToInt())
    )
    return layout.lineCount == 1
}

/**
 * 把内容按换行模式拆成若干行（无高亮）
 *
 * @param content 原始内容，可含换行符
 * @param mode 换行模式
 * @param style 文字样式，须与实际渲染时一致，否则量出来的宽度对不上
 * @param maxWidthPx 每行允许的最大宽度（像素）
 */
@Composable
fun rememberPoemLines(
    content: String,
    mode: LineBreakMode,
    style: TextStyle,
    maxWidthPx: Float
): List<String> {
    val measurer = rememberTextMeasurer()
    return remember(content, mode, style, maxWidthPx) {
        LineFormatter.breakIntoLines(content, mode) { segment ->
            measurer.fitsOnOneLine(segment, style, null, maxWidthPx)
        }
    }
}

/**
 * 把一行原文拆成若干片段，并标出短句高亮所在的部分
 *
 * @param line 整行原文
 * @param highlight 今日短句；为空则不产生高亮
 * @param mode 换行模式
 * @param style 文字样式，须与实际渲染时一致
 * @param maxWidthPx 每行允许的最大宽度（像素）
 */
@Composable
fun rememberHighlightedSegments(
    line: String,
    highlight: String,
    mode: LineBreakMode,
    style: TextStyle,
    maxWidthPx: Float
): List<HighlightedSegment> {
    val measurer = rememberTextMeasurer()
    return remember(line, highlight, mode, style, maxWidthPx) {
        TextHighlighter.splitSegments(line, highlight, mode) { segment, highlightRange ->
            measurer.fitsOnOneLine(segment, style, highlightRange, maxWidthPx)
        }
    }
}
