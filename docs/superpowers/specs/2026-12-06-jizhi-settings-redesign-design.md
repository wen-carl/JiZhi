# 几枝 · 设置页与关于页重设计

**日期**: 2026-12-06
**项目**: JiZhi / 几枝 · 今日诗词
**基线**: `refactor/v2` @ `7d71dac`
**状态**: 待确认（grilling 共识整理稿）

---

## 1. 起因与根因

用户反馈：**设置页面（含所有子页面、关于页面）布局样式不够好看。**

这不是方向问题。`docs/superpowers/specs/2026-12-04-jizhi-ui-redesign.md` 已经定过整体方向
（「现代卡片 + 留白感」）并明确排除水墨路线（与六套传统色主题冲突）。问题在于
**那份规范从未铺到设置页与关于页**——12-04 的视觉验证表里，设置页只查了「文案全部英文」，
没查布局。

实测根因：

| # | 根因 | 证据 |
|---|---|---|
| 1 | 设置相关页面**零 `Card`**，与首页/详情/历史的卡片语言割裂 | `SettingScreen.kt` / `AboutScreen.kt` 全文无 `Card` |
| 2 | 主页只有 4 行 → 3 个二级页 → 9 个 BottomSheet，**最深 3 层** | `SettingSection` 仅 3 个取值；「数据与语言」页只有 2 项 |
| 3 | 尾部指示**两种并存**：二级页用 `KeyboardArrowRight`，弹层项用 `KeyboardArrowDown`，而弹层项右侧**已显示当前值** | `SettingScreen.kt:453-478`、`:605-622` |
| 4 | 所有行**无 leading 图标**，9 个选项靠纯文字扫读 | 同上 |
| 5 | 只有「诗词换行」有说明文案，其余项光秃秃一行 | `strings.xml:139-141` 是唯一一组 `_desc` |
| 6 | `SettingItemWithFontPreview` **名不副实**——实现与 `SettingItem` 逐行相同，没渲染任何预览 | `SettingScreen.kt:656-673` |
| 7 | 应用字体设置**对全局排版不生效**——`Type.kt` 三个 style 硬编码 `FontFamily.Default`，不跟随 `LocalAppFontFamily` | `Type.kt:11,18,25`；违反 `ui/AGENTS.md` 第 8 条 |
| 8 | 语言弹层状态存在 Composable 局部 `remember { mutableStateOf(false) }`，绕过 MVI | `SettingScreen.kt:1133`；违反 `ui/AGENTS.md` 第 9 条 |
| 9 | 自定义主题页 `SlotCard` 是手写 `Row` + 16dp 圆角 + `surfaceVariant.copy(alpha = 0.4f)`，与规范（20dp + `surfaceContainerHigh` + 1dp 描边）不符 | `CustomThemeScreen.kt:112-159` |
| 10 | 无 `Spacing` / `Shapes` 令牌；圆角与间距散落 4 个页面硬编码 | 全项目 16.dp×31、24.dp×20、20.dp×12… |

12-04 文档自己留了尾巴，也一并还掉：

> ### 遗留
> - 六个传统色主题下逐一走查仍建议做 —— 同一套层次参数在不同底色上观感可能不同

---

## 2. 目标 / 非目标

### 目标

1. 设置页与关于页**遵守 12-04 既定规范**（卡片 + 留白），与首页/详情/历史视觉一致。
2. 砍掉冗余层级：**点击深度从 3 层降到 2 层**，消除「只有 2 项的空页」。
3. 每个设置项**一眼可辨**：有图标、有说明、当前值明确。
4. 修掉 3 个既有功能缺陷（字体不生效、字体预览是空壳、语言绕过 MVI）。
5. 为设置类界面建立**可回归的视觉测试**基线。
6. 顺带还掉 12-04 遗留的六套传统色走查。

### 非目标

