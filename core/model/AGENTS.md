# JiZhi 领域模型层

**目录**: `core/model/src/main/kotlin/com/jizhi/core/model/`

## OVERVIEW

纯 Kotlin/JVM 模块，**零 Android 依赖**。存放与应用框架无关的领域逻辑，便于毫秒级单测。

## 代码结构

```
core/model/src/main/kotlin/com/jizhi/core/model/
├── PoemType.kt           # 诗 / 词 枚举
├── PoemTypeDetector.kt   # 诗词判定
├── LineBreakMode.kt      # 换行模式枚举
├── LineFormatter.kt      # 三档换行（唯一实现）
├── Highlighter.kt        # 短句精确高亮
├── ColorParser.kt        # ARGB 颜色字符串解析
├── WidgetOptions.kt      # 字体 / 颜色 / 更新周期 / 保留条数选项
├── CiTitlesLoader.kt     # 词牌库加载
└── resources/ci_titles.json   # 词牌库（1200+ 条）
```

## WHERE TO LOOK

| 任务 | 文件 |
|------|------|
| 诗词判定 | `PoemTypeDetector.kt` |
| 换行规则 | `LineFormatter.kt` |
| 短句高亮 | `Highlighter.kt` |
| 词牌名增补 | `resources/ci_titles.json` |
| 颜色解析 | `ColorParser.kt` |
| 设置项选项表 | `WidgetOptions.kt` |

## CONVENTIONS

### 纯函数优先
本模块只放**不依赖 Android SDK** 的逻辑。凡是需要 Context、View、DataStore
的，一律放到 `core/data` 或 `app`。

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

## ANTI-PATTERNS

1. **禁止** 在本模块引入 Android 依赖
2. **禁止** 在本模块做 I/O 或网络访问
3. **禁止** 把词牌名硬编码在 Kotlin 文件里
