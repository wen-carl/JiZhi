# JiZhi 今日诗词 — 架构与设计

## 应用介绍

**JiZhi（今日诗词）** 是一款展示每日推荐诗词的 Android 应用。它通过今日诗词 API 获取数据，
用 Room 落地历史，用 Material HCT 算法从四个种子色派生整套配色，并用 Glance 在桌面常驻一句诗。

### 核心能力

| 能力 | 说明 | 实现位置 |
|------|------|----------|
| 每日推荐 | 拉取今日诗句并落库 | `core/data/repo/DefaultSentenceRepository.kt` |
| 换一句 | 从本地历史随机取一条（排除当前句） | `core/data/db/SentenceDao.kt` |
| 刷新 | 重新请求服务端今日推荐 | `app/ui/main/MainViewModel.kt` |
| 历史记录 | Room 存储、按保留条数裁剪、收藏永不被裁 | `core/data/repo/HistoryCleaner.kt` |
| 诗词详情 | 完整诗词、翻译、作者、朝代、推荐理由 | `app/ui/detail/` |
| 词牌判定 | 三级规则识别诗/词 | `core/model/PoemTypeDetector.kt` |
| 短句高亮 | 只高亮今日短句那几个字 | `core/model/Highlighter.kt` + `TextHighlighter.kt` |
| 主题配色 | 亮暗模式 + 跟随壁纸 + 六套传统色 + 自定义四槽位 | `app/ui/theme/` + `core/data/theme/TonalSchemeBuilder.kt` |
| 取色器 | 色盘 / HSV 取色器 / RGB 编辑器 / 十六进制输入 | `app/ui/customtheme/` |
| 桌面小组件 | Glance 渲染、点击进入 App | `app/widget/glance/SentenceGlanceWidget.kt` |
| 定时更新 | WorkManager 周期任务，离线回落本地历史 | `app/worker/SentenceUpdateWorker.kt` |
| 字体配置 | 4 种系统字族 + 自定义 ttf（仅 App 内） | `app/ui/theme/AppFont.kt` |
| 多语言 | 中文 / 英文 / 跟随系统 | `app/LocaleManager.kt` |
| 关于页与检查更新 | 查 GitHub Releases，比版本号，给 APK 直链 | `app/ui/about/` + `core/data/remote/GitHubReleaseApiService.kt` |

---

## 分层架构

```
┌──────────────────────────────────────────────────────────────────────┐
│  app  (Android Application)                                          │
│                                                                      │
│  ui/main  ui/detail  ui/history  ui/setting  ui/customtheme ui/about  │
│      └── MVI: State / Intent / SideEffect / ViewModel / Screen       │
│  ui/navigation      单 Activity + Compose Navigation                │
│  ui/components      AppCard / SectionHeader / GroupDivider /         │
│                     SettingRow / SelectionSheet（设置页等共用）        │
│  ui/text            诗词排版（按真实测量宽度断行）                     │
│  ui/theme           ThemeManager / ThemeConfig / ColorSchemeMapper   │
│                     + Spacing / AppShapes 令牌                        │
│  widget/glance      Glance 桌面小组件                                 │
│  worker             WorkManager 定时更新                              │
└──────────────────────────────┬───────────────────────────────────────┘
                               │ 只向下依赖
┌──────────────────────────────┴───────────────────────────────────────┐
│  core:data  (Android Library)                                        │
│                                                                      │
│  repo      SentenceRepository（接口）+ DefaultSentenceRepository      │
│  db        Room：实体 / DAO / 转换器 / v1→v2 迁移 / 领域映射         │
│  prefs     DataStore：token / 当前诗指针 / 用户设置（接口 + 实现）    │
│  remote    Retrofit API + kotlinx.serialization DTO                  │
│  theme     TonalSchemeBuilder —— HCT 派生配色                        │
│  di        Hilt 模块 + @IoDispatcher 限定符                           │
└──────────────────────────────┬───────────────────────────────────────┘
                               │
┌──────────────────────────────┴───────────────────────────────────────┐
│  core:model  (纯 Kotlin/JVM，零 Android 依赖)                        │
│                                                                      │
│  Sentence（领域模型） PoemType PoemTypeDetector LineBreakMode        │
│  LineFormatter Highlighter TextHighlighter ColorParser              │
│  ColorPalette PaletteId PresetPalettes ThemeSeeds ThemeMode          │
│  ColorRole Contrast WidgetOptions FontId                             │
│  CiTitlesLoader + resources/ci_titles.json                           │
└──────────────────────────────────────────────────────────────────────┘
```