- 不新增任何设置项、不新增功能（不做反馈入口、不做设置搜索）。
- 不引入 `Switch`——9 个设置项**全是枚举值，没有布尔项**，Switch 无处可用。
- 不动首页/详情/历史的**布局**（`Type.kt` 字体修复会波及，需视觉回归但不重构）。
- 不推翻 12-04 的美学方向，不引入水墨/古典点缀。
- 关于页的「问题反馈」入口另立专项。

---

## 3. 案例调研（Q4）

调研对象：Now in Android（Google 官方 sample）、Bitwarden Android（高质量 M3 应用）。
原计划调研 4-6 个项目，因 API 用量限制中途失败，以下为已完成的两个 + 项目自身规范的交叉验证。

| 模式 | Now in Android | Bitwarden Android | 本方案 |
|---|---|---|---|
| 容器形态 | AlertDialog + 扁平行，**无卡片** | **分组卡片**（`CardStyle.Top/Middle/Bottom`） | 分组卡片 |
| 卡片圆角 | — | **仅组的外缘圆角**，组内行直角 | 同 |
| 组内分隔 | `HorizontalDivider` | divider，**缩进 16dp** 让开图标 | 同 |
| 组标题样式 | `titleMedium` | 有 | `titleSmall` + `onSurfaceVariant` |
| 行高 | 12dp padding | `defaultMinSize(minHeight = 60.dp)` | 60dp |
| leading 图标 | 无 | 24dp + 16dp 间距 + 中性色 | 同 |
| 说明文字 | 无 | 标题下 `bodyMedium` + secondary，间距 2dp | 同 |
| 当前值 | 不显示（靠 radio 选中态） | 右侧 `labelSmall` | 右侧 |
| 选择交互 | **同页 radio 列表**（`selectableGroup()` + 真 `RadioButton`），不用弹层 | — | 分级混合 |

**分歧的解释**：NiA 只有 4 项且是 Dialog 形态，所以扁平无卡片；Bitwarden 几十项且是页面，
所以分组卡片。**我们的情况（9 项、页面）贴近 Bitwarden**。

**关于页的反例**：Bitwarden 关于页**没有应用图标**（顶部被崩溃日志卡片占满）。本方案仍保留
加图标——多数应用（含国内主流）关于页都是「图标 + 名称 + 版本」，且「几枝」是安静的阅读型
应用，图标能建立「这是个完整 App」的感觉；Bitwarden 不加是因为其关于页是纯功能性的。

**不适用于内容型应用的模式**：NiA/Bitwarden 都假设「设置项是功能开关」；本应用是**内容型**，
所以不放顶部外观预览区（会与首页重复、喧宾夺主），改由设置行右侧的当前值 + 色块小预览表达。

---

## 4. 决策总表

