# 设置页与关于页重设计 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 把设置页与关于页改造成符合项目 12-04 既定「现代卡片 + 留白感」规范的界面，删除冗余的二级页面层级，并修掉三个既有功能缺陷。

**Architecture:** 设置页打平为单页三组（外观与阅读 / 小组件 / 数据与语言），9 个设置项直接列出；亮暗模式、语言、诗词换行三项以内联控件承载，其余六项仍走 BottomSheet。所有行级组件抽到新的 `ui/components/` 包，由设置页与关于页共用。页面内容拆成无状态 Composable（`SettingContent` / `AboutContent`），使视觉回归测试不需要 ViewModel。

**Tech Stack:** Kotlin 2.x / Jetpack Compose / Material 3 1.5.0 / Compose BOM 2026.12.00 / Navigation Compose / Hilt / Roborazzi 1.81.0 / Robolectric

**Spec:** `docs/superpowers/specs/2026-12-06-jizhi-settings-redesign-design.md`

---

## Global Constraints

以下约束对**每一个** Task 都成立，Task 内不再重复：

- **分支**：`refactor/v2`。不 push，不改远端历史。
- **语言**：全部界面文案走 `stringResource`，中英文各一份（`app/src/main/res/values/strings.xml` 与 `values-en/strings.xml`）。禁止硬编码中文。
- **MVI**：`ui/AGENTS.md` 第 9 条 —— 禁止把 state 复制到 Composable 的局部状态；一切状态走 `SettingState` / `SettingViewModel`。
- **MVI**：`ui/AGENTS.md` 第 12 条 —— 禁止绕过 `reduce` 直接改 State。
- **字体**：`ui/AGENTS.md` 第 8 条 —— 禁止在 Text 上硬编码 `FontFamily`，用 `LocalAppFontFamily.current`。
- **颜色**：禁止硬编码颜色值，一律用 `MaterialTheme.colorScheme` 的语义角色。
- **卡片规范（12-04 已定，不可改）**：圆角 20dp、底色 `surfaceContainerLow`、描边 1dp `outlineVariant`、阴影 0dp。
- **本计划允许的唯一全局令牌改动**：`Type.kt` 的排版跟随应用字体。其余全局令牌（配色、间距、形状）只**新增**，不改现有值。
- **不引入 `Switch`**：9 个设置项全是枚举值，没有布尔项。
- **不新增功能**：不加快照入口、不加反馈入口、不加设置搜索、不加新的设置项。
- **门禁命令**（每个 Task 结束前跑）：
  ```bash
  ./gradlew test detekt lintDebug
  ```
- **并发会话纪律**：本机有另一个 AI 会话在改同一仓库，**不得**把它的未提交改动带进本计划的任何提交。提交前用 `git diff --cached` 逐文件核对；若某文件同时有双方改动，用 `git apply --cached -R <对方该文件的 patch>` 把对方那部分从暂存区剔除。
  - 已知重叠文件：`app/src/test/java/com/jizhi/ui/setting/SettingViewModelTest.kt`、`app/src/androidTest/java/com/jizhi/ui/SettingScreenTest.kt`（对方只改了 `HistoryCleaner` 的构造参数）。
  - **动手编辑这两个文件前**，先执行 `git diff HEAD -- <file> > /tmp/other-<name>.patch` 存下对方的当前 diff，提交时用它剔除。

---

## Review Focus

以下是规格书**暗示了但没有任何 Task 的测试覆盖**的失败模式。按「最可能咬到用户」排序。每一条都要在下方标明的 Task 里补上对应的测试。

1. **窄屏（320dp）下内联控件挤爆** —— 亮暗模式的三段分段按钮要放「跟随系统 / 常亮 / 常暗」，320dp 屏扣掉 32dp 列表内边距只剩 288dp，每段 96dp，而「跟随系统」在 `labelLarge` 下约 56dp 加 24dp 内边距 = 80dp；再窄或字号放大就截断。→ **Task 6** 补 320dp 基线并人工核对。
2. **深色模式下卡片几乎不可辨** —— 12-04 文档实测 `surfaceContainerLow` 与背景的亮度差只有 **0.005**，肉眼几乎看不出。卡片与背景的区分**全靠那 1dp `outlineVariant` 描边**。描边若被误设成 `outline` 或被省略，暗色下整页会糊成一片。→ **Task 6** 补暗色基线，肉眼核对描边可见。
3. **自定义字体文件名很长** —— 字体选择弹层每行现在要渲染「字体名 + 文件名样张」，用户自备的 ttf 文件名可能很长，不截断会撑破弹层。→ **Task 3** 加 `maxLines = 1` + `TextOverflow.Ellipsis`。
4. **设置尚未加载完成时的空态** —— `fontOptions` 在设置读回之前是空列表（`SettingState.initial()` 的 `fontOptions = emptyList()`）。字体弹层此时打开会是一个**没有任何选项的空列表**。→ **Task 3** 加空态文案。
5. **语言切换后 Activity 重建，设置页状态归零** —— `setLanguage` 会 `activity.recreate()`，重建后 `SettingState.currentLanguage` 必须重新读回正确的值，否则分段按钮会显示「跟随系统」而实际已是「中文」。→ **Task 2** 补「语言读回到状态」测试。

---

## File Structure

### 新建

| 文件 | 职责 |
|---|---|
| `app/src/main/java/com/jizhi/ui/theme/Spacing.kt` | 间距令牌 `Spacing` |
| `app/src/main/java/com/jizhi/ui/theme/Shapes.kt` | 形状令牌 `AppShapes` |
| `app/src/main/java/com/jizhi/ui/components/AppCard.kt` | 12-04 规范卡片容器 |
| `app/src/main/java/com/jizhi/ui/components/SectionHeader.kt` | 分组标题 |
| `app/src/main/java/com/jizhi/ui/components/GroupDivider.kt` | 卡片内分隔线 |
| `app/src/main/java/com/jizhi/ui/components/SettingRow.kt` | 设置行（图标 + 标题 + 说明 + 当前值 + 尾部/控件） |
| `app/src/main/java/com/jizhi/ui/components/SelectionSheet.kt` | 通用单选底部面板 |
| `app/src/main/java/com/jizhi/ui/setting/SettingContent.kt` | 设置页无状态内容 |
| `app/src/main/java/com/jizhi/ui/setting/SettingSheets.kt` | 设置页全部弹层与对话框 |
| `app/src/main/java/com/jizhi/ui/about/AboutContent.kt` | 关于页无状态内容 |
| `app/src/test/java/com/jizhi/ui/theme/AppTypographyTest.kt` | 排版跟随应用字体 |
| `app/src/test/java/com/jizhi/ui/components/SettingComponentsTest.kt` | 通用组件渲染 |
| `app/src/test/java/com/jizhi/ui/about/AboutContentTest.kt` | 关于页内容渲染 |
| `app/src/test/java/com/jizhi/ui/screenshot/SettingScreenshotTest.kt` | 设置页与关于页视觉基线 |

### 修改

