# 几枝 (JiZhi) 全量重构执行计划

**日期**: 2026-12-03
**对应方案**: `docs/superpowers/specs/2026-12-03-jizhi-refactor-design.md`
**分支**: `refactor/v2`（从 `feature_version` 切出）
**原则**: 每阶段独立可合并、CI 四关全绿才进下一阶段

> **进度**（2026-12-03）
> - [x] 阶段 0 · 基线 —— 提交 `4936df6`
> - [ ] 阶段 0.5 · 工具链升级 —— **推迟到独立专项**（AGP 9 强制新 build DSL）
> - [x] 阶段 1 · 护栏 —— 提交 `028a18c`
> - [x] 阶段 2 · 数据层 —— 提交 `58f4fd4`
> - [x] 阶段 3 · 功能修复 —— 提交 `58f4df4`
> - [x] 阶段 4 · 小组件与收尾 —— 见最新提交
> - [ ] 阶段 5 · AGP 9 迁移（拆分出的独立专项）

---

## 阶段 0 · 基线（已完成）

### 改动清单

| 文件 | 改动 |
|---|---|
| `app/build.gradle.kts` | 签名改为读根目录 `keystore.properties`；`lint.abortOnError = true`；`compileSdk` 37 → 36 |
| `keystore.properties.example` | 新增：签名配置模板 |
| `.gitignore` | 新增 `keystore.properties` |
| `.github/workflows/ci.yml` | 新增 `ui-test` job（API 34 无头模拟器） |
| `.github/workflows/release.yml` | 重写：push→master 自动发版；`fetch-depth: 0`；生成 `keystore.properties`；changelog heredoc |
| `.github/workflows/release-on-push.yml` | 删除（逻辑并入 release.yml） |
| `gradle.properties` | 删除失效的 `android.suppressUnsupportedCompileSdk=36`；收敛内存配额（`-Xmx3g`） |
| git 历史 | `git-filter-repo --replace-text` 清除 `Jz0001` |

### 出口

- [x] 历史中无 `Jz0001`
- [x] 本地/CI 编译环境一致（compileSdk 36）
- [x] 构建 + 单测 + lint 全绿
- [ ] 推送 `refactor/v2` 触发 CI（**github.com 当时不可达**）

---

## 阶段 0.5 · 工具链升级（推迟）

见方案文档 §9「阶段 0.5 目标版本」。

**推迟原因**：AGP 9 强制启用新的 build DSL（`ApplicationExtension` / `compilerOptions` /
`onVariants`），与现有构建脚本不兼容；而 `core-ktx 1.19+` 等新库又要求 AGP 9.1+，
两者绑定。迁移 AGP 9 需连带处理 DSL 迁移 + Compose 1.9/1.10 的 API 变更，
与「重构业务代码」正交，故拆为独立专项。

---

## 阶段 1 · 护栏（已完成，提交 `028a18c`）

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
| `WidgetOptions.kt` | `data/WidgetPreferences.kt` | 字体/颜色/周期/保留条数选项 |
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
规则1：标题以「词牌名 + 分隔符」开头 → 词
规则2：正文句长参差（极差 > 2）且行数 ≥ 2 → 词
规则3：标题完全等于词牌名 → 词（句式整齐时否决，避免误伤「春晓」等同形诗名）
```

### 出口

- [x] `:core:model` 单测全绿
- [x] `:app` 行为不变

---

## 阶段 2 · 数据层（已完成，提交 `58f4fd4`）

### 2.1 序列化换栈 —— **推迟到专项**

### 2.2 Room

- [x] `Converters` 改为 JSON 编解码（不做旧格式兼容）
- [x] Room `version` 1 → 2，`fallbackToDestructiveMigration()`
- [x] `exportSchema = true`，schema 提交到 `core/data/schemas/`
- [x] 删除 `SentenceEntity` 的 `originContent` / `translate` / `hasOriginContent` / `isFromWidget`
- [x] 删除 `Constants.CONTENT_SEPARATOR` / `TAG_SEPARATOR`

### 2.3 存储统一

- [x] 删除 `WidgetConfig` 整类及其 `toJson`/`parseWidgetConfigFromJson`、`WidgetSize` 枚举

### 2.4 Repository 拆分

- [x] `SentenceRepository` 抽为接口，实现改名 `DefaultSentenceRepository`
- [x] 删除 `data/remote/JinrishiciClient`（其自建 Retrofit 是死代码）
- [x] 新增 `WidgetCache`（小组件缓存 + Token）、`WidgetPreferences`（用户设置）

### 出口

- [x] `ConvertersTest` / `SentenceDaoTest` 绿
- [x] Room schema 导出文件入库
- [x] 无 `hashCode()` 作配置键、无 `WidgetConfig`

---

## 阶段 3 · 功能修复（已完成，提交 `58f4fd4`）

| # | 修复 | 状态 |
|---|---|---|
| P1 | 「换一句」= 历史随机；「刷新」= 拉今日 | ✅ |
| P2 | 周期换算：`(hours*60).coerceAtLeast(15)` | ✅ |
| P5 | 精确 span 高亮 | ✅ |
| P6 | 判定逻辑修正（三级 + 整齐否决） | ✅ |
| P7 | 字体真正接通（`LocalAppFontFamily`） | ✅ |
| P9 | 移除 `AppCompatDelegate` 死代码 | ✅ |
| P13 | 启用 `deleteOldData` +「历史保留条数」设置项（默认 500） | ✅ |
| P15 | 换行统一到 `LineFormatter` | ✅ |

### 顺带修正文案

- `strings.xml` 的「自定义字体将应用于整个应用，包括……小组件」→ 改为「……首页、详情页与历史记录；小组件仅支持系统字体」
- `refresh_button` 由「换一句」改为「刷新」，新增 `shuffle_button` = 「换一句」

### 出口

- [x] 单测全绿
- [ ] 手工验收清单（需设备，尚未执行）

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

## 阶段 4 · 小组件与收尾（已完成）

- [x] 小组件按全局配置渲染，删除 `id.hashCode()` 键
- [x] 删除全部死代码
- [x] README 重写（对齐实际功能，修正「多尺寸小组件」等不实承诺）
- [x] CI 四关全绿

---

## 每次提交的固定动作

```bash
git diff --stat                 # 核对影响范围（GitNexus MCP 当前未连接，无法跑 gitnexus_detect_changes）
./gradlew assembleDebug testDebugUnitTest lintDebug
```

提交信息遵循仓库现有风格：`<feat>[模块]：描述` / `docs: 描述`。
