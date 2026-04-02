package com.jizhi.ui.main

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jizhi.data.local.SentenceEntity
import com.jizhi.data.remote.JinrishiciClient
import com.jizhi.repository.SentenceRepository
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
    private val repository: SentenceRepository
) : ViewModel() {

    private val _state = MutableStateFlow(MainState.initial())
    val state: StateFlow<MainState> = _state.asStateFlow()

    private val _sideEffect = MutableSharedFlow<MainSideEffect>()
    val sideEffect: SharedFlow<MainSideEffect> = _sideEffect.asSharedFlow()

    private var currentSentenceId: String? = null
    private var collectJob: Job? = null

    fun processIntent(intent: MainIntent) {
        when (intent) {
            is MainIntent.LoadTodaySentence -> loadTodaySentence(
                intent.fromWidget,
                intent.onWidgetLoadComplete
            )

            is MainIntent.ToggleFavorite -> toggleFavorite()
            is MainIntent.Refresh -> refresh()
            is MainIntent.NavigateToDetail -> navigateToDetail(intent.sentenceId)
            is MainIntent.NavigateToHistory -> navigateToHistory()
            is MainIntent.NavigateToSettings -> navigateToSettings()
        }
    }

    private fun loadTodaySentence(fromWidget: Boolean, onWidgetLoadComplete: (() -> Unit)? = null) {
        _state.update { it.copy(isLoading = true, isWidgetMode = fromWidget) }
        if (fromWidget) {
            loadFromWidget(onWidgetLoadComplete)
        } else {
            loadFromApi()
        }
    }

    private fun loadFromWidget(onWidgetLoadComplete: (() -> Unit)?) {
        viewModelScope.launch {
            try {
                val widgetData = JinrishiciClient.getWidgetSentenceDetail(context)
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
                            onWidgetLoadComplete?.invoke()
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
                            onWidgetLoadComplete?.invoke()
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
                        onWidgetLoadComplete?.invoke()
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
                    val sentence = response.data?.let { data ->
                        val origin = data.origin
                        val originContentList = origin?.content ?: emptyList()
                        val translateList = origin?.translate ?: emptyList()

                        SentenceEntity(
                            id = data.id,
                            content = data.content,
                            originContentList = originContentList,
                            translateList = translateList,
                            popularity = data.popularity,
                            title = origin?.title ?: "未知",
                            dynasty = (origin?.dynasty ?: "未知"),
                            author = origin?.author ?: "未知",
                            matchTags = data.matchTags?.joinToString(",") ?: "",
                            recommendedReason = data.recommendedReason,
                            cacheAt = data.cacheAt,
                            isFavorite = false
                        )
                    }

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
            JinrishiciClient.saveTodaySentenceForWidget(
                context,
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
                JinrishiciClient.updateWidgetFavorite(context, newFavoriteState)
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

    override fun onCleared() {
        super.onCleared()
        collectJob?.cancel()
    }
}

private fun com.jizhi.data.local.WidgetSentenceData.toSentenceEntity(): SentenceEntity {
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
        isFromWidget = true
    )
}