| 文件 | 改动 |
|---|---|
| `app/src/main/java/com/jizhi/ui/theme/Type.kt` | `Typography` 常量 → `@Composable fun appTypography()`，跟随应用字体 |
| `app/src/main/java/com/jizhi/ui/theme/Theme.kt` | `MaterialTheme(typography = appTypography())` |
| `app/src/main/java/com/jizhi/ui/setting/SettingScreen.kt` | 只剩 Scaffold + 装配，内容迁到 `SettingContent.kt` |
| `app/src/main/java/com/jizhi/ui/setting/SettingState.kt` | 删两个 sheet 标志，加 `currentLanguage` |
| `app/src/main/java/com/jizhi/ui/setting/SettingIntent.kt` | 删四个弹层意图，`LanguageChanged` 改数据类 |
| `app/src/main/java/com/jizhi/ui/setting/SettingViewModel.kt` | 归约分支随之调整 |
| `app/src/main/java/com/jizhi/ui/navigation/NavRoutes.kt` | 删分区路由模板与构造函数 |
| `app/src/main/java/com/jizhi/ui/navigation/NavGraph.kt` | 删分区 destination |
| `app/src/main/java/com/jizhi/ui/about/AboutScreen.kt` | 只剩 Scaffold + 装配，内容迁到 `AboutContent.kt` |
| `app/src/main/java/com/jizhi/ui/customtheme/CustomThemeScreen.kt` | `SlotCard` 改用 `AppCard` |
| `app/src/main/java/com/jizhi/ui/customtheme/ColorPickerScreen.kt` | 容器圆角/间距对齐 |
| `app/src/main/res/values/strings.xml` | 新增文案、删失效的 `setting_category_*_status` |
| `app/src/main/res/values-en/strings.xml` | 同上 |
| `app/src/main/java/com/jizhi/ui/AGENTS.md` | 目录树加 `components/` |
| `app/src/test/java/com/jizhi/ui/setting/SettingViewModelTest.kt` | 跟随状态变更 |
| `app/src/androidTest/java/com/jizhi/ui/SettingScreenTest.kt` | 跟随页面结构变更 |

### 删除

| 文件 | 原因 |
|---|---|
| `app/src/main/java/com/jizhi/ui/setting/SettingSection.kt` | 打平后不再有分区概念 |

---

## Task 1: 设计令牌与通用组件

**Files:**
- Create: `app/src/main/java/com/jizhi/ui/theme/Spacing.kt`
- Create: `app/src/main/java/com/jizhi/ui/theme/Shapes.kt`
- Create: `app/src/main/java/com/jizhi/ui/components/AppCard.kt`
- Create: `app/src/main/java/com/jizhi/ui/components/SectionHeader.kt`
- Create: `app/src/main/java/com/jizhi/ui/components/GroupDivider.kt`
- Create: `app/src/main/java/com/jizhi/ui/components/SettingRow.kt`
- Modify: `app/src/main/java/com/jizhi/ui/theme/Type.kt`
- Modify: `app/src/main/java/com/jizhi/ui/theme/Theme.kt`
- Test: `app/src/test/java/com/jizhi/ui/theme/AppTypographyTest.kt`
- Test: `app/src/test/java/com/jizhi/ui/components/SettingComponentsTest.kt`

**Interfaces:**
- Consumes: 无（本计划第一个 Task）
- Produces:
  ```kotlin
  // com.jizhi.ui.theme
  object Spacing {
      val xs = 4.dp; val sm = 8.dp; val md = 16.dp; val lg = 24.dp; val xl = 32.dp
  }
  object AppShapes {
      val card = RoundedCornerShape(20.dp)
      val control = RoundedCornerShape(12.dp)
  }
  @Composable fun appTypography(): Typography

  // com.jizhi.ui.components
  @Composable fun AppCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit)
  @Composable fun SectionHeader(title: String, modifier: Modifier = Modifier)
  @Composable fun GroupDivider(modifier: Modifier = Modifier)
  @Composable fun SettingRow(
      title: String,
      modifier: Modifier = Modifier,
      icon: ImageVector? = null,
      subtitle: String? = null,
      value: String? = null,
      trailing: (@Composable () -> Unit)? = null,
      control: (@Composable () -> Unit)? = null,
      onClick: (() -> Unit)? = null
  )
  ```

- [ ] **Step 1: 写失败测试 —— 排版跟随应用字体**

创建 `app/src/test/java/com/jizhi/ui/theme/AppTypographyTest.kt`：

```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppTypographyTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `全局排版应跟随应用字体`() {
        composeRule.setContent {
            JiZhiTheme(fontFamily = FontFamily.Monospace) {
                assertEquals(FontFamily.Monospace, MaterialTheme.typography.bodyLarge.fontFamily)
                assertEquals(FontFamily.Monospace, MaterialTheme.typography.titleLarge.fontFamily)
                assertEquals(FontFamily.Monospace, MaterialTheme.typography.labelLarge.fontFamily)
            }
        }
        composeRule.waitForIdle()
    }
}
```

`labelLarge` 是关键 —— 它当前**没有**被 `Type.kt` 覆写，只改三个 style 会导致标题用衬线、按钮用黑体的混搭。

- [ ] **Step 2: 运行测试确认失败**

```bash
./gradlew :app:testDebugUnitTest --tests "com.jizhi.ui.theme.AppTypographyTest"
```
Expected: FAIL —— `bodyLarge.fontFamily` 是 `FontFamily.Default`，不是 `FontFamily.Monospace`。

- [ ] **Step 3: 实现 `appTypography()`**

`app/src/main/java/com/jizhi/ui/theme/Type.kt` 整体替换为：

```kotlin
package com.jizhi.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * 应用排版
 *
 * 所有样式都跟随 [LocalAppFontFamily] —— 设置页选的字体要真的作用到界面上，
 * 否则「应用字体」这个设置等于摆设。
 *
 * 用 Typography 的次构造传入 fontFamily：没显式给字体的样式会继承它，
 * 避免出现「标题用衬线、按钮用黑体」的混搭。
 */
@Composable
fun appTypography(): Typography {
    val font = LocalAppFontFamily.current
    return Typography(
        fontFamily = font,
        bodyLarge = TextStyle(
            fontFamily = font,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            letterSpacing = 0.5.sp
        ),
        titleLarge = TextStyle(
            fontFamily = font,
            fontWeight = FontWeight.Normal,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            letterSpacing = 0.sp
        ),
        labelSmall = TextStyle(
            fontFamily = font,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.5.sp
        )
    )
}
```

- [ ] **Step 4: 接到主题上**

`app/src/main/java/com/jizhi/ui/theme/Theme.kt` 里把 `typography = Typography` 改成 `typography = appTypography()`，并删掉 `Typography` 的 import。

- [ ] **Step 5: 运行测试确认通过**

```bash
./gradlew :app:testDebugUnitTest --tests "com.jizhi.ui.theme.AppTypographyTest"
```
Expected: PASS。

- [ ] **Step 6: 写失败测试 —— 通用组件**

创建 `app/src/test/java/com/jizhi/ui/components/SettingComponentsTest.kt`：

```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingComponentsTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `AppCard 应渲染其内容`() {
        composeRule.setContent {
            JiZhiTheme { AppCard { Text("卡片内容") } }
        }
        composeRule.onNodeWithText("卡片内容").assertExists()
    }

    @Test
    fun `SettingRow 应渲染标题说明与当前值`() {
        composeRule.setContent {
            JiZhiTheme {
                SettingRow(title = "标题", subtitle = "说明", value = "当前值")
            }
        }
        composeRule.onNodeWithText("标题").assertExists()
        composeRule.onNodeWithText("说明").assertExists()
        composeRule.onNodeWithText("当前值").assertExists()
    }

    @Test
    fun `SettingRow 的 control 应被渲染`() {
        composeRule.setContent {
            JiZhiTheme {
                SettingRow(title = "标题", control = { Text("内联控件") })
            }
        }
        composeRule.onNodeWithText("内联控件").assertExists()
    }
}
```

- [ ] **Step 7: 运行测试确认失败**

```bash
./gradlew :app:testDebugUnitTest --tests "com.jizhi.ui.components.SettingComponentsTest"
```
Expected: FAIL —— 组件尚不存在，编译不通过。

- [ ] **Step 8: 实现令牌**

`app/src/main/java/com/jizhi/ui/theme/Spacing.kt`：

