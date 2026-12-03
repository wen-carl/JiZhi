# JiZhi UI 层

**目录**: `app/src/main/java/com/jizhi/ui/`

## OVERVIEW

UI 层负责视图渲染与用户交互，采用 **MVI + Compose** 模式。单 Activity（`MainActivity`）+ Compose Navigation。

## 代码结构

```
ui/
├── navigation/    # NavGraph.kt, NavRoutes.kt, JiZhiNavHost.kt
├── main/          # MainActivity, MainScreen, MainViewModel
│                  # + MainState / MainIntent / MainSideEffect
├── history/       # HistoryScreen, HistoryViewModel
│                  # + HistoryState / HistoryIntent / HistorySideEffect
├── detail/        # DetailScreen, DetailViewModel
│                  # + DetailState / DetailIntent / DetailSideEffect
├── setting/       # SettingScreen, SettingViewModel
│                  # + SettingState / SettingIntent / SettingSideEffect
├── theme/         # Theme.kt, Color.kt, Type.kt, AppFont.kt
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
| 调整主题/颜色 | `theme/Theme.kt`, `theme/Color.kt` |
| 调整应用级字体 | `theme/AppFont.kt` |
| 修改路由 | `navigation/NavGraph.kt`, `navigation/NavRoutes.kt` |

## CONVENTIONS

### MVI 三件套
每个页面一组 `XxxState` / `XxxIntent` / `XxxSideEffect`：

- `State`：不可变数据类，含全部渲染所需字段
- `Intent`：sealed class，**所有**用户/系统动作走 `viewModel.processIntent(intent)`
- `SideEffect`：一次性事件（导航、Toast、重建 Activity）

### 状态管理
- ViewModel 用 `StateFlow` 暴露 State，用 `SharedFlow` 暴露 SideEffect
- Screen 用 `collectAsStateWithLifecycle()` 订阅
- **换行模式等设置项由 ViewModel 订阅 DataStore 后写进 State**，Composable 不直接碰数据层

### 单 Activity
- `MainActivity` 是唯一 Activity，`launchMode="singleTask"` 支持小组件冷启动
- 页面切换用 Compose Navigation，参数走路由（`detail/{sentenceId}`）
- 小组件进入用 `widgetLaunchToken`（**只增不减的计数**）——
  若用布尔量，复位会让 `LaunchedEffect` 重启导致重复加载

### 主题系统
- `Color.kt` 定义 Compose 颜色常量，Android 资源颜色在 `colors.xml`
- `Type.kt` 定义 TextStyle，使用 MaterialTheme 语义化
- 深色/浅色主题通过 `Theme.kt` 中的 colorScheme 控制
- 应用级字体经 `LocalAppFontFamily` 下发，**禁止**在 Text 上硬编码字体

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
