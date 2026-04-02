package com.jizhi.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jizhi.repository.SentenceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val repository: SentenceRepository
) : ViewModel() {

    private val _state = MutableStateFlow(DetailState.initial())
    val state: StateFlow<DetailState> = _state.asStateFlow()

    private val _sideEffect = MutableSharedFlow<DetailSideEffect>()
    val sideEffect: SharedFlow<DetailSideEffect> = _sideEffect.asSharedFlow()

    private var currentSentenceId: String? = null

    fun processIntent(intent: DetailIntent) {
        when (intent) {
            is DetailIntent.LoadSentence -> loadSentence(intent.sentenceId, intent.intentData)
            is DetailIntent.ToggleFavorite -> toggleFavorite()
            is DetailIntent.NavigateBack -> navigateBack()
        }
    }

    private fun loadSentence(sentenceId: String, intentData: IntentDataHolder?) {
        if (sentenceId.isEmpty()) {
            intentData?.let { data ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        sentence = data.toSentenceEntity(),
                        canToggleFavorite = false,
                        error = null
                    )
                }
            } ?: run {
                _state.update { it.copy(isLoading = false, error = "无效的诗句 ID") }
            }
            return
        }

        currentSentenceId = sentenceId

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }

            val sentence = repository.getSentenceById(sentenceId)
            if (sentence != null) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        sentence = sentence,
                        canToggleFavorite = true,
                        error = null
                    )
                }
            } else {
                intentData?.let { data ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            sentence = data.toSentenceEntity(),
                            canToggleFavorite = false,
                            error = null
                        )
                    }
                } ?: run {
                    _state.update { it.copy(isLoading = false, error = "未找到该诗句") }
                }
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
                _state.update { it.copy(error = e.message ?: "操作失败") }
            }
        }
    }

    private fun navigateBack() {
        viewModelScope.launch {
            _sideEffect.emit(DetailSideEffect.NavigateBack)
        }
    }
}