另有 `:baselineprofile` 模块（macrobenchmark，采集 Baseline Profile，需真机运行）
与 `site/` 介绍站（纯静态，无构建步骤）—— 两者都不参与 App 的编译产物。

**依赖方向单向：`app → core:data → core:model`。** 下层不感知上层，反向依赖一律禁止。

### 三层各自的边界

- **core:model** —— 只有纯逻辑。不含 Context、View、DataStore，不做 I/O。
  领域模型 `Sentence` 定义在这一层：它是**存储无关**的抽象，
  UI 层只认 `Sentence`，不认识 Room 的 `SentenceEntity`，也不认识网络 DTO。
- **core:data** —— 所有存储细节都止步于此。实体与 DTO 在这一层完成双向映射
  （`SentenceMappers.kt`、`SentenceResponse.toDomain()`），
  映射是纯字段搬运，不做任何语义变化。
- **app** —— 渲染与交互。不持有数据层细节，不直接调用 API。

---

## MVI + 纯归约状态机

六个页面（主屏 / 详情 / 历史 / 设置 / 自定义主题 / 关于）各有一组 MVI 三件套：

```
XxxState       不可变数据类，含全部渲染所需字段
XxxIntent      sealed interface，所有用户动作与副作用结果都走它
XxxSideEffect  一次性事件（导航、Toast、重建 Activity）
```

`Intent` 刻意分成两类：

- **用户意图** —— 由界面派发（加载、收藏、换一句、刷新、导航、开关弹层）。
- **内部意图** —— 副作用的结果回灌（`LoadSucceeded` / `FavoriteUpdated` / `SettingsLoaded` …）。

内部意图的存在是为了让**全部状态迁移落在一个纯函数里**：

```kotlin
// MainViewModel.kt
internal fun reduce(state: MainState, intent: MainIntent): MainState = when (intent) { ... }
```

`reduce` 不读 IO、不发副作用、不依赖协程调度 —— 同样的 `(state, intent)` 永远得到同样的新状态。
副作用由 `processIntent` 在归约之后按意图类型分发：

```kotlin
fun processIntent(intent: MainIntent) {
    val before = _state.value          // 守卫必须基于归约之前的状态
    _state.update { reduce(it, intent) }
    when (intent) { /* 副作用 */ }
}
```

> 「刷新 / 换一句」的去重守卫必须读**归约前**的状态：归约本身会打开「进行中」标记，
> 之后再判断就分不清是「刚刚点的」还是「早就在跑的」。

因为状态机不依赖协程与 IO，它可以脱离 Android 运行时直接单测 ——
`MainViewModel` / `DetailViewModel` / `HistoryViewModel` / `SettingViewModel` /
`CustomThemeViewModel` / `AboutViewModel`
六个 ViewModel 的每一条迁移都有用例覆盖。

---

## 依赖注入

全部依赖由 Hilt 提供（`SingletonComponent`）：

| 模块 | 提供 |
|------|------|
| `DatabaseModule` | `JiZhiDatabase`（单例，与 Widget 手动获取同一实例）、`SentenceDao` |
| `NetworkModule` | `OkHttpClient`、`Retrofit`（今日诗词）、`@GitHubRetrofit`（GitHub Releases）、`JinrishiciApiService`、`GitHubReleaseApiService` |
| `PreferencesModule` | `WidgetPreferences` 接口 → `DefaultWidgetPreferences` 实现 |
| `RepositoryModule` | `SentenceRepository` → `DefaultSentenceRepository` |
| `DispatchersModule` | `@IoDispatcher CoroutineDispatcher` |

