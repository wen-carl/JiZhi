# 几枝 · UI 视觉改造设计

**日期**: 2026-12-04
**项目**: JiZhi / 几枝 · 今日诗词
**基线**: `refactor/v2` @ `57f07d9`
**状态**: 已实施

---

## 1. 起因

用户提出四个问题：

1. 状态栏没有沉浸，主题色显示出来很突兀
2. 详情页中突出显示摘要句子没有突出显示
3. 历史页面每一条显示不美观
4. 整体 UI 是否有更加美观的设计

## 2. 根因（实测，非推测）

| # | 根因 |
|---|---|
| 1 | `MainActivity` 已调 `enableEdgeToEdge()`，但 `Theme.kt` 又用 `window.statusBarColor = colorScheme.primary` **强行覆盖**成纯主题色 → 状态栏成为一条纯色带，与内容硬边分割 |
| 2 | 高亮是在**按标点切分后的片段**上找短句 —— 片段比短句短，正则必然失配，**高亮完全不出现**。且即使匹配上也仅加粗，视觉上不"突出" |
| 3 | 历史页虽已是卡片，但 `containerColor = surface`（与背景几乎同色）+ 2dp elevation → 灰扑扑；标题还用 `primary` 色文字；底部三个裸图标无语义无主次 |
| 4 | 主屏 24dp 圆角 / 4dp elevation，历史页 16dp / 2dp —— 两者不统一 |

---

## 3. 决策

| 项 | 决策 | 理由 |
|---|---|---|
| Q1 状态栏 | **完全透明**（删掉 `statusBarColor` 覆盖），只保留图标明暗切换 | 一行删除即消除突兀；状态栏显示页面背景色（浅=纸白/深=墨黑），自然融入 |
| Q2 整体方向 | **现代卡片 + 留白感** | 单屏一诗是这个 App 区别于普通阅读 App 的核心；Material 原生卡片控件味太重，水墨极简又与刚做完的六套传统色主题冲突 |
| 高亮表现 | **主题色 + 加粗**双重强调 | 纯加粗在衬线字体下不明显；主题色在六套配色下都清晰；不用底色块（会在竖排诗句里切碎行） |
| 卡片层次 | **0dp 阴影 + 1dp `outlineVariant` 描边** + `surfaceContainerLow` 底 | 实测暗色模式下 `surfaceContainerLow` 与背景亮度差仅 **0.005**，肉眼几乎不可辨 —— 去掉阴影后卡片完全融进背景。描边在深浅模式下都有效 |
| 强调色 | 只留给**收藏**与**高亮** | 标题回到 `onSurfaceVariant`，避免到处是彩色 |

---

## 4. 实施

### 4.1 状态栏沉浸

- `app/ui/theme/Theme.kt`：删除 `window.statusBarColor = colorScheme.primary.toArgb()`，仅保留 `isAppearanceLightStatusBars = darkTheme`
- 各页 `TopAppBar` 背景改为 `Color.Transparent`，与内容区连成一体

### 4.2 高亮修复（核心）

新增 `core/model/TextHighlighter.kt`：

```kotlin
object TextHighlighter {
    fun splitSegments(
        line: String,
        highlight: String,
        mode: LineBreakMode
    ): List<HighlightedSegment>
}
```

**关键点**：必须**先在整行上定位短句，再切分**。否则片段比短句短，永远匹配不上。

配套修 `core/model/Highlighter.kt`：`find` 匹配到的区间**向后扩展纳入尾部标点**（正则构造时过滤掉了标点，导致短句末尾的「。」被切成独立片段，换行时断开）。

`DetailScreen` 改用 `TextHighlighter.splitSegments` + `highlightStyle(segment)`（主题色 + 加粗）。

### 4.3 卡片统一

| 页面 | 圆角 | 阴影 | 描边 | 底色 |
|---|---|---|---|---|
| 主屏 | 20dp | 0dp | 1dp outlineVariant | surfaceContainerLow |
| 详情页（4 张） | 20dp | 0dp | 1dp outlineVariant | surfaceContainerLow |
| 历史页 | 20dp | 0dp | 1dp outlineVariant | surfaceContainerLow |

