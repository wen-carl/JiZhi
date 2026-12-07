package com.jizhi.core.data.prefs

import com.jizhi.core.model.LineBreakMode

/**
 * 小组件渲染所需的一次性配置快照
 *
 * 小组件每次刷新要读 5 项设置（文字色、背景色、换行模式、字号、字体）
 * 外加「当前诗」的 id。这些键全都落在同一个 DataStore 文件里，
 * 之前却是 6 次独立的收集 —— 同一个文件读 6 遍。
 *
 * 合成一份快照有两个好处：
 *
 * 1. **省 5 次收集**。DataStore 的 `data` 流每次收集都要走一遍
 *    读状态 → 加锁 → 订阅内存缓存的流程，而每个 getter 还要额外
 *    切一次 IO 线程。合并后只剩 1 次。
 * 2. **值来自同一时刻**。此前 6 次读取不是原子的 —— 若后台正好在写入，
 *    小组件可能渲染出「新字体 + 旧颜色」这种新旧混搭。
 *
 * 快照里只有 id，没有诗的正文 —— 正文与收藏状态一律以 Room 为准，
 * 小组件渲染时按 id 去库里取。
 */
data class WidgetSnapshot(
    val textColor: Int,
    val backgroundColor: Int,
    val lineBreakMode: LineBreakMode,
    val textSize: Int,
    val fontId: String,
    val currentSentenceId: String
)
