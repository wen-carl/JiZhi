# JiZhi Android 项目 - 智能体操作指南

**Updated**: 2026-12-07
**Kotlin**: 2.4.21 | **Compose**: BOM 2026.12.00 | **Hilt**: 2.61 | **AGP**: 9.4.1 | **Gradle**: 9.9.3

## 项目概述

JiZhi（今日诗词）是一款基于 Kotlin + Jetpack Compose + Hilt + Room + Retrofit 构建的诗词展示应用。
采用 **MVI** 状态管理与**三模块分层架构**（`app` / `core:data` / `core:model`）。

**API 来源**：今日诗词 API (jinrishici.com)

## 核心功能

| 功能 | 状态 | 实现位置 |
|------|------|----------|
| 每日推荐诗词 | ✅ 完成 | `app/ui/main/MainScreen.kt` |
| 换一句（本地历史随机） | ✅ 完成 | `app/ui/main/MainViewModel.kt` |
| 刷新（重新拉今日） | ✅ 完成 | `app/ui/main/MainViewModel.kt` |
| 历史记录管理 | ✅ 完成 | `app/ui/history/HistoryScreen.kt` |
| 诗词详情展示 | ✅ 完成 | `app/ui/detail/DetailScreen.kt` |
| 词牌名智能检测 | ✅ 完成 | `core/model/PoemTypeDetector.kt` |
| 短句精确高亮 | ✅ 完成 | `core/model/Highlighter.kt` + `TextHighlighter.kt` |
| 亮暗模式 | ✅ 完成 | `app/ui/theme/ThemeConfig.kt` + `ThemeManager.kt` |
| 跟随壁纸取色 | ✅ 完成 | `app/ui/theme/Theme.kt`（Android 12+） |
| 六套传统色预设 | ✅ 完成 | `core/model/PresetPalettes.kt` |
| 自定义主题（四槽位） | ✅ 完成 | `app/ui/customtheme/CustomThemeScreen.kt` |
| 取色器（色盘/HSV/RGB） | ✅ 完成 | `app/ui/customtheme/ColorPickerComponents.kt` |
| HCT 配色派生 | ✅ 完成 | `core/data/theme/TonalSchemeBuilder.kt` |
| 字体自定义配置 | ✅ 完成 | `app/ui/theme/AppFont.kt` |
| 桌面小组件 | ✅ 完成 | `app/widget/glance/SentenceGlanceWidget.kt` |
| 小组件定时更新 | ✅ 完成 | `app/worker/SentenceUpdateWorker.kt` |
| 背景色/文本色配置 | ✅ 完成 | `app/ui/setting/SettingContent.kt` |
| 翻译展示 | ✅ 完成 | `app/ui/detail/DetailScreen.kt` |
| 喜欢/收藏功能 | ✅ 完成 | `core/data/repo/` |
| 多语言 | ✅ 完成 | `app/LocaleManager.kt` |
| 动效（令牌 / 全屏 / 过渡 / hero） | ✅ 完成 | `app/ui/theme/Motion.kt` + `app/ui/HeroScope.kt` |
| 关于页与检查更新 | ✅ 完成 | `app/ui/about/AboutScreen.kt` + `core/data/remote/GitHubReleaseApiService.kt` |

## 入口点

| 组件 | 文件 | 备注 |
|------|------|------|
| Application | `app/src/main/java/com/jizhi/JiZhiApplication.kt` | @HiltAndroidApp，启动 WorkManager、加载主题 |
| Main Activity | `app/src/main/java/com/jizhi/ui/main/MainActivity.kt` | launchMode="singleTask"，支持小组件进入 |
| 导航 | `app/src/main/java/com/jizhi/ui/navigation/NavGraph.kt` | Compose Navigation，单 Activity |
| Hilt Modules | `core/data/src/main/kotlin/com/jizhi/core/data/di/` | SingletonComponent 注入 |

## 代码结构