| # | 决策 | 理由 |
|---|---|---|
| Q1 | 沿用 12-04 方向（现代卡片 + 留白感），规范补齐到设置页与关于页 | 既有决策已排除水墨路线；不新立方向 |
| Q2 | 全量重排：主页 + 3 分区页 + 9 弹层 + 关于页 | 共享同一套视觉语言才算「整套好看」 |
| Q3 | 允许改全局令牌（仅限修 `Type.kt` 字体跟随）；12-04 已定值不动 | 修 bug 的收益高于纯美化 |
| Q4 | 案例调研只提炼模式，不抄实现 | 照抄通用功能型设置页会引入无谓复杂度 |
| Q5 | **打平单页**：删 3 个分区路由，9 项一页分组展示；关于页保持独立路由 | 9 项放得下；消除空页与 3 层深度 |
| Q6 | **组标题 + 一张分组卡片包住整组**；圆角只在组的外缘，组内用缩进 divider | 12-04 卡片语言 + Bitwarden 印证 |
| Q7 | **当前值在右侧、不加箭头**；`KeyboardArrowRight` 只留给会换页的行 | 消除「文字 + 箭头」双重指示冗余 |
| Q8 | **加单色 leading 图标**（24dp，`onSurfaceVariant`） | 扫读定位；不用主题色（12-04 强调色约束） |
| Q9 | 关于页补应用图标 + 分组 + 隐私声明独立块 | 缺图标是最扎眼的「不像成品」信号 |
| Q10 | 纳入自定义主题页重做；取色页仅视觉对齐，不重构交互 | 自定义主题页明显违规范；取色页交互复杂，回归风险高 |
| Q11 | **分级混合**：3 项内联（亮暗/语言用分段按钮，换行用竖排 RadioButton），其余 6 项保留 BottomSheet | 3 项用 M3 官方控件少一跳；换行须保住说明文案 |
| Q12 | 修 `Type.kt` 字体跟随 **且** 字体选择器渲染样张 | 现状「应用字体」基本是摆设，属功能缺陷 |
| Q13 | 补 roborazzi 基线（项目已完整接入） | 设置页是纯布局改造，人工核对覆盖不全 |
| Q14 | 给**有歧义**的项加简短说明，其余不加 | 「历史保留条数」这种一看就懂的写说明是废话 |
| Q15 | 新建 `ui/components/` 通用包，命名不带 `Setting` 前缀 | 关于页与自定义主题页也要用；避免反向依赖 |
| Q16 | 拆 3 个提交 | 每个提交可独立编译、可单独回滚 |
| Q17 | 本次一并做六套传统色走查 | 12-04 自己开的口子；roborazzi 批量出图成本极低 |
| Q18 | 设置页顶部**不做**外观预览区 | 会与首页重复、喧宾夺主，违反留白感 |
| Q19 | 在当前工作区做，提交时精确暂存自己的 hunk | 与并发会话改动零文件重叠（除 2 个文件不同区域） |

---

## 5. 页面结构

### 5.1 设置主页（打平后）

```
LazyColumn(contentPadding = 16.dp 水平 / 24.dp 底部)
├─ SectionHeader「外观与阅读」
│  └─ AppCard
│     ├─ 行：亮暗模式   [内联 SegmentedButton：跟随系统 | 常亮 | 常暗]
│     ├─ 行：配色主题   青花瓷  ●(24dp 色块)
│     ├─ 行：应用字体   宋体    (标题用所选字体渲染)
│     └─ 行：诗词换行   [展开为竖排 RadioButton × 3，每项带说明]
├─ SectionHeader「小组件」
│  └─ AppCard
│     ├─ 行：更新频率        每天
│     ├─ 行：背景色          ●(24dp 色块)
│     └─ 行：文字色          ●(24dp 色块)
├─ SectionHeader「数据与语言」
│  └─ AppCard
│     ├─ 行：历史保留条数    500 条
│     └─ 行：语言            中文
└─ SectionHeader「关于」
   └─ AppCard
      └─ 行：关于几枝        版本 1.0.0   ›
```

「关于」是最后一条**会换页**的行，保留 `KeyboardArrowRight`。

### 5.2 组卡片内部

- 容器：`Card`，`RoundedCornerShape(20.dp)`，`containerColor = surfaceContainerHigh`，
  `border = 1dp outlineVariant`，无阴影。
  底色由 `surfaceContainerLow` 提到 `surfaceContainerHigh` 是**第二轮打磨**的决定：
  `surfaceContainerLow` 与页面背景的对比度只有 1.04–1.09（暗色下两者色值几乎相同），
  卡片只剩一根描边，「留白感」变成了「空」；详见 §5.6。
- 圆角只在**组的外缘**：实现为「一个 Card 包住整组」，组内行是直角，天然达成。
- 组内行之间：`HorizontalDivider`，`padding(start = 16.dp)`（让开图标列）。
- 组与组之间：24dp 留白（12-04「留白分隔」原则）。
- 组标题：`titleSmall` + `onSurfaceVariant`，与卡片间距 8dp，与上一组间距 24dp。