```kotlin
package com.jizhi.ui.theme

import androidx.compose.ui.unit.dp

/** 间距令牌 —— 收编散落在各页面里的 4/8/16/24/32dp */
object Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
}
```

`app/src/main/java/com/jizhi/ui/theme/Shapes.kt`：

```kotlin
package com.jizhi.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * 形状令牌
 *
 * 刻意**不**接进 MaterialTheme.shapes —— 改了它会连带改变 Button / TextField /
 * AlertDialog 的默认圆角，波及已验收的首页、详情页与历史页。
 * 这里只作显式引用，不动全局。
 */
object AppShapes {
    /** 卡片圆角，与 12-04 既定规范一致 */
    val card = RoundedCornerShape(20.dp)

    /** 卡片内的次级控件（色块、行内按钮） */
    val control = RoundedCornerShape(12.dp)
}
```

- [ ] **Step 9: 实现通用组件**

`app/src/main/java/com/jizhi/ui/components/AppCard.kt`：

```kotlin
package com.jizhi.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jizhi.ui.theme.AppShapes

/**
 * 应用卡片
 *
 * 规格来自 2026-12-04 的 UI 改造设计：20dp 圆角、surfaceContainerLow 底、
 * 1dp outlineVariant 描边、无阴影 —— 首页、详情页、历史页的卡片同款。
 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = AppShapes.card,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        content = content
    )
}
```

`app/src/main/java/com/jizhi/ui/components/SectionHeader.kt`：

```kotlin
package com.jizhi.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.jizhi.ui.theme.Spacing

/** 分组标题 —— 用弱一档的 onSurfaceVariant，不与内容抢注意力 */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(
            start = Spacing.xs,
            top = Spacing.lg,
            bottom = Spacing.sm
        )
    )
}
```

`app/src/main/java/com/jizhi/ui/components/GroupDivider.kt`：

```kotlin
package com.jizhi.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** 卡片内的分隔线 —— 两侧各缩进 16dp，不顶到卡片边缘 */
@Composable
fun GroupDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant
    )
}
```

`app/src/main/java/com/jizhi/ui/components/SettingRow.kt`：

```kotlin
package com.jizhi.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.jizhi.ui.theme.Spacing

/**
 * 设置行
 *
 * - 行高固定 60dp，有说明文字的行也不会把卡片撑得参差
 * - 图标 24dp、单色 onSurfaceVariant —— 只作扫读定位，不与强调色争夺
 * - 当前值在右侧，**不加箭头** —— 会打开选择器的行靠右侧的当前值说明，
 *   箭头只留给真正会换页的行
 * - [control] 非空时，控件渲染在标题下方（用于内联的分段按钮、单选列表）
 */
@Composable
fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    subtitle: String? = null,
    value: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    control: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 60.dp)
            .then(clickableModifier)
            .padding(horizontal = Spacing.md, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(Spacing.md))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (value != null) {
                Spacer(modifier = Modifier.width(Spacing.sm))
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (trailing != null) {
                Spacer(modifier = Modifier.width(Spacing.sm))
                trailing()
            }
        }
        if (control != null) {
            Spacer(modifier = Modifier.height(Spacing.sm))
            control()
        }
    }
}
```

- [ ] **Step 10: 运行测试确认通过**

```bash
./gradlew :app:testDebugUnitTest --tests "com.jizhi.ui.components.SettingComponentsTest" --tests "com.jizhi.ui.theme.AppTypographyTest"
```
Expected: 两个类全部 PASS。

- [ ] **Step 11: 跑门禁**

```bash
./gradlew test detekt lintDebug
```
Expected: 全绿。

- [ ] **Step 12: 提交**

```bash
git add app/src/main/java/com/jizhi/ui/theme/Spacing.kt \
        app/src/main/java/com/jizhi/ui/theme/Shapes.kt \
        app/src/main/java/com/jizhi/ui/theme/Type.kt \
        app/src/main/java/com/jizhi/ui/theme/Theme.kt \
        app/src/main/java/com/jizhi/ui/components/ \
        app/src/test/java/com/jizhi/ui/theme/AppTypographyTest.kt \
        app/src/test/java/com/jizhi/ui/components/SettingComponentsTest.kt
git commit -m "<feat>[设计]：新增间距形状令牌与通用组件，排版跟随应用字体

Co-Authored-By: Claude Code <noreply@anthropic.com>"
```

> **注意**：本提交会让全应用界面文字从黑体变为宋体（应用默认字体是 serif）——
> 这是「应用字体」设置真正生效的必然结果。Task 6 会做视觉回归；
> 若回归发现观感不可接受，**单独回滚本提交**即可，不影响后续 Task。

---

## Task 2: 设置页打平 —— 路由、状态与主页结构

**Files:**
- Delete: `app/src/main/java/com/jizhi/ui/setting/SettingSection.kt`
- Modify: `app/src/main/java/com/jizhi/ui/navigation/NavRoutes.kt`
- Modify: `app/src/main/java/com/jizhi/ui/navigation/NavGraph.kt`
- Modify: `app/src/main/java/com/jizhi/ui/setting/SettingState.kt`
- Modify: `app/src/main/java/com/jizhi/ui/setting/SettingIntent.kt`
- Modify: `app/src/main/java/com/jizhi/ui/setting/SettingViewModel.kt`
- Create: `app/src/main/java/com/jizhi/ui/setting/SettingContent.kt`
- Modify: `app/src/main/java/com/jizhi/ui/setting/SettingScreen.kt`
- Modify: `app/src/main/res/values/strings.xml`、`app/src/main/res/values-en/strings.xml`
- Test: `app/src/test/java/com/jizhi/ui/setting/SettingViewModelTest.kt`
- Test: `app/src/androidTest/java/com/jizhi/ui/SettingScreenTest.kt`

**Interfaces:**
- Consumes: Task 1 的 `AppCard` / `SectionHeader` / `GroupDivider` / `SettingRow` / `Spacing`
- Produces:
  ```kotlin
  // com.jizhi.ui.setting
  @Composable fun SettingScreen(
      viewModel: SettingViewModel,
      onNavigateBack: () -> Unit = {},
      onNavigateToCustomTheme: () -> Unit = {},
      onNavigateToAbout: () -> Unit = {}
  )

  @Composable fun SettingContent(
      state: SettingState,
      onIntent: (SettingIntent) -> Unit,
      onNavigateToAbout: () -> Unit,
      modifier: Modifier = Modifier
  )

  // SettingState 变化
  data class SettingState(
      ...,
      val currentLanguage: String = "system",
      // 删除 showThemeModeSheet、showLineBreakSheet
      ...
  )

  // SettingIntent 变化
  // 删除 ShowThemeModeSheet / HideThemeModeSheet / ShowLineBreakSheet / HideLineBreakSheet
  data class LanguageChanged(val language: String) : SettingIntent   // 原为 data object
  data class SettingsLoaded(
      ...,
      val currentLanguage: String,
      ...
  ) : SettingIntent
  ```

- [ ] **Step 1: 备份并发会话在两个测试文件上的改动**

```bash
git diff HEAD -- app/src/test/java/com/jizhi/ui/setting/SettingViewModelTest.kt > /tmp/other-vmtest.patch
git diff HEAD -- app/src/androidTest/java/com/jizhi/ui/SettingScreenTest.kt > /tmp/other-uitest.patch
```
（这两个文件对方也在改，提交时要剔除）

- [ ] **Step 2: 写失败测试 —— 状态与意图**

改 `app/src/test/java/com/jizhi/ui/setting/SettingViewModelTest.kt`：

