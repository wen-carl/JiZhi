package com.jizhi.ui.history

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jizhi.R
import com.jizhi.core.data.prefs.WidgetPreferences
import com.jizhi.core.data.prefs.WidgetCache
import com.jizhi.core.data.repo.SentenceRepository
import com.jizhi.core.model.Sentence
import com.jizhi.widget.glance.SentenceGlanceWidget
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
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
class HistoryViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: SentenceRepository,
    private val widgetPreferences: WidgetPreferences,
    private val widgetCache: WidgetCache
) : ViewModel() {

    private val TAG = "HistoryViewModel"
    private val _state = MutableStateFlow(HistoryState.initial())
    val state: StateFlow<HistoryState> = _state.asStateFlow()

    private val _sideEffect = MutableSharedFlow<HistorySideEffect>()
    val sideEffect: SharedFlow<HistorySideEffect> = _sideEffect.asSharedFlow()

    init {
        loadHistory()
        loadCount()
        observeLineBreakMode()
    }

    fun processIntent(intent: HistoryIntent) {
        // 1. 纯状态迁移 —— 不碰 IO、不发副作用
        _state.update { reduce(it, intent) }

        // 2. 副作用
        when (intent) {
            is HistoryIntent.LoadHistory -> loadHistory()
            is HistoryIntent.DeleteSentence -> deleteSentence(intent.id)
            is HistoryIntent.ClearAllHistory -> clearAllHistory()
            is HistoryIntent.ToggleFavorite -> toggleFavorite(intent.sentence)
            is HistoryIntent.UpdateWidget -> updateWidget(intent.sentence)
            is HistoryIntent.NavigateToDetail -> navigateToDetail(intent.sentenceId)
            is HistoryIntent.NavigateBack -> navigateBack()
            // 弹窗开关只是状态迁移，没有副作用
            is HistoryIntent.ShowDeleteDialog,
            is HistoryIntent.HideDeleteDialog,
            is HistoryIntent.ShowClearAllDialog,
            is HistoryIntent.HideClearAllDialog -> Unit
            // 内部意图只改状态，没有副作用
            is HistoryIntent.HistoryLoadStarted,
            is HistoryIntent.HistoryLoaded,
            is HistoryIntent.HistoryLoadFailed,
            is HistoryIntent.HistoryCountLoaded,
            is HistoryIntent.HistoryDeleted,
            is HistoryIntent.HistoryCleared,
            is HistoryIntent.HistoryActionFailed,
            is HistoryIntent.ErrorCleared,
            is HistoryIntent.LineBreakModeChanged -> Unit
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
    internal fun reduce(state: HistoryState, intent: HistoryIntent): HistoryState =
        when (intent) {
            // 用户意图：纯状态迁移
            is HistoryIntent.ShowDeleteDialog -> state.copy(showDeleteDialog = intent.sentence)
            is HistoryIntent.HideDeleteDialog -> state.copy(showDeleteDialog = null)
            is HistoryIntent.ShowClearAllDialog -> state.copy(showClearAllDialog = true)
            is HistoryIntent.HideClearAllDialog -> state.copy(showClearAllDialog = false)
            // 用户意图：结果要等副作用回来才知道，这里先不改状态
            is HistoryIntent.LoadHistory -> state
            is HistoryIntent.DeleteSentence -> state
            is HistoryIntent.ClearAllHistory -> state
            is HistoryIntent.ToggleFavorite -> state
            is HistoryIntent.UpdateWidget -> state
            is HistoryIntent.NavigateToDetail -> state
            is HistoryIntent.NavigateBack -> state

            // 内部意图：副作用的结果回灌
            is HistoryIntent.HistoryLoadStarted -> state.copy(isLoading = true)
            is HistoryIntent.HistoryLoaded -> state.copy(
                sentences = intent.sentences,
                isLoading = false,
                error = null
            )
            is HistoryIntent.HistoryLoadFailed -> state.copy(isLoading = false, error = intent.error)
            is HistoryIntent.HistoryCountLoaded -> state.copy(totalCount = intent.count)
            is HistoryIntent.HistoryDeleted -> state.copy(showDeleteDialog = null)
            is HistoryIntent.HistoryCleared -> state.copy(
                sentences = emptyList(),
                totalCount = 0,
                showClearAllDialog = false
            )
            is HistoryIntent.HistoryActionFailed -> state.copy(error = intent.error)
            is HistoryIntent.ErrorCleared -> state.copy(error = null)
            is HistoryIntent.LineBreakModeChanged -> state.copy(lineBreakMode = intent.mode)
        }

    private fun observeLineBreakMode() {
        viewModelScope.launch {
            widgetPreferences.getLineBreakModeFlow().collectLatest { mode ->
                processIntent(HistoryIntent.LineBreakModeChanged(mode))
            }
        }
    }

    private fun loadHistory() {
        viewModelScope.launch {
            processIntent(HistoryIntent.HistoryLoadStarted)
            try {
                repository.getAllSentences().collectLatest { list ->
                    processIntent(HistoryIntent.HistoryLoaded(list))
                }
            } catch (e: Exception) {
                processIntent(
                    HistoryIntent.HistoryLoadFailed(
                        context.getString(R.string.error_load_history_failed, e.message.orEmpty())
                    )
                )
            }
        }
    }

    private fun loadCount() {
        viewModelScope.launch {
            try {
                val count = repository.getSentenceCount()
                processIntent(HistoryIntent.HistoryCountLoaded(count))
            } catch (e: Exception) {
                Log.w(TAG, "loadCount failed: ${e.message}")
            }
        }
    }

    private fun deleteSentence(id: String) {
        viewModelScope.launch {
            try {
                repository.deleteSentence(id)
                loadCount()
                // 删除成功之后才收起确认弹窗 —— 失败时弹窗要留着让用户重试
                processIntent(HistoryIntent.HistoryDeleted)
            } catch (e: Exception) {
                processIntent(
                    HistoryIntent.HistoryActionFailed(
                        context.getString(R.string.error_delete_failed, e.message.orEmpty())
                    )
                )
            }
        }
    }

    private fun clearAllHistory() {
        viewModelScope.launch {
            try {
                repository.clearAllHistory()
                processIntent(HistoryIntent.HistoryCleared)
            } catch (e: Exception) {
                processIntent(
                    HistoryIntent.HistoryActionFailed(
                        context.getString(R.string.error_clear_failed, e.message.orEmpty())
                    )
                )
            }
        }
    }

    private fun toggleFavorite(sentence: Sentence) {
        viewModelScope.launch {
            try {
                repository.updateFavorite(sentence.id, !sentence.isFavorite)
                loadHistory()
            } catch (e: Exception) {
                processIntent(
                    HistoryIntent.HistoryActionFailed(
                        context.getString(R.string.error_operation_failed, e.message.orEmpty())
                    )
                )
            }
        }
    }

    private fun updateWidget(sentence: Sentence) {
        viewModelScope.launch {
            try {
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
                val manager = GlanceAppWidgetManager(context)
                val glanceIds = manager.getGlanceIds(SentenceGlanceWidget::class.java)
                glanceIds.forEach { glanceId ->
                    SentenceGlanceWidget().update(context, glanceId)
                }
            } catch (e: Exception) {
                _sideEffect.emit(HistorySideEffect.ShowToast(context.getString(R.string.error_widget_update_failed)))
            }
        }
    }

    private fun navigateToDetail(sentenceId: String) {
        viewModelScope.launch {
            _sideEffect.emit(HistorySideEffect.NavigateToDetail(sentenceId))
        }
    }

    private fun navigateBack() {
        viewModelScope.launch {
            _sideEffect.emit(HistorySideEffect.NavigateBack)
        }
    }

    fun clearError() {
        processIntent(HistoryIntent.ErrorCleared)
    }
}
