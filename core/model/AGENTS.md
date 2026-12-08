# JiZhi 领域模型层

**目录**: `core/model/src/main/kotlin/com/jizhi/core/model/`

## OVERVIEW

纯 Kotlin/JVM 模块，**零 Android 依赖**。存放与应用框架无关的领域逻辑，便于毫秒级单测。

## 代码结构

```
core/model/src/main/kotlin/com/jizhi/core/model/
├── Sentence.kt           # 领域模型（UI 层唯一认识的诗句类型）
├── PoemType.kt           # 诗 / 词 枚举
├── PoemTypeDetector.kt   # 诗词判定
├── LineBreakMode.kt      # 换行模式枚举
├── LineFormatter.kt      # 三档换行（唯一实现）
├── Highlighter.kt        # 短句精确高亮（定位区间）
├── TextHighlighter.kt    # 高亮片段切分（带高亮区间的分段）
├── ColorParser.kt        # ARGB 颜色字符串解析
├── ColorPalette.kt       # 取色器色盘（12 色相 × 4 档 + 34 传统色）与 HSL 互转
├── ColorRole.kt          # ColorScheme 角色枚举 + PaletteColors
├── PaletteId.kt          # 配色标识（壁纸 / 六套预设 / 自定义）
├── PresetPalettes.kt     # 六套中国传统色种子
├── ThemeSeeds.kt         # 四个种子色
├── ThemeMode.kt          # 亮暗模式（跟随系统 / 浅 / 深）
├── Contrast.kt           # WCAG 对比度（相对亮度、比值、可读性）
├── WidgetOptions.kt      # 字体 / 颜色 / 更新周期 / 保留条数选项（字面量唯一来源）
├── FontId.kt            # 字体 id（持久化标识）与系统字族名常量
├── CiTitlesLoader.kt     # 词牌库加载（classpath 资源）
└── resources/ci_titles.json   # 词牌库（1237 条 + 272 条别名映射）
```

## WHERE TO LOOK

| 任务 | 文件 |
|------|------|
| 诗词判定 | `PoemTypeDetector.kt` |
| 换行规则 | `LineFormatter.kt` |
| 短句高亮定位 | `Highlighter.kt` |
| 高亮片段切分 | `TextHighlighter.kt` |
| 词牌名增补 | `resources/ci_titles.json` |
| 颜色解析 | `ColorParser.kt` |
| 取色器色盘 | `ColorPalette.kt` |
| 配色角色定义 | `ColorRole.kt` |
| 传统色预设 | `PresetPalettes.kt` |
| 字体 id 与系统字族名 | `FontId.kt` |
| 种子色 | `ThemeSeeds.kt` |
| 对比度计算 | `Contrast.kt` |
| 设置项选项表 | `WidgetOptions.kt` |

## CONVENTIONS

### 纯函数优先
本模块只放**不依赖 Android SDK** 的逻辑。凡是需要 Context、View、DataStore
的，一律放到 `core/data` 或 `app`。

### 领域模型下沉
`Sentence` 是 UI 层唯一认识的诗句类型 —— Room 实体（`core:data` 的 `SentenceEntity`）
与网络 DTO 都属于存储细节，不允许越过 `core:data` 边界。
字段与 `SentenceEntity` 一一对应，映射是纯字段搬运。

### 本地化不在本层
本模块拿不到 `R.string`，因此：

- 本层只保留**数值与稳定标识**（`LineBreakMode` / `UpdateIntervalOptions` /
  `HistoryKeepCountOptions` / `WidgetColors` 色值 / `FontId` 字体 id）
- `FontId` 的值是**持久化契约** —— 写进 DataStore 的字体 id 只能追加不能改名，
  改名会让老用户已保存的设置失效
- 显示名集中在 `app/ui/theme/ThemeLabels.kt`，由 app 层按当前语言解析
- 缺失的标题 / 朝代 / 作者以**空串**承载，由 app 层渲染时补兜底文案

### 词牌库
- 数据在 `resources/ci_titles.json`，不在代码里
- 结构：`titles`（唯一裸词牌名数组）+ `variants`（别名 → 规范名）
- 清洗过程可用 `tools/build_ci_titles.py` 重现
- **验收锚点**：`CiTitlesResourceTest` 断言零重复、必含 38 个高频词牌

### 诗词判定
三级规则，顺序不可调换：
1. 标题以「词牌名 + 分隔符」开头 → 词（最可靠，API 对词一律返回「词牌·首句」）
2. 正文句长参差（极差 > 2）且行数 ≥ 2 → 词
3. 标题完全等于词牌名 → 词，**但句式整齐时不生效**（避免误伤「春晓」「相思」等同形诗名）

> 判定必须传入**全文**。短句只有一行，无法据此判断句式是否整齐。

### 短句高亮
`Highlighter` 负责在原文中定位短句的字符区间 —— 难点是标点错位：
短句 "帘外五更风，消受晓寒时节。" 出现在更长的全文行里时，
去掉标点后的字符索引与原文并不一一对应。解法是把短句的字符序列用
「允许标点/空白插入」的正则串起来再匹配。

`TextHighlighter` 负责**先在整行定位、再切分片段**。
若先按标点把行切成片段再拿短句去片段里找，短句必然比片段长，永远匹配不上。

## ANTI-PATTERNS

1. **禁止** 在本模块引入 Android 依赖
2. **禁止** 在本模块做 I/O 或网络访问
3. **禁止** 把词牌名硬编码在 Kotlin 文件里
4. **禁止** 在本模块引用 `R.string` 或任何 app 层资源
5. **禁止** 在本模块持有 Room 实体或网络 DTO 类型
6. **禁止** 在任何 git 操作里添加 AI 署名（提交信息、PR 描述、评论中的
   `Co-Authored-By: ...`、`Generated with [Claude Code]` 等共同作者或生成标记）
