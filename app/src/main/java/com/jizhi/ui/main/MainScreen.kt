package com.jizhi.ui.main

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jizhi.R
import com.jizhi.core.model.LineBreakMode
import com.jizhi.ui.HeroScope
import com.jizhi.ui.HeroSource
import com.jizhi.ui.SentenceHandoff
import com.jizhi.ui.dynastyAuthorLabel
import com.jizhi.ui.findActivity
import com.jizhi.ui.heroModifier
import com.jizhi.ui.sentenceTitleLabel
import com.jizhi.ui.text.rememberPoemLines
import com.jizhi.ui.theme.LocalAppFontFamily
import com.jizhi.ui.theme.Motion
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onNavigateToHistory: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToDetail: (String) -> Unit = {},
    heroScope: HeroScope? = null,
    handoff: SentenceHandoff? = null
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // 全屏：隐藏系统栏 + 顶栏 + 按钮行，屏幕上只剩诗句。
    // 不持久化 —— 双击进出本身就是交互，不必再往设置页塞一个开关。
    //
    // 用 rememberSaveable 而不是 remember：进入详情页时本页面会离开组合，
    // 普通的 remember 状态随之丢失，返回时全屏被莫名退出。
    // rememberSaveable 会被导航的 SaveableStateHolder 存下，返回时恢复。
    var isFullscreen by rememberSaveable { mutableStateOf(false) }

    // 全屏下按钮行默认收起，单击空白处唤出
    var showControls by rememberSaveable { mutableStateOf(false) }

    val view = LocalView.current
    val haptic = LocalHapticFeedback.current

    // 全屏时把内容外边距放大：卡片四周留白更宽，画面更安静。
    // 这个变化必须与顶栏折叠、按钮收起走同一条时间轴（见 Motion.layoutDp），
    // 否则三者各自动一下，反而更乱。
    val contentPadding by animateDpAsState(
        targetValue = if (isFullscreen) 40.dp else 24.dp,
        animationSpec = Motion.layoutDp,
        label = "contentPadding"
    )

    LaunchedEffect(isFullscreen) {
        val window = view.context.findActivity()?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (isFullscreen) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // 离开首页时必须把系统栏放回来 ——
    // 进详情页后 MainScreen 会离开组合，LaunchedEffect 被取消，
    // 但先前 hide() 掉的系统栏不会自动恢复，详情页就会顶着一张没有状态栏的窗口。
    DisposableEffect(Unit) {
        onDispose {
            val window = view.context.findActivity()?.window ?: return@onDispose
            WindowCompat.getInsetsController(window, view)
                .show(WindowInsetsCompat.Type.systemBars())
        }
    }

    LaunchedEffect(Unit) {
        viewModel.sideEffect.collectLatest { effect ->
            when (effect) {
                is MainSideEffect.NavigateToDetail -> onNavigateToDetail(effect.sentenceId)
                is MainSideEffect.NavigateToHistory -> onNavigateToHistory()
                is MainSideEffect.NavigateToSettings -> onNavigateToSettings()
                is MainSideEffect.ShowToast -> Toast.makeText(
                    context,
                    effect.message,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Scaffold(
        // 摘掉顶部 inset，只保留横向与底部。
        //
        // Scaffold 在顶栏 slot 为空时会把顶部 inset 顶给内容区
        // （见 material3 Scaffold.kt:261）—— 全屏时状态栏已经隐藏，
        // 这块 inset 却还在，内容区被顶下去约 140px，
        // 诗句卡片因此偏离屏幕中心。顶栏在时这块 inset 由 TopAppBar 自己吃，
        // 顶栏收起时就不该再留。
        contentWindowInsets = WindowInsets.systemBars
            .union(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
        topBar = {
            // 全屏时整条顶栏收起，标题与三个图标按钮都不占位。
            //
            // 用 AnimatedVisibility 而不是 if —— 这是修掉「诗句卡片硬跳」的关键：
            // if 会让 Scaffold 的 paddingValues.top 瞬间从顶栏高归零，
            // 内容区骤然长高、诗句卡片被硬顶上跳半个顶栏的高度；
            // 而 AnimatedVisibility 会让顶栏高度逐帧收缩，
            // paddingValues 跟着逐帧变化，卡片的位移才是连续的。
            AnimatedVisibility(
                visible = !isFullscreen,
                enter = expandVertically(animationSpec = Motion.layoutSize) +
                    fadeIn(animationSpec = Motion.layout),
                exit = shrinkVertically(animationSpec = Motion.layoutSize) +
                    fadeOut(animationSpec = Motion.layout)
            ) {
                TopAppBar(
                    title = { Text(stringResource(R.string.app_bar_title)) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    ),
                    actions = {
                        val heartColor by animateColorAsState(
                            targetValue = if (state.isFavorite) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            label = "heartColor"
                        )

                        val heartScale by animateFloatAsState(
                            targetValue = if (state.isFavorite) 1.2f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessLow
                            ),
                            label = "heartScale"
                        )

                        val canToggleFavorite = state.sentence != null && !state.isLoading

                        IconButton(
                            onClick = { viewModel.processIntent(MainIntent.ToggleFavorite) },
                            enabled = canToggleFavorite
                        ) {
                            Icon(
                                imageVector = if (state.isFavorite) {
                                    Icons.Default.Favorite
                                } else {
                                    Icons.Default.FavoriteBorder
                                },
                                // 读屏要能听出当前状态：已收藏时说「取消喜欢」，
                                // 未收藏时说「喜欢」—— 否则图标变了，播报没变。
                                contentDescription = stringResource(
                                    if (state.isFavorite) {
                                        R.string.favorite_remove
                                    } else {
                                        R.string.content_description_favorite
                                    }
                                ),
                                tint = if (canToggleFavorite) heartColor else heartColor.copy(alpha = 0.5f),
                                modifier = Modifier.scale(heartScale)
                            )
                        }

                        IconButton(
                            onClick = { viewModel.processIntent(MainIntent.NavigateToSettings) }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = stringResource(R.string.content_description_settings),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = { viewModel.processIntent(MainIntent.NavigateToHistory) }
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = stringResource(R.string.content_description_history),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(contentPadding)
                // 双击空白处全屏 / 退出全屏。
                // 手势挂在整块内容区上，诗句卡片与按钮各自消费自己的点击，
                // 因此双击卡片仍然是「进详情」，只有双击空白才是「全屏」。
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            // 全屏时单击空白处唤出/收起控制层；
                            // 非全屏时按钮行本来就常驻，不需要这个手势
                            if (isFullscreen) {
                                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                showControls = !showControls
                            }
                        },
                        onDoubleTap = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            isFullscreen = !isFullscreen
                            if (!isFullscreen) {
                                showControls = false
                            }
                        }
                    )
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when {
                state.isLoading -> {
                    LoadingContent()
                }

                // 只有「一屏空空如也」才摆错误页 ——
                // 刷新失败时屏幕上还有旧诗，整页换成错误页等于把内容也丢了。
                // 有诗时失败由 ViewModel 发 Toast 提示。
                state.error != null && state.sentence == null -> {
                    ErrorContent(
                        message = state.error!!,
                        onRetry = { viewModel.processIntent(MainIntent.Refresh) }
                    )
                }

                state.sentence != null -> {
                    MainContent(
                        state = state,
                        // 全屏时按钮默认收起，单击空白处才唤出
                        controlsVisible = !isFullscreen || showControls,
                        busy = when {
                            state.isRefreshing -> BusyAction.Refresh
                            state.isShuffling -> BusyAction.Shuffle
                            else -> BusyAction.None
                        },
                        heroScope = heroScope,
                        onRefresh = { viewModel.processIntent(MainIntent.Refresh) },
                        onShuffle = { viewModel.processIntent(MainIntent.Shuffle) },
                        onSentenceClick = {
                            // 交接给详情页 —— 共享元素动画的落点必须在过渡开始时就存在
                            state.sentence?.let { handoff?.handoff(it, HeroSource.Home) }
                            viewModel.processIntent(
                                MainIntent.NavigateToDetail(
                                    state.sentence!!.id
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingContent() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator()
        Spacer(modifier = Modifier.height(16.dp))
        Text(stringResource(R.string.loading_message))
    }
}

/**
 * 触发诗句重播的最小内容
 *
 * 只收「影响诗句卡片渲染」的字段。收藏状态变了不算 ——
 * 收藏心形翻转会改到 Sentence.isFavorite，拿整个 Sentence 当 key 的话，
 * 每次点收藏都会把整首诗淡出再淡入一遍。
 */
private data class PoemCardContent(
    val id: String,
    val content: String,
    val title: String,
    val dynasty: String,
    val author: String
)

/**
 * 首页上正在进行的动作
 *
 * 一次只会有一个 —— 刷新与换一句互斥。
 * 用来决定按钮是置灰还是转圈：转圈的只出现在正在跑的那个按钮上。
 */
private enum class BusyAction {
    None,
    Refresh,
    Shuffle
}

@Composable
private fun MainContent(
    state: MainState,
    controlsVisible: Boolean,
    busy: BusyAction,
    heroScope: HeroScope?,
    onRefresh: () -> Unit,
    onShuffle: () -> Unit,
    onSentenceClick: () -> Unit
) {
    // 没有诗就没有卡片可画 —— 调用方已判过非空，这里只是不把断言写进类型里
    val sentence = state.sentence ?: return

    // 测量用的样式必须与实际渲染的样式完全一致 ——
    // 字间距、字重差一点，量出来的宽度就偏，行就断歪了。
    val poemStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 32.sp,
        fontWeight = FontWeight.Medium,
        fontFamily = LocalAppFontFamily.current,
        lineHeight = 48.sp
    )

    val cardContent = PoemCardContent(
        id = sentence.id,
        content = sentence.content,
        title = sentence.title,
        dynasty = sentence.dynasty,
        author = sentence.author
    )

    // 换一句时诗句整体淡出淡入：旧句上移淡出，新句下方淡入。
    //
    // 用同一条 transition 的 isRunning 判断「现在正在换」——
    // 换的过程中不接受点击，免得诗句还没落定就跳进详情，
    // 起点对不上屏幕上的字。
    val contentTransition = updateTransition(targetState = cardContent, label = "poemCard")
    val isSwitching = contentTransition.isRunning

    // 位移量固定 12dp，不按内容高度算 ——
    // 内容高度随诗句行数变，按比例算的话长句会飞得很远
    val density = LocalDensity.current
    val shiftPx = with(density) { 12.dp.roundToPx() }

    // hero 共享元素：这张卡片就是飞进详情页标题区的那一个。
    // 没有 heroScope 时（单页测试）不做共享元素，页面照常工作。
    val heroBoundsModifier = heroScope?.heroModifier(sentence.id, HeroSource.Home) ?: Modifier

    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !isSwitching, onClick = onSentenceClick)
                .then(heroBoundsModifier),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 0.dp,
                pressedElevation = 0.dp
            ),
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PoemCardBody(
                    transition = contentTransition,
                    lineBreakModeState = state.lineBreakMode,
                    poemStyle = poemStyle,
                    shiftPx = shiftPx
                )
            }
        }

        // 换一句 / 刷新 —— 非全屏时常驻，全屏下默认收起、单击空白处唤出。
        ControlButtons(
            visible = controlsVisible,
            busy = busy,
            onRefresh = onRefresh,
            onShuffle = onShuffle
        )
    }
}

/**
 * 卡片里的诗句正文 —— 换一句时整体淡出淡入
 *
 * 单独拆出来是为了让 MainContent 保持在一屏能读完的长度。
 */
@Composable
private fun PoemCardBody(
    transition: Transition<PoemCardContent>,
    lineBreakModeState: LineBreakMode,
    poemStyle: TextStyle,
    shiftPx: Int
) {
    transition.AnimatedContent(
        transitionSpec = {
            val enter = fadeIn(animationSpec = Motion.content) +
                slideInVertically(
                    animationSpec = Motion.contentOffset,
                    initialOffsetY = { shiftPx }
                )
            val exit = fadeOut(animationSpec = Motion.content) +
                slideOutVertically(
                    animationSpec = Motion.contentOffset,
                    targetOffsetY = { -shiftPx }
                )
            enter
                .togetherWith(exit)
                // 不裁切：诗句行数变了卡片高度要跟着过渡，
                // 裁一刀会在过渡途中把字切掉半截
                .using(SizeTransform(clip = false))
        }
    ) { target ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PoemBody(
                content = target.content,
                mode = lineBreakModeState,
                style = poemStyle
            )

            // 用留白而非分割线分隔诗句与出处 —— 现代做法，视觉更安静
            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = sentenceTitleLabel(target.title),
                fontSize = 19.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = LocalAppFontFamily.current,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = dynastyAuthorLabel(target.dynasty, target.author),
                fontSize = 13.sp,
                fontFamily = LocalAppFontFamily.current,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * 换一句 / 刷新按钮
 *
 * 用占位式显隐（AnimatedVisibility）而不是覆盖层：
 * 全屏的意义就是看诗，浮层压住诗句是本末倒置。
 *
 * 动作进行中按钮置灰并换成进度圈 ——
 * 没有反馈的话，用户只看到屏幕闪一下，分不清是换成功了还是没反应，
 * 连点还会把动作排成队列。
 */
@Composable
private fun ControlButtons(
    visible: Boolean,
    busy: BusyAction,
    onRefresh: () -> Unit,
    onShuffle: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = Motion.controlEnter) +
            slideInVertically(animationSpec = Motion.controlOffsetEnter) { it / 2 },
        exit = fadeOut(animationSpec = Motion.controlExit) +
            slideOutVertically(animationSpec = Motion.controlOffsetExit) { it / 2 }
    ) {
        Column {
            Spacer(modifier = Modifier.height(32.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onShuffle,
                    enabled = busy != BusyAction.Shuffle,
                    modifier = Modifier
                        .height(52.dp)
                        .widthIn(min = 120.dp),
                    shape = RoundedCornerShape(26.dp)
                ) {
                    if (busy == BusyAction.Shuffle) {
                        ButtonProgress(color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Text(stringResource(R.string.shuffle_button))
                    }
                }

                OutlinedButton(
                    onClick = onRefresh,
                    enabled = busy != BusyAction.Refresh,
                    modifier = Modifier
                        .height(52.dp)
                        .widthIn(min = 100.dp),
                    shape = RoundedCornerShape(26.dp)
                ) {
                    if (busy == BusyAction.Refresh) {
                        ButtonProgress(color = MaterialTheme.colorScheme.primary)
                    } else {
                        Text(stringResource(R.string.refresh_button))
                    }
                }
            }
        }
    }
}

/**
 * 按钮里的进度圈
 *
 * 尺寸固定 20dp —— 按钮有 min 宽度兜底，换成进度圈后按钮不会变形，
 * 也就不会出现「点下去按钮缩了一下」的跳动。
 */
@Composable
private fun ButtonProgress(color: Color) {
    CircularProgressIndicator(
        modifier = Modifier.size(20.dp),
        strokeWidth = 2.dp,
        color = color
    )
}

/**
 * 诗句正文 —— 按真实可用宽度断行后逐行渲染
 *
 * BoxWithConstraints 拿到的是卡片内边距之后的可用宽度，
 * 断行才知道「一行到底放得下多少字」。
 */
@Composable
private fun PoemBody(
    content: String,
    mode: LineBreakMode,
    style: TextStyle,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val maxWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
        val lines = rememberPoemLines(
            content = content,
            mode = mode,
            style = style,
            maxWidthPx = maxWidthPx
        )

        // 必须用 Column 逐行堆叠 —— BoxWithConstraints 的内容区是 Box 语义，
        // 多个 Text 直接放进去会叠在同一个位置上。
        //
        // 这一层 Column 必须自己撑满宽度：BoxWithConstraints 的
        // propagateMinConstraints 默认是 false，它给内容的约束是
        // copyMaxDimensions() —— minWidth = 0。不撑满的话 Column 只按
        // 最宽那行收缩，再被摆到盒子的左上角（contentAlignment 默认 TopStart），
        // 里面的 horizontalAlignment 就只是在这条窄列里居中，
        // 整块诗看起来仍然是贴左的。
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (lines.size > 1) {
                lines.forEach { line ->
                    Text(
                        text = line,
                        style = style,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            } else {
                Text(
                    text = lines.firstOrNull().orEmpty(),
                    style = style,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun ErrorContent(
    message: String,
    onRetry: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = message,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Text(stringResource(R.string.retry_button))
        }
    }
}