### 5.3 设置行（`SettingRow`）

| 元素 | 规格 |
|---|---|
| 行高 | `defaultMinSize(minHeight = 60.dp)`（Bitwarden 同款） |
| 内边距 | 水平 16dp / 垂直 12dp |
| leading 图标 | 24dp，`onSurfaceVariant`，与文字列间距 16dp |
| 标题 | `bodyLarge` + `onSurface`，与说明同处一个 Column |
| 说明 | `bodyMedium` + `onSurfaceVariant`，与标题同处一个 Column，左边缘**天然**对齐 |
| 当前值 | `labelLarge` + `onSurfaceVariant`，右侧，相对「标题+说明」**整组垂直居中** |
| 尾部图标 | 仅换页行用 `KeyboardArrowRight` |

结构与调研阶段选的参照物 **Bitwarden** 同款：
`[图标] [Column(标题, 说明)] [当前值]`，行 `verticalAlignment = CenterVertically`，
所以当前值永远相对「标题+说明」这一整组居中 —— 标题折行、有没有说明，都不跑偏。

两处配套约束：

- **图标与标题同一条中线**（行内 `Alignment.CenterVertically`）—— 拉丁文标题的
  行盒只有 19dp，比 24dp 的图标矮；挂到顶边会让图标比标题低半格。
- **只有一行内容时，标题在行内垂直居中**（外层 Column `Arrangement.Center`）——
  最小高度撑出的余量要上下各分一半，否则标题会往上飘半行。

> 曾经试过「当前值与标题同基线」的排法（当前值跟着标题走），
> 但那样当前值与副标题不在同一水平带，扫读时容易把它当成副标题的一部分；
> 且与 Bitwarden 的参照结构不符。已改回整组居中。

### 5.4 选择器形态（Q11 分级）

| 设置项 | 选项数 | 形态 |
|---|---|---|
| 亮暗模式 | 3 | **内联** `SingleChoiceSegmentedButtonRow` |
| 语言 | 3 | **内联** `SingleChoiceSegmentedButtonRow` |
| 诗词换行 | 3（带说明） | **内联**竖排 `RadioButton` 列表，每项标题 + 说明 |
| 历史保留条数 | 5 | BottomSheet（单选列表） |
| 配色主题 | 8 | BottomSheet（单选列表，每行带 24dp 色块 + 「以当前配色为基础自定义」行） |
| 更新频率 | 9 | BottomSheet（单选列表） |
| 应用字体 | 4 + N | BottomSheet（列表 + 每行字体样张） |
| 小组件背景色 | 12 | BottomSheet（色块网格） |
| 小组件文字色 | 8 | BottomSheet（色块网格） |

弹层内部统一：标题行、选项行 60dp、`RadioButton` + 文本、`selectableGroup()` 语义
（参考 NiA），选中态用真 `RadioButton` 而非 Check 图标。

### 5.5 关于页

```
LazyColumn
├─ 头部：应用图标（96dp，AppShapes.control 圆角）+ 应用名 headlineMedium + 版本/构建日期 bodyMedium
├─ SectionHeader「链接」+ AppCard
│  ├─ 行：了解更多   ›
│  ├─ 行：源代码     ›
│  └─ 行：开源许可   Apache-2.0  ›
├─ AppCard（无组标题，与上一张卡留 24dp）
│  └─ 行：检查更新   [有新版时 trailing 换「下载」TextButton；否则 Refresh 图标]
└─ 隐私声明（独立说明块，labelMedium + onSurfaceVariant）
```

### 5.6 设计打磨（第二轮，走查后追加）

六套传统色走查（§9）暴露出三个问题，逐一修掉：

