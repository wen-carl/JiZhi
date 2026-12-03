# 几枝 · 主题系统设计（亮暗模式 + 传统色预设 + 自定义主题）

**日期**: 2026-12-03
**项目**: JiZhi / 几枝 · 今日诗词
**基线**: `refactor/v2` @ `50c8e56`
**状态**: 待确认

---

## 1. 需求与目标

新增完整的主题系统：**亮暗模式切换** + **多套 Material 配色预设（中国传统色）** + **完全自定义主题**（色盘 + 取色器 + RGB 输入）。

### 1.1 设计原则

| 原则 | 说明 |
|---|---|
| **两个正交维度** | 「亮暗模式」与「配色主题」互不干涉 —— 可组合出「常暗 + 青花瓷」等组合 |
| **少而精的槽位** | 用户只选 4 个槽位，其余 80+ 个 ColorScheme 角色由算法派生，保证对比度与一致性 |
| **所见即所得** | 选色过程实时预览，不落盘；取消即回滚 |
| **与小组件解耦** | 小组件配色是独立设置，不受 App 主题影响（Glance 独立进程） |

---

## 2. 调研结论（实测，2026-12-03）

| 事实 | 影响 |
|---|---|
| Material3 **1.3.1**（BOM 2024.10.01）可用 | — |
| `ColorScheme` 有 **85 个角色** getter | 全暴露给用户不可行 |
| `TonalPalette` 的构造函数是 **internal** | ❌ 无法用它从种子色生成 palette |
| `dynamicLightColorScheme31(TonalPalette)` 是 public 但需要 `TonalPalette` 实例 | ❌ 死路 |
| `com.google.android.material:material-color-utilities`（独立 artifact）在 Google Maven 与 Maven Central 均 **404**，腾讯镜像超时 | ❌ 该 artifact 拿不到 |
| **`com.google.android.material:material:1.12.0`（项目已在依赖中）内置了 `com.google.android.material.color.utilities` 完整包** | ✅ **官方 HCT 算法可用，零新增依赖** |

### 2.1 关键发现：官方 HCT 算法已内置

`material:1.12.0` 的 aar 内含 `color/utilities/` 全套（实测 javap 确认，均为 public）：

| 类 | 作用 | 关键 API |
|---|---|---|
| `Hct` / `HctSolver` / `Cam16` | CAM16 色相求解（HCT 核心） | `Hct.fromInt(int)` |
| `TonalPalette` | 从种子色生成 13 级色调阶梯 | `fromHct(Hct)`、`tone(0..100)` |
| `CorePalette` | 一次生成六组色板 | `of(int)`、`contentOf(int)` |
| `DynamicScheme` / `SchemeTonalSpot` | 一站式方案 | public 构造 + public final palette 字段 |
| `Contrast` | 对比度 | `ratioOfYs`、`ratioOfTones` |
| `ColorUtils` | ARGB 分量拆解 | `redFromArgb` 等 |

> 独立的 `material-color-utilities` artifact 只是同一份代码的单独发布版，
> 反而取不到；**直接用 `material` 里的即可**。

### 2.2 实测输出（主色种子 `#1E5AA8` 青花瓷）

```
亮色  primary=235EAC  onPrimary=FFFFFF  surface=F7FAFC  onSurface=181C1E
      对比度 primary/onPrimary = 6.43   primary/surface = 6.13   (均 ≥ 4.5 ✓)
暗色  primary=AAC7FF  onPrimary=002F64  surface=101416  onSurface=E0E3E5
      对比度 primary/onPrimary = 7.75   primary/surface = 10.87  ✓
```

**技术路线**：

- **自定义主题** → 用官方 `TonalPalette` 从 4 个种子色分别派生
- **6 套预设** → 同样走派生器（种子色取自中国传统色），保证亮暗协调
- **对比度校验** → 自己实现 WCAG 相对亮度（`Contrast` 只接受 Y 值，不接受 ARGB）；纯 Kotlin，放 `core:model` 可单测

