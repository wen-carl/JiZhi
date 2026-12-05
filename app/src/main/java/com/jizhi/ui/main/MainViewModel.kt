package com.jizhi.ui.main

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jizhi.R
import com.jizhi.core.data.prefs.WidgetCache
import com.jizhi.core.data.prefs.WidgetPreferences
import com.jizhi.core.data.prefs.toDomain
import com.jizhi.core.data.repo.SentenceRepository
import com.jizhi.core.model.Sentence
import com.jizhi.widget.glance.SentenceGlanceWidget
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: SentenceRepository,
    private val widgetPreferences: WidgetPreferences,
    private val widgetCache: WidgetCache
) : ViewModel() {

    private val _state = MutableStateFlow(MainState.initial())
    val state: StateFlow<MainState> = _state.asStateFlow()

    private val _sideEffect = MutableSharedFlow<MainSideEffect>()
    val sideEffect: SharedFlow<MainSideEffect> = _sideEffect.asSharedFlow()

    private var currentSentenceId: String? = null
    private var collectJob: Job? = null

    init {
        // 换行模式由设置页决定，订阅后随设置变化即时生效
        viewModelScope.launch {
            widgetPreferences.getLineBreakModeFlow().collectLatest { mode ->
                processIntent(MainIntent.LineBreakModeChanged(mode))
            }
        }
    }

    fun processIntent(intent: MainIntent) {
        // 刷新与换一句都有「进行中就不再重复触发」的守卫。
        // 守卫必须基于**归约之前**的状态判断 —— 归约本身会把「进行中」标记打开，
        // 之后再判断就分不清是「刚刚点的」还是「早就在跑的」。
        val before = _state.value

        // 1. 纯状态迁移 —— 不碰 IO、不发副作用
        _state.update { reduce(it, intent) }

        // 2. 副作用
        when (intent) {
            is MainIntent.LoadTodaySentence -> loadTodaySentence(intent.fromWidget)
            is MainIntent.ToggleFavorite -> toggleFavorite()
            is MainIntent.Shuffle -> if (!before.isShuffling) shuffle()
            is MainIntent.Refresh -> if (!before.isRefreshing) refresh()
            is MainIntent.NavigateToDetail -> navigateToDetail(intent.sentenceId)
            is MainIntent.NavigateToHistory -> navigateToHistory()
            is MainIntent.NavigateToSettings -> navigateToSettings()
            // 内部意图只改状态，没有副作用
            is MainIntent.LoadStarted,
            is MainIntent.LoadSucceeded,
            is MainIntent.LoadFailed,
            is MainIntent.SentenceUpdated,
            is MainIntent.FavoriteUpdated,
            is MainIntent.Shuffled,
            is MainIntent.ShuffleExhausted,
            is MainIntent.RefreshFinished,
            is MainIntent.LineBreakModeChanged -> Unit
        }
    }

    /**
     * 纯状态归约
     *
     * 同样的 (state, intent) 永远得到同样的新状态：不读 IO、不发副作用、
     * 不依赖协程调度。因此状态机可以脱离协程直接单测。
     *
     * internal 是为了让单测能直接验证每一条迁移。
     */
    internal fun reduce(state: MainState, intent: MainIntent): MainState =
        when (intent) {
            // 用户意图：换一句 / 刷新先打开「进行中」标记
            is MainIntent.Shuffle -> state.copy(isShuffling = true)
            is MainIntent.Refresh -> state.copy(isRefreshing = true)
            // 用户意图：加载入口把页面切到加载态
            is MainIntent.LoadTodaySentence -> state.copy(isLoading = true, isWidgetMode = intent.fromWidget)
            // 用户意图：收藏要等仓库写成功才翻转，所以这里不改状态
            is MainIntent.ToggleFavorite -> state
            is MainIntent.NavigateToDetail -> state
            is MainIntent.NavigateToHistory -> state
            is MainIntent.NavigateToSettings -> state

            // 内部意图：副作用的结果回灌
            is MainIntent.LoadStarted -> state.copy(isLoading = true)
            is MainIntent.LoadSucceeded -> state.copy(
                isLoading = false,
                sentence = intent.sentence,
                isFavorite = intent.sentence.isFavorite,
                error = null
            )
            is MainIntent.LoadFailed -> state.copy(isLoading = false, error = intent.error)
            is MainIntent.SentenceUpdated -> state.copy(
                sentence = intent.sentence,
                isFavorite = intent.sentence.isFavorite
            )
            is MainIntent.FavoriteUpdated -> state.copy(isFavorite = intent.isFavorite)
            is MainIntent.Shuffled -> state.copy(
                isShuffling = false,
                sentence = intent.sentence,
                isFavorite = intent.sentence.isFavorite,
                error = null
            )
            is MainIntent.ShuffleExhausted -> state.copy(isShuffling = false)
            is MainIntent.RefreshFinished -> state.copy(isRefreshing = false)
            is MainIntent.LineBreakModeChanged -> state.copy(lineBreakMode = intent.mode)
        }

    private fun loadTodaySentence(fromWidget: Boolean) {
        if (fromWidget) {
            loadFromWidget()
        } else {
            loadFromApi()
        }
    }

    private fun loadFromWidget() {
        viewModelScope.launch {
            try {
                val widgetData = widgetCache.getSentenceDetail()
                if (widgetData != null && widgetData.content.isNotEmpty()) {
                    currentSentenceId = widgetData.id

                    if (widgetData.id.isNotEmpty()) {
                        val sentence = repository.getSentenceById(widgetData.id)
                        if (sentence != null) {
                            processIntent(MainIntent.LoadSucceeded(sentence))
                            startSentenceListener(sentence.id)
                        } else {
                            val fallback = widgetData.toDomain()
                            processIntent(MainIntent.LoadSucceeded(fallback))
                        }
                    } else {
                        val fallback = widgetData.toDomain()
                        processIntent(MainIntent.LoadSucceeded(fallback))
                    }
                } else {
                    loadFromHistory()
                }
            } catch (e: Exception) {
                loadFromHistory()
            }
        }
    }

    private fun loadFromHistory() {
        viewModelScope.launch {
            try {
                val sentence = repository.getRandomSentenceFromHistory()
                if (sentence != null) {
                    currentSentenceId = sentence.id
                    processIntent(MainIntent.LoadSucceeded(sentence))
                    startSentenceListener(sentence.id)
                } else {
                    processIntent(MainIntent.LoadFailed(context.getString(R.string.error_no_data)))
                }
            } catch (e: Exception) {
                processIntent(MainIntent.LoadFailed(context.getString(R.string.error_load_failed)))
            }
        }
    }

    private fun loadFromApi() {
        viewModelScope.launch {
            processIntent(MainIntent.LoadStarted)

            repository.getTodaySentence()
                .onSuccess { sentence ->
                    // 仓库已经完成「网络 DTO → 领域模型」的映射，
                    // 这里不再重复映射一次。
                    processIntent(MainIntent.LoadSucceeded(sentence))
                    currentSentenceId = sentence.id
                    startSentenceListener(sentence.id)
                    updateWidget()
                    saveToWidget(sentence)
                }
                .onFailure { e ->
                    processIntent(
                        MainIntent.LoadFailed(
                            // 服务端返回的错误原因优先显示 —— core:data 已不再产出中文文案，
                            // 这里透传 e.message 不会破坏本地化；
                            // 拿不到原因时回落到本地化文案
                            e.message?.takeIf { msg -> msg.isNotBlank() }
                                ?: context.getString(R.string.error_network_request_failed)
                        )
                    )
                }
        }
    }

    private fun saveToWidget(sentence: Sentence) {
        viewModelScope.launch {
            widgetCache.saveTodaySentence(
                id = sentence.id,
                content = sentence.content,
                originContentList = sentence.originContentList,
                translateList = sentence.translateList,
                title = sentence.title,
                dynasty = sentence.dynasty,
                author = sentence.author,
                isFavorite = sentence.isFavorite
            )
        }
    }

    private fun updateWidget() {
        viewModelScope.launch {
            try {
                val manager = GlanceAppWidgetManager(context)
                val glanceIds = manager.getGlanceIds(SentenceGlanceWidget::class.java)
                glanceIds.forEach { glanceId ->
                    SentenceGlanceWidget().update(context, glanceId)
                }
            } catch (e: Exception) {
                Log.w("MainViewModel", "Failed to update widget", e)
            }
        }
    }

    private fun startSentenceListener(sentenceId: String) {
        collectJob?.cancel()

        collectJob = viewModelScope.launch {
            repository.getSentenceByIdFlow(sentenceId).collectLatest { sentence ->
                if (sentence != null) {
                    processIntent(MainIntent.SentenceUpdated(sentence))
                    currentSentenceId = sentence.id
                }
            }
        }
    }

    private fun toggleFavorite() {
        val sentenceId = currentSentenceId ?: return
        val currentSentence = _state.value.sentence ?: return
        val newFavoriteState = !currentSentence.isFavorite

        viewModelScope.launch {
            try {
                repository.updateFavorite(sentenceId, newFavoriteState)
                // 只有小组件当前展示的也是这句时才更新它的收藏标记 ——
                // 否则在 App 里收藏别的句子会抹掉小组件那条的收藏状态
                val cached = widgetCache.getSentenceDetail()
                if (cached?.id == sentenceId) {
                    widgetCache.updateFavorite(newFavoriteState)
                }
                // 收藏写成功之后才翻转状态 —— 写失败时页面不该显示已收藏
                processIntent(MainIntent.FavoriteUpdated(newFavoriteState))
            } catch (e: Exception) {
                Log.e("MainViewModel", "Failed to toggle favorite", e)
                _sideEffect.emit(MainSideEffect.ShowToast(context.getString(R.string.error_favorite_failed)))
            }
        }
    }

    private fun navigateToDetail(sentenceId: String) {
        viewModelScope.launch {
            _sideEffect.emit(MainSideEffect.NavigateToDetail(sentenceId))
        }
    }

    private fun navigateToHistory() {
        viewModelScope.launch {
            _sideEffect.emit(MainSideEffect.NavigateToHistory)
        }
    }

    private fun navigateToSettings() {
        viewModelScope.launch {
            _sideEffect.emit(MainSideEffect.NavigateToSettings)
        }
    }

    private fun refresh() {
        loadFromApi()
        viewModelScope.launch {
            delay(1000)
            processIntent(MainIntent.RefreshFinished)
        }
    }

    /**
     * 换一句 —— 从本地历史随机取一条
     *
     * 不发网络请求：服务端 /sentence 按日返回固定内容，「换一句」若仍请求
     * 同一接口，用户永远拿不到新句子。历史为空时回退到拉取今日句。
     */
    private fun shuffle() {
        viewModelScope.launch {
            val currentId = _state.value.sentence?.id ?: ""
            val sentence = repository.getRandomSentenceFromHistoryExcluding(currentId)

            if (sentence == null) {
                // 历史为空，退回拉取今日
                processIntent(MainIntent.ShuffleExhausted)
                loadFromApi()
                return@launch
            }

            processIntent(MainIntent.Shuffled(sentence))
            currentSentenceId = sentence.id
            startSentenceListener(sentence.id)
        }
    }

    override fun onCleared() {
        super.onCleared()
        collectJob?.cancel()
    }
}