- 删掉 `初始状态是默认设置` 里对 `state.showThemeModeSheet` 的断言。
- 新增：
  ```kotlin
  @Test
  fun `归约函数在切换语言后更新当前语言`() {
      val vm = viewModel()
      val next = vm.reduce(
          SettingState.initial(),
          SettingIntent.LanguageChanged("english")
      )
      assertEquals("english", next.currentLanguage)
  }

  @Test
  fun `读回设置时当前语言应一并落到状态`() {
      val vm = viewModel()
      val next = vm.reduce(
          SettingState.initial(),
          SettingIntent.SettingsLoaded(
              selectedInterval = 1f,
              historyKeepCount = 500,
              themeMode = ThemeMode.SYSTEM,
              themePalette = PaletteId.WALLPAPER,
              selectedLineBreakMode = 0,
              backgroundColor = 0,
              textColor = 0,
              fontOptions = emptyList(),
              selectedFontId = "serif",
              currentLanguage = "chinese"
          )
      )
      assertEquals("chinese", next.currentLanguage)
  }
  ```

- [ ] **Step 3: 运行测试确认失败**

```bash
./gradlew :app:testDebugUnitTest --tests "com.jizhi.ui.setting.SettingViewModelTest"
```
Expected: FAIL —— `SettingState` 没有 `currentLanguage`，`LanguageChanged` 不是数据类。

- [ ] **Step 4: 改状态与意图**

`SettingState.kt`：加 `val currentLanguage: String = "system"`，删 `showThemeModeSheet` 与 `showLineBreakSheet`。

`SettingIntent.kt`：删 `ShowThemeModeSheet` / `HideThemeModeSheet` / `ShowLineBreakSheet` / `HideLineBreakSheet`；`data object LanguageChanged` 改成 `data class LanguageChanged(val language: String)`；`SettingsLoaded` 加 `currentLanguage: String`。

- [ ] **Step 5: 改 ViewModel**

`SettingViewModel.kt`：
- `processIntent` 的 `when` 里删掉那四个弹层意图分支；`LanguageChanged` 归入「内部意图只改状态」分支。
- `reduce` 里删掉那四个弹层开关分支；
- `ThemeModeUpdated` 改为 `state.copy(themeMode = intent.mode)`（不再关面板）；
- `LineBreakModeUpdated` 改为 `state.copy(selectedLineBreakMode = intent.mode)`（不再关面板）；
- `LanguageChanged` 改为 `state.copy(currentLanguage = intent.language)`；
- `SettingsLoaded` 的 copy 里加 `currentLanguage = intent.currentLanguage`；
- `loadSettings()` 里 `SettingsLoaded(...)` 的实参加 `currentLanguage = LocaleManager.currentLanguage.value`。

`LocaleManager` 的 import：`com.jizhi.LocaleManager`。

- [ ] **Step 6: 运行测试确认通过**

```bash
./gradlew :app:testDebugUnitTest --tests "com.jizhi.ui.setting.SettingViewModelTest"
```
Expected: PASS。

- [ ] **Step 7: 写失败测试 —— 主页结构**

改 `app/src/androidTest/java/com/jizhi/ui/SettingScreenTest.kt`：
- 删掉 `设置首页只列分类入口` 与 `外观与阅读子页可见亮暗模式与配色主题` 两个用例。
- 新增：
  ```kotlin
  @Test
  fun 设置首页应列出全部设置项() {
      val viewModel = viewModel()
      composeTestRule.setContent {
          JiZhiTheme { SettingScreen(viewModel = viewModel) }
      }
      composeTestRule.waitUntil(10_000) { viewModel.state.value.fontOptions.isNotEmpty() }
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithText(str(R.string.theme_mode)).assertIsDisplayed()
      composeTestRule.onNodeWithText(str(R.string.theme_palette)).assertIsDisplayed()
      composeTestRule.onNodeWithText(str(R.string.app_font)).assertIsDisplayed()
      composeTestRule.onNodeWithText(str(R.string.line_break_poem_display)).assertIsDisplayed()
      composeTestRule.onNodeWithText(str(R.string.widget_update_interval)).assertIsDisplayed()
      composeTestRule.onNodeWithText(str(R.string.widget_background_color)).assertIsDisplayed()
      composeTestRule.onNodeWithText(str(R.string.widget_text_color)).assertIsDisplayed()
      composeTestRule.onNodeWithText(str(R.string.history_keep_count)).assertIsDisplayed()
      composeTestRule.onNodeWithText(str(R.string.language_setting)).assertIsDisplayed()
  }
  ```
  窄屏那条（Review Focus 第 1 条）**挪到 Task 6**，用 roborazzi 出 320dp 基线图人工核对
  —— instrumented 测试无法在运行期改屏宽，roborazzi 可以。

- [ ] **Step 8: 实现 `SettingContent`**

新建 `app/src/main/java/com/jizhi/ui/setting/SettingContent.kt`。

页面结构（`LazyColumn`，`contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)`）：

```
item { SectionHeader(stringResource(R.string.setting_category_appearance)) }
item {
    AppCard {
        // 亮暗模式：内联分段按钮
        SettingRow(
            title = stringResource(R.string.theme_mode),
            icon = Icons.Filled.Contrast,
            control = {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = state.themeMode == mode,
                            onClick = { onIntent(SettingIntent.UpdateThemeMode(mode)) },
                            shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size)
                        ) { Text(mode.label()) }
                    }
                }
            }
        )
        GroupDivider()
        // 配色主题：当前值 + 色块
        SettingRow(
            title = stringResource(R.string.theme_palette),
            subtitle = stringResource(R.string.setting_desc_theme_palette),
            icon = Icons.Filled.Palette,
            value = state.themePalette.label(),
            trailing = { ColorSwatch(MaterialTheme.colorScheme.primary) },
            onClick = { onIntent(SettingIntent.ShowThemePaletteSheet) }
        )
        GroupDivider()
        // 应用字体：标题用所选字体渲染（见下方说明）
        FontSettingRow(state = state, onIntent = onIntent)
        GroupDivider()
        // 诗词换行：内联单选列表
        SettingRow(
            title = stringResource(R.string.line_break_poem_display),
            icon = Icons.Filled.WrapText,
            control = { LineBreakRadioGroup(state.selectedLineBreakMode, onIntent) }
        )
    }
}
item { SectionHeader(stringResource(R.string.setting_category_widget)) }
item {
    AppCard {
        SettingRow(
            title = stringResource(R.string.widget_update_interval),
            subtitle = stringResource(R.string.setting_desc_widget_interval),
            icon = Icons.Filled.Schedule,
            value = updateIntervalLabel(state.selectedInterval),
            onClick = { onIntent(SettingIntent.ShowIntervalSheet) }
        )
        GroupDivider()
        SettingRow(
            title = stringResource(R.string.widget_background_color),
            icon = Icons.Filled.Wallpaper,
            value = BackgroundColorOption(state.backgroundColor).label(),
            trailing = { ColorSwatch(Color(state.backgroundColor)) },
            onClick = { onIntent(SettingIntent.ShowColorSheet) }
        )
        GroupDivider()
        SettingRow(
            title = stringResource(R.string.widget_text_color),
            icon = Icons.Filled.FormatColorFill,
            value = BackgroundColorOption(state.textColor).label(),
            trailing = { ColorSwatch(Color(state.textColor)) },
            onClick = { onIntent(SettingIntent.ShowTextColorSheet) }
        )
    }
}
item { SectionHeader(stringResource(R.string.setting_category_data)) }
item {
    AppCard {
        SettingRow(
            title = stringResource(R.string.history_keep_count),
            icon = Icons.Filled.History,
            value = keepCountLabel(state.historyKeepCount),
            onClick = { onIntent(SettingIntent.ShowKeepCountSheet) }
        )
        GroupDivider()
        SettingRow(
            title = stringResource(R.string.language_setting),
            icon = Icons.Filled.Language,
            control = {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    LanguageOptions.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = state.currentLanguage == option.value,
                            onClick = { onIntent(SettingIntent.SetLanguage(option.value)) },
                            shape = SegmentedButtonDefaults.itemShape(index, LanguageOptions.size)
                        ) { Text(stringResource(option.labelRes)) }
                    }
                }
            }
        )
    }
}
item { SectionHeader(stringResource(R.string.setting_category_about)) }
item {
    AppCard {
        SettingRow(
            title = stringResource(R.string.about_app_title),
            icon = Icons.Filled.Info,
            value = stringResource(
                R.string.setting_category_about_status,
                VersionInfo.displayVersion(BuildConfig.VERSION_NAME)
            ),
            trailing = {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            onClick = onNavigateToAbout
        )
    }
}
```