---

## 3. 功能设计

### 3.1 亮暗模式（3 档）

| 选项 | 行为 |
|---|---|
| 跟随系统 | 跟随系统的深浅设置（默认） |
| 常亮 | 始终浅色 |
| 常暗 | 始终深色 |

### 3.2 配色主题（8 项）

| 选项 | 说明 |
|---|---|
| **跟随壁纸**（默认） | Material You 动态取色。**Android 12 以下置灰不可选**，标注「需 Android 12+」 |
| 青花瓷 | 靛蓝 + 瓷白 |
| 胭脂 | 胭脂红 + 米白 |
| 朱砂 | 朱砂 + 宣纸 |
| 竹青 | 竹绿 + 素白 |
| 敦煌 | 赭石 + 石青 + 金 |
| 秋香 | 姜黄 + 缃叶 |
| 自定义 | 用户自选 4 个槽位 |

**老用户升级**：默认是「跟随壁纸」，与升级前的 `dynamicColor = true` 行为**完全一致**，无视觉变化。

### 3.3 6 套预设的色值

色值取自《中国传统色》系列（故宫色），有出处。

| 名称 | 主色 | 次色 | 第三色 | 纸面色（背景） |
|---|---|---|---|---|
| 青花瓷 | `#1E5AA8` 靛蓝 | `#4A90D9` 淡青 | `#C9DCEF` 天青 | `#F2F5F7` 瓷白 |
| 胭脂 | `#9D2933` 胭脂红 | `#D75B6A` 洋红 | `#E8A0A8` 粉 | `#FBF3F0` 米白 |
| 朱砂 | `#C1352A` 朱砂 | `#E05A47` 丹 | `#F0A08A` 缃 | `#FBF4E8` 宣纸 |
| 竹青 | `#3B7A57` 竹绿 | `#5E9C73` 竹 | `#A8C9A0` 豆青 | `#F1F6F2` 素白 |
| 敦煌 | `#C56A2A` 赭石 | `#4A6E8A` 石青 | `#D4A24C` 金 | `#F7F1E4` 土黄 |
| 秋香 | `#8C7A3F` 姜黄 | `#B5A05A` 缃叶 | `#D8C99B` 秋香 | `#F8F4E6` 陈黄 |

每套预设提供**手写的 light / dark 两套完整 `ColorScheme`**（关键角色：primary / onPrimary / primaryContainer / onPrimaryContainer / secondary / onSecondary / secondaryContainer / onSecondaryContainer / tertiary / onTertiary / tertiaryContainer / onTertiaryContainer / background / onBackground / surface / onSurface / surfaceVariant / onSurfaceVariant / outline / outlineVariant / error / onError / errorContainer / onErrorContainer / inverseSurface / inverseOnSurface / inversePrimary / surfaceTint / scrim / surfaceBright / surfaceDim / surfaceContainer{Lowest,Low,,High,Highest}）。

### 3.4 自定义主题（4 个槽位）

| 槽位 | 含义 | 默认值 |
|---|---|---|
| 主色 | primary / secondary / tertiary 家族 | `#1E5AA8` |
| 次色 | secondary 家族 | `#4A90D9` |
| 第三色 | tertiary 家族 | `#C56A2A` |
| 背景色 | 决定整个 App 的底色（surface 家族由它派生） | `#F2F5F7` |

**亮暗自动派生**：用户只选一次，亮色与暗色各自由派生器生成（Q4-a）。暗色下背景槽位自动变为同色系的深色（瓷白 → 墨蓝）。

### 3.5 选色交互

**两种方式并存**（Q1-c）：

| 方式 | 形态 |
|---|---|
| **色盘** | ① 固定色板网格（Material 基础色相 × 若干 tone + 传统色若干），② HSV 取色器（色相环 + 明度/饱和度滑块），可任选 |
| **RGB 输入** | R/G/B 三条滑块 + 十六进制文本框，**双向同步**（Q2-c） |

