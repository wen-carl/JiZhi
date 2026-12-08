package com.jizhi.ui.history

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jizhi.R
import com.jizhi.core.model.LineBreakMode
import com.jizhi.core.model.Sentence
import com.jizhi.ui.HeroScope
import com.jizhi.ui.HeroSource
import com.jizhi.ui.SentenceHandoff
import com.jizhi.ui.dynastyAuthorLabel
import com.jizhi.ui.heroModifier
import com.jizhi.ui.sentenceTitleLabel
import com.jizhi.ui.text.rememberPoemLines
import com.jizhi.ui.theme.LocalAppFontFamily
import kotlinx.coroutines.flow.collectLatest
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onNavigateBack: () -> Unit = {},
    onNavigateToDetail: (String) -> Unit = {},
    heroScope: HeroScope? = null,
    handoff: SentenceHandoff? = null
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.sideEffect.collectLatest { effect ->
            when (effect) {
                is HistorySideEffect.NavigateToDetail -> onNavigateToDetail(effect.sentenceId)
                is HistorySideEffect.NavigateBack -> onNavigateBack()
                is HistorySideEffect.ShowToast -> Toast.makeText(
                    context,
                    effect.message,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.history_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Medium
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.processIntent(HistoryIntent.NavigateBack) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.content_description_back),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    if (state.sentences.isNotEmpty()) {
                        IconButton(
                            onClick = { viewModel.processIntent(HistoryIntent.ShowClearAllDialog) },
                            colors = IconButtonDefaults.iconButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.clear_history)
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(48.dp),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.history_loading),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                state.sentences.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.FavoriteBorder,
                                contentDescription = null,
                                modifier = Modifier.size(40.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = stringResource(R.string.history_empty),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.history_empty_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = state.sentences,
                            key = { it.id }
                        ) { sentence ->
                            SentenceCard(
                                sentence = sentence,
                                lineBreakMode = state.lineBreakMode,
                                heroScope = heroScope,
                                onClick = {
                                    // 交接给详情页 —— 共享元素动画的落点必须在过渡开始时就存在
                                    handoff?.handoff(sentence, HeroSource.History)
                                    viewModel.processIntent(
                                        HistoryIntent.NavigateToDetail(
                                            sentence.id
                                        )
                                    )
                                },
                                onDeleteClick = {
                                    viewModel.processIntent(
                                        HistoryIntent.ShowDeleteDialog(
                                            sentence
                                        )
                                    )
                                },
                                onFavoriteClick = {
                                    viewModel.processIntent(
                                        HistoryIntent.ToggleFavorite(
                                            sentence
                                        )
                                    )
                                },
                                onWidgetClick = {
                                    viewModel.processIntent(
                                        HistoryIntent.UpdateWidget(
                                            sentence
                                        )
                                    )
                                }
                            )
                        }
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }

    state.showDeleteDialog?.let { sentence ->
        AlertDialog(
            onDismissRequest = { viewModel.processIntent(HistoryIntent.HideDeleteDialog) },
            title = { Text(stringResource(R.string.delete_confirmation_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.delete_confirmation_message))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "\"${sentence.content}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.processIntent(HistoryIntent.DeleteSentence(sentence.id)) },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.delete_button))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.processIntent(HistoryIntent.HideDeleteDialog) }) {
                    Text(stringResource(R.string.cancel_button))
                }
            }
        )
    }

    if (state.showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.processIntent(HistoryIntent.HideClearAllDialog) },
            title = { Text(stringResource(R.string.clear_all_confirmation_title)) },
            text = { Text(stringResource(R.string.clear_all_confirmation_message)) },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.processIntent(HistoryIntent.ClearAllHistory) },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.clear_all_button))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.processIntent(HistoryIntent.HideClearAllDialog) }) {
                    Text(stringResource(R.string.cancel_button))
                }
            }
        )
    }
}