| 问题 | 证据 | 决定 |
|---|---|---|
| 卡片与背景几乎同色，卡片「只剩一根描边」 | `surfaceContainerLow` vs `background` 对比度 1.04–1.09；暗色下亮度差 0.005 | 卡片底色改 `surfaceContainerHigh`（用户已确认） |
| 当前值与标题错开、夹在副标题那一带 | 预览图里「Follow Wallpaper」「Serif」与副标题同高 | 改成 Bitwarden 同款结构：`[图标] [Column(标题, 说明)] [当前值]`，当前值相对整组文字垂直居中（§5.3） |
| 六套传统色只靠名字认，胭脂与朱砂都是红 | 走查图里两套 primary 无法区分 | 配色弹层每行加 24dp 色块（该套配色的**种子主色**），名字 + 色块一起认 |

配套改动：

- 色块取**种子主色**（胭脂 #9D2933、青花 #1E5AA8），不取 tonal 派生色 ——
  暗色下 tonal 会把六套传统色变成一排淡色 pastel，认不出是哪一套；
  种子色本身就是那套传统色。
- 设置页「配色主题」行尾的色块与选择器**同源**（同一个「竹青」在两处必须是同一个颜色），
  跟随壁纸与自定义没有固定色，退回当前生效的主色。
- 「跟随壁纸」「自定义」两行没有固定色，留空位而不是给假色块。
- 配色弹层里 `CUSTOM` 单选项加副标题「当前生效的自定义配色」，
  与紧随其后的「以当前配色为基础自定义」（编辑入口）区分开 ——
  此前两处入口都叫「自定义」，分辨度不足（既有行为，本轮顺带还掉）。

---

## 6. 组件与令牌

### 6.1 新增 `ui/components/`

| 组件 | 职责 | 使用方 |
|---|---|---|
| `AppCard` | 卡片容器（20dp / surfaceContainerHigh / 1dp 描边 / 无阴影） | 设置、关于、自定义主题页 |
| `SectionHeader` | 组标题（`titleSmall` + `onSurfaceVariant`） | 设置、关于 |
| `SettingRow` | 图标 + 标题 + 说明 + 当前值 + 尾图标 | 设置、关于 |
| `GroupDivider` | 组内行之间的分隔线（左右各缩进 16dp，通栏于图标之前） | 设置、关于 |
| `SelectionSheet` | 弹层通用的单选面板（真 RadioButton + `selectableGroup`） | 设置（更新频率、保留条数两个弹层） |

**没有 `GroupCard` 组件** —— 「组标题 + 一张分组卡片」这组结构由各页自己拼：
`LazyColumn` 里标题是一个 `item`、卡片是另一个 `item`，两者各自可回收；
包成一个 `GroupCard` 反而会把标题和卡片绑成一个不可分割的回收单元。
所以 §5.1 结构图里的「GroupCard」只是结构称呼，对应 `SectionHeader` + `AppCard` 两个 `item`。

命名不带 `Setting` 前缀——`AppCard` / `SectionHeader` 关于页也要用。

### 6.2 新增令牌（`ui/theme/`）

```kotlin
object Spacing {
    val xs = 4.dp;  val sm = 8.dp;  val md = 16.dp
    val lg = 24.dp; val xl = 32.dp
}

object AppShapes {
    val card = RoundedCornerShape(20.dp)      // 与 12-04 的 20dp 卡片一致
    val control = RoundedCornerShape(12.dp)
}
```

**`AppShapes` 是 `object`，不接进 `MaterialTheme.shapes`。** 若接进去，会连带改变
`Button`（small）、`TextField`（extraSmall）、`AlertDialog`（extraLarge）的默认圆角，
波及已验收的首页/详情/历史 —— 违反「不动既有页面布局」的约束。只作显式引用，
全局 Material 行为不变。

12-04 已定的 20dp / 1dp 描边 **一个值都不改**；新增的是把散落的
16/24/20/8dp 收编成可查的令牌。

