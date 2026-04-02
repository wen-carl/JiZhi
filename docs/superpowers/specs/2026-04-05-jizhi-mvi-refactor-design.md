# JiZhi 项目重构设计方案

**日期**: 2026-04-05
**项目**: JiZhi (今日诗词)
**目标**: MVVM → MVI + Compose Navigation + Glance Widget

## 1. 背景与目标

### 1.1 现状
- **UI 框架**: Jetpack Compose ✅
- **架构模式**: MVVM (ViewModel 直接暴露方法给 UI)
- **导航方式**: 多 Activity (MainActivity, HistoryActivity, DetailActivity, SettingActivity)
- **小组件**: RemoteViews + XML 布局

### 1.2 目标
- 迁移到 **MVI (Model-View-Intent)** 架构模式
- 使用 **Compose Navigation** 整合为单 Activity
- 小组件迁移到 **Jetpack Glance**
- 保持现有功能与用户体验

---

## 2. 架构设计

### 2.1 整体架构

```
┌─────────────────────────────────────────────────────────┐
│                      UI Layer                           │
│  ┌─────────────────────────────────────────────────┐  │
│  │              Jetpack Compose                     │  │
│  │  ┌─────────┐ ┌─────────┐ ┌─────────┐          │  │
│  │  │  Main   │→│ History │→│ Detail  │→│ Setting │  │
│  │  │ Screen  │ │ Screen  │ │ Screen  │ │ Screen  │  │
│  │  └─────────┘ └─────────┘ └─────────┘ └─────────┘  │  │
│  │                     │                              │  │
│  │              NavHost + NavGraph                    │  │
│  └─────────────────────────────────────────────────┘  │
│                         │                              │
│  ┌─────────────────────────────────────────────────┐  │
│  │                    MVI Layer                      │  │
│  │  Screen (View) ←→ Intent ←→ ViewModel            │  │
│  │                         ↓                         │  │
│  │                   SideEffect                      │  │
│  └─────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────┘
                          │
                          ▼
┌─────────────────────────────────────────────────────────┐
│                    Domain/Data Layer                      │
│  Repository → Room Database + Retrofit API              │
└─────────────────────────────────────────────────────────┘
```

### 2.2 MVI 模式说明

**Intent (用户意图)**: 用户动作的抽象表示
**State (UI 状态)**: 界面数据的单一来源
**SideEffect (副作用)**: 一次性操作（导航、Toast 等）

```kotlin
// 示例：MainScreen MVI
sealed class MainIntent {
    data object LoadTodaySentence : MainIntent()
    data object ToggleFavorite : MainIntent()
    data object Refresh : MainIntent()
    data object NavigateToHistory : MainIntent()
    data object NavigateToSettings : MainIntent()
    data class NavigateToDetail(val sentenceId: String) : MainIntent()
}

data class MainState(
    val isLoading: Boolean = true,
    val sentence: SentenceEntity? = null,
    val error: String? = null,
    val isRefreshing: Boolean = false,
    val isFavorite: Boolean = false
)

sealed class MainSideEffect {
    data class NavigateToDetail(val sentenceId: String) : MainSideEffect()
    data object NavigateToHistory : MainSideEffect()
    data object NavigateToSettings : MainSideEffect()
    data class ShowToast(val message: String) : MainSideEffect()
}
```

---

## 3. 文件结构