配套定义：

```kotlin
/** 语言选项 —— 值与 LocaleManager / LanguageConstants 一致 */
private data class LanguageOption(val value: String, @StringRes val labelRes: Int)

private val LanguageOptions = listOf(
    LanguageOption(LanguageConstants.Language.SYSTEM.value, R.string.language_system),
    LanguageOption(LanguageConstants.Language.CHINESE.value, R.string.language_chinese),
    LanguageOption(LanguageConstants.Language.ENGLISH.value, R.string.language_english)
)
```

```kotlin
/** 24dp 圆形色块 */
@Composable
private fun ColorSwatch(color: Color) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
    )
}
```

```kotlin
/** 诗词换行的内联单选列表 —— 保留每个选项的说明文案 */
@Composable
private fun LineBreakRadioGroup(selectedValue: Int, onIntent: (SettingIntent) -> Unit) {
    Column(Modifier.selectableGroup()) {
        LineBreakMode.entries.forEach { mode ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = selectedValue == mode.value,
                        role = Role.RadioButton,
                        onClick = { onIntent(SettingIntent.UpdateLineBreakMode(mode.value)) }
                    )
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = selectedValue == mode.value, onClick = null)
                Spacer(Modifier.width(Spacing.sm))
                Column {
                    Text(mode.label(), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        mode.description(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
```

**「应用字体」行用所选字体渲染标题**：`SettingRow` 不接受标题样式覆写，因此这一行不用
`SettingRow`，改为在 `SettingContent.kt` 里手写（图标 24dp + 标题 `bodyLarge` 且
`fontFamily = LocalAppFontFamily.current` + 当前值 `labelLarge`）。这是
`SettingItemWithFontPreview` 名副其实的最小实现：

```kotlin
@Composable
private fun FontSettingRow(state: SettingState, onIntent: (SettingIntent) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onIntent(SettingIntent.ShowFontSheet) }
            .defaultMinSize(minHeight = 60.dp)
            .padding(horizontal = Spacing.md, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.TextFields,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(Spacing.md))
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_font),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = LocalAppFontFamily.current
            )
            Text(
                text = stringResource(R.string.setting_desc_app_font),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(Spacing.sm))
        Text(
            text = state.selectedFontId.toFontLabel(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
```

- [ ] **Step 9: 改 `SettingScreen` 为装配层**

`SettingScreen.kt` 瘦身成：

```kotlin
@Composable
fun SettingScreen(
    viewModel: SettingViewModel,
    onNavigateBack: () -> Unit = {},
    onNavigateToCustomTheme: () -> Unit = {},
    onNavigateToAbout: () -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) { viewModel.processIntent(SettingIntent.LoadSettings) }
    LaunchedEffect(Unit) {
        viewModel.sideEffect.collectLatest { effect ->
            when (effect) {
                is SettingSideEffect.NavigateBack -> onNavigateBack()
                is SettingSideEffect.RefreshWidget -> {}
                is SettingSideEffect.RecreateActivity -> context.findActivity()?.recreate()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = {
                    IconButton(onClick = { viewModel.processIntent(SettingIntent.NavigateBack) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.content_description_back_alt)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        SettingContent(
            state = state,
            onIntent = viewModel::processIntent,
            onNavigateToAbout = onNavigateToAbout,
            modifier = Modifier.padding(paddingValues)
        )
    }

    SettingSheets(state = state, viewModel = viewModel, onNavigateToCustomTheme = onNavigateToCustomTheme)
}
```

`SettingSheets` 本 Task 暂留在 `SettingScreen.kt` 里（Task 3 再迁到独立文件）。

**删除**：`section` 与 `onNavigateToSection` 两个参数；`settingHomeItems` / `appearanceItems` /
`widgetItems` / `dataItems` 四个 LazyListScope 扩展；`SettingCategoryItem`；
`LanguageSettingItem`（语言改内联）。

- [ ] **Step 10: 删分区路由**

`NavRoutes.kt`：删 `SETTING_SECTION_PATTERN` 与 `fun settingSectionRoute(section: String)`。

`NavGraph.kt`：删 `composable(route = NavRoutes.SETTING_SECTION_PATTERN, ...)` 整块；
`SettingScreen(...)` 调用去掉 `section` / `onNavigateToSection`；删
`import com.jizhi.ui.setting.SettingSection`。

**删除文件** `app/src/main/java/com/jizhi/ui/setting/SettingSection.kt`。

- [ ] **Step 11: 加文案**

`values/strings.xml` 新增：

```xml
<string name="setting_desc_theme_palette">六套中国传统色 · 也可跟随壁纸</string>
<string name="setting_desc_app_font">用于界面文字与诗词正文</string>
<string name="setting_desc_widget_interval">小组件自动更新的间隔</string>
<string name="about_app_title">关于几枝</string>
```

`values-en/strings.xml` 新增：

```xml
<string name="setting_desc_theme_palette">Six traditional Chinese palettes · or follow wallpaper</string>
<string name="setting_desc_app_font">Applies to interface text and poem body</string>
<string name="setting_desc_widget_interval">How often the widget refreshes</string>
<string name="about_app_title">About Jizhi</string>
```

**删除**（打平后不再使用）：`setting_category_appearance_status`、`setting_category_widget_status`、
`setting_category_data_status`。`setting_category_about_status`（"版本 %1$s"）保留，改用在「关于」行。

- [ ] **Step 12: 编译并跑测试**

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin
```
Expected: 全部通过。

- [ ] **Step 13: 跑门禁**

```bash
./gradlew test detekt lintDebug
```

- [ ] **Step 14: 提交（剔除并发会话的改动）**

```bash
git add app/src/main/java/com/jizhi/ui/setting/ app/src/main/java/com/jizhi/ui/navigation/NavRoutes.kt \
        app/src/main/res/values/strings.xml app/src/main/res/values-en/strings.xml

# NavGraph.kt：可能与并发会话重叠，用 patch 剔除对方的部分
git add app/src/main/java/com/jizhi/ui/navigation/NavGraph.kt
git apply --cached -R /tmp/other-navgraph.patch 2>/dev/null || true

git add app/src/test/java/com/jizhi/ui/setting/SettingViewModelTest.kt
git apply --cached -R /tmp/other-vmtest.patch
git add app/src/androidTest/java/com/jizhi/ui/SettingScreenTest.kt
git apply --cached -R /tmp/other-uitest.patch

git diff --cached --stat   # 核对：只有本 Task 的改动
git commit -m "<feat>[设置]：设置页打平为单页九项，删除二级分区路由

