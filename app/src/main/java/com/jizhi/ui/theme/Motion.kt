package com.jizhi.ui.theme

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * 动效令牌 —— 全局唯一的时长与曲线来源
 *
 * 三类动效语义不同，参数也不同：
 *  - 控件显隐：快而干脆
 *  - 内容切换：中速平稳
 *  - 布局归位与 hero：慢而软
 *
 * 全屏那一组刻意共用同一时长与同一条曲线 ——
 * 诗句卡片与按钮必须走在同一条时间轴上，
 * 否则一个先动一个后动，观感上就是「两件事各自动了一下」而不是「整体打开」。
 */
object Motion {
    /** 控件显隐（按钮行淡入淡出） */
    const val CONTROL_DURATION = 250

    /** 内容切换（换一句） */
    const val CONTENT_DURATION = 250

    /** 布局归位（全屏进出：顶栏折叠 + 卡片归位 + 按钮收起） */
    const val LAYOUT_DURATION = 300

    /** hero 进场 */
    const val HERO_ENTER_DURATION = 400

    /** hero 退场 */
    const val HERO_EXIT_DURATION = 300

    /** 进入曲线：起步快、收尾稳 */
    val enterEasing: Easing = FastOutSlowInEasing

    /** 退场曲线：起步猛、收尾利落 */
    val exitEasing: Easing = FastOutLinearInEasing

    val controlEnter: FiniteAnimationSpec<Float> = tween(CONTROL_DURATION, easing = enterEasing)

    val controlExit: FiniteAnimationSpec<Float> = tween(CONTROL_DURATION, easing = exitEasing)

    /** 控件位移（按钮行滑入滑出） */
    val controlOffsetEnter: FiniteAnimationSpec<IntOffset> =
        tween(CONTROL_DURATION, easing = enterEasing)

    /** 控件位移（按钮行滑出） */
    val controlOffsetExit: FiniteAnimationSpec<IntOffset> =
        tween(CONTROL_DURATION, easing = exitEasing)

    val content: FiniteAnimationSpec<Float> = tween(CONTENT_DURATION, easing = enterEasing)

    /** 内容切换位移（诗句上移淡出 / 下移淡入） */
    val contentOffset: FiniteAnimationSpec<IntOffset> = tween(CONTENT_DURATION, easing = enterEasing)

    /**
     * 布局归位
     *
     * 用定长 tween 而不是 spring —— spring 的收敛时长随位移变化，
     * 顶栏折叠（位移约 100dp）与卡片外边距变化（位移 16dp）
     * 用同一条 spring 会各自跑出不同时长，反而错开、破坏同步。
     * 要同步就得用定时长的曲线。
     */
    val layout: FiniteAnimationSpec<Float> = tween(LAYOUT_DURATION, easing = enterEasing)

    /** 布局归位（尺寸量纲，顶栏折叠用） */
    val layoutSize: FiniteAnimationSpec<IntSize> = tween(LAYOUT_DURATION, easing = enterEasing)

    /** 布局归位（dp 量纲），与 [layout] 同时长同曲线 */
    val layoutDp: FiniteAnimationSpec<Dp> = tween(LAYOUT_DURATION, easing = enterEasing)

    /**
     * hero 内容淡入
     *
     * 淡入淡出用定长曲线即可 —— 要回弹的是边界变形（见 [heroBounds]），
     * 透明度超过 1 只会被截断，回弹看不出来。
     */
    val heroEnter: FiniteAnimationSpec<Float> = tween(HERO_ENTER_DURATION, easing = enterEasing)

    /**
     * hero 边界变形（卡片飞进详情页标题区）
     *
     * 边界动画用的是同一份 token，时长与曲线才不会跟别处打架。
     */
    val heroBounds: FiniteAnimationSpec<Rect> = spring(
        dampingRatio = 0.85f,
        stiffness = 400f
    )

    /** hero 退场：比进场快，回弹更弱 */
    val heroExit: FiniteAnimationSpec<Float> = tween(HERO_EXIT_DURATION, easing = exitEasing)
}
