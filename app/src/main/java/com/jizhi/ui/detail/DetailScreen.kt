package com.jizhi.ui.detail

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jizhi.R
import com.jizhi.core.model.CiTitlesLoader
import com.jizhi.core.model.HighlightedSegment
import com.jizhi.core.model.LineBreakMode
import com.jizhi.core.model.PoemType
import com.jizhi.core.model.PoemTypeDetector
import com.jizhi.core.model.Sentence
import com.jizhi.ui.HeroScope
import com.jizhi.ui.HeroSource
import com.jizhi.ui.SentenceHandoff
import com.jizhi.ui.dynastyAuthorLabel
import com.jizhi.ui.heroModifier
import com.jizhi.ui.sentenceTitleLabel
import com.jizhi.ui.text.rememberHighlightedSegments
import com.jizhi.ui.theme.LocalAppFontFamily
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    viewModel: DetailViewModel,
    sentenceId: String,
    onNavigateBack: () -> Unit = {},
    heroScope: HeroScope? = null,
    handoff: SentenceHandoff? = null
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.sideEffect.collectLatest { effect ->
            when (effect) {
                is DetailSideEffect.NavigateBack -> onNavigateBack()
                is DetailSideEffect.ShowToast -> Toast.makeText(
                    context,
                    effect.message,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    LaunchedEffect(sentenceId) {
        viewModel.processIntent(DetailIntent.LoadSentence(sentenceId))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.detail_title)) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.processIntent(DetailIntent.NavigateBack) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.content_description_back)
                        )
                    }
                },
                actions = {
                    if (state.canToggleFavorite && state.sentence != null) {
                        val s = state.sentence!!
                        val heartColor by animateColorAsState(
                            targetValue = if (s.isFavorite) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            label = "heartColor"
                        )
                        IconButton(onClick = { viewModel.processIntent(DetailIntent.ToggleFavorite) }) {
                            Icon(
                                imageVector = if (s.isFavorite) {
                                    Icons.Default.Favorite
                                } else {
                                    Icons.Default.FavoriteBorder
                                },
                                contentDescription = stringResource(
                                    if (s.isFavorite) {
                                        R.string.favorite_remove
                                    } else {
                                        R.string.content_description_favorite
                                    }
                                ),
                                tint = heartColor
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { paddingValues ->
        // 交接过来的诗在第一帧就能用上，不必等 Room 查询 ——
        // 共享元素动画要求落点在过渡开始时就存在，
        // 等查询回来才渲染，卡片只能淡出，飞行配不成对。
        // 交接过来的诗在第一帧就能用上，不必等 Room 查询 ——
        // 共享元素动画要求落点在过渡开始时就存在，
        // 等查询回来才渲染，卡片只能淡出，飞行配不成对。
        //
        // 来源也一并取用：共享元素的 key 按入口区分，
        // 详情页才知道该跟首页还是历史页的卡片配成一对。
        val handed = handoff?.take(sentenceId)
        val sentence = state.sentence ?: handed?.sentence
        when {
            sentence != null -> {
                DetailContent(
                    sentence = sentence,
                    lineBreakMode = state.lineBreakMode,
                    heroScope = heroScope,
                    heroSource = handed?.source,
                    modifier = Modifier.padding(paddingValues)
                )
            }

            state.error != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = state.error!!,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailContent(
    sentence: Sentence,
    lineBreakMode: LineBreakMode,
    heroScope: HeroScope? = null,
    heroSource: HeroSource? = null,
    modifier: Modifier = Modifier
) {
    val poemTypeDetector = remember { PoemTypeDetector(CiTitlesLoader.loadDefault()) }

    val poemType = remember(sentence.title, sentence.content) {
        // 判定必须基于**全文**：句式是否整齐是区分诗与词的关键，
        // 而短句只有一行，无法据此判断。
        poemTypeDetector.detect(
            sentence.title,
            sentence.originContentList.joinToString("\n").ifBlank { sentence.content }
        )
    }

    val highlightedContent = remember(sentence.content) {
        sentence.content
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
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
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // hero 共享元素的落点 —— 诗句卡片飞过来就变成这块标题。
                // 没有交接就没有来源，也就没有 key —— 此时不挂共享元素，
                // 详情页照常显示，只是没有飞入动画。
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            heroSource?.let { heroScope?.heroModifier(sentence.id, it) } ?: Modifier
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(
                            R.string.format_title_poem,
                            sentenceTitleLabel(sentence.title)
                        ),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        fontFamily = LocalAppFontFamily.current,
                        lineHeight = 36.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = dynastyAuthorLabel(sentence.dynasty, sentence.author),
                        fontSize = 16.sp,
                        fontFamily = LocalAppFontFamily.current,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                // 用留白而非分割线分隔标题与正文 —— 与主屏保持一致
                Spacer(modifier = Modifier.height(24.dp))

                when (poemType) {
                    PoemType.POEM -> {
                        val displayLines = sentence.originContentList.ifEmpty {
                            listOf(sentence.content)
                        }
                        PoemContent(
                            originLines = displayLines,
                            highlightedContent = highlightedContent,
                            lineBreakMode = lineBreakMode
                        )
                    }

                    PoemType.CI -> {
                        val displayLines = sentence.originContentList.ifEmpty {
                            listOf(sentence.content)
                        }
                        CiContent(
                            originLines = displayLines,
                            highlightedContent = highlightedContent,
                            lineBreakMode = lineBreakMode
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (sentence.hasTranslate) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.translate_label),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    sentence.translateList.forEach { translateLine ->
                        Text(
                            text = translateLine,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f),
                            lineHeight = 30.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }

        if (sentence.recommendedReason.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.recommendation_reason),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = sentence.recommendedReason,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        if (sentence.matchTags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.tags_label),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        sentence.matchTags.split(",").forEach { tag ->
                            val trimmedTag = tag.trim()
                            if (trimmedTag.isNotEmpty()) {
                                // 标签只是展示，不是操作 —— 用 Chip 会让读屏
                                // 播报成「可点击的按钮」，点下去却毫无反应。
                                // 所以用静态的圆角标签代替。
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ) {
                                    Text(
                                        text = trimmedTag,
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun PoemContent(
    originLines: List<String>,
    highlightedContent: String,
    lineBreakMode: LineBreakMode,
    modifier: Modifier = Modifier
) {
    // 测量用的样式必须与实际渲染的样式一致，否则量出来的宽度对不上
    val baseStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 24.sp,
        fontFamily = LocalAppFontFamily.current,
        lineHeight = 36.sp
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val maxWidthPx = with(LocalDensity.current) { maxWidth.toPx() }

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
                originLines.forEach { line ->
                    // 先在整行上定位短句，再切分 —— 切分后的片段比短句短，
                    // 拿短句去片段里找必然失配，高亮就完全不出现
                    val segments = rememberHighlightedSegments(
                        line = line,
                        highlight = highlightedContent,
                        mode = lineBreakMode,
                        style = baseStyle,
                        maxWidthPx = maxWidthPx
                    )

                    segments.forEach { segment ->
                        Text(
                            text = highlightStyle(segment),
                            fontSize = 24.sp,
                            fontFamily = LocalAppFontFamily.current,
                            textAlign = TextAlign.Center,
                            lineHeight = 36.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun CiContent(
    originLines: List<String>,
    highlightedContent: String,
    lineBreakMode: LineBreakMode,
    modifier: Modifier = Modifier
) {
    val baseStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 22.sp,
        fontFamily = LocalAppFontFamily.current,
        lineHeight = 36.sp
    )
    Column(modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val maxWidthPx = with(LocalDensity.current) { maxWidth.toPx() }

            // 必须用 Column 逐行堆叠 —— BoxWithConstraints 的内容区是 Box 语义，
            // 多个 Text 直接放进去会叠在同一个位置上
            Column {
                originLines.forEach { line ->
                    // 词以标点为界分行是固有排版；其余两档换行模式同样走测量版断行
                    val segments = rememberHighlightedSegments(
                        line = line,
                        highlight = highlightedContent,
                        mode = lineBreakMode,
                        style = baseStyle,
                        maxWidthPx = maxWidthPx
                    )

                    segments.forEach { segment ->
                        Text(
                            text = highlightStyle(segment),
                            fontSize = 22.sp,
                            fontFamily = LocalAppFontFamily.current,
                            lineHeight = 36.sp
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

/**
 * 片段的视觉样式
 *
 * 高亮的是「今日短句」本身 —— 用主题色 + 加粗双重强调。
 * 短句在全文中的位置由 `TextHighlighter` 在**整行**上定位后再切分，
 * 因此这里只需按片段携带的区间着色。
 */
@Composable
private fun highlightStyle(segment: HighlightedSegment): AnnotatedString {
    if (!segment.hasHighlight) return AnnotatedString(segment.text)

    return AnnotatedString.Builder(segment.text).apply {
        addStyle(
            SpanStyle(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            ),
            segment.highlightStart,
            segment.highlightEnd + 1
        )
    }.toAnnotatedString()
}
