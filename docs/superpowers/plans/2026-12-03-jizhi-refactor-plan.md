# 几枝 (JiZhi) 全量重构执行计划

**日期**: 2026-12-03
**对应方案**: `docs/superpowers/specs/2026-12-03-jizhi-refactor-design.md`
**分支**: `refactor/v2`（从 `feature_version` 切出）
**原则**: 每阶段独立可合并、CI 四关全绿才进下一阶段

---

## 阶段 0 · 基线（进行中）

### 改动清单

| 文件 | 改动 |
|---|---|
| `app/build.gradle.kts` | 签名改为读根目录 `keystore.properties`；`lint.abortOnError = true`；`compileSdk` 37 → 36 |
| `keystore.properties.example` | 新增：签名配置模板 |
| `.gitignore` | 新增 `keystore.properties` |
| `.github/workflows/ci.yml` | 新增 `ui-test` job（API 34 无头模拟器） |
| `.github/workflows/release.yml` | 重写：push→master 自动发版；`fetch-depth: 0`；生成 `keystore.properties`；changelog heredoc |
| `.github/workflows/release-on-push.yml` | 删除（逻辑并入 release.yml） |
| `gradle.properties` | 删除失效的 `android.suppressUnsupportedCompileSdk=36` |
| git 历史 | `git-filter-repo --replace-text` 清除 `Jz0001` |

### 验证

```bash
./gradlew assembleDebug testDebugUnitTest lintDebug
```

### 出口

- [x] 历史中无 `Jz0001`
- [x] 本地/CI 编译环境一致（compileSdk 36）
- [ ] 构建 + 单测 + lint 全绿
- [ ] 推送 `refactor/v2` 触发 CI

---

## 阶段 0.5 · 工具链升级

### 目标版本

见方案文档 §9「阶段 0.5 目标版本」表。**AGP 停在 8.13.2，不升 9.x。**

### 分三步，每步验证后再进下一步

**A. androidx 全家桶**

```bash
# gradle/libs.versions.toml
agp = "8.13.2"
composeBom = "2026.11.01"
coreKtx = "1.19.1"; appcompat = "1.8.0"; material = "1.14.0"
activityCompose = "1.13.0"; lifecycle = "2.11.1"
room = "2.8.5"; workManager = "2.12.0"; glance = "1.2.0"
datastore = "1.3.0"; startup = "1.2.0"
hiltNavigationCompose = "1.4.0"; hiltWork = "1.4.0"
navigationCompose = "2.10.2"     # 新增显式声明（原为传递依赖）
junitExt = "1.3.0"
# 删除 composeTesting 独立版本号，改由 BOM 管理
```

预期需要修：Material3 1.5.0 的 `@OptIn(ExperimentalMaterial3Api::class)` 可能变成多余（警告，不阻塞）；若某实验 API 被移除则改用稳定 API。

**B. Kotlin + KSP**

```bash
kotlin = "2.5.0"
ksp = "2.3.14"
```

**C. 序列化换栈**（与阶段 2 合并做，避免两次改动同一批文件）

```bash
# 移除 gson = "2.11.0"
kotlinxSerialization = "1.13.0"
retrofit = "3.0.0"; okhttp = "5.5.1"
# 新增 converter-kotlinx-serialization = "3.0.0"
```

### 验证

```bash
./gradlew assembleDebug testDebugUnitTest lintDebug
```

---

## 阶段 1 · 护栏（模块化 + 纯逻辑单测）

### 1.1 建模块骨架

```
core/model/          ← kotlin("jvm")，零 Android 依赖
core/data/           ← com.android.library
```

`settings.gradle.kts` 加 `include(":core:model")`、`include(":core:data")`。
依赖方向固定为 `:app → :core:data → :core:model`。

### 1.2 迁入 `:core:model`

| 新文件 | 来源 | 说明 |
|---|---|---|
| `PoemType.kt` | `data/PoemType.kt` | 只保留枚举 |
| `PoemTypeDetector.kt` | `data/PoemType.kt` | 判定逻辑重写 |
| `LineBreakMode.kt` | `data/WidgetPreferences.kt` | 枚举迁出 |
| `LineFormatter.kt` | `data/PoemFormatter.kt` | 三档换行唯一实现 |
| `Highlighter.kt` | `ui/detail/DetailScreen.kt` | 精确 span 高亮 |
| `Sentence.kt` | `data/local/SentenceEntity.kt` | 领域模型 |
| `FontOption.kt` | `data/WidgetPreferences.kt` | 字体选项（去掉 Typeface 依赖） |
| `resources/ci_titles.json` | `tools/build_ci_titles.py` 生成 | 词牌库 |

### 1.3 词牌库生成

```bash
python3 tools/build_ci_titles.py \
  --source app/src/main/java/com/jizhi/data/PoemType.kt \
  --output core/model/src/main/resources/ci_titles.json
```

产物基线：**1237 个唯一词牌、零重复、272 条别名、含 38 个补齐项**。

### 1.4 判定逻辑重写要点

```
规则1：标题 == 词牌名，或以「词牌名 + 分隔符」开头 → 词
      ← 关键修正：不再要求标题带「·」（修 P6）
规则2：正文句长方差 > 2 且行数 ≥ 2 → 词
```

