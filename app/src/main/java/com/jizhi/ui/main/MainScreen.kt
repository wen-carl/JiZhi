package com.jizhi.ui.main

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jizhi.R
import com.jizhi.core.model.LineBreakMode
import com.jizhi.core.model.LineFormatter
import com.jizhi.core.model.Sentence
import com.jizhi.ui.dynastyAuthorLabel
import com.jizhi.ui.sentenceTitleLabel
import com.jizhi.ui.theme.LocalAppFontFamily
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    fromWidget: Boolean = false,
    mainActivity: MainActivity? = null,
    onNavigateToHistory: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToDetail: (String) -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // 小组件进入标记用「只增不减的计数」而非布尔量：
    // 布尔量复位会让本 LaunchedEffect 重启，导致加载两次、
    // 并用网络结果覆盖小组件刚展示的句子。
    val widgetLaunchToken = mainActivity?.widgetLaunchToken ?: 0

    LaunchedEffect(fromWidget, widgetLaunchToken) {
        if (fromWidget || widgetLaunchToken > 0) {
            viewModel.processIntent(MainIntent.LoadTodaySentence(fromWidget = true))
        } else {
            viewModel.processIntent(MainIntent.LoadTodaySentence(fromWidget = false))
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
                            contentDescription = stringResource(R.string.content_description_favorite),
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
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when {
                state.isLoading -> {
                    LoadingContent()
                }

                state.error != null -> {
                    ErrorContent(
                        message = state.error!!,
                        onRetry = { viewModel.processIntent(MainIntent.Refresh) }
                    )
                }

                state.sentence != null -> {
                    MainContent(
                        sentence = state.sentence!!,
                        lineBreakModeState = state.lineBreakMode,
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
    onRefresh: () -> Unit,
    onShuffle: () -> Unit,
    onSentenceClick: () -> Unit
) {
    // 换行模式由 ViewModel 从设置订阅而来，Composable 不直接碰数据层
    val formattedContent = remember(sentence.content, lineBreakModeState) {
        LineFormatter.format(sentence.content, lineBreakModeState)
    }
    val lines = remember(formattedContent) { LineFormatter.split(formattedContent) }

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
                if (lines.size > 1) {
                    lines.forEach { line ->
                        Text(
                            text = line,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            lineHeight = 48.sp,
                            fontFamily = LocalAppFontFamily.current,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                } else {
                    Text(
                        text = formattedContent,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        lineHeight = 48.sp,
                        fontFamily = LocalAppFontFamily.current,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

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
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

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
