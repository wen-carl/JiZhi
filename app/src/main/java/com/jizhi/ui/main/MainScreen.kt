package com.jizhi.ui.main

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import com.jizhi.core.model.Sentence
import com.jizhi.ui.dynastyAuthorLabel
import com.jizhi.ui.findActivity
import com.jizhi.ui.sentenceTitleLabel
import com.jizhi.ui.text.rememberPoemLines
import com.jizhi.ui.theme.LocalAppFontFamily
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onNavigateToHistory: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToDetail: (String) -> Unit = {}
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
        topBar = {
            // 全屏时整条顶栏收起，标题与三个图标按钮都不占位
            if (!isFullscreen) {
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
                .padding(24.dp)
                // 双击空白处全屏 / 退出全屏。
                // 手势挂在整块内容区上，诗句卡片与按钮各自消费自己的点击，
                // 因此双击卡片仍然是「进详情」，只有双击空白才是「全屏」。
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            // 全屏时单击空白处唤出/收起控制层；
                            // 非全屏时按钮行本来就常驻，不需要这个手势
                            if (isFullscreen) {
                                showControls = !showControls
                            }
                        },
                        onDoubleTap = {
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
                        sentence = state.sentence!!,
                        lineBreakModeState = state.lineBreakMode,
                        isFullscreen = isFullscreen,
                        showControls = showControls,
                        onRefresh = { viewModel.processIntent(MainIntent.Refresh) },
                        onShuffle = { viewModel.processIntent(MainIntent.Shuffle) },
                        onSentenceClick = {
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

@Composable
private fun MainContent(
    sentence: Sentence,
    lineBreakModeState: LineBreakMode,
    isFullscreen: Boolean,
    showControls: Boolean,
    onRefresh: () -> Unit,
    onShuffle: () -> Unit,
    onSentenceClick: () -> Unit
) {
    // 测量用的样式必须与实际渲染的样式完全一致 ——
    // 字间距、字重差一点，量出来的宽度就偏，行就断歪了。
    val poemStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 32.sp,
        fontWeight = FontWeight.Medium,
        fontFamily = LocalAppFontFamily.current,
        lineHeight = 48.sp
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onSentenceClick),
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
                PoemBody(
                    content = sentence.content,
                    mode = lineBreakModeState,
                    style = poemStyle
                )

                // 用留白而非分割线分隔诗句与出处 —— 现代做法，视觉更安静
                Spacer(modifier = Modifier.height(28.dp))

                Text(
                    text = sentenceTitleLabel(sentence.title),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = LocalAppFontFamily.current,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = dynastyAuthorLabel(sentence.dynasty, sentence.author),
                    fontSize = 13.sp,
                    fontFamily = LocalAppFontFamily.current,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 换一句 / 刷新 —— 非全屏时常驻，全屏下默认收起、单击空白处唤出。
        ControlButtons(
            visible = !isFullscreen || showControls,
            onRefresh = onRefresh,
            onShuffle = onShuffle
        )
    }
}

/**
 * 换一句 / 刷新按钮
 *
 * 用占位式显隐（AnimatedVisibility）而不是覆盖层：
 * 全屏的意义就是看诗，浮层压住诗句是本末倒置。
 */
@Composable
private fun ControlButtons(
    visible: Boolean,
    onRefresh: () -> Unit,
    onShuffle: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 }
    ) {
        Column {
            Spacer(modifier = Modifier.height(32.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onShuffle,
                    modifier = Modifier
                        .height(52.dp)
                        .widthIn(min = 120.dp),
                    shape = RoundedCornerShape(26.dp)
                ) {
                    Text(stringResource(R.string.shuffle_button))
                }

                OutlinedButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .height(52.dp)
                        .widthIn(min = 100.dp),
                    shape = RoundedCornerShape(26.dp)
                ) {
                    Text(stringResource(R.string.refresh_button))
                }
            }
        }
    }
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