```
JiZhi/
├── core/
│   ├── model/              纯 Kotlin/JVM，零 Android 依赖
│   │   ├── Sentence.kt             领域模型
│   │   ├── PoemType.kt             诗 / 词 枚举
│   │   ├── PoemTypeDetector.kt     诗词判定
│   │   ├── LineBreakMode.kt        换行模式枚举
│   │   ├── LineFormatter.kt        三档换行（唯一实现）
│   │   ├── Highlighter.kt          短句精确定位
│   │   ├── TextHighlighter.kt      高亮片段切分
│   │   ├── ColorParser.kt          ARGB 颜色解析
│   │   ├── ColorPalette.kt         取色器色盘（12 色相 × 4 档 + 34 传统色）
│   │   ├── PaletteId.kt            配色标识
│   │   ├── PresetPalettes.kt       六套传统色种子
│   │   ├── ThemeSeeds.kt           四个种子色
│   │   ├── ThemeMode.kt            亮暗模式
│   │   ├── ColorRole.kt            ColorScheme 角色
│   │   ├── Contrast.kt             WCAG 对比度
│   │   ├── WidgetOptions.kt        字体/颜色/周期/保留条数选项
│   │   ├── CiTitlesLoader.kt       词牌库加载
│   │   └── resources/ci_titles.json 词牌库（1237 条 + 272 条别名映射）
│   └── data/               Android Library
│       ├── db/             Room：实体 / DAO / 数据库 / 转换器 / 迁移 / 领域映射
│       ├── prefs/          DataStore：token / 当前诗指针 / 用户设置（接口 + 实现）
│       ├── remote/         Retrofit API 与 DTO（今日诗词 / GitHub Releases / 版本号比较）
│       ├── repo/           仓库接口与实现、历史裁剪
│       ├── theme/          TonalSchemeBuilder（HCT 派生）
│       └── di/             Hilt 模块 + @IoDispatcher
├── app/                    Android Application
│   ├── ui/
│   │   ├── navigation/     NavGraph / NavRoutes
│   │   ├── main/           主屏（State/Intent/SideEffect/ViewModel/Screen）
│   │   ├── detail/         详情页
│   │   ├── history/        历史页
│   │   ├── setting/        设置页
│   │   ├── customtheme/    自定义主题与取色器
│   │   ├── about/          关于页与检查更新（含下载链接白名单）
│   │   ├── components/     通用构件（AppCard / SectionHeader / GroupDivider / SettingRow / SelectionSheet）
│   │   ├── text/           诗词排版（PoemText —— 按真实测量宽度断行）
│   │   └── theme/          主题、配色映射、字体、本地化标签、间距与形状令牌、动效令牌
│   ├── widget/glance/      Glance 桌面小组件
│   ├── worker/             WorkManager 定时更新
│   ├── src/sharedTest/     单测与仪器测试共用的假实现
│   ├── src/test/           单元测试 + 截图测试
│   ├── src/androidTest/    Compose UI 测试
│   ├── Constants.kt        应用层常量
│   └── LocaleManager.kt    语言管理
├── baselineprofile/        Baseline Profile 采集（macrobenchmark，需真机）
├── site/                   介绍站（纯静态，无构建步骤）
└── tools/                  词牌库清洗 / 站点验收 / 截图采集脚本
```

**依赖方向单向**：`app → core:data → core:model`。

## API 集成

### 今日诗词 API

| 端点 | 方法 | 用途 |
|------|------|------|
| `/token` | GET | 获取用户令牌（以 `X-User-Token` 请求头携带） |
| `/sentence` | GET | 获取每日诗句（**按日固定**） |

> 因为接口按日返回同一首，「换一句」走的是**本地历史随机**，不重新请求。

### 响应数据结构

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

## MVI 与纯归约状态机

六个页面（主屏 / 详情 / 历史 / 设置 / 自定义主题 / 关于）各有一组 MVI 三件套。

- **意图分两类**：用户意图（界面派发）与内部意图（副作用结果回灌）
- **全部状态迁移落在一个纯函数** `reduce(state, intent)` 里 —— 不读 IO、不发副作用、不依赖协程
- 副作用由 `processIntent` 在归约**之后**按意图类型分发
- 「刷新 / 换一句」的去重守卫必须读**归约前**的状态（归约会打开「进行中」标记）

```kotlin
fun processIntent(intent: MainIntent) {
    val before = _state.value
    _state.update { reduce(it, intent) }
    when (intent) { /* 副作用 */ }
}
```

## 诗词类型检测

见 `core/model/AGENTS.md`。三级规则，顺序不可调换：

1. 标题以「词牌名 + 分隔符」开头 → 词
2. 正文句长参差（极差 > 2）且行数 ≥ 2 → 词
3. 标题完全等于词牌名 → 词（句式整齐时不生效，避免误伤同形诗名）

> 判定必须传入**全文**（`originContentList.joinToString("\n")`），短句只有一行无法判断句式。

词牌库在 `core/model/src/main/resources/ci_titles.json`（1237 条 + 272 条别名映射），
**不在代码里**。清洗脚本 `tools/build_ci_titles.py`。

## 主题与配色系统

### 四槽位种子 → 全套 ColorScheme