```
com.jizhi/
├── ui/
│   ├── navigation/
│   │   ├── NavGraph.kt           # 导航图定义
│   │   ├── NavRoutes.kt          # 路由常量
│   │   └── JiZhiNavHost.kt       # NavHost 入口
│   ├── main/
│   │   ├── MainScreen.kt         # Compose Screen
│   │   ├── MainViewModel.kt      # MVI ViewModel
│   │   ├── MainState.kt          # UI State
│   │   ├── MainIntent.kt         # User Intent
│   │   └── MainSideEffect.kt     # Side Effects
│   ├── history/
│   │   ├── HistoryScreen.kt
│   │   ├── HistoryViewModel.kt
│   │   ├── HistoryState.kt
│   │   ├── HistoryIntent.kt
│   │   └── HistorySideEffect.kt
│   ├── detail/
│   │   ├── DetailScreen.kt
│   │   ├── DetailViewModel.kt
│   │   ├── DetailState.kt
│   │   ├── DetailIntent.kt
│   │   └── DetailSideEffect.kt
│   ├── setting/
│   │   ├── SettingScreen.kt
│   │   ├── SettingViewModel.kt
│   │   ├── SettingState.kt
│   │   ├── SettingIntent.kt
│   │   └── SettingSideEffect.kt
│   └── theme/
│       ├── Theme.kt
│       ├── Color.kt
│       └── Type.kt
├── widget/
│   ├── SentenceWidget.kt         # Glance AppWidget
│   ├── SentenceWidgetState.kt     # Widget State Definition
│   └── SentenceWidgetAction.kt    # Widget Action Handler
├── di/
├── data/
└── repository/
```

---

## 4. 导航设计

### 4.1 路由定义

```kotlin
object NavRoutes {
    const val MAIN = "main"
    const val HISTORY = "history"
    const val DETAIL = "detail"
    const val SETTING = "setting"
    
    // 带参数的路由
    fun detailRoute(sentenceId: String) = "$DETAIL/$sentenceId"
}
```

### 4.2 导航图

- **Main** → History (push)
- **Main** → Detail (push with sentenceId)
- **Main** → Settings (push)
- **History** → Detail (push with sentenceId)
- **Detail** → 无 (pop back)
- **Settings** → 无 (pop back)

### 4.3 导航实现

```kotlin
@Composable
fun JiZhiNavHost(
    startDestination: String = NavRoutes.MAIN
) {
    val navController = rememberNavController()
    
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(NavRoutes.MAIN) {
            MainScreen(
                onNavigateToHistory = {
                    navController.navigate(NavRoutes.HISTORY)
                },
                onNavigateToSettings = {
                    navController.navigate(NavRoutes.SETTING)
                },
                onNavigateToDetail = { sentenceId ->
                    navController.navigate(NavRoutes.detailRoute(sentenceId))
                }
            )
        }
        
        composable(NavRoutes.HISTORY) {
            HistoryScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToDetail = { sentenceId ->
                    navController.navigate(NavRoutes.detailRoute(sentenceId))
                }
            )
        }
        
        composable(
            route = "${NavRoutes.DETAIL}/{sentenceId}",
            arguments = listOf(
                navArgument("sentenceId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val sentenceId = backStackEntry.arguments?.getString("sentenceId") ?: ""
            DetailScreen(
                sentenceId = sentenceId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        
        composable(NavRoutes.SETTING) {
            SettingScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
```

---

## 5. 小组件设计 (Glance)

### 5.1 Glance 优势

- 使用 Compose API 构建小组件
- 可复用 MVI State 概念
- 更简洁的代码

### 5.2 实现结构

```kotlin
class SentenceWidget : GlanceAppWidget() {
    
    override val stateDefinition = SentenceWidgetStateDefinition
    
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // 从 DataStore 加载状态
        val prefs = context.dataStore.data.map { /* load state */ }
        
        provideContent {
            GlanceTheme {
                SentenceWidgetContent(state = /* state */)
            }
        }
    }
}

@Composable
private fun SentenceWidgetContent(state: SentenceWidgetState) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(state.backgroundColor)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = state.content,
                style = TextStyle(
                    color = state.textColor,
                    fontSize = 18.sp
                )
            )
            Text(
                text = "${state.dynasty} · ${state.author}",
                style = TextStyle(
                    color = state.textColor.copy(alpha = 0.7f),
                    fontSize = 12.sp
                )
            )
        }
    }
}
```

---

## 6. 迁移步骤

