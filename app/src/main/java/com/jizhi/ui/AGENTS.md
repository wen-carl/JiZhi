# JiZhi UI 层

**目录**: `app/src/main/java/com/jizhi/ui/`

## OVERVIEW

UI 层负责视图渲染与用户交互，采用 **MVI + Compose** 模式。单 Activity（`MainActivity`）+ Compose Navigation。

## 代码结构

```
ui/
├── components/    # AppCard, SectionHeader, GroupDivider, SettingRow
│                  # + SelectionSheet
├── navigation/    # NavGraph.kt, NavRoutes.kt
├── main/          # MainActivity, MainScreen, MainViewModel
│                  # + MainState / MainIntent / MainSideEffect / DefaultSentences
├── history/       # HistoryScreen, HistoryViewModel
│                  # + HistoryState / HistoryIntent / HistorySideEffect
├── detail/        # DetailScreen, DetailViewModel
│                  # + DetailState / DetailIntent / DetailSideEffect
├── setting/       # SettingScreen, SettingContent, SettingViewModel
│                  # + SettingSheets, SettingState / SettingIntent / SettingSideEffect
├── about/         # AboutScreen, AboutContent, AboutViewModel
│                  # + AboutState / AboutIntent / AboutSideEffect
│                  # + ExternalUrl.kt（下载链接白名单）, VersionInfo.kt
├── customtheme/   # CustomThemeScreen, ColorPickerScreen
│                  # + CustomThemeState / CustomThemeIntent / CustomThemeViewModel
│                  # + ThemeSlot / ColorPickerComponents / TraditionalColorLabels
│                  # + MaterialColorLabels / HexInput
├── theme/         # Theme.kt, ThemeConfig.kt, ThemeManager.kt, ThemeLabels.kt
│                  # + ColorSchemeMapper.kt, AppFont.kt, Type.kt
│                  # + Spacing.kt, AppShapes.kt
│                  # + Motion.kt（动效令牌：时长与曲线的唯一来源）
├── text/PoemText.kt   # 诗词排版：按真实测量宽度断行
├── HeroScope.kt       # hero 共享元素的作用域（共享元素 + 转场作用域）
├── SentenceHandoff.kt # 页面间交接用的诗句暂存
├── SentenceText.kt    # 标题/朝代/作者的本地化兜底（Compose 与非 Compose 两套）
└── ContextExtensions.kt   # Context.findActivity()
```

## WHERE TO LOOK

| 任务 | 文件 |
|------|------|
| 修改主界面布局/逻辑 | `main/MainScreen.kt`, `main/MainViewModel.kt` |
| 主界面入口与小组件联动 | `main/MainActivity.kt` |
| 修改历史记录列表 | `history/HistoryScreen.kt`, `history/HistoryViewModel.kt` |
| 修改诗词详情页 | `detail/DetailScreen.kt`, `detail/DetailViewModel.kt` |
| 修改设置页面 | `setting/SettingScreen.kt`, `setting/SettingContent.kt`, `setting/SettingSheets.kt` |
| 修改关于页面 | `about/AboutScreen.kt`, `about/AboutContent.kt`, `about/AboutViewModel.kt` |
| 修改自定义主题页 | `customtheme/CustomThemeScreen.kt`, `customtheme/CustomThemeViewModel.kt` |
| 调整通用组件 | `components/AppCard.kt`, `components/SettingRow.kt` |
| 修改取色器（色盘/HSV/RGB） | `customtheme/ColorPickerComponents.kt` |
| 调整主题与配色 | `theme/Theme.kt`, `theme/ThemeConfig.kt`, `theme/ThemeManager.kt` |
| 调整配色角色映射 | `theme/ColorSchemeMapper.kt` |
| 调整枚举显示名 | `theme/ThemeLabels.kt` |
| 调整应用级字体 | `theme/AppFont.kt` |
| 调整动效时长与曲线 | `theme/Motion.kt` |
| 改诗句卡片飞进详情页的 hero | `HeroScope.kt`, `main/MainScreen.kt`, `detail/DetailScreen.kt` |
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
- 首页诗词在 `MainViewModel` 初始化时加载，**进程内只跑一次**；
  加载**不得**挂在 Screen 的 `LaunchedEffect` 上 —— 组合会随导航销毁重建，
  从详情页或设置页返回时 effect 重跑，诗词会被换掉、页面还会闪一下 loading

### 界面不直读 BuildConfig
- 版本号、构建日期这类**构建期常量**由 ViewModel 注入 state，界面只读 state
  （`SettingState.versionName` / `AboutState.versionName`），
  **禁止**在 Composable 里读 `BuildConfig`
- 原因：版本号由构建时从 git tag 推导，每发一版就变。
  界面直读的话，视觉回归基线里会烙进当次构建的版本号，每发一版必红一次

### 主题系统
- `ThemeConfig` = 亮暗模式 + 配色标识 + 四个自定义种子色
- 配色解析在 `Theme.kt` 的 `resolveColorScheme`：跟随壁纸（Android 12+）→ Material You；
  预设与自定义 → `TonalSchemeBuilder` 派生 → `ColorSchemeMapper` 组装