```
ThemeSeeds(primary, secondary, tertiary, background)
   → TonalSchemeBuilder.build(seeds, dark)   逐槽位派生 TonalPalette，按 tone 取色
   → PaletteColors（36 个 ColorRole → ARGB）
   → ColorSchemeMapper.toColorScheme(palette, dark)
```

- 亮/暗两套取不同的 tone 编号，**用户配置一次，亮暗同时成立**
- `TonalPalette.tone()` / `Hct.toInt()` 带 `@RestrictTo(LIBRARY_GROUP)`，
  已在 `TonalSchemeBuilder` 内局部抑制（`material-color-utilities` 在本项目镜像源不可得）

### 配色来源

| `PaletteId` | 行为 |
|-------------|------|
| `WALLPAPER` | Android 12+ 用 Material You 动态取色；更低版本回落到派生配色 |
| 六个传统色 | 取 `PresetPalettes` 的种子色 |
| `CUSTOM` | 用户选定的四个种子色 |

### 预览与持久化分离

`ThemeManager` 持有 `persistedConfig`（已落盘）与 `_config`（当前生效，Compose 只订阅它）。
`preview()` 只写内存，全 App 即时重绘；`endPreview()` 回滚。
`CustomThemeViewModel.onCleared()` 里若未保存同样回滚。

### 本地化分层

`core:model` 是纯 JVM 模块，拿不到 `R.string`。因此：

- 枚举只保留**数值**（`LineBreakMode` / `UpdateIntervalOptions` / `HistoryKeepCountOptions`）
- 显示名集中在 `app/ui/theme/ThemeLabels.kt`，用 `stringResource` 按当前语言解析
- 缺失的标题/朝代/作者以**空串**落库，渲染时由 `app/ui/SentenceText.kt` 补本地化兜底

## 字体配置系统

| ID | 显示名称 | fontFamily |
|----|----------|------------|
| default | 系统默认 | default |
| sans_serif | 无衬线体 | sans-serif |
| serif | 衬线体 | serif |
| monospace | 等宽体 | monospace |

自定义字体：文件复制到应用私有目录（`copyFontToPrivateDir`），路径存 DataStore。
**Glance 小组件只支持系统字族**，自定义 ttf 仅作用于 App 内。

应用级字体经 `ui/theme/AppFont.kt` 的 `LocalAppFontFamily` 下发，
由 `MainActivity` 订阅 DataStore 变化。

## 设置选项

### 更新周期 (UpdateIntervalOptions)

| 值(小时) | 显示名称 |
|---------|---------|
| 0.25 / 0.5 | 15分钟 / 30分钟 |
| 1 / 2 / 3 / 6 / 8 / 24 | 1小时 ~ 1天 |
| -1 | 永不自动更新 |

> WorkManager 周期任务下限为 15 分钟。**换算必须按分钟**
> （`(hours * 60).coerceAtLeast(15)`），直接取整小时会让 0.25h 变成 0 小时而崩溃。

### 换行模式 (LineBreakMode)

| 模式 | 值 | 描述 |
|------|---|------|
| DEFAULT | 0 | 系统默认规则 |
| AUTO_PUNCTUATION | 1 | 行满时在标点后自动换行 |
| FORCE_PUNCTUATION | 2 | 强制在标点后换行 |

### 历史保留条数 (HistoryKeepCountOptions)

100 / 200 / **500**（默认）/ 1000 / 永久。**收藏项永不被裁剪。**

## 约定

### 命名规范

| 类型 | 规范 | 示例 |
|------|------|------|
| ViewModel | `*ViewModel` | `HistoryViewModel` |
| Repository | `*Repository` | `SentenceRepository` |
| Compose Screen | `*Screen` | `HistoryScreen` |
| State / Intent / SideEffect | `*State` / `*Intent` / `*SideEffect` | `MainState` |
| Entity | `*Entity` | `SentenceEntity` |
| DAO | `*Dao` | `SentenceDao` |
| Module | `*Module` | `DatabaseModule` |
| 槽位 | `*Slot` | `ThemeSlot` |

### 架构规则

1. **禁止** 绕过 Hilt 手动实例化（除 Widget 组件）
2. **禁止** 使用 `as` / `as?` 类型转换
3. **禁止** 空 catch 块
4. ViewModel 只通过 Repository 访问数据，不直接调用 API
5. Widget 无法使用 Hilt，使用 `JiZhiDatabase.getInstance()`
6. **禁止** 在 Composable 里手动 new 数据层对象（应经 ViewModel 注入）
7. **禁止** 在 `core:model` 引入 Android 依赖
8. **禁止** 让 Room 实体或网络 DTO 越过 `core:data` 边界（上层只认 `Sentence`）
9. **禁止** 在 `core:data` / `core:model` 里持有面向用户的文案（显示名集中在 app 层）

