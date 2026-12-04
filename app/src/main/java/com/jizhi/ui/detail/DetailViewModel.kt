package com.jizhi.ui.detail

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jizhi.R
import com.jizhi.core.data.prefs.WidgetCache
import com.jizhi.core.data.prefs.toDomain
import com.jizhi.core.data.prefs.WidgetPreferences
import com.jizhi.core.data.repo.SentenceRepository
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
class DetailViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: SentenceRepository,
    private val widgetCache: WidgetCache,
    private val widgetPreferences: WidgetPreferences
) : ViewModel() {

    private val _state = MutableStateFlow(DetailState.initial())
    val state: StateFlow<DetailState> = _state.asStateFlow()

    private val _sideEffect = MutableSharedFlow<DetailSideEffect>()
    val sideEffect: SharedFlow<DetailSideEffect> = _sideEffect.asSharedFlow()

    private var currentSentenceId: String? = null

    init {
        viewModelScope.launch {
            widgetPreferences.getLineBreakModeFlow().collectLatest { mode ->
                _state.update { it.copy(lineBreakMode = mode) }
            }
        }
    }

    fun processIntent(intent: DetailIntent) {
        when (intent) {
            is DetailIntent.LoadSentence -> loadSentence(intent.sentenceId)
            is DetailIntent.ToggleFavorite -> toggleFavorite()
            is DetailIntent.NavigateBack -> navigateBack()
        }
    }

    private fun loadSentence(sentenceId: String) {
        if (sentenceId.isEmpty()) {
            _state.update { it.copy(isLoading = false, error = context.getString(R.string.error_invalid_id)) }
            return
        }

        currentSentenceId = sentenceId

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }

            // 查一次即可：能否收藏取决于它是否在库中
            val fromDb = repository.getSentenceById(sentenceId)
            val sentence = fromDb
                ?: widgetCache.getSentenceDetail()
                    ?.takeIf { it.id == sentenceId }
                    ?.toDomain()

            if (sentence != null) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        sentence = sentence,
                        canToggleFavorite = fromDb != null,
                        error = null
                    )
                }
            } else {
                _state.update { it.copy(isLoading = false, error = context.getString(R.string.error_not_found)) }
            }
        }
    }

    private fun toggleFavorite() {
        val sentenceId = currentSentenceId ?: return

        viewModelScope.launch {
            try {
                val currentSentence = _state.value.sentence ?: return@launch
                repository.updateFavorite(sentenceId, !currentSentence.isFavorite)
                _state.update {
                    it.copy(
                        sentence = currentSentence.copy(isFavorite = !currentSentence.isFavorite)
                    )
                }
            } catch (e: Exception) {
                // 收藏失败不应把整页诗词替换成错误页 ——
                // 改为发出提示，保留原有内容
                _sideEffect.emit(DetailSideEffect.ShowToast(context.getString(R.string.error_favorite_failed)))
            }
        }
    }

    private fun navigateBack() {
        viewModelScope.launch {
            _sideEffect.emit(DetailSideEffect.NavigateBack)
        }
    }
}