### 为什么把 `Dispatchers.IO` 也做成依赖

硬编码 `Dispatchers.IO` 时，依赖 IO 的单元测试无法控制时序 ——
测试要么真的跑在 IO 线程上（不确定、可能挂起），要么只能绕开被测逻辑。
注入之后，测试用 `StandardTestDispatcher` 替换 IO 调度器，整条调用链同步可测。

### 为什么 `WidgetPreferences` 是接口

原本它是个具体类，直接持有 DataStore。后果有两个：

1. **单元测试无法替换它** —— ViewModel 一旦依赖它，就等于依赖真实的 DataStore
   （全局单例、跑在真实 IO 上、还持有文件锁），测试时好时坏。
2. **依赖方向被绑死** —— 上层要换存储方案（DataStore → Proto / 文件 / 内存），
   就得改所有 ViewModel 的构造签名。

抽成接口后实现是 `DefaultWidgetPreferences`（DataStore 版），
测试换成 `app/src/sharedTest/.../FakeWidgetPreferences.kt`（内存版），彻底不碰真实 IO。

### 例外：Glance 小组件

`SentenceGlanceWidget` 由系统实例化，拿不到 Hilt 注入。因此它直接
`DefaultWidgetPreferences(context)` / `JiZhiDatabase.getInstance(context)`。
为保证与 Hilt 注入的是同一份数据，这两处都取**全局单例**。

小组件渲染的诗**从 Room 取**（按当前诗指针查库），不另存一份副本 ——
所以它与 App 内看到的一定是同一首，收藏状态也不会走偏。

---

## 数据流

### 「当前诗」：小组件与首页的唯一共同点

「当前诗」= 小组件与首页正在展示的那一句。

- **指针**（id）存在 `jizhi_widget_prefs` 里，只有一个 id，没有内容副本
- **内容与收藏状态**一律在 Room 的 `sentences` 表里
- 小组件渲染时按 id 查库；首页读同一指针，再查同一行

写入指针的三个地方：定时任务拉取后、App 内「刷新」后、历史页「设为小组件」后。

**当前诗不从历史里豁免出去** —— 清空历史与历史裁剪都会留下它：

- 清空历史 = 清掉「看过的其他诗」，当前这首留下
- 裁剪按 `createdAt` 排，而当前诗的 `createdAt` 可能是旧的
  （重复拉到同一首时会保留原值），所以要单独排除

否则小组件会退回内置默认句，首页也会与小组件对不上。

### 主屏加载

加载由 `MainViewModel` 在**初始化时**发起，进程内只跑一次。

```
MainViewModel.init
   ├─ ① 当前诗（指针指向的那条）→ 命中则用，订阅 Room 流回填收藏态
   ├─ ② 未命中 → 请求 /sentence → 落库 → 更新当前诗指针 → 刷新小组件
   │            └─ 失败 → ③
   └─ ③ 回落本地历史随机一条 → 仍无 → LoadFailed
```

① 保证首页与小组件显示同一首；③ 保证离线时也有内容可看，而不是整屏错误。

加载**不挂在 Screen 的 `LaunchedEffect` 上** —— 组合会随导航销毁重建，
从详情页或设置页返回时 effect 会重跑，诗词就被换掉、页面还会闪一下 loading。

加载成功后订阅 `repository.getSentenceByIdFlow(id)`：库里的收藏状态变化会实时回灌 UI
（`SentenceUpdated` 意图），无需页面自行刷新。

### 收藏写入的两个陷阱

1. **落库用 REPLACE 语义** —— `insert` 会先删旧行再插新行。
   所以拉取今日句前必须先取出旧行，把 `isFavorite` 与原 `createdAt` 带过来，
   否则每次拉取今日句都会抹掉用户的收藏、把旧记录挤出保留窗口。
   `DefaultSentenceRepository.getTodaySentence()` 与 `SentenceUpdateWorker.saveToRoomHistory()` 都做了这件事。
