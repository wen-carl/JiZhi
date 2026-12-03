package com.jizhi.ui.setting

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jizhi.core.data.prefs.WidgetPreferences
import com.jizhi.core.data.prefs.DataStoreManager
import com.jizhi.widget.glance.SentenceGlanceWidget
import com.jizhi.worker.SentenceUpdateWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.jizhi.core.data.repo.HistoryCleaner
import com.jizhi.ui.theme.ThemeManager
import com.jizhi.core.model.HistoryKeepCountOptions
import com.jizhi.core.model.PaletteId
import com.jizhi.core.model.ThemeMode

@HiltViewModel
class SettingViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val widgetPreferences: WidgetPreferences
) : ViewModel() {

    private val _state = MutableStateFlow(SettingState.initial())
    val state: StateFlow<SettingState> = _state.asStateFlow()

    private val _sideEffect = MutableSharedFlow<SettingSideEffect>()
    val sideEffect: SharedFlow<SettingSideEffect> = _sideEffect.asSharedFlow()

    init {
        loadSettings()
    }

    fun processIntent(intent: SettingIntent) {
        when (intent) {
            is SettingIntent.LoadSettings -> loadSettings()
            is SettingIntent.UpdateInterval -> updateInterval(intent.hours)
            is SettingIntent.UpdateHistoryKeepCount -> updateHistoryKeepCount(intent.count)
            is SettingIntent.UpdateThemeMode -> updateThemeMode(intent.mode)
            is SettingIntent.UpdateThemePalette -> updateThemePalette(intent.palette)
            is SettingIntent.UpdateLineBreakMode -> updateLineBreakMode(intent.mode)
            is SettingIntent.UpdateBackgroundColor -> updateBackgroundColor(
                intent.color,
                intent.name
            )

            is SettingIntent.UpdateTextColor -> updateTextColor(intent.color, intent.name)
            is SettingIntent.UpdateFont -> updateFont(intent.fontId, intent.fontName)
            is SettingIntent.AddCustomFont -> addCustomFont(intent.fontPath)
            is SettingIntent.SetLanguage -> setLanguage(intent.language)
            is SettingIntent.NavigateBack -> navigateBack()
            is SettingIntent.ShowIntervalSheet -> _state.update { it.copy(showIntervalSheet = true) }
            is SettingIntent.HideIntervalSheet -> _state.update { it.copy(showIntervalSheet = false) }
            is SettingIntent.ShowKeepCountSheet -> _state.update { it.copy(showKeepCountSheet = true) }
            is SettingIntent.HideKeepCountSheet -> _state.update { it.copy(showKeepCountSheet = false) }
            is SettingIntent.ShowThemeModeSheet -> _state.update { it.copy(showThemeModeSheet = true) }
            is SettingIntent.HideThemeModeSheet -> _state.update { it.copy(showThemeModeSheet = false) }
            is SettingIntent.ShowThemePaletteSheet -> _state.update { it.copy(showThemePaletteSheet = true) }
            is SettingIntent.HideThemePaletteSheet -> _state.update { it.copy(showThemePaletteSheet = false) }
            is SettingIntent.ShowLineBreakSheet -> _state.update { it.copy(showLineBreakSheet = true) }
            is SettingIntent.HideLineBreakSheet -> _state.update { it.copy(showLineBreakSheet = false) }
            is SettingIntent.ShowColorSheet -> _state.update { it.copy(showColorSheet = true) }
            is SettingIntent.HideColorSheet -> _state.update { it.copy(showColorSheet = false) }
            is SettingIntent.ShowTextColorSheet -> _state.update { it.copy(showTextColorSheet = true) }
            is SettingIntent.HideTextColorSheet -> _state.update { it.copy(showTextColorSheet = false) }
            is SettingIntent.ShowCustomColorDialog -> _state.update { it.copy(showCustomColorDialog = true) }
            is SettingIntent.HideCustomColorDialog -> _state.update { it.copy(showCustomColorDialog = false) }
            is SettingIntent.ShowCustomTextColorDialog -> _state.update {
                it.copy(
                    showCustomTextColorDialog = true
                )
            }

            is SettingIntent.HideCustomTextColorDialog -> _state.update {
                it.copy(
                    showCustomTextColorDialog = false
                )
            }

            is SettingIntent.ShowFontSheet -> _state.update { it.copy(showFontSheet = true) }
            is SettingIntent.HideFontSheet -> _state.update { it.copy(showFontSheet = false) }
            is SettingIntent.ShowAddFontDialog -> _state.update { it.copy(showAddFontDialog = true) }
            is SettingIntent.HideAddFontDialog -> _state.update { it.copy(showAddFontDialog = false) }
        }
    }

    private fun loadSettings() {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    selectedInterval = DataStoreManager.getUpdateIntervalHours(context),
                    historyKeepCount = widgetPreferences.getHistoryKeepCount(),
                    themeMode = ThemeManager.config.value.mode,
                    themePalette = ThemeManager.config.value.palette,
                    selectedLineBreakMode = widgetPreferences.getLineBreakMode().value,
                    backgroundColor = widgetPreferences.getWidgetBackgroundColor(),
                    textColor = widgetPreferences.getWidgetTextColor(),
                    fontOptions = widgetPreferences.getAllOptions(),
                    selectedFontId = widgetPreferences.getSelectedFontId(),
                    selectedFontName = getFontDisplayName(
                        widgetPreferences.getSelectedFontId(),
                        widgetPreferences.getAllOptions()
                    )
                )
            }
        }
    }

    private fun updateInterval(hours: Float) {
        viewModelScope.launch {
            DataStoreManager.saveUpdateIntervalHours(context, hours)
            SentenceUpdateWorker.scheduleUpdate(context, hours)
            _state.update { it.copy(selectedInterval = hours, showIntervalSheet = false) }
        }
    }

    /**
     * 更新历史记录保留条数
     *
     * 立即按新上限清理一次已超出部分的历史记录。
     */
    private fun updateHistoryKeepCount(count: Int) {
        viewModelScope.launch {
            widgetPreferences.saveHistoryKeepCount(count)
            HistoryCleaner.clean(context, count)
            _state.update { it.copy(historyKeepCount = count, showKeepCountSheet = false) }
        }
    }

    /**
     * 切换亮暗模式
     *
     * 立即生效并持久化。
     */
    private fun updateThemeMode(mode: ThemeMode) {
        val config = ThemeManager.current.copy(mode = mode)
        ThemeManager.persist(context, config)
        _state.update { it.copy(themeMode = mode, showThemeModeSheet = false) }
    }

    /**
     * 切换配色主题
     *
     * 立即生效并持久化。
     */
    private fun updateThemePalette(palette: PaletteId) {
        val config = ThemeManager.current.copy(palette = palette)
        ThemeManager.persist(context, config)
        _state.update { it.copy(themePalette = palette, showThemePaletteSheet = false) }
    }

    private fun updateLineBreakMode(mode: Int) {
        viewModelScope.launch {
            val lineBreakMode = com.jizhi.core.model.LineBreakMode.fromValue(mode)
            widgetPreferences.saveLineBreakMode(lineBreakMode)
            _state.update { it.copy(selectedLineBreakMode = mode, showLineBreakSheet = false) }
        }
    }

    private fun updateBackgroundColor(color: Int, name: String) {
        viewModelScope.launch {
            widgetPreferences.saveWidgetBackgroundColor(color)
            _state.update {
                it.copy(
                    backgroundColor = color,
                    selectedColorName = name,
                    showColorSheet = false
                )
            }
            refreshWidget()
        }
    }

    private fun updateTextColor(color: Int, name: String) {
        viewModelScope.launch {
            widgetPreferences.saveWidgetTextColor(color)
            _state.update {
                it.copy(
                    textColor = color,
                    selectedTextColorName = name,
                    showTextColorSheet = false
                )
            }
            refreshWidget()
        }
    }

    private fun updateFont(fontId: String, fontName: String) {
        viewModelScope.launch {
            widgetPreferences.saveSelectedFontId(fontId)
            _state.update {
                it.copy(
                    selectedFontId = fontId,
                    selectedFontName = fontName,
                    showFontSheet = false
                )
            }
        }
    }

    private fun addCustomFont(fontPath: String) {
        viewModelScope.launch {
            widgetPreferences.addCustomFontPath(fontPath)
            _state.update { it.copy(showAddFontDialog = false) }
            loadSettings()
        }
    }

    private fun setLanguage(language: String) {
        viewModelScope.launch {
            com.jizhi.LocaleManager.setLanguage(context, language)
            _state.update { it.copy(showFontSheet = false) }
            // 语言变了必须重建 Activity，否则只有设置页换了文案
            _sideEffect.emit(SettingSideEffect.RecreateActivity)
        }
    }

    private fun navigateBack() {
        viewModelScope.launch {
            _sideEffect.emit(SettingSideEffect.NavigateBack)
        }
    }

    private fun refreshWidget() {
        viewModelScope.launch {
            val manager = GlanceAppWidgetManager(context)
            val glanceIds = manager.getGlanceIds(SentenceGlanceWidget::class.java)
            glanceIds.forEach { glanceId ->
                SentenceGlanceWidget().update(context, glanceId)
            }
        }
    }

    private fun getFontDisplayName(
        fontId: String,
        fontOptions: List<com.jizhi.core.model.FontOption>
    ): String {
        return fontOptions.find { it.id == fontId }?.name ?: "衬线体"
    }
}