### 构建命令

```bash
./gradlew assembleDebug            # Debug 构建
./gradlew installDebug             # 构建并安装
./gradlew assembleRelease          # Release 构建（需 keystore.properties）
./gradlew testDebugUnitTest        # 全部单元测试
./gradlew :core:model:test         # 纯逻辑单测（毫秒级）
./gradlew connectedDebugAndroidTest # UI 测试（需设备/模拟器）
./gradlew detekt                    # 静态检查（只阻断新增问题）
./gradlew verifyRoborazziDebug      # 视觉回归（比对基线图）
./gradlew recordRoborazziDebug      # 重新录制基线图
./gradlew lintDebug                # Lint
./gradlew clean assembleDebug      # 清理并构建
```

介绍站（`site/`，纯静态，无构建步骤）：

```bash
python3 -m http.server 8080 --directory site   # 本地预览
python3 tools/check_site.py                    # 静态验收（路径、预算、PNG 尺寸、令牌）
node tools/check_runtime.mjs                   # 无头 Chrome 运行时验收（交互、降级、320px）
bash tools/capture_screenshots.sh              # 从模拟器重采八张真机截图
```

### 签名配置

签名信息从根目录 `keystore.properties` 读取（**不入库**，模板见
`keystore.properties.example`）。未配置时 `assembleRelease` 产出未签名 APK；
Debug 构建始终使用 AGP 默认 debug 签名。

### CI/CD 惯例

| Workflow | 触发条件 | 用途 |
|----------|----------|------|
| `ci.yml` | push/PR to main/master/develop | 构建 + 单测 + lint + **detekt** + **视觉回归** + Release 构建 + UI 测试（无头模拟器） |
| `release.yml` | push to main/master 或手动触发 | 自动版本递增 + tag + release |
| `opencode.yml` | @opencode 提及 | AI 代码审查 |
| `pages.yml` | push 到 main/master（`site/**` 变更）或手动触发 | 纯静态介绍页部署到 GitHub Pages |

**非标准模式:**
- **Tencent 镜像**: `settings.gradle.kts` 与 `buildSrc/settings.gradle.kts` 使用腾讯 CDN 镜像；
  **Gradle 发行包**同样走腾讯镜像 —— 根项目与 buildSrc 各有一份
  `gradle-wrapper.properties`，都带 `distributionSha256Sum` 校验下载字节。
  **升级 Gradle 版本时必须同时改这两处的版本号与摘要**
- **版本名**: 从 git tag 自动计算 (XX.YY.ZZ 格式)
- **versionCode**: Unix 时间戳 (秒) 而非递增整数
- **APK 命名**: `JiZhi-$versionName-$versionCode-$buildType.apk`
- **KSP 增量**: 已关闭（Gradle 9 + KSP 2.3 下会导致 connectedAndroidTest 偶发失败）

### 测试状态

| 层次 | 数量 | 说明 |
|------|------|------|
| `core:model` 单元测试 | 85 | 纯 JVM：判定、词牌库完整性、换行、高亮、颜色解析、色盘、对比度、周期换算 |
| `core:data` 单元测试 | 38 | Room 转换器、v1→v2 迁移、API JSON 契约、HCT 配色派生 |
| `app` 单元测试 | 125 | 六个 ViewModel 的状态迁移、路由转义、主题配置、截图测试 |
| Compose UI 测试 | 22 | `app/src/androidTest`，需模拟器 |

视觉回归：取色器的色盘 / HSV 取色器 / RGB 编辑器 × 亮暗两套主题，
外加设置页、关于页等页面，合计 40 张基线图，存于 `app/src/test/screenshots/`。基线图是「期望值」而非构建中间产物，**必须入库**。

```bash
./gradlew :core:model:test :core:data:testDebugUnitTest :app:testDebugUnitTest  # 单元测试
./gradlew :app:connectedDebugAndroidTest                    # UI 测试（需模拟器）
```

## 已知问题

1. **Glance 不支持自定义字体**：小组件只能用系统字族
2. **词牌名列表需持续补充**：见 `core/model/AGENTS.md` 的验收锚点
3. **API 稳定性**：依赖第三方 API（按日固定返回一句）
4. **「跟随壁纸」在 Android 12 以下不可用**：回落到默认派生配色