2. **状态翻转必须在写成功之后** —— 页面先显示「未收藏」，写库成功后才翻转，
   写失败时页面不该显示已收藏。

### 历史裁剪

`HistoryCleaner.clean(keepCount)` 按用户设置裁剪，`deleteOldData` 的 SQL 里
`isFavorite = 0` 排除了收藏项 —— 用户收藏的旧句往往落在窗口之外，
一并删除会造成收藏静默消失。

---

## 主题与配色

### 四槽位种子 → 全套 ColorScheme

用户只表达色相意图，其余角色由 Material 官方 HCT 算法派生：

```
ThemeSeeds(primary, secondary, tertiary, background)
        │
        ▼  TonalSchemeBuilder.build(seeds, dark)
   每个槽位独立派生一个 TonalPalette
        │
        ▼  按 tone 编号取色（亮/暗用不同 tone）
   PaletteColors（ColorRole → ARGB，36 个角色）
        │
        ▼  ColorSchemeMapper.toColorScheme(palette, dark)
   Compose ColorScheme（未派生的角色沿用 Material 默认值）
```

亮/暗两套取不同的 tone 编号，因此**用户配置一次，亮暗同时成立**。

> `TonalPalette.tone()` 与 `Hct.toInt()` 在 `com.google.android.material:material` 中带
> `@RestrictTo(LIBRARY_GROUP)`（官方单独发布 `material-color-utilities` 就是为绕开该限制，
> 而该 artifact 在本项目镜像源上不可得），故在 `TonalSchemeBuilder` 内局部抑制该检查。

### 三种配色来源

| 来源 | `PaletteId` | 行为 |
|------|-------------|------|
| 跟随壁纸 | `WALLPAPER` | Android 12+ 用 Material You 动态取色；更低版本回落到派生配色 |
| 预设 | 六个传统色 | 取 `PresetPalettes` 的种子色走同一条派生链路 |
| 自定义 | `CUSTOM` | 用户选定的四个种子色 |

### 预览与持久化分离

`ThemeManager` 分两份状态：

- `persistedConfig` —— 已落盘的值
- `_config` —— 当前生效的值（Compose 只订阅这一个）

选色过程中调 `preview()` 只写内存，全 App 即时重绘；离开页面调 `endPreview()` 回滚。
`CustomThemeViewModel.onCleared()` 里若未保存同样回滚。

### 本地化分层

`core:model` 是纯 JVM 模块，拿不到 `R.string`。因此：

- 本层只保留**数值与稳定标识**（`LineBreakMode`、`UpdateIntervalOptions`、
  `HistoryKeepCountOptions`、`WidgetColors` 色值、`FontId` 字体 id）。
- 显示名集中在 `app/ui/theme/ThemeLabels.kt`，用 `stringResource` 按当前语言解析。
- 缺失的标题/朝代/作者以**空串**落库，渲染时由 `app/ui/SentenceText.kt` 补上本地化兜底。

---

## 词牌判定

见 `core/model/AGENTS.md`。三级规则，顺序不可调换：

1. 标题以「词牌名 + 分隔符」开头 → 词（最可靠，API 对词一律返回「词牌·首句」）
2. 正文句长参差（极差 > 2）且行数 ≥ 2 → 词
3. 标题完全等于词牌名 → 词，**但句式整齐时不生效**（避免误伤「春晓」「相思」等同形诗名）

> 判定必须传入**全文**（`originContentList.joinToString("\n")`）。
> 短句只有一行，无法据此判断句式是否整齐。

词牌库在 `core/model/src/main/resources/ci_titles.json`（1237 条 + 272 条别名映射），
**不在代码里**。清洗脚本 `tools/build_ci_titles.py`。

---

## 本地存储

### Room

| 项 | 值 |
|----|----|
| 库名 | `jizhi_database.db` |
| 版本 | 2 |
| 实体 | `sentences`（主键 `id`，String） |
| 列表字段 | `List<String>` + `@TypeConverter`（JSON 文本落库） |
| Schema | `core/data/schemas/` 下导出 `1.json` / `2.json` |