### 4.4 历史页操作行

三个裸图标 → **主次分明**：
- 收藏 → `FilledTonalIconButton`（主操作，选中态有填充）
- 更新到小组件 → `OutlinedIconButton`（次要操作）
- 删除 → `IconButton` 靠右

### 4.5 留白与层次

| 位置 | 调整 |
|---|---|
| 主屏诗句与出处之间 | 删除 1dp 分割线，改为 28dp 留白分隔（视觉更安静） |
| 主屏标题 | 18sp → 19sp，与作者间距 4dp → 6dp |
| 历史卡片内边距 | 16dp → 20dp |
| 历史卡片标题与正文 | 12dp → 10dp |
| 历史卡片正文与操作行 | 12dp → 16dp |
| 详情页次级标题（翻译/推荐理由/标签） | `titleSmall/Medium` + `SemiBold` → `labelLarge` + `onSurfaceVariant` |
| 详情页标签 chip | 文字色改为 `onSurfaceVariant` |

---

## 5. 测试

新增 `core/model/src/test/.../TextHighlighterTest.kt`（7 个）：

- 短句在行首时整段高亮
- 高亮区间指向短句本身
- 强制换行时短句拆成多段但每段仍高亮，拼回还原短句
- 短句不在该行时不产生高亮
- 短句在行中间时前后都有内容
- 空高亮走普通切分
- 整行即短句时整段高亮

`HighlighterTest` 的 3 处旧断言按新行为（区间含末尾标点）更新。

---

## 6. 视觉验证（2026-12-04，Pixel_10a / Android 17）

已在模拟器上实际运行并逐页截图核对：

| 项 | 结果 |
|---|---|
| 状态栏沉浸（浅色 / 深色） | ✅ 状态栏与页面底色融为一体，图标明暗正确 |
| 详情页高亮 | ✅ 短句为主题色 + 加粗，其余正文为常规色 |
| 历史页卡片 | ✅ 细描边 + 收藏实心圆 + 小组件描边圆 + 删除靠右 |
| 主题切换（朱砂） | ✅ 按钮与描边立即变为朱砂色系 |
| 设置页文案 | ✅ 全部英文（发现并修复了 9 处硬编码中文） |
| 自定义主题页 | ✅ 4 槽位正确带入当前配色种子色 |
| 色盘页 | ✅ 48 色基础色板 + 34 种传统色（带中文名） |
| 取色器页 | ✅ 色相彩虹 / 饱和度红→灰 / 明度黑→红→白 |
| RGB 页 | ✅ 三通道「黑→纯色」渐变 + 十六进制双向同步 |

### 视觉验证发现并修复的问题

1. **详情页遗留分割线** —— 主屏已改为留白分隔，详情页遗漏
2. **取色器三个滑块无标签、轨道无渐变** —— 用户无从判断哪个是色相/饱和度/明度
3. **RGB 滑块轨道用主题色** —— 改为每通道「黑→纯色」渐变

### 遗留

- 六个传统色主题下逐一走查仍建议做 —— 同一套层次参数在不同底色上观感可能不同

### 传统色名的本地化（已处理）

34 种传统色的名称在英文环境下原本仍是中文，混在英文界面里很突兀。
《中国传统色》有官方英译，故做本地化：

- `core/model/ColorPalette.traditionalColors` 的首项由中文名改为**字符串资源 key**
  （`tc_0` … `tc_34`），core:model 是纯 JVM 模块、无法引用 app 的 `R.string`
- app 侧新增 `ui/customtheme/TraditionalColorLabels.kt`，按 key 映射到 `R.string.tc_*`
- 新增 70 条字符串资源（35 组中英）

| 中文 | 英文 | 中文 | 英文 |
|---|---|---|---|
| 胭脂 | Rouge | 朱砂 | Cinnabar |
| 黛 | Charcoal Blue | 墨 | Ink |
| 天青 | Sky Blue | 石青 | Azurite |
| 群青 | Ultramarine | 月白 | Moon White |
| 缥色 | Pale Blue | 苍筤 | Celadon |
