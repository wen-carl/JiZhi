package com.jizhi.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.jizhi.R

/**
 * 诗句展示文案
 *
 * core:data / core:model 不持有任何面向用户的文案 —— 缺失的标题、
 * 朝代、作者一律以空串落库，由这一层在渲染时补上本地化的兜底。
 */

/**
 * 标题兜底：无标题时显示「诗词」
 */
@Composable
fun sentenceTitleLabel(title: String): String =
    title.ifEmpty { stringResource(R.string.default_title) }

/**
 * 朝代 + 作者兜底
 *
 * 朝代与作者都缺失时整体显示「【未知】未知」；
 * 只有一项缺失时只补那一项，保持原有的排版。
 */
@Composable
fun dynastyAuthorLabel(dynasty: String, author: String): String {
    val unknownDynasty = stringResource(R.string.unknown_dynasty)
    val unknownAuthor = stringResource(R.string.unknown_author)
    val d = dynasty.trim()
    val a = author.trim()
    return if (d.isEmpty() && a.isEmpty()) {
        stringResource(R.string.default_dynasty_author)
    } else {
        stringResource(
            R.string.format_dynasty_author,
            d.ifEmpty { unknownDynasty },
            a.ifEmpty { unknownAuthor }
        )
    }
}

/**
 * 非 Compose 环境（小组件、Worker）使用的同一套兜底文案
 */
object SentenceText {

    /** 标题兜底 */
    fun title(context: Context, title: String): String =
        title.ifEmpty { context.getString(R.string.default_title) }

    /** 朝代 + 作者兜底 */
    fun dynastyAuthor(context: Context, dynasty: String, author: String): String {
        val d = dynasty.trim()
        val a = author.trim()
        return if (d.isEmpty() && a.isEmpty()) {
            context.getString(R.string.default_dynasty_author)
        } else {
            context.getString(
                R.string.format_dynasty_author,
                d.ifEmpty { context.getString(R.string.unknown_dynasty) },
                a.ifEmpty { context.getString(R.string.unknown_author) }
            )
        }
    }
}