### v1 → v2 迁移

v1（已发布版本 v0.0.1）与 v2 有两处差异：列表字段的存储格式（`|||` 分隔 → JSON 数组），
以及多一列已在 v2 删除的 `isFromWidget`。

迁移**必须保住用户的收藏标记（`isFavorite`）与历史记录（`createdAt`）** ——
这两样无法从网络重新获取。此前用 `fallbackToDestructiveMigration()` 一把重建数据库，
等于让所有 v1 用户在升级时丢掉收藏与历史。

由于 v1 的 `|||` 串无法用纯 SQL 正确转成 JSON 数组（需处理引号、反斜杠等转义），
`MIGRATION_1_2` 在 Kotlin 侧逐行转换后再写回：新表建为 `sentences_v2`，
逐行搬运并转码，然后删旧表、改名到位。迁移有 Robolectric 单测覆盖。

### DataStore

| 文件 | 内容 |
|------|------|
| `jizhi_token_prefs` | API 令牌 |
| `jizhi_widget_prefs` | 当前诗的 id（指针）、用户设置（换行模式、颜色、字体、周期、保留条数、主题配置） |

另有 `jizhi_prefs`（SharedPreferences）保存语言设置 —— 语言需要能被
`attachBaseContext` 在 Activity 创建前同步读到，DataStore 是异步的，用不上。

---

## 后台任务

`SentenceUpdateWorker`（`@HiltWorker`）负责周期更新：

```
doWork()
  ├─ 有网 → 取令牌 → 请求 /sentence → 写 Room 历史 → 更新当前诗指针 → 裁剪 → 刷新小组件
  └─ 无网 → 从 Room 随机取一条 → 更新当前诗指针 → 刷新小组件
            └─ 也没有 → 重试 3 次后失败
```

- 周期由用户在设置页决定，范围 15 分钟 ~ 1 天，或「永不自动更新」。
  **换算必须按分钟**（`(hours * 60).coerceAtLeast(15)`）——
  直接取整小时会让 0.25h 变成 0 小时，触发 `IllegalArgumentException`。
- 定时任务会反复拉到同一句，写库前同样要带回旧行的 `createdAt` 与 `isFavorite`。
- Worker 与 App 内拉取共用 `data.toDomain()` 映射 ——
  否则 Worker 写入的朝代带「代」字（【宋代】）而 App 内拉的是【宋】，
  同一首诗在历史列表里会显示两种写法。

---

## 导航

单 Activity（`MainActivity`，`launchMode="singleTask"`）+ Compose Navigation。

| 路由 | 参数 | 页面 |
|------|------|------|
| `main` | — | 主屏 |
| `history` | — | 历史页 |
| `detail/{sentenceId}` | 诗句 id | 详情页 |
| `setting` | — | 设置页 |
| `about` | — | 关于页与检查更新 |
| `custom_theme` | — | 自定义主题（四槽位卡片） |
| `color_picker/{slot}` | 槽位标识 | 取色器 |

路由字符串只由 `NavRoutes` 产生，参数一律经 `Uri.encode` 转义、读取时 `Uri.decode` 解回。
原先 `detailRoute(sentenceId)` 直接把 id 拼进路径，id 里一旦出现斜杠、空格或 `&`，
拼出来的就是错误路由 —— 而这种错误要到运行时点击时才暴露。

`CustomThemeViewModel` 的作用域覆盖整个导航图（在 `JiZhiNavGraph` 顶层取 `hiltViewModel()`）：
若在各自的 composable 内取，会解析到所在 back stack entry 的 ViewModelStore，
选色页与槽位页将拿到不同实例，选中的颜色会丢。

**hero 共享元素**：整块 `NavHost` 落在 `SharedTransitionLayout` 里 ——
起点与终点要能被认成同一个元素，得在同一个作用域里才认得出来。
首页与历史页的诗句卡片是起点，详情页的标题区（诗题 + 朝代作者）是落点，
卡片从一个边界飞到另一个边界，返回时原路飞回。
两个作用域（`SharedTransitionScope` 与 `AnimatedVisibilityScope`）由导航图持有，
经 `HeroScope` 往下传 —— `SharedTransitionScope` 没有配套的 CompositionLocal。