**唯一的例外是卡片底色**：`surfaceContainerLow` → `surfaceContainerHigh`（§5.6）。
12-04 定 `surfaceContainerLow` 时没有实测过它与背景的对比度，
走查发现暗色下两者几乎同色、卡片只剩描边 —— 这是要还的债，不是要守的规矩。
圆角（20dp）、描边（1dp `outlineVariant`）、无阴影这三条仍然照搬 12-04。

### 6.3 字体修复

`Type.kt` 的 `Typography` 从顶层 `val` 改为 `@Composable fun appTypography()`，
所有样式跟随 `LocalAppFontFamily.current`，让「应用字体」设置真正生效。
这是**唯一**的全局令牌值改动。

两处必须注意：

1. `LocalAppFontFamily.current` 只能在组合上下文里读，所以**不能**是顶层 `val`，
   必须是 `@Composable`。
2. 用 Material 3 1.5.0 的 `Typography(fontFamily = ...)` 次构造，让**全部**样式继承
   应用字体。只覆写原先那三个 style（`bodyLarge` / `titleLarge` / `labelSmall`）
   会做出「标题用衬线、按钮用黑体」的混搭。

**代价**：应用默认字体是 `serif`（宋体），`MainActivity` 现在已经在给
`LocalAppFontFamily` 传 Serif，只是 `Type.kt` 没跟着用。所以这次修复会让**全应用界面
文字从黑体变成宋体**。这是「应用字体」设置真正生效的必然结果，但它超出了设置页本身 ——
该改动单独成一个提交（`451d4ac`），视觉回归不通过时可回滚；
但**必须连同基线重录提交（`fcfef7c`）一起回滚**，只回滚代码会让基线图仍是宋体、
`verifyRoborazziDebug` 反而报红。

---

## 7. 结构改动

| 文件 | 改动 |
|---|---|
| `NavRoutes.kt` | 删 `SETTING_SECTION_PATTERN` 与 `settingSectionRoute()` |
| `SettingSection.kt` | **删除整个文件** |
| `NavGraph.kt` | 删分区 destination；保留 `SETTING` 与 `ABOUT` |
| `SettingScreen.kt`（1246 行） | 拆为 `SettingScreen.kt`（主页）/ `SettingSheets.kt`（弹层） |
| `SettingState.kt` | 删 3 个分区相关状态；语言弹层状态迁入（修 MVI 违规） |
| `SettingIntent.kt` | 删被内联取代的 3 个 `ShowXxxSheet`；新增 `SelectThemeMode` / `SelectLanguage` 等 |
| `SettingViewModel.kt` | 相应归约分支调整 |
| `AboutScreen.kt` | 按 5.5 重做；`AboutLinkRow` / `UpdateRow` 改用 `SettingRow` |
| `CustomThemeScreen.kt` | `SlotCard` 改用 `AppCard` + 20dp 圆角 |
| `ColorPickerScreen.kt` | 仅容器视觉对齐（圆角、卡片、间距），不动交互 |
| `Type.kt` | 字体跟随 `LocalAppFontFamily` |
| `ui/AGENTS.md` | 目录树加 `components/`；补组件约定 |
| `ARCHITECTURE.md` | 如涉及分层说明则同步 |

---

## 8. 实施计划（3 个提交）

> 实现计划见 **`docs/superpowers/plans/2026-12-06-jizhi-settings-redesign-plan.md`**
> （6 个 Task，按 TDD 逐步执行，每个 Task 独立提交与评审）。

### 提交 1 —— 令牌与通用组件

- 新增 `ui/theme/Spacing.kt`、`AppShapes`（`Type.kt` 内或独立 `Shapes.kt`）。
- 新增 `ui/components/`：`AppCard` / `SectionHeader` / `SettingRow` / `GroupCard`。
- 修 `Type.kt` 字体跟随 `LocalAppFontFamily`（独立 bug 修复，单独可回滚）。
- 更新 `ui/AGENTS.md` 目录树与约定。

### 提交 2 —— 设置页打平重排

