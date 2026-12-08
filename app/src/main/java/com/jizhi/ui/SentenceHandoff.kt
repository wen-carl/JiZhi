package com.jizhi.ui

import com.jizhi.core.model.Sentence

/**
 * 页面间交接用的诗句暂存
 *
 * 共享元素动画要求**落点在过渡开始时就存在**。
 * 详情页的数据来自 Room 查询，等查询回来才渲染，
 * 那张卡片就只能淡出，飞行根本配不成对。
 *
 * 首页与历史页手里已经有完整的诗对象 —— 跳过去之前先放进来，
 * 详情页第一帧就能取用，不用等 IO。
 *
 * 只是个进程内的暂存，不做数据源：详情页随后仍以 Room 为准，
 * 这里只是把「这一页要显示的东西」提前递给它。
 *
 * 连来源一起交接 —— 共享元素的 key 要按入口区分，
 * 详情页才知道该跟哪个起点的卡片配成一对。
 */
class SentenceHandoff {
    private var cached: HandedSentence? = null

    /** 交接：把整首诗与它的来源递给下一个页面 */
    fun handoff(sentence: Sentence, source: HeroSource) {
        cached = HandedSentence(sentence, source)
    }

    /** 取用交接过来的诗；id 对不上就当没有 */
    fun take(sentenceId: String): HandedSentence? =
        cached?.takeIf { it.sentence.id == sentenceId }
}

/** 交接过来的一首诗，连同它来自哪个入口 */
data class HandedSentence(
    val sentence: Sentence,
    val source: HeroSource
)