### 阶段 1: 导航框架
- [ ] 创建 `NavRoutes.kt`
- [ ] 创建 `NavGraph.kt`
- [ ] 创建 `JiZhiNavHost.kt`
- [ ] 修改 `JiZhiApplication.kt` 启动单 Activity

### 阶段 2: Main 页面
- [ ] 创建 `MainIntent.kt`
- [ ] 创建 `MainState.kt`
- [ ] 创建 `MainSideEffect.kt`
- [ ] 重构 `MainViewModel.kt` 为 MVI
- [ ] 重构 `MainScreen.kt` 使用 Intent 处理用户动作

### 阶段 3: History 页面
- [ ] 创建 `HistoryIntent.kt`
- [ ] 创建 `HistoryState.kt`
- [ ] 创建 `HistorySideEffect.kt`
- [ ] 重构 `HistoryViewModel.kt` 为 MVI
- [ ] 重构 `HistoryScreen.kt`

### 阶段 4: Detail 页面
- [ ] 创建 `DetailIntent.kt`
- [ ] 创建 `DetailState.kt`
- [ ] 创建 `DetailSideEffect.kt`
- [ ] 重构 `DetailViewModel.kt` 为 MVI
- [ ] 重构 `DetailScreen.kt`

### 阶段 5: Setting 页面
- [ ] 创建 `SettingIntent.kt`
- [ ] 创建 `SettingState.kt`
- [ ] 创建 `SettingSideEffect.kt`
- [ ] 重构 `SettingViewModel.kt` 为 MVI
- [ ] 重构 `SettingScreen.kt`

### 阶段 6: 小组件迁移
- [ ] 创建 Glance Widget 类
- [ ] 创建 `SentenceWidgetState.kt`
- [ ] 创建 `SentenceWidgetAction.kt`
- [ ] 实现小组件 UI
- [ ] 配置 Glance AppWidgetInfo
- [ ] 迁移 WorkManager 更新逻辑

### 阶段 7: 整合与测试
- [ ] 删除旧的 Activity 文件
- [ ] 更新 AndroidManifest.xml
- [ ] 运行 assembleDebug 验证
- [ ] 功能测试

---

## 7. 关键技术点

### 7.1 StateFlow vs SharedFlow
- **StateFlow**: 用于 `State`，确保每次都有最新值
- **SharedFlow**: 用于 `SideEffect`，一次性事件

### 7.2 ViewModel 中的 Intent 处理
```kotlin
fun processIntent(intent: MainIntent) {
    when (intent) {
        is MainIntent.LoadTodaySentence -> loadSentence()
        is MainIntent.ToggleFavorite -> toggleFavorite()
        // ...
    }
}
```

### 7.3 SideEffect 收集
```kotlin
@Composable
fun MainScreen(viewModel: MainViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    
    LaunchedEffect(Unit) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is MainSideEffect.NavigateToDetail -> { /* ... */ }
                is MainSideEffect.ShowToast -> { /* ... */ }
            }
        }
    }
    
    // UI ...
}
```

### 7.4 Glance State 定义
```kotlin
object SentenceWidgetStateDefinition : GlanceStateDefinition<SentenceWidgetState> {
    override suspend fun getDataStore(context: Context): DataStore<Preferences> {
        return context.dataStore
    }
}
```

---

## 8. 风险与注意事项

### 8.1 风险
1. **Activity 移除**: 现有一些 Context 依赖需要迁移
2. **Widget 状态同步**: Glance 与主应用状态需要正确同步
3. **WorkManager**: 小组件更新逻辑需要适配 Glance

### 8.2 注意事项
- 保持现有 Repository、Database、Network 层不变
- 仅修改 UI 层架构
- 小组件保持数据层复用
- 测试时注意边界情况（无网络、无数据等）

---

## 9. 成功标准

1. 所有页面使用 MVI 模式
2. 单一 Activity + Compose Navigation
3. 小组件使用 Glance 实现
4. 保持现有功能完整
5. `./gradlew assembleDebug` 构建成功