- 删 `SettingSection` + 分区路由；`SettingScreen` 重写为主页。
- 9 个设置项按 5.1 分组落地，行按 5.3 渲染。
- 亮暗 / 语言 / 换行改为内联；其余 6 个弹层重做视觉（标题行、60dp 行高、真 RadioButton、
  `selectableGroup()`）。
- 字体选择器每行渲染样张；`SettingItemWithFontPreview` 名副其实。
- 语言弹层状态迁入 ViewModel。

### 提交 3 —— 关于页、主题页对齐与视觉基线

- 关于页按 5.5 重做（加应用图标、分组）。
- `CustomThemeScreen` 卡片化；`ColorPickerScreen` 容器对齐。
- roborazzi 基线：设置主页（浅色 + 深色）、关于页（浅色 + 深色）、配色 BottomSheet、
  字体 BottomSheet、亮暗内联分段按钮。
- 六套传统色 × 亮/暗走查，出图核对层次与对比度。

---

## 9. 测试与验收

### 自动化门禁

```bash
./gradlew test detekt lintDebug assembleDebug
./gradlew roborazzi            # 视觉回归
./gradlew connectedDebugAndroidTest
```

### 视觉基线

- 目录：`app/src/test/screenshots/`（项目既有约定，随代码提交）。
- 覆盖：设置主页（浅色 + 深色，含滚到底）、关于页（浅色 + 深色）、
  配色 BottomSheet、字体 BottomSheet（各浅色 + 深色）、
  六套传统色 × 亮暗 × 设置页/关于页 24 张走查图。
- 基线图属于「门禁必需的期望值」，提交时**必须在提交信息里说明**（项目约定：
  生成物不入库，但基线图可入库）。

**一处覆盖不到的地方**：字体 BottomSheet 基线盯不住「样张字形差别」——
样张文案是纯中文，而 Robolectric 的 android-all jar 里只有**一套** CJK 回退字体，
`FontFamily.Default` / `SansSerif` / `Serif` 对汉字全落到同一套字形上（逐像素相同）。
这张基线能盯住弹层布局、四行文案、选中态与添加入口；
**样张是否真的随字体变化，要到真机上看**（真机 sans-serif 走 Noto Sans CJK、
serif 走 Noto Serif CJK，是有差别的）。

**弹层基线怎么拍**：`ModalBottomSheet` 是独立的 Dialog 窗口，不在
`composeRule.onRoot()` 的组合树里 —— 用 `onRoot().captureRoboImage()` 只会拍到底下一片
空底色、弹层整个丢失。要用 `captureScreenRoboImage()`：它走 Espresso 的 roots oracle
拿到屏幕上所有窗口（Activity 窗口 + Dialog 窗口）按 z 序合成一张图，拍到的才是用户
真正看到的完整弹层（带 scrim、圆角上沿、拖拽柄）。

**PartiallyExpanded 锚点**：Material3 的 `ModalBottomSheet` 默认停在半屏
（内容高度 > 屏高一半时）。配色弹层内容约 630dp > 445dp，存在该锚点，
一打开只露出上半截 —— 这是真实行为不是缺陷，但基线要盯整张弹层，
所以测试里渲染后从标题处往上拖一下再出图。

### 六套传统色走查（Q17）

6 套传统色 × 亮/暗 = 12 种组合，逐个截图核对设置页与关于页的：
卡片与背景的层次是否可辨（12-04 记录 `surfaceContainerLow` 在暗色下与背景亮度差仅 0.005）、
描边是否有效、说明文字对比度是否达标（WCAG 4.5:1，阈值见 `Contrast.kt`）。

#### 走查结论（2026-12-06，Task 6 实测）

12 种组合已逐张出图核对（基线图：`app/src/test/screenshots/palette_<色>_light|dark_<setting|about>.png`），
对比度用 `core/model/.../Contrast.kt` 的 `ratio` 在 tonal 色板上实算：

