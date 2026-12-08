package com.jizhi.ui.setting

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jizhi.BuildConfig
import com.jizhi.LocaleManager
import com.jizhi.core.data.prefs.WidgetPreferences
import com.jizhi.core.data.repo.HistoryCleaner
import com.jizhi.core.model.PaletteId
import com.jizhi.core.model.ThemeMode
import com.jizhi.ui.about.VersionInfo
import com.jizhi.ui.theme.ThemeManager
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

@HiltViewModel
class SettingViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val widgetPreferences: WidgetPreferences,
    private val historyCleaner: HistoryCleaner
) : ViewModel() {

    private val _state = MutableStateFlow(
        SettingState.initial(
            versionName = VersionInfo.displayVersion(BuildConfig.VERSION_NAME)
        )
    )
    val state: StateFlow<SettingState> = _state.asStateFlow()

    private val _sideEffect = MutableSharedFlow<SettingSideEffect>()
    val sideEffect: SharedFlow<SettingSideEffect> = _sideEffect.asSharedFlow()

    init {
        loadSettings()
    }

    fun processIntent(intent: SettingIntent) {
        // 1. 纯状态迁移 —— 不碰 IO、不发副作用
        _state.update { reduce(it, intent) }

        // 2. 副作用
        when (intent) {
            is SettingIntent.LoadSettings -> loadSettings()
            is SettingIntent.UpdateInterval -> updateInterval(intent.hours)
            is SettingIntent.UpdateHistoryKeepCount -> updateHistoryKeepCount(intent.count)
            is SettingIntent.UpdateThemeMode -> updateThemeMode(intent.mode)
            is SettingIntent.UpdateThemePalette -> updateThemePalette(intent.palette)
            is SettingIntent.UpdateLineBreakMode -> updateLineBreakMode(intent.mode)
            is SettingIntent.UpdateBackgroundColor -> updateBackgroundColor(intent.color)

            is SettingIntent.UpdateTextColor -> updateTextColor(intent.color)
            is SettingIntent.UpdateFont -> updateFont(intent.fontId)
            is SettingIntent.AddCustomFont -> addCustomFont(intent.fontPath)
            is SettingIntent.SetLanguage -> setLanguage(intent.language)
            is SettingIntent.NavigateBack -> navigateBack()
            // 弹层开关只是状态迁移，没有副作用
            is SettingIntent.ShowIntervalSheet,
            is SettingIntent.HideIntervalSheet,
            is SettingIntent.ShowKeepCountSheet,
            is SettingIntent.HideKeepCountSheet,
            is SettingIntent.ShowThemePaletteSheet,
            is SettingIntent.HideThemePaletteSheet,
            is SettingIntent.ShowColorSheet,
            is SettingIntent.HideColorSheet,
            is SettingIntent.ShowTextColorSheet,
            is SettingIntent.HideTextColorSheet,
            is SettingIntent.ShowCustomColorDialog,
            is SettingIntent.HideCustomColorDialog,
            is SettingIntent.ShowCustomTextColorDialog,
            is SettingIntent.HideCustomTextColorDialog,
            is SettingIntent.ShowFontSheet,
            is SettingIntent.HideFontSheet,
            is SettingIntent.ShowAddFontDialog,
            is SettingIntent.HideAddFontDialog -> Unit
            // 内部意图只改状态，没有副作用
            is SettingIntent.SettingsLoaded,
            is SettingIntent.IntervalUpdated,
            is SettingIntent.KeepCountUpdated,
            is SettingIntent.ThemeModeUpdated,
            is SettingIntent.ThemePaletteUpdated,
            is SettingIntent.LineBreakModeUpdated,
            is SettingIntent.BackgroundColorUpdated,
            is SettingIntent.TextColorUpdated,
            is SettingIntent.FontUpdated,
            is SettingIntent.CustomFontAdded,
            is SettingIntent.LanguageChanged -> Unit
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
    internal fun reduce(state: SettingState, intent: SettingIntent): SettingState =
        when (intent) {
            // 用户意图：弹层开关
            is SettingIntent.ShowIntervalSheet -> state.copy(showIntervalSheet = true)
            is SettingIntent.HideIntervalSheet -> state.copy(showIntervalSheet = false)
            is SettingIntent.ShowKeepCountSheet -> state.copy(showKeepCountSheet = true)
            is SettingIntent.HideKeepCountSheet -> state.copy(showKeepCountSheet = false)
            is SettingIntent.ShowThemePaletteSheet -> state.copy(showThemePaletteSheet = true)
            is SettingIntent.HideThemePaletteSheet -> state.copy(showThemePaletteSheet = false)
            is SettingIntent.ShowColorSheet -> state.copy(showColorSheet = true)
            is SettingIntent.HideColorSheet -> state.copy(showColorSheet = false)
            is SettingIntent.ShowTextColorSheet -> state.copy(showTextColorSheet = true)
            is SettingIntent.HideTextColorSheet -> state.copy(showTextColorSheet = false)
            is SettingIntent.ShowCustomColorDialog -> state.copy(showCustomColorDialog = true)
            is SettingIntent.HideCustomColorDialog -> state.copy(showCustomColorDialog = false)
            is SettingIntent.ShowCustomTextColorDialog -> state.copy(showCustomTextColorDialog = true)
            is SettingIntent.HideCustomTextColorDialog -> state.copy(showCustomTextColorDialog = false)
            is SettingIntent.ShowFontSheet -> state.copy(showFontSheet = true)
            is SettingIntent.HideFontSheet -> state.copy(showFontSheet = false)
            is SettingIntent.ShowAddFontDialog -> state.copy(showAddFontDialog = true)
            is SettingIntent.HideAddFontDialog -> state.copy(showAddFontDialog = false)
            // 用户意图：这些改动都要先落盘，落盘成功之后才反映到状态上，
            // 所以用户意图本身不改状态，结果由内部意图带回
            is SettingIntent.LoadSettings -> state
            is SettingIntent.UpdateInterval -> state
            is SettingIntent.UpdateHistoryKeepCount -> state
            is SettingIntent.UpdateThemeMode -> state
            is SettingIntent.UpdateThemePalette -> state
            is SettingIntent.UpdateLineBreakMode -> state
            is SettingIntent.UpdateBackgroundColor -> state
            is SettingIntent.UpdateTextColor -> state
            is SettingIntent.UpdateFont -> state
            is SettingIntent.AddCustomFont -> state
            is SettingIntent.SetLanguage -> state
            is SettingIntent.NavigateBack -> state

            // 内部意图：副作用的结果回灌
            is SettingIntent.SettingsLoaded -> state.copy(
                selectedInterval = intent.selectedInterval,
                historyKeepCount = intent.historyKeepCount,
                themeMode = intent.themeMode,
                themePalette = intent.themePalette,
                selectedLineBreakMode = intent.selectedLineBreakMode,
                backgroundColor = intent.backgroundColor,
                textColor = intent.textColor,
                fontOptions = intent.fontOptions,
                selectedFontId = intent.selectedFontId,
                currentLanguage = intent.currentLanguage
            )
            is SettingIntent.IntervalUpdated -> state.copy(
                selectedInterval = intent.hours,
                showIntervalSheet = false
            )
            is SettingIntent.KeepCountUpdated -> state.copy(
                historyKeepCount = intent.count,
                showKeepCountSheet = false
            )
            is SettingIntent.ThemeModeUpdated -> state.copy(
                themeMode = intent.mode
            )
            is SettingIntent.ThemePaletteUpdated -> state.copy(
                themePalette = intent.palette,
                showThemePaletteSheet = false
            )
            is SettingIntent.LineBreakModeUpdated -> state.copy(
                selectedLineBreakMode = intent.mode
            )
            // showCustomColorDialog 也要关 —— 否则色值落盘、底层弹层收起，
            // 但对话框仍开着，用户得再点一次「取消」
            is SettingIntent.BackgroundColorUpdated -> state.copy(
                backgroundColor = intent.color,
                showColorSheet = false,
                showCustomColorDialog = false
            )
            // 文字色同理，但关的是 showCustomTextColorDialog —— 两个对话框
            // 是各自独立的 state 字段，复制粘贴时漏改会导致对话框不消失
            is SettingIntent.TextColorUpdated -> state.copy(
                textColor = intent.color,
                showTextColorSheet = false,
                showCustomTextColorDialog = false
            )
            is SettingIntent.FontUpdated -> state.copy(
                selectedFontId = intent.fontId,
                showFontSheet = false
            )
            is SettingIntent.CustomFontAdded -> state.copy(showAddFontDialog = false)
            is SettingIntent.LanguageChanged -> state.copy(currentLanguage = intent.language)
        }

    private fun loadSettings() {
        viewModelScope.launch {
            processIntent(
                SettingIntent.SettingsLoaded(
                    selectedInterval = widgetPreferences.getUpdateIntervalHours(),
                    historyKeepCount = widgetPreferences.getHistoryKeepCount(),
                    themeMode = ThemeManager.config.value.mode,
                    themePalette = ThemeManager.config.value.palette,
                    selectedLineBreakMode = widgetPreferences.getLineBreakMode().value,
                    backgroundColor = widgetPreferences.getWidgetBackgroundColor(),
                    textColor = widgetPreferences.getWidgetTextColor(),
                    fontOptions = widgetPreferences.getAllOptions(),
                    selectedFontId = widgetPreferences.getSelectedFontId(),
                    currentLanguage = LocaleManager.currentLanguage.value
                )
            )
        }
    }

    private fun updateInterval(hours: Float) {
        viewModelScope.launch {
            widgetPreferences.saveUpdateIntervalHours(hours)
            SentenceUpdateWorker.scheduleUpdate(context, hours)
            processIntent(SettingIntent.IntervalUpdated(hours))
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
            historyCleaner.clean(count)
            processIntent(SettingIntent.KeepCountUpdated(count))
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
        processIntent(SettingIntent.ThemeModeUpdated(mode))
    }

    /**
     * 切换配色主题
     *
     * 立即生效并持久化。
     */
    private fun updateThemePalette(palette: PaletteId) {
        val config = ThemeManager.current.copy(palette = palette)
        ThemeManager.persist(context, config)
        processIntent(SettingIntent.ThemePaletteUpdated(palette))
    }

    private fun updateLineBreakMode(mode: Int) {
        viewModelScope.launch {
            val lineBreakMode = com.jizhi.core.model.LineBreakMode.fromValue(mode)
            widgetPreferences.saveLineBreakMode(lineBreakMode)
            processIntent(SettingIntent.LineBreakModeUpdated(mode))
            // 换行模式是小组件渲染的一部分 —— 不刷新小组件的话，
            // 桌面上的诗要等到下次定时更新才会按新模式重排
            refreshWidget()
        }
    }

    private fun updateBackgroundColor(color: Int) {
        viewModelScope.launch {
            widgetPreferences.saveWidgetBackgroundColor(color)
            processIntent(SettingIntent.BackgroundColorUpdated(color))
            refreshWidget()
        }
    }

    private fun updateTextColor(color: Int) {
        viewModelScope.launch {
            widgetPreferences.saveWidgetTextColor(color)
            processIntent(SettingIntent.TextColorUpdated(color))
            refreshWidget()
        }
    }

    private fun updateFont(fontId: String) {
        viewModelScope.launch {
            widgetPreferences.saveSelectedFontId(fontId)
            processIntent(SettingIntent.FontUpdated(fontId))
            // 字体同样进小组件快照 —— 不刷新的话桌面上的旧字体要等下次定时更新
            refreshWidget()
        }
    }

    private fun addCustomFont(fontPath: String) {
        viewModelScope.launch {
            widgetPreferences.addCustomFontPath(fontPath)
            processIntent(SettingIntent.CustomFontAdded)
            loadSettings()
        }
    }

    private fun setLanguage(language: String) {
        viewModelScope.launch {
            LocaleManager.setLanguage(context, language)
            processIntent(SettingIntent.LanguageChanged(language))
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
}