## 关键规则

1. 禁止抑制类型错误
2. 禁止提交代码（除非用户明确要求）
3. 修改后必须运行 `./gradlew assembleDebug`
4. 单元测试通过后再提交
5. 禁止提交构建/测试中间产物；若方案必须提交生成物（如 Roborazzi 基线 PNG），
   须在提交信息正文里说明其性质与理由
6. **禁止**在任何 git 操作里添加 AI 署名。提交信息、PR 描述、Issue/PR 评论中都不得
   出现 `Co-Authored-By: Claude ... <noreply@anthropic.com>`、`Co-authored-by: ...`、
   `Generated with [Claude Code]` 之类的共同作者标记或生成标记。提交信息只描述改动本身。

<!-- gitnexus:start -->
# GitNexus — Code Intelligence

This project is indexed by GitNexus as **JiZhi** (2545 symbols, 4513 relationships, 170 execution flows).

> Index stale? Run `node .gitnexus/run.cjs analyze --index-only` from the project root — it auto-selects an available runner. No `.gitnexus/run.cjs` yet? Bootstrap with `npx`, `bunx`, or `pnpm dlx` — e.g. `bunx gitnexus@latest analyze` (npm 11 npx crash; #1939).

## Always Do

- **MUST run impact before editing.** Use `impact({target: "symbolName", direction: "upstream"})` or `node .gitnexus/run.cjs impact "symbolName" --direction upstream --repo .`; report callers, processes, and risk. Never substitute grep for graph analysis.
- **MUST analyze graph changes before committing.** Use `detect_changes({scope: "all"})` (MCP) or `node .gitnexus/run.cjs detect-changes --scope all --repo .` (CLI fallback). `partial: true` or `truncated: true` is not a clean check — a zero means unseen, not unaffected; re-run it. For regression review: `detect_changes({scope: "compare", base_ref: "master"})` or `node .gitnexus/run.cjs detect-changes --scope compare --base-ref "master" --repo .`.
- MUST warn on HIGH/CRITICAL `risk` pre-edit; never use `riskSharedAxes` to waive a HIGH/CRITICAL `risk` warning. Compare File/symbol: MCP File omits axes; Graph-RAG expands File.
- **MUST treat `risk: UNKNOWN` as unresolved, not as low.** An empty caller set is not evidence the symbol is unused — it can also mean the callers are not resolvable by the index (plain-object property access, dynamic dispatch, cross-language calls). `impact` pairs `UNKNOWN` with a `riskNote` saying so. Confirm with a text search before treating the symbol as safe to change or delete; do not proceed on the strength of a zero.
- **MUST use `query({search_query: "concept"})` for concepts/flows, `context({name: "symbolName"})` for a named symbol, or `impact` for blast radius, on read-only callers, dependencies, imports, or execution flow.** Graph first; text search only for empty/`UNKNOWN`/literals.
- For security review, `explain({target: "fileOrSymbol"})` lists taint findings (source→sink flows; needs `analyze --pdg`).

## Never Do

- NEVER edit a function, class, or method before MCP/CLI impact analysis.
- NEVER ignore HIGH or CRITICAL risk warnings from impact analysis, and never read `UNKNOWN` as an all-clear — it means the walk could not answer, which is the one verdict that requires confirming by other means.
- NEVER rename symbols with find-and-replace — use `rename` which understands the call graph.
- NEVER commit before MCP/CLI graph change analysis.

## Resources

| Resource | Use for |
| --- | --- |
| `gitnexus://repo/JiZhi/context` | Codebase overview, check index freshness |
| `gitnexus://repo/JiZhi/clusters` | All functional areas |
| `gitnexus://repo/JiZhi/processes` | All execution flows |
| `gitnexus://repo/JiZhi/process/{name}` | Step-by-step execution trace |

## CLI

| Task | Read this skill file |
| --- | --- |
| Understand architecture / "How does X work?" | `.claude/skills/gitnexus-exploring/SKILL.md` |
| Blast radius / "What breaks if I change X?" | `.claude/skills/gitnexus-impact-analysis/SKILL.md` |
| Trace bugs / "Why is X failing?" | `.claude/skills/gitnexus-debugging/SKILL.md` |
| Rename / extract / split / refactor | `.claude/skills/gitnexus-refactoring/SKILL.md` |
| Tools, resources, schema reference | `.claude/skills/gitnexus-guide/SKILL.md` |
| Index, status, clean, wiki CLI commands | `.claude/skills/gitnexus-cli/SKILL.md` |

<!-- gitnexus:end -->
