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
        when (intent) {
            is HistoryIntent.LoadHistory -> loadHistory()
            is HistoryIntent.DeleteSentence -> deleteSentence(intent.id)
            is HistoryIntent.ClearAllHistory -> clearAllHistory()
            is HistoryIntent.ToggleFavorite -> toggleFavorite(intent.sentence)
            is HistoryIntent.UpdateWidget -> updateWidget(intent.sentence)
            is HistoryIntent.NavigateToDetail -> navigateToDetail(intent.sentenceId)
            is HistoryIntent.NavigateBack -> navigateBack()
            is HistoryIntent.ShowDeleteDialog -> _state.update { it.copy(showDeleteDialog = intent.sentence) }
            is HistoryIntent.HideDeleteDialog -> _state.update { it.copy(showDeleteDialog = null) }
            is HistoryIntent.ShowClearAllDialog -> _state.update { it.copy(showClearAllDialog = true) }
            is HistoryIntent.HideClearAllDialog -> _state.update { it.copy(showClearAllDialog = false) }
        }
    }

    private fun observeLineBreakMode() {
        viewModelScope.launch {
            widgetPreferences.getLineBreakModeFlow().collectLatest { mode ->
                _state.update { it.copy(lineBreakMode = mode) }
            }
        }
    }

    private fun loadHistory() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            try {
                repository.getAllSentences().collectLatest { list ->
                    _state.update { it.copy(sentences = list, isLoading = false, error = null) }
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = context.getString(R.string.error_load_history_failed, e.message.orEmpty())
                    )
                }
            }
        }
    }

    private fun loadCount() {
        viewModelScope.launch {
            try {
                val count = repository.getSentenceCount()
                _state.update { it.copy(totalCount = count) }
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
                _state.update { it.copy(showDeleteDialog = null) }
            } catch (e: Exception) {
                _state.update { it.copy(error = context.getString(R.string.error_delete_failed, e.message.orEmpty())) }
            }
        }
    }

    private fun clearAllHistory() {
        viewModelScope.launch {
            try {
                repository.clearAllHistory()
                _state.update {
                    it.copy(
                        sentences = emptyList(),
                        totalCount = 0,
                        showClearAllDialog = false
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(error = context.getString(R.string.error_clear_failed, e.message.orEmpty())) }
            }
        }
    }

    private fun toggleFavorite(sentence: Sentence) {
        viewModelScope.launch {
            try {
                repository.updateFavorite(sentence.id, !sentence.isFavorite)
                loadHistory()
            } catch (e: Exception) {
                _state.update { it.copy(error = context.getString(R.string.error_operation_failed, e.message.orEmpty())) }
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
        _state.update { it.copy(error = null) }
    }
}
