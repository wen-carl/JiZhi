package com.jizhi.ui.detail

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jizhi.data.LineBreakMode
import com.jizhi.data.PoemType
import com.jizhi.data.WidgetPreferences
import com.jizhi.data.detectPoemType
import com.jizhi.data.local.SentenceEntity
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    viewModel: DetailViewModel,
    sentenceId: String,
    onNavigateBack: () -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var intentData by remember { mutableStateOf<IntentDataHolder?>(null) }

    LaunchedEffect(Unit) {
        viewModel.sideEffect.collectLatest { effect ->
            when (effect) {
                is DetailSideEffect.NavigateBack -> onNavigateBack()
            }
        }
    }

    LaunchedEffect(sentenceId) {
        viewModel.processIntent(DetailIntent.LoadSentence(sentenceId, intentData))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("诗词详情") },
                navigationIcon = {
                    IconButton(onClick = { viewModel.processIntent(DetailIntent.NavigateBack) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                actions = {
                    if (state.canToggleFavorite && state.sentence != null) {
                        val s = state.sentence!!
                        val heartColor by animateColorAsState(
                            targetValue = if (s.isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                            label = "heartColor"
                        )
                        IconButton(onClick = { viewModel.processIntent(DetailIntent.ToggleFavorite) }) {
                            Icon(
                                imageVector = if (s.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = if (s.isFavorite) "取消喜欢" else "喜欢",
                                tint = heartColor
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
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

            state.sentence != null -> {
                DetailContent(
                    sentence = state.sentence!!,
                    modifier = Modifier.padding(paddingValues)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailContent(
    sentence: SentenceEntity,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var lineBreakMode by remember { mutableStateOf<LineBreakMode?>(null) }
    LaunchedEffect(Unit) {
        lineBreakMode = WidgetPreferences(context).getLineBreakMode()
    }

    val poemType = remember(sentence.title, sentence.content) {
        detectPoemType(sentence.title, sentence.content)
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
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "《${sentence.title}》",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    fontFamily = FontFamily.Serif,
                    lineHeight = 36.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "【${sentence.dynasty}】${sentence.author}",
                    fontSize = 16.sp,
                    fontFamily = FontFamily.Serif,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                HorizontalDivider()

                Spacer(modifier = Modifier.height(16.dp))

                when (poemType) {
                    PoemType.POEM -> {
                        val displayLines = sentence.originContentList.ifEmpty {
                            listOf(sentence.content)
                        }
                        if (lineBreakMode != null) {
                            PoemContent(
                                originLines = displayLines,
                                highlightedContent = highlightedContent,
                                lineBreakMode = lineBreakMode!!
                            )
                        }
                    }

                    PoemType.CI -> {
                        val displayLines = sentence.originContentList.ifEmpty {
                            listOf(sentence.content)
                        }
                        if (lineBreakMode != null) {
                            CiContent(
                                originLines = displayLines,
                                highlightedContent = highlightedContent,
                                lineBreakMode = lineBreakMode!!
                            )
                        }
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
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "翻译",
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
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "推荐理由",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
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
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "标签",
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
                                SuggestionChip(
                                    onClick = { },
                                    label = { Text(trimmedTag) }
                                )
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
    val cleanHighlight = highlightedContent.replace("[，。！？、]".toRegex(), "").trim()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth()
    ) {
        originLines.forEach { line ->
            val displayText = when (lineBreakMode) {
                LineBreakMode.DEFAULT -> line
                LineBreakMode.AUTO_PUNCTUATION -> {
                    if (line.length <= 20) {
                        line.replace("。", "。\n")
                            .replace("，", "，\n")
                            .replace("！", "！\n")
                            .replace("？", "？\n")
                            .trim()
                    } else {
                        line
                    }
                }

                LineBreakMode.FORCE_PUNCTUATION -> {
                    val result = StringBuilder()
                    line.forEachIndexed { index, char ->
                        result.append(char)
                        if (char == '，' || (char == '。' && index < line.length - 1)) {
                            result.append('\n')
                        }
                    }
                    result.toString().trim()
                }
            }

            displayText.split("\n").forEach { segment ->
                if (segment.isNotBlank()) {
                    Text(
                        text = buildAnnotatedStringWithHighlight(segment, cleanHighlight),
                        fontSize = 24.sp,
                        fontFamily = FontFamily.Serif,
                        textAlign = TextAlign.Center,
                        lineHeight = 36.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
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
    val cleanHighlight = highlightedContent.replace("[，。！？、]".toRegex(), "").trim()

    Column(modifier = modifier.fillMaxWidth()) {
        originLines.forEach { line ->
            val segments = mutableListOf<String>()
            val sb = StringBuilder()
            for (char in line) {
                sb.append(char)
                if (char in "，。！？、") {
                    segments.add(sb.toString().trim())
                    sb.clear()
                }
            }
            if (sb.isNotEmpty()) {
                segments.add(sb.toString().trim())
            }

            segments.forEach { segment ->
                Text(
                    text = buildAnnotatedStringWithHighlight(segment, cleanHighlight),
                    fontSize = 22.sp,
                    fontFamily = FontFamily.Serif,
                    lineHeight = 36.sp
                )

                Spacer(modifier = Modifier.height(4.dp))
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun buildAnnotatedStringWithHighlight(
    text: String,
    highlight: String
): AnnotatedString {
    return if (highlight.isNotEmpty()) {
        val cleanText = text.replace("[，。！？、]".toRegex(), "").trim()
        val isMatch = cleanText.contains(highlight) ||
                highlight.contains(cleanText) ||
                (highlight.length >= 4 && cleanText.contains(highlight.take(4)))

        if (isMatch) {
            AnnotatedString.Builder(text).apply {
                addStyle(SpanStyle(fontWeight = FontWeight.Bold), 0, text.length)
            }.toAnnotatedString()
        } else {
            AnnotatedString(text)
        }
    } else {
        AnnotatedString(text)
    }
}
