# Changelog

所有变更按照时间倒序排列。

> **版本号说明**：发布流程（`release.yml`）以 git tag 为准，格式固定为 `XX.YY.ZZ`，
> 每次发版自动递增第三位。历史条目中的 `v1.x.x` 是旧的内部编号，与实际 tag 不对应 ——
> 仓库中实际存在的 tag 只有 `v0.0.1`（2026-02-02）与 `00.00.01`（2026-04-02）。

## [Unreleased] — v2 重构（2026-12-03 ~ 2026-12-07）

本次是一次**不兼容旧用户数据格式**的大版本重构：拆分为三模块分层架构，
重写主题与取色系统，全面收口本地化，把质量门禁补齐，
并重做设置页与关于页、新增介绍站。

### 架构重构

- **拆分 `core:model` 模块**（纯 Kotlin/JVM，零 Android 依赖）
  - 抽出领域模型 `Sentence`、诗/词判定、换行规则、短句高亮、颜色解析与全部选项表
  - 依赖方向单向：`app → core:data → core:model`
- **拆分 `core:data` 模块**（Android Library）
  - `db/`（Room）、`prefs/`（DataStore）、`remote/`（Retrofit）、`repo/`、`theme/`、`di/`
  - 领域模型 ↔ Room 实体 ↔ 网络 DTO 的映射全部收口在这一层，UI 层只认 `Sentence`
- **六个 ViewModel 改为纯归约状态机**
  - `MainViewModel` / `DetailViewModel` / `HistoryViewModel` / `SettingViewModel` /
    `CustomThemeViewModel` / `AboutViewModel`
  - 意图分「用户意图」与「内部意图（副作用结果回灌）」两类，状态迁移全部落在一个纯函数 `reduce(state, intent)` 里
  - 状态机不依赖协程与 IO，可脱离 Android 运行时直接单测
- **JSON 解析迁移到 kotlinx.serialization**，弃用 Gson

### 缺陷修复

- **修复 Room 破坏式迁移**：`fallbackToDestructiveMigration()` 一把重建数据库，
  等于让所有 v1 用户升级时丢掉收藏与历史。改为显式 `MIGRATION_1_2`：
  逐行搬运并把旧的 `|||` 分隔串转成 JSON 数组，保住 `isFavorite` 与 `createdAt`
- **修复收藏被静默抹除**：`insert` 是 REPLACE 语义，拉取今日句与定时更新都会先删旧行。
  现在写库前先取旧行，把收藏标记与原 `createdAt` 带过来
- **修复历史裁剪误删收藏**：`deleteOldData` 的 SQL 增加 `isFavorite = 0` 条件
- **修复 `deleteOldData` 从未被调用**：新增 `HistoryCleaner`，按用户设置的保留条数裁剪
- **修复「换一句」可能连续给出同一句**：改用 `getRandomSentenceExcluding(id)`，历史仅一条时回落自身
- **修复详情页高亮失效**：短句高亮改为先在整行定位、再切分片段（`TextHighlighter`）
- **修复状态栏突兀**：不再用主题色填充状态栏，只切换图标明暗（配合 edge-to-edge）
- **修复路由参数未转义**：`NavRoutes` 的参数一律经 `Uri.encode` / `Uri.decode` 处理，
  id 含斜杠、空格或 `&` 时不再拼出错误路由
- **修复高亮回退失效**（2026-12-06 ~ 12-07）：短句无法精确匹配时回退到
  「短句开头若干字」匹配，且回退命中后还要核对后续字母能否继续对上，避免误命中
- **修复刷新失败时清空当前诗词**：首页刷新失败保留旧诗，不再整屏错误
- **修复设置变更后小组件不刷新**：字体与换行设置变更后主动刷新小组件
- **加固外部下载链接校验**：`ExternalUrl` 只放行 GitHub 自家的 https 直链，
  并用 `URI` 而非字符串前缀判断，挡住 `https://github.com@evil.com/` 这类伪装
- **加固自定义字体导入**：字体流限额与文件头校验
- **修复介绍页运行时验收的路径穿越与畸形编码崩溃**：
  `tools/check_runtime.mjs` 堵住符号链接逃逸与畸形 `%` 编码

### 新增功能

#### 主题与配色