@Composable
fun SentenceCard(
    sentence: Sentence,
    lineBreakMode: LineBreakMode,
    heroScope: HeroScope? = null,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    onWidgetClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (sentence.isFavorite) 1.1f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "cardFavoriteScale"
    )

    val heartColor by animateColorAsState(
        targetValue = if (sentence.isFavorite) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(
                alpha = 0.5f
            )
        },
        label = "cardHeartColor"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            // hero 共享元素：这张卡片是飞进详情页标题区的那一个。
            // 裁剪必须放在 sharedBounds 之后 —— 过渡期间内容被画到 overlay 上，
            // 外层的 clip 不在那条绘制链里，飞行途中圆角会丢掉。
            .then(heroScope?.heroModifier(sentence.id, HeroSource.History) ?: Modifier)
            .clip(RoundedCornerShape(20.dp)),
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
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dynastyAuthorLabel(sentence.dynasty, sentence.author) +
                        stringResource(R.string.format_title, sentenceTitleLabel(sentence.title)),
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = LocalAppFontFamily.current,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                Text(
                    text = formatTime(sentence.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 测量用的样式必须与实际渲染的样式一致，否则量出来的宽度对不上
            val poemStyle = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 18.sp,
                fontFamily = LocalAppFontFamily.current,
                lineHeight = 32.sp
            )

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val maxWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
                val lines = rememberPoemLines(
                    content = sentence.content,
                    mode = lineBreakMode,
                    style = poemStyle,
                    maxWidthPx = maxWidthPx
                )

                if (lines.size > 1) {
                    Column {
                        lines.take(3).forEach { line ->
                            Text(
                                text = line,
                                style = poemStyle,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (lines.size > 3) {
                            Text(
                                text = "...",
                                style = poemStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Text(
                        text = lines.firstOrNull().orEmpty(),
                        style = poemStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 收藏是主操作 —— 用填充态图标按钮，状态一目了然
                //
                // 注意：不要给按钮加 Modifier.size(36.dp) 之类的固定尺寸。
                // 触摸目标本身没问题 —— Compose 会在触摸输入层按
                // ViewConfiguration 的 48dp 把命中区扩出去（实测：视觉 36dp 的按钮，
                // 在视觉边缘外 4dp 处点击仍然命中）。
                // 但固定尺寸会把 Material 自带的 minimumInteractiveComponentSize 压掉，
                // 布局上就不预留 48dp 了 —— 相邻按钮各自扩展出来的命中区会重叠，
                // 容易误触到隔壁那个。去掉固定尺寸，让 Material 把这段空间留出来。
                // 想要更小的视觉尺寸，把 size 放在 Icon 上。
                FilledTonalIconButton(
                    onClick = onFavoriteClick
                ) {
                    Icon(
                        imageVector = if (sentence.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (sentence.isFavorite) {
                            stringResource(R.string.favorite_already)
                        } else {
                            stringResource(R.string.favorite_add)
                        },
                        tint = heartColor,
                        modifier = Modifier
                            .size(18.dp)
                            .scale(scale)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // 更新到小组件是次要操作 —— 描边按钮
                OutlinedIconButton(
                    onClick = onWidgetClick
                ) {
                    Icon(
                        imageVector = Icons.Default.Widgets,
                        contentDescription = stringResource(R.string.update_to_widget),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(
                    onClick = onDeleteClick
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.delete_action),
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * 时间戳格式化
 *
 * 日期与时间都交给系统按当前语言/地区格式化 ——
 * 早期写死「MM月dd日 HH:mm」会让英文设备也显示「12月05日」。
 */
@Composable
private fun formatTime(timestamp: Long): String {
    val context = LocalContext.current
    val date = Date(timestamp)
    val dateFormat = android.text.format.DateFormat.getMediumDateFormat(context)
    val timeFormat = android.text.format.DateFormat.getTimeFormat(context)
    return "${dateFormat.format(date)} ${timeFormat.format(date)}"
}
