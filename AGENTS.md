# JiZhi Android 项目 - 智能体操作指南

**Updated**: 2026-12-03
**Kotlin**: 2.0.21 | **Compose**: BOM 2024.10.01 | **Hilt**: 2.51.1

## 项目概述

JiZhi（今日诗词）是一款基于 Kotlin + Jetpack Compose + Hilt + Room + Retrofit 构建的诗词展示应用。
采用 **MVI** 状态管理与三模块分层架构。

**API 来源**：今日诗词 API (jinrishici.com)

## 核心功能

| 功能 | 状态 | 实现位置 |
|------|------|----------|
| 每日推荐诗词 | ✅ 完成 | `ui/main/MainScreen.kt` |
| 换一句（本地历史随机） | ✅ 完成 | `ui/main/MainViewModel.kt` |
| 刷新（重新拉今日） | ✅ 完成 | `ui/main/MainViewModel.kt` |
| 历史记录管理 | ✅ 完成 | `ui/history/HistoryScreen.kt` |
| 诗词详情展示 | ✅ 完成 | `ui/detail/DetailScreen.kt` |
| 词牌名智能检测 | ✅ 完成 | `core/model/PoemTypeDetector.kt` |
| 短句精确高亮 | ✅ 完成 | `core/model/Highlighter.kt` |
| 字体自定义配置 | ✅ 完成 | `ui/theme/AppFont.kt` |
| 桌面小组件 | ✅ 完成 | `widget/glance/SentenceGlanceWidget.kt` |
| 小组件定时更新 | ✅ 完成 | `worker/SentenceUpdateWorker.kt` |
| 背景色/文本色配置 | ✅ 完成 | `ui/setting/SettingScreen.kt` |
| 翻译展示 | ✅ 完成 | `ui/detail/DetailScreen.kt` |
| 喜欢/收藏功能 | ✅ 完成 | `core/data/repo/` |
| 多语言 | ✅ 完成 | `LocaleManager.kt` |

## 入口点

| 组件 | 文件 | 备注 |
|------|------|------|
| Application | `JiZhiApplication.kt` | @HiltAndroidApp，启动 WorkManager |
| Main Activity | `ui/main/MainActivity.kt` | launchMode="singleTask"，支持小组件进入 |
| 导航 | `ui/navigation/NavGraph.kt` | Compose Navigation，单 Activity |
| Hilt Modules | `core/data/di/` | SingletonComponent 注入 |

## 代码结构