- **亮暗模式**：跟随系统 / 始终浅色 / 始终深色
- **跟随壁纸**：Material You 动态取色（Android 12+，更低版本回落到派生配色）
- **六套中国传统色预设**：青花瓷、胭脂、朱砂、竹青、敦煌、秋香
- **自定义主题**：四个种子色槽位（主色 / 次色 / 第三色 / 背景），
  其余 36 个 ColorScheme 角色由 Material HCT 算法自动派生，亮暗两套一次配置同时成立
- **取色器**：色盘（12 个 Material 基础色相 × 4 个明度档 = 48 色，加 34 个带名称的传统色）、HSV 取色器、
  RGB 编辑器、十六进制输入
- **实时预览**：选色过程中全 App 即时重绘；未保存离开即回滚到已持久化的值
- **滑块可读性**：取色器滑块加数值标签与渐变轨道

#### 界面重做

- **设置页重做**：由「多层 BottomSheet 堆叠」改为四分组卡片结构
  （外观与阅读 / 小组件 / 数据与语言 / 关于），点击深度从 3 层降到 2 层
- **关于页重做**：应用图标、版本号、源码与开源许可链接，
  底部水平居中标注「免费 · 无广告 · 不收集数据」
- **共用视觉构件**：新增 `ui/components/`（`AppCard` / `SectionHeader` /
  `GroupDivider` / `SettingRow` / `SelectionSheet`），设置页、关于页、自定义主题页共用同一套
- **排版令牌收敛**：新增 `Spacing.kt` 与 `AppShapes.kt`，圆角与间距不再散落各页硬编码
- **应用字体真正生效**：全局排版不再硬编码 `FontFamily.Default`，改为跟随 `LocalAppFontFamily`
- **语言弹层归入 MVI**：去掉 Composable 内的局部 `remember` 状态

#### 其它

- **自定义字体**：支持导入 ttf/otf（复制到应用私有目录），仅作用于 App 内
- **小组件默认句**：缓存为空时显示内置默认句，而不是空白
- **介绍站**：新增 `site/` 纯静态单页（中文、无构建步骤、无外部字体与 CDN），
  发布到 GitHub Pages `https://wen-carl.github.io/JiZhi/`；
  配 `tools/check_site.py`（静态验收）与 `tools/check_runtime.mjs`（无头 Chrome 运行时验收）

### 国际化

- **消除界面硬编码中文**：全部文案下沉到 `strings.xml`（中文 232 条 / 英文 231 条）
- **缺失信息兜底统一**：标题/朝代/作者缺失时以空串落库，渲染时由 `SentenceText` 补本地化兜底
- **传统色名本地化**：34 个传统色的显示名按当前语言解析
- **语言切换生效**：改用 `attachBaseContext` + Activity 重建路径
  （`AppCompatDelegate.setApplicationLocales` 在非 AppCompat 主题下从不生效）

### 质量保障

- **接入 detekt 静态检查**：以默认规则集为底 + `config/detekt/detekt.yml` 调整，
  存量欠账记入各模块 baseline（app 23 条、core:data 13 条、core:model 2 条），**只阻断新增问题**
- **接入 Roborazzi 视觉回归**：取色器的色盘 / HSV 取色器 / RGB 编辑器
  在亮暗两套主题下共 6 张基线图，另有设置页、关于页与各套传统色配色的基线，
  合计 40 张，存于 `app/src/test/screenshots/`
  （基线图是「期望值」而非构建中间产物，必须随代码入库）
- **补齐 ViewModel 单元测试**：抽出 `WidgetPreferences` 接口后，
  六个 ViewModel 的状态迁移全部有用例覆盖
- **Room 迁移测试**：Robolectric 在 JVM 上验证 v1 → v2 迁移

### 构建基建

- **升级到 AGP 9.4.1**，一次性拉齐到 2026 年末的依赖矩阵
  （Kotlin 2.4.21 / Gradle 9.9.3 / compileSdk 37 / Compose BOM 2026.12.00 / Hilt 2.61 /
  Room 2.8.5 / Retrofit 3.0.0 / WorkManager 2.12.0 / Navigation 2.10.2）
- **修复签名配置**：签名信息统一从根目录 `keystore.properties` 读取（该文件不入库）；
  Debug 构建始终使用 AGP 默认 debug 签名，避免缺少 keystore 时连 debug 包也装不上
