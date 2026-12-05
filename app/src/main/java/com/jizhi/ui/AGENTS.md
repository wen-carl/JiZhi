# JiZhi UI 层

**目录**: `app/src/main/java/com/jizhi/ui/`

## OVERVIEW

UI 层负责视图渲染与用户交互，采用 **MVI + Compose** 模式。单 Activity（`MainActivity`）+ Compose Navigation。

## 代码结构

```
ui/
├── navigation/    # NavGraph.kt, NavRoutes.kt
├── main/          # MainActivity, MainScreen, MainViewModel
│                  # + MainState / MainIntent / MainSideEffect / DefaultSentences
├── history/       # HistoryScreen, HistoryViewModel
│                  # + HistoryState / HistoryIntent / HistorySideEffect
├── detail/        # DetailScreen, DetailViewModel
│                  # + DetailState / DetailIntent / DetailSideEffect
├── setting/       # SettingScreen, SettingViewModel
│                  # + SettingState / SettingIntent / SettingSideEffect
├── customtheme/   # CustomThemeScreen, ColorPickerScreen
│                  # + CustomThemeState / CustomThemeIntent / CustomThemeViewModel
│                  # + ThemeSlot / ColorPickerComponents / TraditionalColorLabels / HexInput
├── theme/         # Theme.kt, ThemeConfig.kt, ThemeManager.kt, ThemeLabels.kt
│                  # + ColorSchemeMapper.kt, AppFont.kt, Type.kt
├── SentenceText.kt     # 标题/朝代/作者的本地化兜底（Compose 与非 Compose 两套）
└── ContextExtensions.kt   # Context.findActivity()
```

## WHERE TO LOOK

| 任务 | 文件 |
|------|------|
| 修改主界面布局/逻辑 | `main/MainScreen.kt`, `main/MainViewModel.kt` |
| 主界面入口与小组件联动 | `main/MainActivity.kt` |
| 修改历史记录列表 | `history/HistoryScreen.kt`, `history/HistoryViewModel.kt` |
| 修改诗词详情页 | `detail/DetailScreen.kt`, `detail/DetailViewModel.kt` |
| 修改设置页面 | `setting/SettingScreen.kt`, `setting/SettingViewModel.kt` |
| 修改自定义主题页 | `customtheme/CustomThemeScreen.kt`, `customtheme/CustomThemeViewModel.kt` |
| 修改取色器（色盘/HSV/RGB） | `customtheme/ColorPickerComponents.kt` |
| 调整主题与配色 | `theme/Theme.kt`, `theme/ThemeConfig.kt`, `theme/ThemeManager.kt` |
| 调整配色角色映射 | `theme/ColorSchemeMapper.kt` |
| 调整枚举显示名 | `theme/ThemeLabels.kt` |
| 调整应用级字体 | `theme/AppFont.kt` |
| 修改路由 | `navigation/NavGraph.kt`, `navigation/NavRoutes.kt` |
| 补本地化兜底文案 | `SentenceText.kt` |

## CONVENTIONS

### MVI 三件套
每个页面一组 `XxxState` / `XxxIntent` / `XxxSideEffect`：

- `State`：不可变数据类，含全部渲染所需字段
- `Intent`：sealed interface，**所有**用户/系统动作走 `viewModel.processIntent(intent)`
- `SideEffect`：一次性事件（导航、Toast、重建 Activity）

意图分两类：**用户意图**（界面派发）与**内部意图**（副作用结果回灌）。
全部状态迁移落在一个纯函数 `reduce(state, intent)` 里 —— 不读 IO、不发副作用、
不依赖协程调度，因此状态机可以脱离协程直接单测。

副作用在归约**之后**按意图类型分发：

```kotlin
fun processIntent(intent: MainIntent) {
    val before = _state.value          // 守卫必须基于归约之前的状态
    _state.update { reduce(it, intent) }
    when (intent) { /* 副作用 */ }
}
```

### 状态管理
- ViewModel 用 `StateFlow` 暴露 State，用 `SharedFlow` 暴露 SideEffect
- Screen 用 `collectAsStateWithLifecycle()` 订阅
- **换行模式等设置项由 ViewModel 订阅 DataStore 后写进 State**，Composable 不直接碰数据层

### 单 Activity
- `MainActivity` 是唯一 Activity，`launchMode="singleTask"` 支持小组件冷启动
- 页面切换用 Compose Navigation，参数走路由（`detail/{sentenceId}`、`color_picker/{slot}`）
- 路由参数一律经 `Uri.encode` / `Uri.decode` 处理，路由字符串只由 `NavRoutes` 产生
- `CustomThemeViewModel` 在 `JiZhiNavGraph` 顶层取 `hiltViewModel()`，
  作用域覆盖整个导航图 —— 否则选色页与槽位页会拿到不同实例，选中的颜色会丢
- 小组件进入用 `widgetLaunchToken`（**只增不减的计数**）——
  若用布尔量，复位会让 `LaunchedEffect` 重启导致重复加载

### 主题系统
- `ThemeConfig` = 亮暗模式 + 配色标识 + 四个自定义种子色
- 配色解析在 `Theme.kt` 的 `resolveColorScheme`：跟随壁纸（Android 12+）→ Material You；
  预设与自定义 → `TonalSchemeBuilder` 派生 → `ColorSchemeMapper` 组装
- `ThemeManager` 分 `persistedConfig`（已落盘）与 `_config`（当前生效，Compose 只订阅它）
- 应用级字体经 `LocalAppFontFamily` 下发，**禁止**在 Text 上硬编码字体
- 枚举显示名集中在 `ThemeLabels.kt`，用 `stringResource` 解析，**禁止**硬编码中文

## ANTI-PATTERNS

1. **禁止** Activity 中直接调用 API，使用 ViewModel + Repository
2. **禁止** Compose 中使用 rememberSaveable 存储业务数据，应存 Room
3. **禁止** Activity 持有 ViewModel 引用后自行销毁，应由系统管理
4. **禁止** 硬编码颜色值，应使用 Theme 定义的语义化颜色
5. **禁止** UI 层处理数据转换逻辑，应在 Repository 或 Formatter 中完成
6. **禁止** Activity 之间通过全局单例共享状态（用 Intent 传参）
7. **禁止** 在 Composable 里手动 `WidgetPreferences(context)` / `WidgetCache(context)`
   —— 应经 ViewModel 注入（AGENTS.md 架构规则 1）
8. **禁止** 在 Text 上硬编码 `FontFamily`，用 `LocalAppFontFamily.current`
9. **禁止** 把 `state` 复制到 Composable 的局部状态，读写一律走 State
10. **禁止** 让 Room 实体或网络 DTO 进入 UI 层，上层只认 `Sentence`
11. **禁止** 在 Composable 里写面向用户的文案，一律走 `stringResource`
12. **禁止** 绕过 `reduce` 直接改 State —— 状态迁移必须留在纯函数里
