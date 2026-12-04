package com.jizhi.ui.main

import android.content.Context
import com.jizhi.R
import com.jizhi.core.model.WidgetSentence

/**
 * 默认句子
 *
 * core:model 是纯 JVM 模块，拿不到 R.string，因此默认句子的文案
 * 放在 app 层：这里只负责把 id / key 映射成当前语言的句子。
 */
object DefaultSentences {

    /** 默认句子列表（带完整信息） */
    fun withInfo(context: Context): List<WidgetSentence> = listOf(
        WidgetSentence(
            content = context.getString(R.string.default_sentence),
            title = context.getString(R.string.default_sentence_title),
            dynasty = context.getString(R.string.default_sentence_dynasty),
            author = context.getString(R.string.default_sentence_author)
        )
    )

    /** 默认句子列表 */
    fun contents(context: Context): List<String> =
        listOf(context.getString(R.string.default_sentence))
}