- **修复 Release 流水线**：APK 产物名随版本号变化，改为通配符定位并断言恰好命中一个产物
- **CI 增加 Release 构建**：R8 混淆与 release 打包链路此前从未在 CI 中验证过
- **CI 增加 UI 测试**：无头模拟器上跑 `connectedDebugAndroidTest`
- **CI 增加 detekt 与视觉回归** 门禁
- **关闭 KSP 增量处理**：Gradle 9 + KSP 2.3 下会出现
  "Number of loaded files in snapshots differs"，表现为 `connectedAndroidTest` 偶发构建失败
- **版本号改取最大 tag**：不再依赖 `git describe` 的祖先链，
  发版流程在 `main` 上不再因此失败
- **修复 GitHub Actions 在 `main` 上的构建与发版失败**
- **新增介绍站部署流水线** `pages.yml`：`site/**` 变更时自动发布到 GitHub Pages

### 测试规模

| 层次 | 数量 |
|------|------|
| `core:model` 单元测试 | 85 |
| `core:data` 单元测试 | 38 |
| `app` 单元测试 | 125 |
| Compose UI 测试 | 22 |
| Roborazzi 视觉回归基线 | 40 |

---

## [v1.1.1] - 2026-04-03

### Bug 修复

#### 桌面小组件定时更新修复
- **修复缓存不保存问题**：WorkManager 定时更新时现在会正确保存数据到 DataStore 缓存
- **支持无网络更新**：移除了 WorkManager 的网络约束，离线时从 Room 数据库读取随机历史记录
- **统一配置存储**：SettingActivity 和 JiZhiApplication 使用统一的 DataStoreManager 保存更新周期
- **Widget 生命周期管理**：添加/移除小组件时自动调度/取消 WorkManager

### 代码优化

- Worker 主动检测网络状态，有网从 API 获取，无网从本地读取
- API 数据同时保存到 DataStore（Widget 显示用）和 Room（离线备用）
- 无网时自动 fallback 到 Room 历史记录

---

## [v1.1.0] - 2026-02-01

### 新增功能

#### 诗词详情页 (Detail Activity)
- 完整诗词内容展示，支持原文和翻译
- **智能诗词类型检测**：通过词牌名和内容格式判断诗词/词牌
  - 800+ 词牌名数据库
  - 内容行长分析（诗每句字数相同，词句长短不一）
- 翻译卡片展示（当 API 返回翻译时）
- 居中显示诗词，左对齐显示词牌
- 标点符号处智能换行
- 名句高亮显示
- 喜欢状态切换
- 标签/分类展示

#### 字体配置 (Font Customization)
- 系统字体选择：默认、无衬线体、衬线体、等宽体
- **自定义字体支持**：导入 .ttf/.otf 字体文件
- 字体文件保存在应用私有目录
- 设置页面提供字体选择器和添加字体功能
- 全应用统一使用选中的字体

#### 增强设置页面
- **小组件更新周期**：15分钟至24小时，或"永不自动更新"
- **诗词显示换行模式**：
  - 默认：系统默认规则
  - 智能标点换行：短诗在标点后自动换行
  - 强制标点换行：每句后强制换行
- **小组件背景色**：12种预设颜色 + 自定义 ARGB
- **小组件文本颜色**：8种预设颜色 + 自定义 ARGB
- **应用字体设置**（见上方字体配置）
- 配置变更实时刷新小组件

#### 小组件增强
- 支持自定义背景色和文本颜色
- 支持自定义字体
- 支持多种换行模式
- 显示标题、作者、朝代信息
- 完整原文展示（originContentList）
- 点击进入应用

#### 诗词类型检测 (PoemType.kt)
- 词牌名列表：800+ 词牌名，含变体
- 2字词牌：浣溪沙、如梦令、扬州慢等
- 3字词牌：卜算子、虞美人、清平乐等
- 多字词牌：水调歌头、念奴娇、沁园春等
- 智能检测逻辑避免误判

### 技术优化

#### UI/UX 优化
- Compose UI 现代设计
- 喜欢按钮弹簧动画效果
- 历史记录滑动删除
- 设置页面 BottomSheet 选择器
- 颜色预览和自定义对话框
- 字体预览功能

#### 数据层优化
- SentenceEntity 扩展支持原文和翻译列表
- SentenceResponse 完整解析
- PoemFormatter 智能换行处理
- WidgetPreferences 集中配置管理

#### 构建配置
- **ProGuard/R8 混淆规则**：
  - Gson 序列化保护
  - Retrofit/OkHttp 规则
  - Room 实体保护
  - Hilt 注入规则
  - Compose 运行时保护
- **Release 签名配置**：使用 jz.jks 签名文件
- **启用代码混淆**：Release 构建自动混淆