十六进制解析复用已有的 `core/model/ColorParser.kt`（含 7 个单测）。

### 3.6 实时预览（Q5-a）

选色过程中的候选值存在 ViewModel 的 State（**不落盘**），离开页面或取消时不写入持久化。预览作用于**整个 App**（含设置页自身）。

### 3.7 「以当前配色为基础自定义」（Q6-c）

预设不可直接编辑，但提供「以当前配色为基础自定义」按钮 —— 一键跳到自定义界面并带入当前生效的 4 个槽位值（预设则带它自己的种子色，跟随壁纸则带当前解析出的主色）。

### 3.8 设置入口（Q8-a）

设置页内新增一个分组：

```
外观
├─ 亮暗模式      跟随系统 / 常亮 / 常暗
├─ 配色主题      跟随壁纸 / 6 套预设 / 自定义
└─ (自定义) → 独立页面「自定义主题」
```

自定义界面（独立页面）：4 个槽位卡片，每张卡片显示当前色块 + 色名，点击进入选色页。

---

## 4. 技术设计

### 4.1 模块归属

```
core/model/                    纯 Kotlin/JVM，零 Android 依赖
├── ThemeMode.kt                亮暗模式枚举
├── PaletteId.kt                配色主题标识枚举
├── ThemeSeeds.kt               4 个种子色（ARGB Int）
├── ColorRole.kt                ColorScheme 角色枚举
├── PaletteColors.kt            角色 → ARGB 的映射
├── Contrast.kt                 WCAG 相对亮度与对比度（纯函数）
├── PresetPalettes.kt           6 套预设的种子色定义
└── ColorParser.kt              已有

core/data/                     Android Library
└── theme/
    └── TonalSchemeBuilder.kt   官方 HCT 派生（唯一依赖 material 的地方）

app/ui/theme/                  Compose 侧
├── ThemeManager.kt             主题状态中心（StateFlow）
├── ColorSchemeMapper.kt        PaletteColors → Compose ColorScheme
├── ThemeConfig.kt              主题配置（模式 + 配色 + 自定义色）
└── Theme.kt                    JiZhiTheme（消费 ThemeManager）

app/ui/customtheme/            自定义主题页面
├── CustomThemeScreen.kt
├── CustomThemeViewModel.kt
├── ColorPickerScreen.kt        色盘网格 + HSV 取色器 + RGB 滑块
└── RgbEditor.kt                滑块 + 十六进制
```

### 4.1.1 RestrictedApi 限制（实施中遇到）

`com.google.android.material:material` 里的 `TonalPalette.tone()` 与 `Hct.toInt()`
都带 `@RestrictTo(LIBRARY_GROUP)` —— 官方把它们单独发布成 `material-color-utilities`
artifact 就是为了绕开这个限制，而**该 artifact 在本项目的镜像源上取不到**（Google Maven
与 Maven Central 均 404）。

三条路的实测结果：

| 方案 | 结果 |
|---|---|
| 改用 `TonalPalette.getHct(tone)` | `getHct` 不受限，但返回的 `Hct` 转 ARGB 仍要调 `Hct.toInt()` —— **同样受限** |
| 改用 `Scheme.light(seed)` / `Scheme.dark(seed)` | public 且不受限，但只有 28 个标准角色，**缺 `surfaceContainer` 家族**（Material3 新增） |
| **局部 `@SuppressLint("RestrictedApi")`** | ✅ **采用** —— Google 内部同样如此，且能拿到完整角色 |

抑制范围仅限 `TonalSchemeBuilder` 这一个 object，且注释里写明了原因与替代方案。

### 4.2 派生算法（TonalSchemeBuilder）

**放在 `core:data`**（唯一需要 `material` 依赖的地方）；`core:model` 保持纯 Kotlin/JVM。

每个槽位独立派生一个 `TonalPalette`，再按 Material 的 tone 编号取色：