按长度分桶预计算 `Map<Int, Set<String>>`，消除现有 1356 次 `startsWith` 的 O(n) 遍历。

### 1.5 单测（纯 JVM，无 Robolectric）

| 测试类 | 断言 |
|---|---|
| `PoemTypeDetectorTest` | `detect("好事近", ...)` == CI；`detect("静夜思", ...)` == POEM；别名；方差边界 2 vs 3 |
| `CiTitlesResourceTest` | 资源可加载；`titles` 零重复；含 38 项；`variants` 键都在 `titles` 中 |
| `LineFormatterTest` | 三档换行输出 |
| `HighlighterTest` | 精确 span；带标点错位命中；未命中回退 |

### 出口

- [ ] `:core:model` 单测全绿
- [ ] `:app` 行为不变（同一 API 返回下主屏/详情页显示一致）

---

## 阶段 2 · 数据层

### 2.1 序列化换栈

- 移除 `gson` 依赖，`SentenceResponse` 等改 `@Serializable`
- Retrofit 换 `retrofit2-kotlinx-serialization-converter`
- 删除 `proguard-rules.pro` 中全部 Gson 规则
- `HttpLoggingInterceptor` 在 release 关闭 BODY 级别

### 2.2 Room

- `Converters` 改为 JSON 编解码，**不做旧格式兼容**（已确认忽略旧用户）
- Room `version` 1 → 2，`fallbackToDestructiveMigration()`
- `exportSchema = true`，schema 提交到 `core/data/schemas/`
- 删除 `SentenceEntity.originContent` / `.translate` / `.isFromWidget` / `.hasOriginContent` / `.hasTranslate`
- 删除 `Constants.CONTENT_SEPARATOR` / `TAG_SEPARATOR`

### 2.3 存储统一

| 存储 | 内容 |
|---|---|
| `tokenDataStore` | API token |
| `settingsDataStore` | 小组件今日缓存 + 全部用户设置 |

**删除**：`WidgetConfig` 整类及其 `toJson`/`parseWidgetConfigFromJson`、`WidgetSize` 枚举、`WidgetPreferences` 中相关方法。

### 2.4 Repository 拆分

```
SentenceService     网络 + 落库（无 Context 依赖）
WidgetCache         小组件缓存读写
SettingsRepository  用户设置读写
```

删除 `data/remote/JinrishiciClient`（手写 Retrofit object）。

### 出口

- [ ] `ConvertersTest` / `SentenceDaoTest` 绿
- [ ] Room schema 导出文件入库
- [ ] 无 `hashCode()` 作配置键、无 `WidgetConfig`

---

## 阶段 3 · 功能修复

| # | 修复 | 文件 |
|---|---|---|
| P1 | 「换一句」= 历史随机；「刷新」= 拉今日 | `MainScreen` / `MainViewModel` |
| P2 | 周期换算：`(hours*60).roundToInt().coerceAtLeast(15)` | `SentenceUpdateWorker` |
| P5 | 精确 span 高亮 | `Highlighter` + `DetailScreen` |
| P6 | 判定逻辑修正 | `PoemTypeDetector` |
| P7 | 字体真正接通（`CompositionLocal`） | `ui/theme` + 三个 Screen |
| P9 | 移除 `AppCompatDelegate` 死代码 | `LocaleManager` |
| P13 | 启用 `deleteOldData`，**新增「历史保留条数」设置项（默认 500）** | `SettingsRepository` + `SettingScreen` |
| P15 | 换行统一到 `LineFormatter` | `MainScreen` / `DetailScreen` |

### 顺带修正文案

`strings.xml` 的「自定义字体将应用于整个应用，包括……小组件」→ 改为「……首页、详情页与历史记录；小组件仅支持系统字体」（Glance 不支持自定义 ttf）。

### 出口

- [ ] 单测全绿
- [ ] 手工验收清单全过（见下）

#### 手工验收清单

- [ ] 打开 App 显示今日句；点「换一句」得到**不同的历史句**且不发网络请求
- [ ] 点「刷新」重新拉取今日句
- [ ] 详情页：**只有短句本身**加粗，整句不整段加粗
- [ ] 详情页标题「好事近·xxx」按词排版；标题「好事近」也按词排版
- [ ] 设置选 15 分钟 → 不崩；Worker 周期为 15 分钟
- [ ] 设置选自定义字体 → 主屏/详情/历史字体变化
- [ ] 设置改历史保留条数 → 超出部分被清理
- [ ] 切语言 → 全应用文案切换（API 24 设备）

---

## 阶段 4 · 小组件与收尾

- [ ] 小组件按全局配置渲染（颜色/字号/字体），删除 `id.hashCode()` 键
- [ ] 小组件点击 → 打开 App 显示**小组件上那一句**并同步为主屏当前句
- [ ] 删除全部死代码（`getRecentSentences`、`caps/`、过期 import）
- [ ] README 重写（对齐实际功能，修正「多尺寸小组件」等不实承诺）
- [ ] CI 四关全绿

---

## 每次提交的固定动作

```bash
git diff --stat                 # 核对影响范围（GitNexus MCP 当前未连接，无法跑 gitnexus_detect_changes）
./gradlew assembleDebug testDebugUnitTest lintDebug
```

提交信息遵循仓库现有风格：`<feat>[模块]：描述` / `docs: 描述`。