- `ThemeManager` 分 `persistedConfig`（已落盘）与 `_config`（当前生效，Compose 只订阅它）
- 应用级字体经 `LocalAppFontFamily` 下发，**禁止**在 Text 上硬编码字体
- 枚举显示名集中在 `ThemeLabels.kt`，用 `stringResource` 解析，**禁止**硬编码中文

### 动效
- 时长与曲线一律取自 `theme/Motion.kt`，**禁止**在页面里内联参数 ——
  三个动效要走在同一条时间轴上，参数分散写必然漂移
- 顶栏这类「占位高度会变」的容器**不要占 Scaffold 的 `topBar` 槽位** ——
  槽位高度就是 `AnimatedVisibility` 的布局高度，而它在退出动画期间不缩、
  动画结束那帧才瞬间归零（见 `androidx.compose.animation` 的 `AnimatedVisibility.kt`），
  内容区会被骤然拔高，顶着卡片一起跳
- 顶栏会收起的页面要显式摘掉 Scaffold 的顶部 inset ——
  顶栏 slot 为空时 Scaffold 会把状态栏 inset 顶给内容区，
  而全屏时状态栏已经隐藏，那块 inset 仍把内容区顶下去约 140px，卡片会偏离屏幕中心
- 诗句内容切换的 key 只收影响渲染的字段（`PoemCardContent`）——
  拿整个 `Sentence` 当 key 的话，点一次收藏就会把整首诗重播一遍
- **位置要由单一来源决定**：卡片锚在整屏正中，不放进「卡片 + 按钮组」这种
  会随兄弟节点高度变化的居中组里。`AnimatedVisibility` 在退出动画期间
  布局高度不缩、动画结束那帧才瞬间归零（见 `androidx.compose.animation` 的
  `AnimatedVisibility.kt`），
  凡是跟着它高度走的东西都会在那一帧被甩一下
- 顶栏会收起的页面，顶栏别占 Scaffold 的 `topBar` 槽位 —— 槽位高度就是
  `AnimatedVisibility` 的布局高度，收起时内容区会被骤然拔高。
  改成内容区浮层，收起只影响它自己
- 共享元素的落点必须在过渡开始时就存在 ——
  详情页的数据来自 Room 查询，要靠 `SentenceHandoff` 把诗提前交接过去
- 共享元素的 key 必须带上**来源**（`HeroSource`）——
  共享元素只按 key 配对，不管两个元素来自哪个页面；
  历史列表里必然有当前诗，两边 key 相同的话，
  打开历史时首页那张卡片会跟历史里的同诗条目配成一对，卡片莫名飞进列表

### 通用组件（`ui/components/`）
设置页、关于页、自定义主题页共用同一套视觉构件。新增设置项时优先复用，
不要各页各写一套 —— 同一类东西在不同页长得不一样，是最刺眼的失分。

- `AppCard` —— 分组卡片容器：20dp 圆角（`AppShapes.card`）、`surfaceContainerHigh` 底、
  1dp `outlineVariant` 描边、无阴影。只有设置页/关于页/自定义主题页用它，
  首页、详情页、历史页各有自己的卡片。
- `SectionHeader` —— 组标题，渲染在卡片**外面**（标题与卡片是两个独立 item，各自可回收）
- `GroupDivider` —— 组内行间分隔线，左右各缩进 16dp（相对卡片内缘通栏，
  从图标之前开始；它不与文字左缘对齐）
- `SettingRow` —— 设置行：24dp 单色 leading 图标 + 标题 + 说明 + 右侧当前值/尾部控件
  - 标题与说明同处一个 Column，左边缘天然对齐；图标与标题首行对齐
  - 当前值与尾部控件和「标题+说明」**同一级别**：始终相对这一整组文字垂直居中，
    不绑在标题那一行的基线上 —— 标题折行或有没有说明都不跑偏
  - 没有说明、也没有内联控件时，标题在行内垂直居中
  - 当前值与尾部控件**只用一个**：`value` 放纯文本当前值，`trailing` 放控件
  - `control` 非空时控件渲染在标题下方，用于内联的分段按钮与单选列表
  - `enabled = false` 时整行变淡 —— 禁用必须有视觉表现
- `SelectionSheet` —— 单选型 BottomSheet 内容：真 `RadioButton` + `selectableGroup()` 语义
  - 内容**必须自带滚动**：`ModalBottomSheet` 的内容容器不滚动，选项一多底部就点不到
  - 要色块、样张这类自定义行的弹层另写内容组合，别硬套这个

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
13. **禁止** 在任何 git 操作里添加 AI 署名 —— 提交信息、PR 描述、Issue/PR 评论中
    都不得出现 `Co-Authored-By: ...` / `Generated with [Claude Code]` 之类的
    共同作者标记或工具生成标记，提交信息只描述改动本身