```
种子色 → TonalPalette.fromHct(Hct.fromInt(seed))
       → tone(40)  亮色主色      tone(80)  暗色主色
       → tone(100) 亮色 onPrimary tone(20)  暗色 onPrimary
       → tone(90)  primaryContainer      tone(30)  同上
```

| 槽位 | 种子色 → | 亮色取 tone | 暗色取 tone |
|---|---|---|---|
| 主色 | primary 家族 | 40 / 100 / 90 / 30 | 80 / 20 / 30 / 90 |
| 次色 | secondary 家族 | 40 / 100 / 90 / 30 | 80 / 20 / 30 / 90 |
| 第三色 | tertiary 家族 | 40 / 100 / 90 / 30 | 80 / 20 / 30 / 90 |
| 背景色 | surface / background 家族 | 98 / 10 / 95 / 12 | 6 / 90 / 10 / 87 |

**对比度校验**：自实现 WCAG 相对亮度（`Contrast` 只接受 Y 值，不接受 ARGB）——
放 `core:model`，纯函数、可单测。

**可单测**（`core:data`，用官方 HCT）：
- 派生的 `onPrimary` 与 `primary` 对比度 ≥ 4.5
- 同一组种子色在亮/暗下产出不同的 lightness
- 非法输入（透明色 / 全黑）有确定的降级行为
- 6 套预设的亮暗两套角色齐全（脚本校验无遗漏）

### 4.2.1 跨页面共享 ViewModel 的作用域（实施中踩坑）

自定义主题涉及**两个页面**（槽位卡片页 + 选色页），二者必须共享同一个
`CustomThemeViewModel`，否则选中的颜色会写进孤儿实例。

**踩坑**：最初在两个 `composable {}` 内各自调 `hiltViewModel()` —— 它解析到
**所在 back stack entry 的 ViewModelStore**，两个页面拿到的是不同实例，
选完颜色返回后槽位页仍是旧值，保存的也是旧种子色。

**正确做法**：把 ViewModel 的创建提到 `NavHost` **之外**（作用域为 Activity 的
ViewModelStore），两个页面共用。

同理，「以当前配色为基础自定义」的 `loadCurrentPalette()` 必须放在**跳转那一刻**
调用，而非 `CUSTOM_THEME` 的 composable 内 —— 否则从选色页返回时会把刚选的颜色重置。

### 4.3 状态管理

```kotlin
data class ThemeConfig(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val palette: PaletteId = PaletteId.WALLPAPER,
    val customSeeds: ThemeSeeds = ThemeSeeds.DEFAULT
)
```

- `ThemeManager`（`app` 层单例）持有 `MutableStateFlow<ThemeConfig>`
  —— **预览也写进这个 StateFlow**，否则 Compose 收不到变化，实时预览是假的
- 另存一份 `persistedConfig` 用于回滚（预览态下 `config` 已是预览值）
- 持久化：`DataStoreManager` 新增三个 key —— `theme_mode` / `theme_palette` / `custom_theme_seeds`（JSON 存 4 个 Int）
- **预览**：选色过程中的候选值只进 `ThemeManager` 的**内存副本**，不写 DataStore；离开页面时若未点保存则回滚
- `MainActivity` 的 `setContent` 里，`JiZhiTheme` 订阅 `ThemeManager.config`，因此**任何页面的改动都会即时反映到整棵树**

### 4.4 与现有代码的衔接

| 现状 | 改动 |
|---|---|
| `Theme.kt` 的 `dynamicColor = true` + 紫色静态色板 | 改为消费 `ThemeManager` |
| `Color.kt` 的 6 个紫色常量 | 删除（被预设取代） |
| `JiZhiTheme(darkTheme, dynamicColor, fontFamily)` | 签名改为 `(themeConfig, fontFamily)` |
| 设置页的「小组件背景色/文字色」 | **不动**（Q6-a，独立） |
| `core/model/ColorParser.kt` | 复用 |