共享元素只按 key 配对，不关心两个元素来自哪个页面。首页与历史页的卡片
因此必须用**带来源的 key**（`HeroSource`）：历史列表里必然有当前诗，
两边 key 相同的话，打开历史时首页那张卡片会跟历史里的同诗条目配成一对，
卡片莫名飞进列表。来源随 `SentenceHandoff` 一起交接，详情页据此拼出
与起点一致的 key。

**页面间交接**：详情页的数据来自 Room 查询，等查询回来才渲染的话，
共享元素的落点在过渡开始时还不存在，卡片只能淡出、飞行配不成对。
`SentenceHandoff` 让首页与历史页在跳转前把整首诗交接过去，详情页第一帧即可取用 ——
暂存只是把「这一页要显示的东西」提前递过去，详情页随后仍以 Room 为准。

---

## 语言切换

应用主题是 `android:Theme.Material.Light.NoActionBar`（非 AppCompat），
`MainActivity` 继承 `ComponentActivity`，因此 `AppCompatDelegate.setApplicationLocales` 从不生效。

实际生效路径是：`attachBaseContext` 里按设置包装 locale，
设置页改语言后发 `SettingSideEffect.RecreateActivity` 重建 Activity。
（`MainActivity.onResume` 里的 `recreate()` 只在切后台再回来时触发，
设置页与其它页面同属一个 Activity，不会重新走 `onResume`。）

---

## 错误处理

- 仓库层用 `Result<T>` 包装可能失败的操作。
- `SentenceRequestException` 只携带服务端原始错误信息，**不含本地化文案** ——
  面向用户的错误提示由 app 层按当前语言给出。
- 网络异常捕获后返回 `Result.failure`，由 ViewModel 转成 `LoadFailed` 意图，
  页面展示本地化文案（服务端有原因时优先透传服务端原文）。

---

## 质量保障

| 手段 | 作用 | 命令 |
|------|------|------|
| 单元测试 | 纯逻辑与状态机 | `./gradlew :core:model:test :core:data:testDebugUnitTest :app:testDebugUnitTest` |
| Compose UI 测试 | 真实渲染与交互 | `./gradlew connectedDebugAndroidTest` |
| detekt | 静态检查，存量问题入 baseline，只阻断新增 | `./gradlew detekt` |
| Roborazzi | 视觉回归，比对 `app/src/test/screenshots/` 的基线图 | `./gradlew verifyRoborazziDebug` |
| Android Lint | 资源与 API 使用 | `./gradlew lintDebug` |

各模块的 detekt baseline 位于 `<module>/config/detekt/baseline.xml`（app 23 条、core:data 13 条、
core:model 2 条），存量欠账被逐条记下来，随重构逐步消除。

---

## 第三方库

| 库 | 用途 | 版本 |
|----|------|------|
| **Kotlin** | 语言 | 2.4.21 |
| **Jetpack Compose** | 声明式 UI | BOM 2026.12.00 |
| **Material** | Material 3 组件与 HCT 色彩算法 | 1.14.0 |
| **Navigation Compose** | 单 Activity 导航 | 2.10.2 |
| **Hilt** | 依赖注入 | 2.61 |
| **Room** | 本地数据库 | 2.8.5 |
| **DataStore** | 设置与缓存 | 1.3.0 |
| **Retrofit / OkHttp** | 网络 | 3.0.0 / 5.5.1 |
| **kotlinx.serialization** | JSON | 1.13.0 |
| **WorkManager** | 后台任务 | 2.12.0 |
| **Glance** | 桌面小组件 | 1.2.0 |
| **Coroutines** | 异步 | 1.11.0 |
| **detekt** | 静态检查 | 1.23.8 |
| **Roborazzi** | 截图测试 | 1.81.0 |
| **Robolectric** | JVM 上的 Android 运行时 | 4.15.1 |
| **Turbine** | Flow 断言 | 1.2.1 |
| **Macrobenchmark** | Baseline Profile 采集 | 1.5.0 |

