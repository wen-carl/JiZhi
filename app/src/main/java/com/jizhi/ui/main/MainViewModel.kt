package com.jizhi.ui.main

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jizhi.R
import com.jizhi.core.data.prefs.WidgetCache
import com.jizhi.core.data.prefs.WidgetPreferences
import com.jizhi.core.data.repo.SentenceRepository
import com.jizhi.core.model.Sentence
import com.jizhi.widget.glance.SentenceGlanceWidget
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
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

        // 首屏加载放在 ViewModel 而不是界面里 —— 进程内只跑一次。
        // 此前它挂在 MainScreen 的 LaunchedEffect 上，而组合会随导航
        // 销毁重建：从详情页或设置页返回时 effect 重跑，诗就被重新拉了一遍。
        viewModelScope.launch { loadInitialSentence() }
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
            is MainIntent.ToggleFavorite -> toggleFavorite()
            is MainIntent.Shuffle -> if (!before.isShuffling) shuffle()
            is MainIntent.Refresh -> if (!before.isRefreshing) refresh()
            is MainIntent.NavigateToDetail -> navigateToDetail(intent.sentenceId)
            is MainIntent.NavigateToHistory -> navigateToHistory()
            is MainIntent.NavigateToSettings -> navigateToSettings()
            // 内部意图只改状态，没有副作用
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
            // 用户意图：收藏要等仓库写成功才翻转，所以这里不改状态
            is MainIntent.ToggleFavorite -> state
            is MainIntent.NavigateToDetail -> state
            is MainIntent.NavigateToHistory -> state
            is MainIntent.NavigateToSettings -> state

            // 内部意图：副作用的结果回灌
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
            is MainIntent.FavoriteUpdated -> state.copy(
                isFavorite = intent.isFavorite,
                // 收藏状态在 State 里有两个落点：isFavorite 与 sentence.isFavorite。
                // 界面读的是 isFavorite，取反读的是 sentence.isFavorite ——
                // 只改前者会让下一次取反按旧值算，这一次点击就被吞掉。
                sentence = state.sentence?.copy(isFavorite = intent.isFavorite)
            )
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

    /**
     * 首屏加载 —— 进程内只跑一次
     *
     * 三个来源依次尝试，任何一个成功就停：
     *
     * ① 当前诗（小组件当前展示的那首）—— 首页与小组件显示同一首
     * ② 服务端今日推荐
     * ③ 本地历史 —— 离线兜底，避免整个页面变成错误页
     */
    private suspend fun loadInitialSentence() {
        repository.getCurrentSentence()?.let { sentence ->
            applySentence(sentence)
            return
        }

        repository.getTodaySentence()
            .onSuccess { sentence ->
                applySentence(sentence)
                setCurrentSentence(sentence)
                updateWidget()
            }
            .onFailure { e ->
                val fallback = repository.getRandomSentenceFromHistory()
                if (fallback != null) {
                    applySentence(fallback)
                } else {
                    processIntent(
                        MainIntent.LoadFailed(
                            e.message?.takeIf { msg -> msg.isNotBlank() }
                                ?: context.getString(R.string.error_network_request_failed)
                        )
                    )
                }
            }
    }

    /** 把一条诗句落到状态上，并开始监听它的收藏变化 */
    private fun applySentence(sentence: Sentence) {
        currentSentenceId = sentence.id
        processIntent(MainIntent.LoadSucceeded(sentence))
        startSentenceListener(sentence.id)
    }

    /**
     * 把「当前诗」指向这一句
     *
     * 只记 id —— 诗的正文与收藏状态都在 Room 里，
     * 小组件与首页都按这个指针去库里取，两边显示的自然是同一首。
     *
     * 必须在刷新小组件**之前**完成：小组件渲染时按这个指针去库里取诗，
     * 指针还没写好就会渲染出上一首。
     */
    private suspend fun setCurrentSentence(sentence: Sentence) {
        widgetCache.saveCurrentSentenceId(sentence.id)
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
        // 取反必须读**界面上正在显示的那个状态**（state.isFavorite），
        // 而不是 state.sentence.isFavorite —— 后者来自网络映射或库快照，
        // 可能与界面显示的不同步，按它取反会让这次点击被吞掉。
        val newFavoriteState = !_state.value.isFavorite

        viewModelScope.launch {
            try {
                repository.updateFavorite(sentenceId, newFavoriteState)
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

    /**
     * 刷新 —— 重新向服务端拉取今日推荐
     *
     * 刷新期间**不清空页面**：旧诗留在屏幕上，新诗到了再换。
     * 此前这里会发一个「进入加载态」的意图，整页被 loading 盖住。
     */
    private fun refresh() {
        viewModelScope.launch {
            repository.getTodaySentence()
                .onSuccess { sentence ->
                    applySentence(sentence)
                    setCurrentSentence(sentence)
                    updateWidget()
                }
                .onFailure { e ->
                    reportFailure(
                        e.message?.takeIf { msg -> msg.isNotBlank() }
                            ?: context.getString(R.string.error_network_request_failed)
                    )
                }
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
            val sentence = repository.getRandomSentenceFromHistory(excludingId = currentId)

            if (sentence == null) {
                // 历史为空，退回拉取今日
                processIntent(MainIntent.ShuffleExhausted)
                repository.getTodaySentence()
                    .onSuccess { fetched ->
                        applySentence(fetched)
                        setCurrentSentence(fetched)
                        updateWidget()
                    }
                    .onFailure { e ->
                        reportFailure(
                            e.message?.takeIf { msg -> msg.isNotBlank() }
                                ?: context.getString(R.string.error_network_request_failed)
                        )
                    }
                return@launch
            }

            processIntent(MainIntent.Shuffled(sentence))
            currentSentenceId = sentence.id
            startSentenceListener(sentence.id)
        }
    }

    /**
     * 上报一次失败
     *
     * 屏幕上已经有诗时，只提示一句 —— 诗留在原位，不把整页换成错误页。
     * 刷新失败不是「没有内容可显示」，旧诗仍然有效。
     * 只有一屏空空如也时，才值得摆出整页的错误与重试按钮。
     */
    private suspend fun reportFailure(message: String) {
        if (_state.value.sentence != null) {
            _sideEffect.emit(MainSideEffect.ShowToast(message))
        } else {
            processIntent(MainIntent.LoadFailed(message))
        }
    }

    override fun onCleared() {
        super.onCleared()
        collectJob?.cancel()
    }
}
