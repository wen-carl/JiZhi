package com.jizhi.ui

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import com.jizhi.ui.theme.Motion

/**
 * 诗句来自哪个入口
 *
 * 首页与历史页的卡片都靠共享元素飞进详情页，两边的 key 必须能区分开 ——
 * 共享元素只按 key 配对，不管两个元素来自哪个页面。
 * 历史列表里必然有当前诗（首页那句就是从库里取出来的），
 * 若两边 key 相同，打开历史时首页那张卡片就会跟历史列表里的同诗条目配成一对，
 * 卡片莫名飞进列表。
 */
enum class HeroSource {
    Home,
    History
}

/**
 * hero 共享元素动画需要的两个作用域
 *
 * 共享元素要跨页面配对：起点在列表里的诗句卡片，终点在详情页的标题区。
 * 两边必须落在同一个 SharedTransitionScope 里、并且各自带着自己那一页的
 * AnimatedVisibilityScope，动画才知道该从哪个边界飞到哪里。
 *
 * 这两个作用域都由导航图那一层持有，再一层层往下传 ——
 * SharedTransitionScope 没有配套的 CompositionLocal，只能显式传下去。
 */
class HeroScope(
    val sharedTransitionScope: SharedTransitionScope,
    val animatedVisibilityScope: AnimatedVisibilityScope
)

/**
 * 记住一页的 hero 作用域
 *
 * 每翻一页就是一个新的 AnimatedVisibilityScope，
 * 重建 HeroScope 会让整页重组，所以要记住。
 */
@Composable
fun rememberHeroScope(
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope
): HeroScope = remember(sharedTransitionScope, animatedVisibilityScope) {
    HeroScope(sharedTransitionScope, animatedVisibilityScope)
}

/**
 * 共享元素的 key
 *
 * 起点与终点必须用同一个 key 才能配成一对；
 * 带上来源与句子 id，既能区分入口，也不会把列表里两张卡片认成同一个元素。
 */
fun heroKey(sentenceId: String, source: HeroSource): String =
    "sentence-hero-${source.name.lowercase()}-$sentenceId"

/**
 * 给诗句卡片挂上 hero 共享元素
 *
 * 起点（列表卡片）与终点（详情页标题区）用同一个 key 配成一对，
 * 卡片就会从一个边界飞到另一个边界。
 *
 * resizeMode 用 FillWidth + TopCenter：宽度保持不变、高度收拢到顶部，
 * 卡片是「展开成」标题区，而不是被压扁。
 */
@Composable
fun HeroScope.heroModifier(sentenceId: String, source: HeroSource): Modifier =
    with(sharedTransitionScope) {
        Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(heroKey(sentenceId, source)),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = { _, _ -> Motion.heroBounds },
            enter = fadeIn(animationSpec = Motion.heroEnter),
            exit = fadeOut(animationSpec = Motion.heroExit),
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                contentScale = ContentScale.FillWidth,
                alignment = Alignment.TopCenter
            )
        )
    }
