package com.jizhi.ui.main

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jizhi.core.data.db.SentenceEntity
import com.jizhi.core.data.prefs.WidgetCache
import com.jizhi.core.data.prefs.WidgetPreferences
import com.jizhi.core.data.remote.toEntity
import com.jizhi.core.data.repo.SentenceRepository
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
                _state.update { it.copy(lineBreakMode = mode) }
            }
        }
    }

    fun processIntent(intent: MainIntent) {
        when (intent) {
            is MainIntent.LoadTodaySentence -> loadTodaySentence(intent.fromWidget)

            is MainIntent.ToggleFavorite -> toggleFavorite()
            is MainIntent.Shuffle -> shuffle()
            is MainIntent.Refresh -> refresh()
            is MainIntent.NavigateToDetail -> navigateToDetail(intent.sentenceId)
            is MainIntent.NavigateToHistory -> navigateToHistory()
            is MainIntent.NavigateToSettings -> navigateToSettings()
        }
    }

    private fun loadTodaySentence(fromWidget: Boolean) {
        _state.update { it.copy(isLoading = true, isWidgetMode = fromWidget) }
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
                            _state.update {
                                it.copy(
                                    isLoading = false,
                                    sentence = sentence,
                                    isFavorite = sentence.isFavorite,
                                    error = null
                                )
                            }
                            startSentenceListener(sentence.id)
                        } else {
                            val entity = widgetData.toSentenceEntity()
                            _state.update {
                                it.copy(
                                    isLoading = false,
                                    sentence = entity,
                                    isFavorite = widgetData.isFavorite,
                                    error = null
                                )
                            }
                        }
                    } else {
                        val entity = widgetData.toSentenceEntity()
                        _state.update {
                            it.copy(
                                isLoading = false,
                                sentence = entity,
                                isFavorite = widgetData.isFavorite,
                                error = null
                            )
                        }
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
                    _state.update {
                        it.copy(
                            isLoading = false,
                            sentence = sentence,
                            isFavorite = sentence.isFavorite,
                            error = null
                        )
                    }
                    startSentenceListener(sentence.id)
                } else {
                    _state.update { it.copy(isLoading = false, error = "暂无历史记录") }
                }
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message ?: "加载失败") }
            }
        }
    }

    private fun loadFromApi() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }

            repository.getTodaySentence()
                .onSuccess { response ->
                    val sentenceId = response.data?.id
                    // 映射统一走 core:data 的 toEntity()，避免与仓库各写一份
                    val sentence = response.data?.toEntity()

                    if (sentence != null && sentenceId != null) {
                        _state.update {
                            it.copy(
                                isLoading = false,
                                sentence = sentence,
                                isFavorite = sentence.isFavorite,
                                error = null
                            )
                        }
                        currentSentenceId = sentenceId
                        startSentenceListener(sentenceId)
                        updateWidget()
                        saveToWidget(sentence)
                    } else {
                        _state.update { it.copy(isLoading = false, error = "获取数据失败") }
                    }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            error = e.message ?: "网络请求失败"
                        )
                    }
                }
        }
    }

    private fun saveToWidget(sentence: SentenceEntity) {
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
                    _state.update {
                        it.copy(
                            sentence = sentence,
                            isFavorite = sentence.isFavorite
                        )
                    }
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
                _state.update { it.copy(isFavorite = newFavoriteState) }
            } catch (e: Exception) {
                Log.e("MainViewModel", "Failed to toggle favorite", e)
                _sideEffect.emit(MainSideEffect.ShowToast("收藏操作失败"))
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
        if (_state.value.isRefreshing) return
        _state.update { it.copy(isRefreshing = true) }
        loadFromApi()
        viewModelScope.launch {
            delay(1000)
            _state.update { it.copy(isRefreshing = false) }
        }
    }

    /**
     * 换一句 —— 从本地历史随机取一条
     *
     * 不发网络请求：服务端 /sentence 按日返回固定内容，「换一句」若仍请求
     * 同一接口，用户永远拿不到新句子。历史为空时回退到拉取今日句。
     */
    private fun shuffle() {
        if (_state.value.isShuffling) return
        _state.update { it.copy(isShuffling = true) }

        viewModelScope.launch {
            val currentId = _state.value.sentence?.id ?: ""
            val sentence = repository.getRandomSentenceFromHistoryExcluding(currentId)

            if (sentence == null) {
                // 历史为空，退回拉取今日
                _state.update { it.copy(isShuffling = false) }
                loadFromApi()
                return@launch
            }

            _state.update {
                it.copy(
                    isShuffling = false,
                    sentence = sentence,
                    isFavorite = sentence.isFavorite,
                    error = null
                )
            }
            currentSentenceId = sentence.id
            startSentenceListener(sentence.id)
        }
    }

    override fun onCleared() {
        super.onCleared()
        collectJob?.cancel()
    }
}

private fun com.jizhi.core.data.prefs.WidgetSentenceData.toSentenceEntity(): SentenceEntity {
    return SentenceEntity(
        id = this.id.ifEmpty { "widget_${this.content.hashCode()}" },
        content = this.content,
        originContentList = this.originContentList,
        translateList = this.translateList,
        popularity = 0,
        title = this.title,
        dynasty = this.dynasty,
        author = this.author,
        matchTags = "",
        recommendedReason = "",
        cacheAt = "",
        isFavorite = this.isFavorite,
    )
}