Co-Authored-By: Claude Code <noreply@anthropic.com>"
```

> 若 `git apply --cached -R` 报错（对方已改动导致上下文不匹配），**停下来报告**，不要强行提交。

---

## Task 3: 弹层视觉重做与字体预览

**Files:**
- Create: `app/src/main/java/com/jizhi/ui/components/SelectionSheet.kt`
- Create: `app/src/main/java/com/jizhi/ui/setting/SettingSheets.kt`
- Modify: `app/src/main/java/com/jizhi/ui/setting/SettingScreen.kt`（移除已迁出的弹层代码）
- Test: `app/src/androidTest/java/com/jizhi/ui/SettingScreenTest.kt`

**Interfaces:**
- Consumes: Task 1 的 `SettingRow` / `GroupDivider` / `AppShapes` / `Spacing`；Task 2 的 `SettingState` / `SettingIntent`
- Produces:
  ```kotlin
  // com.jizhi.ui.components
  @Composable fun SelectionSheet(
      title: String,
      options: List<String>,
      selectedIndex: Int,
      onSelect: (Int) -> Unit,
      onDismiss: () -> Unit,
      supportingText: ((Int) -> String?)? = null
  )
  ```

- [ ] **Step 1: 写失败测试 —— 通用单选面板**

改 `app/src/androidTest/java/com/jizhi/ui/SettingScreenTest.kt`，新增：

```kotlin
@Test
fun 打开更新频率面板应列出全部选项() {
    val viewModel = viewModel()
    composeTestRule.setContent {
        JiZhiTheme { SettingScreen(viewModel = viewModel) }
    }
    composeTestRule.waitUntil(10_000) { viewModel.state.value.fontOptions.isNotEmpty() }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText(str(R.string.widget_update_interval)).performClick()
    composeTestRule.waitUntil(5_000) { viewModel.state.value.showIntervalSheet }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText(str(R.string.select_interval)).assertIsDisplayed()
}
```

- [ ] **Step 2: 运行测试确认失败**

```bash
./gradlew :app:compileDebugAndroidTestKotlin
```
（instrumented 测试需要设备；无 AVD 时只保证编译通过，实际运行放到 Task 6 之后。）

- [ ] **Step 3: 实现 `SelectionSheet`**

新建 `app/src/main/java/com/jizhi/ui/components/SelectionSheet.kt`：

```kotlin
package com.jizhi.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.jizhi.ui.theme.Spacing