---

## API 集成

### 今日诗词 API

| 端点 | 方法 | 用途 |
|------|------|------|
| `/token` | GET | 获取用户令牌（以 `X-User-Token` 请求头携带） |
| `/sentence` | GET | 获取每日诗句 |

> 该接口按日返回同一首诗句，因此「换一句」走的是本地历史而非重新请求。

### GitHub Releases API

| 端点 | 方法 | 用途 |
|------|------|------|
| `/repos/wen-carl/JiZhi/releases/latest` | GET | 取最新 Release 的 tag 与 APK 资产 |

> 数据层里有两个 Retrofit 实例，靠 `@GitHubRetrofit` 限定符区分 ——
> 今日诗词 API 与 GitHub 的 baseUrl 不同。
>
> 下载链接来自接口响应，因此**只放行 GitHub 自家的 https 链接**
> （见 `app/ui/about/ExternalUrl.kt`），其余一律退回 Releases 页。

### 响应结构

```kotlin
SentenceResponse(
    status: String,           // "success" | 其他
    data: SentenceData?,
    token: String,
    errCode: Int?,
    errMessage: String?
)

SentenceData(
    id: String,
    content: String,          // 精选短句（单行）
    popularity: Int,
    origin: SentenceOrigin?,  // 完整诗词信息
    matchTags: List<String>?,
    recommendedReason: String,
    cacheAt: String
)

SentenceOrigin(
    title: String,           // 如「好事近·帘外五更风」
    dynasty: String,          // 如「清代」
    author: String,
    content: List<String>?,  // 原文（逐句）
    translate: List<String>? // 翻译
)
```

DTO 统一用 kotlinx.serialization（`@Serializable`），字段名与 JSON key 一致，**不需要** `@SerialName`。
`Json` 配置 `ignoreUnknownKeys = true`：接口新增字段不应导致解析失败。

---

## 关键设计决策

### 1. 领域模型下沉到 core:model

数据库实体 `SentenceEntity` 是**存储细节** —— 表结构、列名、序列化方式都会随存储方案变化。
一旦它越过 core:data 的边界，UI 层就被绑死在 Room 的表结构上：改一列要动每一处 Composable，
换存储方案更是要重写整个 app 层。因此在 core:model 定义纯 Kotlin 的 `Sentence`，
映射只在 `SentenceMappers.kt` 与 `SentenceResponse.toDomain()` 里发生。

### 2. 小组件无法使用 Hilt

`SentenceGlanceWidget` 继承自 `GlanceAppWidget`，由系统实例化。
解决方案：直接取 `JiZhiDatabase.getInstance()` 与 `DefaultWidgetPreferences(context)` 单例，
并让 Hilt 侧也提供同一实例，保证配置来源一致。

### 3. 词牌名库放在资源里

词牌名是数据不是代码。放在 `core/model/src/main/resources/ci_titles.json`，
运行时以 classpath 读取，清洗过程可由 `tools/build_ci_titles.py` 重现。
`CiTitlesResourceTest` 断言零重复、必含 38 个高频词牌。

### 4. 字体配置持久化

- 系统字体：DataStore 保存字体 id
- 自定义字体：字体文件复制到应用私有目录，保存路径
- 运行时通过 `rememberAppFontFamily()` 加载（`app/ui/theme/AppFont.kt`）
- 字体 id 由 `core:model` 的 `FontId` 定义，是**持久化契约** ——
  改名会让老用户已保存的字体设置失效
- Glance 只支持系统字族，自定义 ttf 仅作用于 App 内

### 5. 配置实时生效

设置变更后，App 内通过 `ThemeManager` 的 StateFlow 即时重绘；
小组件则通过 `GlanceAppWidgetManager.getGlanceIds()` 逐个 `update()` 刷新。