| 检查项 | 结论 |
| --- | --- |
| 卡片与背景的层次 | 第一轮实测 `surfaceContainerLow` 与 `background` 的对比度仅 **1.04–1.09**（暗色下亮度差 0.005 左右，印证 12-04 的记录），**层次完全由 1dp `outlineVariant` 描边承担** → **第二轮已改**：`containerColor` 提到 `surfaceContainerHigh`（§5.6）。按新底色重录后实测 **1.16–1.17（亮）/ 1.28–1.30（暗）**，卡片已能从背景上浮起来，不再只靠描边撑层次 |
| 描边是否有效 | 有效。描边/卡片对比度 **1.38–1.39（亮）/ 1.53–1.54（暗）**、描边/背景 **1.61–1.62（亮）/ 1.97–1.99（暗）**；12 种组合下描边均可见，未与背景糊在一起 |
| 说明文字对比度（WCAG 4.5:1） | 达标。副标题 `onSurfaceVariant` 对卡片 **7.61–8.50**、对背景 **8.88–10.94**；标题 `onSurface` 对卡片 **11.11–14.05**，均远高于 4.5:1 |
| 分段按钮选中态 | 选中段底色取自 tonal 的 `secondaryContainer`，随配色变化（青花=浅蓝、胭脂/朱砂=粉红、竹青=浅绿、敦煌=浅蓝、秋香=浅黄），文字与底色对比正常 |
| 六套色的可分性 | 亮色下 primary 色块（靛蓝/胭脂红/朱砂红/竹绿/赭石/姜黄）基本互不混淆；**唯胭脂与朱砂都读作「红」**（种子 #9D2933 vs #C1352A）—— 这是 tonal 派生色在暗色下被冲淡后的结果；改用**种子主色**做色块后（§5.6），两者的色相/明度差（暗红 vs 朱红）足以分开。另敦煌的 secondary 种子是石青 #4A6E8A，故其分段按钮选中段是蓝灰色、与赭石主色不同源 —— 这是种子本身的设定，不是缺陷 |
| 窄屏（320dp） | **不纳入基线**：Robolectric 的字体度量失真会把英文文案逐字符折行（如 "traditio/nal"），录进基线等于把失真固化成期望值。窄屏由真机核对（AVD 320dp 逐项确认无截断），结果记在计划文档的验收章节 |
| 阻塞问题 | 无。第二轮把底色提到 `surfaceContainerHigh` 后，层次问题已消解；基线图已按新底色重录 |

---

## 10. 风险

| 风险 | 缓解 |
|---|---|
| 亮暗模式内联分段按钮在窄屏（360dp）挤 | 3 段中文各 3-4 字，`labelLarge` 约 56dp + 内边距，单段 ≈ 80dp，328dp 可容纳；必要时降 `labelMedium` |
| 换行模式内联展开使卡片过高 | 页面可滚动；卡片高度由「行数」决定而非固定值 |
| `Type.kt` 字体修复波及首页/详情/历史 | 这是**修复**（现状设置无效）；需做视觉回归，若发现排版走样可单独回滚该文件 |
| 与并发会话（小组件数据源重构）的改动冲突 | 主体零文件重叠；`NavGraph.kt` / `ui/AGENTS.md` 两处不同区域，提交时用 `git apply --cached` 精确暂存自己的 hunk |
| 删除分区路由影响深链 | 确认无外部深链指向 `setting/{section}`；该路由是内部构造，不对外暴露 |
| roborazzi 基线在字体修复后大面积失效 | 提交 3 统一重录基线 |

---

## 11. 留给实现者

- 各设置项的具体图标选择（Material Icons Extended，24dp 单色）。
- 组标题与卡片的精确间距（建议组标题下 8dp、组间 24dp，最终以截图为准）。
- 内联分段按钮在深色模式下的对比度微调。
- 弹层标题的具体措辞（复用现有 `select_*` 字符串）。