### 4.5 导航

新增路由：

| 路由 | 页面 |
|---|---|
| `custom_theme` | 自定义主题（4 个槽位卡片） |
| `color_picker/{slot}` | 选色页（色盘 + 取色器 + RGB） |

---

## 5. 实施阶段

| 阶段 | 内容 | 出口条件 |
|---|---|---|
| **T1. 模型层** | `core/model` 的枚举、种子色、`ColorRole`、`PaletteColors`、`TonalDeriver` + 单测 | 单测全绿；对比度断言通过 |
| **T2. 预设** | 6 套预设的 light/dark 完整 `ColorScheme`；`PresetPalettes` | 6×2 套角色齐全（脚本校验无遗漏） |
| **T3. 状态与存储** | `ThemeManager`、`ThemeConfig`、DataStore 读写、`ColorSchemeMapper` | 切换主题即时生效；重启后保持 |
| **T4. 设置页** | 亮暗模式 + 配色选择分组；实时预览；「以当前配色为基础自定义」 | 手动验收清单全过 |
| **T5. 自定义页** | 槽位卡片页 + 色盘网格 + HSV 取色器 + RGB 滑块/十六进制 | 手动验收清单全过 |

**每阶段的固定动作**：`./gradlew assembleDebug testDebugUnitTest lintDebug` 全绿再提交。

---

## 6. 验收清单

### 主题切换
- [ ] 设置页可切「跟随系统 / 常亮 / 常暗」，App 立即响应
- [ ] 跟随系统时，系统深浅切换 App 自动跟随
- [ ] 可选 6 套预设，切换后配色立即改变
- [ ] Android 12 以下「跟随壁纸」置灰并标注「需 Android 12+」
- [ ] 杀进程重启后，模式与配色保持

### 自定义
- [ ] 4 个槽位各自可选色
- [ ] 色盘网格点选即时生效
- [ ] HSV 取色器可任选颜色
- [ ] RGB 滑块与十六进制双向同步
- [ ] 非法十六进制给出错误提示且不崩溃
- [ ] 正文与背景对比度不足时给出提示
- [ ] 亮/暗两套均由同一组槽位派生
- [ ] 取消编辑不改变已保存的主题

### 边界
- [ ] 「跟随壁纸」+ 常暗可组合
- [ ] 「以当前配色为基础自定义」能带入当前色值
- [ ] 小组件配色不受 App 主题影响

---

## 7. 决策记录

| ID | 决策 | 来源 |
|---|---|---|
| T-01 | 亮暗模式 = 跟随系统 / 常亮 / 常暗 | Q1 |
| T-02 | 配色主题 = 跟随壁纸 + 6 套中国传统色预设 + 自定义 | Q2 / Q3 / Q5 |
| T-03 | 6 套预设：青花瓷、胭脂、朱砂、竹青、敦煌、秋香 | Q3 |
| T-04 | 每套预设各配一个「纸面色」作为背景槽位 | Q1(二轮) |
| T-05 | 自定义 4 槽位：主色 / 次色 / 第三色 / 背景色 | Q4 |
| T-06 | 亮暗由同一组槽位自动派生 | Q4 |
| T-07 | 选色 = 色盘网格 + HSV 取色器 + RGB 滑块/十六进制 | Q1 / Q2 |
| T-08 | 实时预览，不落盘，取消回滚 | Q5 |
| T-09 | 预设不可编辑，但提供「以当前配色为基础自定义」 | Q6 |
| T-10 | 设置页内分组 + 自定义走独立页面 | Q8 |
| T-11 | 主题与小组件配色完全独立 | Q6(一轮) |
| T-12 | 默认 = 跟随壁纸，老用户升级后行为不变 | Q7 |
| T-13 | 官方 HCT 算法**已内置于 `material:1.12.0`** → 零新增依赖，自定义与预设共用同一派生器 | 调研实测（javap + 实跑验证） |