### 依赖版本

| 库 | 版本 |
|---|---|
| Kotlin | 2.0.21 |
| AGP | 8.7.2 |
| Gradle | 8.9 |
| Compose BOM | 2024.06.00 |
| Hilt | 2.51.1 |
| Room | 2.6.1 |
| Retrofit | 2.11.0 |
| WorkManager | 2.9.0 |
| OkHttp | 4.12.0 |
| Gson | 2.11.0 |

### 构建命令

```bash
# Debug 构建
./gradlew assembleDebug

# Debug 构建并安装
./gradlew installDebug

# Release 构建（需签名）
./gradlew assembleRelease

# 运行单元测试
./gradlew testDebugUnitTest

# Lint 检查
./gradlew lintDebug

# 清理并构建
./gradlew clean assembleDebug
```

---

## [v1.0.1] - 2025-02-01

### 版本升级

- **AGP 升级** 8.5.2 → 8.7.2
  - 支持 compileSdk 36
  - Gradle 8.9 配合使用

- **SDK 版本升级**
  - compileSdk: 34 → 36
  - targetSdk: 34 → 36
  - 添加 `android.suppressUnsupportedCompileSdk=36` 配置

### 依赖版本

| 库 | 版本 |
|---|---|
| Kotlin | 2.0.21 |
| AGP | 8.7.2 |
| Gradle | 8.9 |
| Compose BOM | 2024.06.00 |
| Hilt | 2.51.1 |
| Room | 2.6.1 |
| Retrofit | 2.11.0 |
| WorkManager | 2.9.0 |
| App Startup | 1.1.1 |
| Kotlin Coroutines | 1.8.1 |

### 构建配置

- **Java 版本**: 17
- **目标 SDK**: 36
- **最小 SDK**: 24

---

## [v1.0.0] - 2025-02-01

### 新增功能

- **主页面** - 今日推荐诗词展示页面
  - 使用 Jetpack Compose 实现声明式 UI
  - 显示诗句内容、作者、朝代信息
  - 刷新按钮获取新诗句
  - 加载状态和错误状态展示

- **历史记录** - 历史诗句查看功能
  - Room 数据库本地存储
  - 支持查看所有历史记录
  - 保留最近 100 条数据

- **桌面小组件** - 桌面励志句子展示
  - 支持 4x1 尺寸小组件
  - 显示精选句子
  - 点击刷新功能

- **后台更新** - WorkManager 定时更新
  - 可配置更新间隔
  - 应用退出后继续运行
  - App Startup 优化启动

### 技术优化

- **Kotlin 升级** 2.0.0 → 2.0.21
- **Gradle 升级** 8.2 → 8.7
- **AGP 升级** 8.2.0 → 8.5.2
- **KSP 升级** 1.9.20-1.0.14 → 2.0.21-1.0.25
- **依赖版本目录** - 新增 `libs.versions.toml`
  - 集中管理所有依赖版本
  - 使用 `alias()` 和 `libs.xxx` 声明依赖

- **Hilt 集成**
  - `@AndroidEntryPoint` 注入 Activity
  - `@HiltViewModel` 注入 ViewModel
  - `@Module` + `@InstallIn` 声明模块

- **架构重构**
  - `MainActivity` 迁移至 `ui/main/` 目录
  - `MainViewModel` 迁移至 `ui/main/` 目录
  - `MainScreen` 迁移至 `ui/main/` 目录

### 依赖版本

| 库 | 版本 |
|---|---|
| Kotlin | 2.0.21 |
| Compose BOM | 2024.06.00 |
| Hilt | 2.51.1 |
| Room | 2.6.1 |
| Retrofit | 2.11.0 |
| WorkManager | 2.9.0 |
| App Startup | 1.1.1 |

### 构建配置

- **Java 版本**: 17
- **目标 SDK**: 36
- **最小 SDK**: 24

### 构建命令

```bash
# Debug 构建
./gradlew assembleDebug

# Release 构建
./gradlew assembleRelease

# 运行测试
./gradlew test

# Lint 检查
./gradlew lintDebug
```

---

## 初始项目结构

项目初始包含以下基础配置：

- Android Gradle Plugin 配置
- Kotlin + Compose 环境
- Hilt 依赖注入框架
- Room 数据库配置
- Retrofit 网络请求
- WorkManager 后台任务
- App Startup 启动优化
- Material 3 主题配置