```
JiZhi/
├── core/
│   ├── model/              纯 Kotlin/JVM，零 Android 依赖
│   │   ├── PoemTypeDetector.kt    诗词判定
│   │   ├── LineFormatter.kt       三档换行（唯一实现）
│   │   ├── Highlighter.kt         短句精确高亮
│   │   ├── ColorParser.kt         ARGB 颜色解析
│   │   ├── WidgetOptions.kt       字体/颜色/周期/保留条数选项
│   │   └── resources/ci_titles.json   词牌库（1200+ 条）
│   └── data/               Android Library
│       ├── db/             Room：实体 / DAO / 数据库 / 转换器
│       ├── prefs/          DataStore：token / 缓存 / 用户设置
│       ├── remote/         Retrofit API 与 DTO
│       ├── repo/           仓库接口与实现、历史裁剪
│       └── di/             Hilt 模块
└── app/                    Android Application
    ├── ui/
    │   ├── navigation/     NavGraph / NavRoutes
    │   ├── main/           主屏（State/Intent/SideEffect/ViewModel/Screen）
    │   ├── detail/         详情页
    │   ├── history/        历史页
    │   ├── setting/        设置页
    │   └── theme/          主题、颜色、字体
    ├── widget/glance/      Glance 桌面小组件
    ├── worker/             WorkManager 定时更新
    ├── Constants.kt        应用层常量
    └── LocaleManager.kt    语言管理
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

## 诗词类型检测

见 `core/model/AGENTS.md`。三级规则，顺序不可调换：

1. 标题以「词牌名 + 分隔符」开头 → 词
2. 正文句长参差（极差 > 2）且行数 ≥ 2 → 词
3. 标题完全等于词牌名 → 词（句式整齐时不生效，避免误伤同形诗名）

> 判定必须传入**全文**（`originContentList.joinToString("\n")`），短句只有一行无法判断句式。

词牌库在 `core/model/src/main/resources/ci_titles.json`（1200+ 条，含别名映射），
**不在代码里**。清洗脚本 `tools/build_ci_titles.py`。

## 字体配置系统

| ID | 显示名称 | fontFamily |
|----|----------|------------|
| default | 系统默认 | default |
| sans_serif | 无衬线体 | sans-serif |
| serif | 衬线体 | serif |
| monospace | 等宽体 | monospace |

自定义字体：文件复制到应用私有目录，路径存 DataStore。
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

### 架构规则

1. **禁止** 绕过 Hilt 手动实例化（除 Widget 组件）
2. **禁止** 使用 `as` / `as?` 类型转换
3. **禁止** 空 catch 块
4. ViewModel 只通过 Repository 访问数据，不直接调用 API
5. Widget 无法使用 Hilt，使用 `JiZhiDatabase.getInstance()`
6. **禁止** 在 Composable 里手动 new 数据层对象（应经 ViewModel 注入）

### 构建命令

```bash
./gradlew assembleDebug            # Debug 构建
./gradlew installDebug             # 构建并安装
./gradlew assembleRelease          # Release 构建（需 keystore.properties）
./gradlew testDebugUnitTest        # 全部单元测试
./gradlew :core:model:test         # 纯逻辑单测（毫秒级）
./gradlew connectedDebugAndroidTest # UI 测试（需设备/模拟器）
./gradlew lintDebug                # Lint
./gradlew clean assembleDebug      # 清理并构建
```

### 签名配置

签名信息从根目录 `keystore.properties` 读取（**不入库**，模板见
`keystore.properties.example`）。未配置时 `assembleRelease` 产出未签名 APK。

### CI/CD 惯例

| Workflow | 触发条件 | 用途 |
|----------|----------|------|
| `ci.yml` | push/PR to main | 构建 + 单测 + lint + **UI 测试（无头模拟器）** |
| `release.yml` | push to master | 自动版本递增 + tag + release |
| `opencode.yml` | @opencode 提及 | AI 代码审查 |

**非标准模式:**
- **Tencent 镜像**: `settings.gradle.kts` 使用腾讯 CDN 镜像
- **版本名**: 从 git tag 自动计算 (x.y.z 格式，XX.YY.ZZ)
- **versionCode**: Unix 时间戳 (秒) 而非递增整数
- **APK 命名**: `JiZhi-$versionName($versionCode)-$buildType.apk`

### 测试状态

| 层次 | 数量 | 说明 |
|------|------|------|
| 单元测试 | 57 个 | `core/model` 纯 JVM + `core/data` 转换器/序列化契约 |
| UI 测试 | 15 个 | `app/src/androidTest`，Compose，需模拟器（Pixel_10a / Android 17 已验证通过） |

单元测试覆盖：诗词判定、词牌库完整性、换行规则、短句高亮、颜色解析、
更新周期换算、Room 转换器、API JSON 契约、HSL 转换、色盘完整性。

UI 测试覆盖：主屏加载/换一句/刷新/收藏、详情页标题与高亮、历史页列表与收藏、
设置页外观分组与主题切换链路（设置页 → ViewModel → ThemeManager → 全局生效）。

```bash
./gradlew :core:model:test :core:data:testDebugUnitTest   # 单元测试
./gradlew :app:connectedDebugAndroidTest                    # UI 测试（需模拟器）
```

## 已知问题

1. **AGP 9 / Gradle 9 迁移未做**：AGP 9 强制启用内建 Kotlin，外部 `kotlin-android`
   插件会因 `BaseExtension` 强转失败；需切到 `android.builtInKotlin=true` 并调整
   KSP / Hilt / Compose 插件。详见 `docs/superpowers/specs/2026-12-03-jizhi-refactor-design.md`
   的「AGP 9 迁移的实测结论」。
2. **Glance 不支持自定义字体**：小组件只能用系统字族
3. **词牌名列表需持续补充**：见 `core/model/AGENTS.md` 的验收锚点
4. **API 稳定性**：依赖第三方 API（按日固定返回一句）

## 关键规则

1. 禁止抑制类型错误
2. 禁止提交代码（除非用户明确要求）
3. 修改后必须运行 `./gradlew assembleDebug`
4. 单元测试通过后再提交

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