/**
 * 通用单选底部面板
 *
 * 选中态用真正的 RadioButton（而不是 Check 图标）——
 * 整行承担 selectable 语义，读屏念出来是「单选按钮」而不是「复选框」。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectionSheet(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
    supportingText: ((Int) -> String?)? = null
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(bottom = Spacing.xl)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md)
            )
            Column(Modifier.selectableGroup()) {
                options.forEachIndexed { index, option ->
                    val supporting = supportingText?.invoke(index)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = index == selectedIndex,
                                role = Role.RadioButton,
                                onClick = { onSelect(index) }
                            )
                            .padding(horizontal = Spacing.lg, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = index == selectedIndex, onClick = null)
                        Spacer(Modifier.width(Spacing.md))
                        Column {
                            Text(option, style = MaterialTheme.typography.bodyLarge)
                            if (supporting != null) {
                                Text(
                                    text = supporting,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
```

- [ ] **Step 4: 迁移并重做弹层**

新建 `app/src/main/java/com/jizhi/ui/setting/SettingSheets.kt`，把 `SettingScreen.kt` 里现有的
`SettingSheets` / `ColorAndFontSheets` / `ThemePaletteBottomSheet` /
`IntervalBottomSheet` / `KeepCountBottomSheet` / `ColorPickerBottomSheet` /
`FontPickerBottomSheet` / `CustomColorDialog` / `AddFontDialog` / `ColorOptionItem` /
`copyFontToPrivateDir` 全部迁过来，并做以下改动：

1. **删除** `ThemeModeBottomSheet`、`LineBreakBottomSheet`（已改为内联，Task 2 已从主页移除引用）。
2. **更新频率 / 保留条数** 改用 `SelectionSheet`：
   ```kotlin
   SelectionSheet(
       title = stringResource(R.string.select_interval),
       options = UpdateIntervalOptions.options.map { updateIntervalLabel(it) },
       selectedIndex = UpdateIntervalOptions.options.indexOf(state.selectedInterval),
       onSelect = { onIntent(SettingIntent.UpdateInterval(UpdateIntervalOptions.options[it])) },
       onDismiss = { onIntent(SettingIntent.HideIntervalSheet) }
   )
   ```
   ```kotlin
   SelectionSheet(
       title = stringResource(R.string.select_keep_count),
       options = HistoryKeepCountOptions.options.map { keepCountLabel(it) },
       selectedIndex = HistoryKeepCountOptions.options.indexOf(state.historyKeepCount),
       onSelect = { onIntent(SettingIntent.UpdateHistoryKeepCount(HistoryKeepCountOptions.options[it])) },
       onDismiss = { onIntent(SettingIntent.HideKeepCountSheet) }
   )
   ```
3. **配色主题弹层**：保留色块与「自定义」入口的专属版式，但选中标记改成 `RadioButton`；
   「跟随壁纸」在 Android 12 以下的置灰逻辑保留。
4. **字体弹层**：每行标题用**该字体本身**渲染样张「永和九年」；文件名用
   `maxLines = 1, overflow = TextOverflow.Ellipsis` 截断（Review Focus 第 3 条）。
   字体由 `rememberAppFontFamily(fontOption)` 取得（Composable，可在 Composable 里调）。
   ```kotlin
   Text(
       text = "永和九年",
       style = MaterialTheme.typography.bodyLarge,
       fontFamily = rememberAppFontFamily(fontOption),
       maxLines = 1,
       overflow = TextOverflow.Ellipsis
   )
   ```
5. **字体列表为空时**（`fontOptions` 为空）显示一行提示文案，而不是空白弹层（Review Focus 第 4 条）：
   新增字符串 `select_font_empty` = 「暂无可用字体」/「No fonts available」。
6. `SettingScreen.kt` 里删掉已迁出的代码。

- [ ] **Step 5: 编译并跑测试**

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin
```

- [ ] **Step 6: 跑门禁**

```bash
./gradlew test detekt lintDebug
```

- [ ] **Step 7: 提交**

```bash
git add app/src/main/java/com/jizhi/ui/setting/ app/src/main/java/com/jizhi/ui/components/SelectionSheet.kt \
        app/src/main/res/values/strings.xml app/src/main/res/values-en/strings.xml \
        app/src/androidTest/java/com/jizhi/ui/SettingScreenTest.kt
git apply --cached -R /tmp/other-uitest.patch
git diff --cached --stat
git commit -m "<feat>[设置]：弹层统一为单选面板，字体选择器渲染真实样张

Co-Authored-By: Claude Code <noreply@anthropic.com>"
```

---

## Task 4: 关于页重做

**Files:**
- Create: `app/src/main/java/com/jizhi/ui/about/AboutContent.kt`
- Modify: `app/src/main/java/com/jizhi/ui/about/AboutScreen.kt`
- Test: `app/src/test/java/com/jizhi/ui/about/AboutContentTest.kt`

**Interfaces:**
- Consumes: Task 1 的 `AppCard` / `SectionHeader` / `SettingRow` / `Spacing` / `AppShapes`
- Produces:
  ```kotlin
  // com.jizhi.ui.about
  @Composable fun AboutContent(
      state: AboutState,
      onIntent: (AboutIntent) -> Unit,
      modifier: Modifier = Modifier
  )
  ```

- [ ] **Step 1: 写失败测试**

新建 `app/src/test/java/com/jizhi/ui/about/AboutContentTest.kt`：

```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AboutContentTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `关于页应展示应用信息与链接`() {
        composeRule.setContent {
            JiZhiTheme {
                AboutContent(
                    state = AboutState(versionName = "1.2.3", buildDate = "2026-12-06"),
                    onIntent = {}
                )
            }
        }
        composeRule.onNodeWithText("1.2.3").assertExists()
        composeRule.onNodeWithText("了解更多").assertExists()
        composeRule.onNodeWithText("源代码").assertExists()
        composeRule.onNodeWithText("开源许可").assertExists()
        composeRule.onNodeWithText("检查更新").assertExists()
    }
}
```

（中文断言依赖默认 locale 为中文；若测试环境 locale 不是中文，改用 `context.getString(R.string.about_learn_more)` 取期望值。）

- [ ] **Step 2: 运行测试确认失败**

```bash
./gradlew :app:testDebugUnitTest --tests "com.jizhi.ui.about.AboutContentTest"
```
Expected: FAIL —— `AboutContent` 不存在。

- [ ] **Step 3: 实现 `AboutContent`**

新建 `app/src/main/java/com/jizhi/ui/about/AboutContent.kt`：

```kotlin
package com.jizhi.ui.about

@Composable
fun AboutContent(
    state: AboutState,
    onIntent: (AboutIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
    ) {
        item { AboutHeader(state.versionName, state.buildDate) }
        item { SectionHeader(stringResource(R.string.about_group_links)) }
        item {
            AppCard {
                SettingRow(
                    title = stringResource(R.string.about_learn_more),
                    icon = Icons.Filled.Public,
                    trailing = { EndChevron() },
                    onClick = { onIntent(AboutIntent.OpenUrl(DataConstants.GITHUB_PAGES_URL)) }
                )
                GroupDivider()
                SettingRow(
                    title = stringResource(R.string.about_source_code),
                    icon = Icons.Filled.Code,
                    trailing = { EndChevron() },
                    onClick = { onIntent(AboutIntent.OpenUrl(DataConstants.GITHUB_REPO_URL)) }
                )
                GroupDivider()
                SettingRow(
                    title = stringResource(R.string.about_license),
                    icon = Icons.Filled.Description,
                    value = "Apache-2.0",
                    trailing = { EndChevron() },
                    onClick = { onIntent(AboutIntent.OpenUrl(DataConstants.GITHUB_LICENSE_URL)) }
                )
            }
        }
        item {
            AppCard {
                SettingRow(
                    title = stringResource(R.string.about_check_update),
                    icon = Icons.Filled.SystemUpdate,
                    subtitle = updateSubtitle(state.updateState),
                    trailing = { UpdateTrailing(state.updateState, onIntent) }
                )
            }
        }
        item {
            Text(
                text = stringResource(R.string.about_privacy_statement),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 16.dp)
            )
        }
    }
}
```

`AboutHeader` 加上应用图标：

```kotlin
@Composable
private fun AboutHeader(versionName: String, buildDate: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(R.mipmap.ic_launcher),
            contentDescription = null,
            modifier = Modifier
                .size(96.dp)
                .clip(AppShapes.control)
        )
        Spacer(Modifier.height(Spacing.sm))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(Modifier.height(Spacing.sm))
        Text(
            text = stringResource(R.string.about_version_format, versionName, buildDate),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(Spacing.md))
        Text(
            text = stringResource(R.string.about_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
```

「检查更新」行的副标题与尾部：

```kotlin
@Composable
private fun updateSubtitle(state: UpdateState): String? = when (state) {
    UpdateState.Idle -> null
    UpdateState.Checking -> stringResource(R.string.check_update_checking)
    is UpdateState.Latest -> stringResource(R.string.check_update_latest)
    is UpdateState.Available -> stringResource(R.string.check_update_new_version, state.version)
    is UpdateState.Failed -> stringResource(R.string.check_update_failed)
}

@Composable
private fun UpdateTrailing(state: UpdateState, onIntent: (AboutIntent) -> Unit) {
    if (state is UpdateState.Available) {
        TextButton(onClick = { onIntent(AboutIntent.OpenUrl(state.downloadUrl)) }) {
            Text(stringResource(R.string.update_download))
        }
    } else {
        Icon(
            imageVector = Icons.Filled.Refresh,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clickable(
                enabled = state !is UpdateState.Checking
            ) { onIntent(AboutIntent.CheckUpdate) }
        )
    }
}

/** 换页行尾部的右箭头 */
@Composable
private fun EndChevron() {
    Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
```

`AboutScreen.kt` 瘦身为 Scaffold + `AboutContent`，删掉 `AboutHeader` / `AboutLinkRow` / `UpdateRow`。

新增字符串 `about_group_links` = 「链接」/「Links」。

- [ ] **Step 4: 运行测试确认通过**

```bash
./gradlew :app:testDebugUnitTest --tests "com.jizhi.ui.about.AboutContentTest"
```

- [ ] **Step 5: 跑门禁**

```bash
./gradlew test detekt lintDebug
```

- [ ] **Step 6: 提交**

```bash
git add app/src/main/java/com/jizhi/ui/about/ app/src/main/res/values/strings.xml app/src/main/res/values-en/strings.xml \
        app/src/test/java/com/jizhi/ui/about/
git diff --cached --stat
git commit -m "<feat>[关于]：关于页按卡片规范重做，补应用图标

Co-Authored-By: Claude Code <noreply@anthropic.com>"
```

---

## Task 5: 自定义主题页与取色页容器对齐

**Files:**
- Modify: `app/src/main/java/com/jizhi/ui/customtheme/CustomThemeScreen.kt`
- Modify: `app/src/main/java/com/jizhi/ui/customtheme/ColorPickerScreen.kt`
- Modify: `app/src/main/java/com/jizhi/ui/customtheme/ColorPickerComponents.kt`

**Interfaces:**
- Consumes: Task 1 的 `AppCard` / `AppShapes` / `Spacing`
- Produces: 无新接口

- [ ] **Step 1: 改 `CustomThemeScreen` 的 `SlotCard`**

把 `CustomThemeScreen.kt:112-159` 的手写 `SlotCard`（`RoundedCornerShape(16.dp)` +
`surfaceVariant.copy(alpha = 0.4f)`）换成 `AppCard` + `AppShapes.card` +
`MaterialTheme.colorScheme.surfaceContainerLow`：外层用 `AppCard { ... }`，槽位行内保留
48dp 圆角色块与等宽色值文本。

- [ ] **Step 2: 对齐 `ColorPickerScreen` 的容器**

`ColorPickerScreen.kt` 与 `ColorPickerComponents.kt` 里硬编码的
`RoundedCornerShape(12.dp)` 换成 `AppShapes.control`。**不改任何交互逻辑。**

- [ ] **Step 3: 跑门禁**

```bash
./gradlew test detekt lintDebug :app:assembleDebug
```

- [ ] **Step 4: 提交**

```bash
git add app/src/main/java/com/jizhi/ui/customtheme/
git diff --cached --stat
git commit -m "<style>[主题]：自定义主题页与取色页卡片样式统一到 20dp 规范

Co-Authored-By: Claude Code <noreply@anthropic.com>"
```

---

## Task 6: 视觉基线与六套传统色走查

**Files:**
- Create: `app/src/test/java/com/jizhi/ui/screenshot/SettingScreenshotTest.kt`
- Create: `app/src/test/screenshots/*.png`（基线图，随代码提交）

**Interfaces:**
- Consumes: Task 2 的 `SettingContent`、Task 4 的 `AboutContent`、Task 1 的 `JiZhiTheme`
- Produces: `app/src/test/screenshots/` 下的基线图

- [ ] **Step 1: 写基线测试**

新建 `app/src/test/java/com/jizhi/ui/screenshot/SettingScreenshotTest.kt`，仿照已有的
`ColorGridScreenshotTest`（同目录、同 `@GraphicsMode(GraphicsMode.Mode.NATIVE)` +
`@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")` 写法）：

```kotlin
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class SettingScreenshotTest {

    @get:Rule val composeRule = createComposeRule()

    private fun render(content: @Composable () -> Unit) {
        composeRule.setContent { JiZhiTheme { content() } }
        composeRule.waitForIdle()
    }

    @Test
    fun 设置主页_亮色() {
        render {
            SettingContent(
                state = SettingState.initial(),
                onIntent = {},
                onNavigateToAbout = {}
            )
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/setting_home_light.png")
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-night-xhdpi")
    fun 设置主页_暗色() {
        render {
            SettingContent(
                state = SettingState.initial(),
                onIntent = {},
                onNavigateToAbout = {}
            )
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/setting_home_dark.png")
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun 设置主页_窄屏() {
        render {
            SettingContent(
                state = SettingState.initial(),
                onIntent = {},
                onNavigateToAbout = {}
            )
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/setting_home_narrow.png")
    }

    @Test
    fun 关于页_亮色() {
        render {
            AboutContent(
                state = AboutState(versionName = "1.2.3", buildDate = "2026-12-06"),
                onIntent = {}
            )
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/about_light.png")
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-night-xhdpi")
    fun 关于页_暗色() {
        render {
            AboutContent(
                state = AboutState(versionName = "1.2.3", buildDate = "2026-12-06"),
                onIntent = {}
            )
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/about_dark.png")
    }
}
```

- [ ] **Step 2: 生成基线图**

```bash
./gradlew :app:recordRoborazziDebug
```
Expected: `app/src/test/screenshots/` 下生成 5 张 PNG。

- [ ] **Step 3: 人工核对基线图**

逐张打开核对：
- 卡片在亮色下与背景**可辨**（靠 1dp 描边）；
- 卡片在暗色下与背景**可辨**（`surfaceContainerLow` 亮度差仅 0.005，全靠描边）；
- 组标题与卡片间距 8dp、组间距 24dp；
- 行高统一 60dp，有说明的行没把卡片撑歪；
- 窄屏（320dp）图里「跟随系统 / 常亮 / 常暗」三段**没有截断**（Review Focus 第 1 条）；
- 字体现已跟随应用字体（Task 1 的效果），界面文字为宋体。

**任一项不达标 → 回到对应 Task 修，不要只改基线图了事。**

- [ ] **Step 4: 六套传统色走查**

对 6 套传统色（青花瓷 / 胭脂 / 朱砂 / 竹青 / 敦煌 / 秋香）× 亮/暗 = 12 种组合，
在模拟器或 `ThemeManager.preview(...)` 下逐个截设置页与关于页，核对：
- 卡片与背景的层次是否可辨；
- 描边是否有效；
- 说明文字与当前值的对比度是否达标（WCAG 4.5:1，阈值见 `core/model/.../Contrast.kt`）。

把走查结论写进 `docs/superpowers/specs/2026-12-06-jizhi-settings-redesign-design.md` 第 9 节。

- [ ] **Step 5: 跑门禁**

```bash
./gradlew test detekt lintDebug :app:assembleDebug
./gradlew :app:verifyRoborazziDebug
```

- [ ] **Step 6: 提交**

```bash
git add app/src/test/java/com/jizhi/ui/screenshot/SettingScreenshotTest.kt app/src/test/screenshots/
git diff --cached --stat
git commit -m "<test>[视觉]：补设置页与关于页视觉回归基线

新增的 PNG 是 roborazzi 视觉回归的期望值（门禁必需），不是构建中间产物。

Co-Authored-By: Claude Code <noreply@anthropic.com>"
```

---

## Self-Review

**1. 规格覆盖**

| 规格章节 | 对应 Task |
|---|---|
| §2 目标 1（遵守 12-04 规范） | Task 1（AppCard）、Task 2、Task 4、Task 5 |
| §2 目标 2（砍冗余层级） | Task 2 |
| §2 目标 3（一眼可辨） | Task 2（图标、说明、当前值） |
| §2 目标 4（修 3 个缺陷） | Task 1（字体）、Task 2（语言）、Task 3（字体预览） |
| §2 目标 5（视觉测试基线） | Task 6 |
| §2 目标 6（六套色走查） | Task 6 Step 4 |
| §4 决策 Q1-Q19 | 分散在各 Task |
| §5.1 主页结构 | Task 2 Step 8 |
| §5.2 组卡片内部 | Task 1（AppCard/GroupDivider/SectionHeader）+ Task 2 |
| §5.3 设置行规格 | Task 1（SettingRow） |
| §5.4 选择器形态分级 | Task 2（内联 3 项）+ Task 3（其余 6 项） |
| §5.5 关于页结构 | Task 4 |
| §6.1 组件清单 | Task 1 + Task 3（SelectionSheet） |
| §6.2 令牌 | Task 1（Spacing + AppShapes） |
| §6.3 字体修复 | Task 1 Step 3-4 |
| §7 结构改动 | Task 2（路由/状态/意图）、Task 3（拆分文件）、Task 4（拆分文件）、Task 5 |
| §9 测试与验收 | Task 6 |

**2. 与规格的两处偏差（有意为之，已核实）**

- **规格 §6.2 写的是 `val AppShapes = Shapes(...)`（Compose `Shapes` 类型）。本计划改为
  `object AppShapes`（两个 `RoundedCornerShape`）。**
  原因：`Shapes` 若接进 `MaterialTheme.shapes`，会连带改变 `Button`（small）、
  `TextField`（extraSmall）、`AlertDialog`（extraLarge）的默认圆角，波及已验收的
  首页/详情/历史 —— 违反「不动既有页面布局」的约束。改为显式引用，全局 Material 行为不变。
- **规格 §6.3 说「Type.kt 改为跟随 LocalAppFontFamily」。本计划改为 `appTypography()`
  （@Composable）。**
  原因：`Typography` 原先是顶层 `val`，而 `LocalAppFontFamily.current` 只能在组合上下文中
  读，必须改成 `@Composable`。同时用 Material 3 1.5.0 的 `Typography(fontFamily = ...)`
  次构造（已核验该构造存在），让**全部**样式跟随，避免只改 3 个导致标题与按钮字体混搭。

**3. 类型一致性**

- `SettingState.currentLanguage` —— Task 2 定义，Task 2/3 使用，一致。
- `SettingIntent.LanguageChanged(val language: String)` —— Task 2 定义，Task 2 使用，一致。
- `SettingIntent.SettingsLoaded(... currentLanguage: String)` —— Task 2 定义，Task 2 使用，一致。
- `SettingContent(state, onIntent, onNavigateToAbout, modifier)` —— Task 2 定义，Task 2/6 使用，一致。
- `AboutContent(state, onIntent, modifier)` —— Task 4 定义，Task 4/6 使用，一致。
- `SelectionSheet(title, options, selectedIndex, onSelect, onDismiss, supportingText)` —— Task 3 定义，Task 3 使用，一致。
- `SettingRow(...)` 的八个参数 —— Task 1 定义，Task 2/4 使用，一致。

**4. Review Focus 覆盖**

| Review Focus 条目 | 覆盖它的 Task |
|---|---|
| 1 窄屏内联控件截断 | Task 6 Step 1（320dp 基线）+ Step 3 人工核对 |
| 2 暗色卡片靠描边可辨 | Task 6 Step 3 人工核对 |
| 3 长字体名溢出 | Task 3 Step 4 第 4 点（`maxLines=1` + `Ellipsis`） |
| 4 字体列表为空 | Task 3 Step 4 第 5 点（空态文案） |
| 5 语言读回 | Task 2 Step 2（`读回设置时当前语言应一并落到状态`） |

**5. 比例**

计划约 660 行，规格约 480 行。多出的部分主要是可直接照抄的组件实现代码（Task 1 Step 8-9、
Task 3 Step 3、Task 4 Step 3）与逐条的中英文字符串 —— 这些正是「实现者不该自己猜」的部分。
