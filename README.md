# 几枝 - 今日诗词

<div align="center">

![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-blue?logo=kotlin)
![Jetpack Compose](https://img.shields.io/badge/Compose-BOM%202026.12.00-blue)
![License](https://img.shields.io/badge/License-Apache%202.0-green)
![Min SDK](https://img.shields.io/badge/Min%20SDK-24-orange)

</div>

「几枝」是一款优雅的 Android 诗词展示应用，每日为你推荐一首经典诗词。应用采用纯 Kotlin 开发，结合 Jetpack Compose 现代 UI 框架，带来流畅自然的阅读体验。

> 介绍页：https://wen-carl.github.io/JiZhi/

## 功能特点

### 核心功能
- **每日诗词**：每日自动获取并展示精选诗词名句
- **换一句**：从本地历史中随机翻阅（不会连续给出同一句），离线也能看
- **刷新**：重新拉取服务端今日推荐
- **历史记录**：自动保存浏览过的诗词，支持查看、单条删除、清空与收藏
- **诗词详情**：展示完整诗词、作者、朝代、推荐理由与标签
- **翻译展示**：提供诗词的白话文翻译
- **喜欢收藏**：一键收藏喜欢的诗词；收藏项永不被历史裁剪删除
- **沉浸全屏**：双击空白处进入全屏，顶栏与按钮收起、诗句落到屏幕正中；再双击退出
- **顺滑过渡**：换一句时旧句淡出、新句淡入；点诗句卡片进详情，卡片飞进标题区再展开为全文

### 智能识别
- **词牌名检测**：智能识别词牌名，自动切换排版样式（诗 vs 词）
- **1200+ 词牌名库**：内置 1237 条词牌名与 272 条别名映射
- **精确高亮**：只把今日短句那几个字标出来，而非整段加粗

### 主题与配色
- **亮暗模式**：跟随系统 / 始终浅色 / 始终深色
- **跟随壁纸**：Material You 动态取色（Android 12+；更低版本回落到派生配色）
- **六套中国传统色预设**：青花瓷、胭脂、朱砂、竹青、敦煌、秋香
- **自定义主题**：四个种子色槽位（主色 / 次色 / 第三色 / 背景），其余配色由 Material HCT 算法自动派生，亮暗两套一次配置同时成立
- **取色器**：色盘（12 个 Material 基础色相 × 4 个明度档 = 48 色，加 34 个带名称的传统色）、HSV 取色器、RGB 编辑器与十六进制输入
- **实时预览**：选色过程中全 App 即时重绘；不保存离开即回滚

### 桌面小组件
- **桌面常驻**：以 Glance 小组件形式展示今日诗词，点击直达 App
- **定时更新**：支持 15 分钟到 1 天的自定义更新频率，或永不自动更新
- **离线兜底**：无网络时自动回落到本地历史记录；缓存为空时显示内置默认句
- **背景色配置**：提供 12 种预设背景色，支持自定义 ARGB
- **文字色配置**：提供 8 种预设文字色，支持自定义 ARGB
- **字体配置**：支持系统字族切换（衬线 / 无衬线 / 等宽 / 默认）

> 小组件尺寸由系统桌面决定（默认 3×2 格，可自由拉伸）。
> 所有小组件实例共用同一份配置；Glance 不支持自定义字体文件，自定义 ttf 仅作用于 App 内。

### 个性化设置
- **多语言支持**：支持中文、英文、跟随系统
- **换行模式**：默认、智能标点、强制标点三种模式
- **应用字体**：4 种系统字体 + 自定义 ttf/otf 文件（仅作用于 App 内，不影响小组件）
- **历史保留条数**：可设置保留 100 / 200 / 500 / 1000 条或永久保留

### 关于与更新
- **关于页**：应用图标、版本号、源码与开源许可链接
- **检查更新**：查 GitHub Releases，比对版本号后给出 APK 直链
- **无广告、无数据收集**：全部功能离线可用，数据只存在本机

## 技术栈

| 类别 | 技术 |
|------|------|
| **语言** | Kotlin 2.4.21 |
| **UI 框架** | Jetpack Compose (BOM 2026.12.00) + Material 3 |
| **导航** | Navigation Compose 2.10.2（单 Activity） |
| **依赖注入** | Hilt 2.61 |
| **本地存储** | Room 2.8.5 + DataStore 1.3.0 |
| **网络请求** | Retrofit 3.0.0 + OkHttp 5.5.1 + kotlinx.serialization 1.13.0 |
| **后台任务** | WorkManager 2.12.0 |
| **桌面小组件** | Glance AppWidget 1.2.0 |
| **架构模式** | MVI（State / Intent / SideEffect）+ 纯归约状态机 |
| **构建** | AGP 9.4.1 / Gradle 9.9.3 / compileSdk 37 / minSdk 24 / targetSdk 37 / JDK 17 |
| **质量** | detekt 1.23.8、Roborazzi 1.81.0（视觉回归）、Robolectric、Turbine |

## 项目结构

```
JiZhi/
├── core/
│   ├── model/                    纯 Kotlin/JVM，零 Android 依赖
│   │   ├── Sentence.kt               领域模型
│   │   ├── PoemType.kt               诗 / 词 枚举
│   │   ├── PoemTypeDetector.kt       诗词判定
│   │   ├── LineBreakMode.kt          换行模式枚举
│   │   ├── LineFormatter.kt          三档换行（唯一实现）
│   │   ├── Highlighter.kt            短句精确定位
│   │   ├── TextHighlighter.kt        高亮片段切分
│   │   ├── ColorParser.kt            ARGB 颜色解析
│   │   ├── ColorPalette.kt           取色器色盘（12 色相 × 4 档 + 34 传统色）
│   │   ├── PaletteId.kt              配色标识（壁纸 / 六套预设 / 自定义）
│   │   ├── PresetPalettes.kt         六套中国传统色种子
│   │   ├── ThemeSeeds.kt             四个种子色
│   │   ├── ThemeMode.kt              亮暗模式
│   │   ├── ColorRole.kt              ColorScheme 角色与 PaletteColors
│   │   ├── Contrast.kt               WCAG 对比度
│   │   ├── WidgetOptions.kt          字体/颜色/周期/保留条数选项
│   │   ├── CiTitlesLoader.kt         词牌库加载
│   │   └── resources/ci_titles.json  词牌库（1237 条 + 272 条别名映射）
│   └── data/                     Android Library
│       ├── db/                   Room：实体 / DAO / 数据库 / 转换器 / 迁移 / 领域映射
│       ├── prefs/                DataStore：token / 当前诗指针 / 用户设置
│       ├── remote/               Retrofit API 与 DTO
│       ├── repo/                 仓库接口与实现、历史裁剪
│       ├── theme/                TonalSchemeBuilder（HCT 派生配色）
│       ├── di/                   Hilt 模块（含 @IoDispatcher）
│       └── schemas/              Room 导出的 schema（1.json / 2.json）
├── app/                          Android Application
│   ├── ui/
│   │   ├── main/                 主屏
│   │   ├── detail/               详情页
│   │   ├── history/              历史页
│   │   ├── setting/              设置页
│   │   ├── customtheme/          自定义主题与取色器
│   │   ├── about/                关于页与检查更新
│   │   ├── components/           通用构件（卡片 / 分组标题 / 分隔线 / 设置行 / 单选面板）
│   │   ├── text/                 诗词排版（按真实测量宽度断行）
│   │   ├── navigation/           Compose Navigation
│   │   └── theme/                主题、配色映射、字体、本地化标签、间距与形状令牌、动效令牌
│   ├── widget/glance/            Glance 桌面小组件
│   ├── worker/                   WorkManager 定时更新
│   ├── src/sharedTest/           单测与仪器测试共用的假实现
│   ├── src/test/                 单元测试 + 截图测试
│   ├── src/androidTest/          Compose UI 测试
│   └── src/test/screenshots/     Roborazzi 基线图（40 张）
├── baselineprofile/              Baseline Profile 采集（macrobenchmark，需真机）
├── site/                         介绍站（纯静态，部署到 GitHub Pages）
├── config/detekt/                detekt 配置与各模块 baseline
├── buildSrc/                     Gradle 约定插件（编译目标 / 静态检查的唯一出处）
├── tools/                        词牌库清洗 / 站点静态与运行时验收 / 截图采集脚本
└── docs/superpowers/             设计与计划文档（历史记录）
```

依赖方向单向：`app → core:data → core:model`。

## 测试与质量门禁

| 层次 | 数量 | 命令 |
|------|------|------|
| `core:model` 单元测试（纯 JVM，毫秒级） | 85 | `./gradlew :core:model:test` |
| `core:data` 单元测试（Room 转换器 / 迁移 / JSON 契约 / 配色派生） | 38 | `./gradlew :core:data:testDebugUnitTest` |
| `app` 单元测试（ViewModel 状态机 / 路由 / 主题配置） | 125 | `./gradlew :app:testDebugUnitTest` |
| Compose UI 测试（需设备或模拟器） | 22 | `./gradlew connectedDebugAndroidTest` |

```bash
# 全部单元测试
./gradlew :core:model:test :core:data:testDebugUnitTest :app:testDebugUnitTest

# 静态检查（存量问题记在 baseline，只阻断新增）
./gradlew detekt

# 视觉回归：比对基线图 / 重新录制基线图
./gradlew verifyRoborazziDebug
./gradlew recordRoborazziDebug
```

### Baseline Profile

AndroidX 各库自带的 profile 已由 AGP 自动合并进 release APK
（`assets/dexopt/baseline.prof`）。**应用自己**的热路径由 `:baselineprofile`
模块用 macrobenchmark 采集：

```bash
./gradlew :app:generateBaselineProfile
```

需要**真机**（或已 root 的模拟器）与 release 签名 ——
缺 `keystore.properties` 时 release 是未签名的，装不上设备。
采集结果写到 `app/src/release/generated/baselineProfiles/`，那是「期望值」，要随代码一起提交。

单元测试覆盖：诗词判定、词牌库完整性、换行规则、短句高亮、颜色解析与色盘完整性、
WCAG 对比度、更新周期换算、Room 类型转换器与 v1→v2 迁移、API JSON 契约、
HCT 配色派生、六个 ViewModel 的全部状态迁移、路由参数转义。

视觉回归覆盖取色器的三个组件（色盘 / HSV 取色器 / RGB 编辑器）在亮暗两套主题下的渲染，
另有设置页、关于页等页面的基线，合计 40 张，存放在 `app/src/test/screenshots/`。

## 快速开始

### 环境要求

- Android Studio（需支持 AGP 9.4 与 compileSdk 37）
- JDK 17
- Android SDK Platform 37（API 37.2）

### 构建项目

```bash
# Debug 构建
./gradlew assembleDebug

# Debug 构建并安装到设备
./gradlew installDebug

# Release 构建（需先配置签名，见下）
./gradlew assembleRelease
```

APK 输出名为 `JiZhi-$versionName-$versionCode-$buildType.apk`。
`versionName` 由最近的 git tag 递增得到（格式 `XX.YY.ZZ`），`versionCode` 为构建时刻的 Unix 时间戳（秒）。
Debug 包带 `.debug` 后缀，可与正式包共存。

### 签名配置

签名信息从项目根目录的 `keystore.properties` 读取，**该文件不会入库**：

```bash
cp keystore.properties.example keystore.properties
# 填入 storeFile / storePassword / keyAlias / keyPassword
```

未配置时 `assembleRelease` 会产出未签名 APK，Debug 构建使用默认调试签名。

### 项目导入

1. 克隆项目到本地
2. 使用 Android Studio 打开项目
3. 等待 Gradle 同步完成
4. 运行或构建

## API 说明

应用数据来源于 [今日诗词 API](https://www.jinrishici.com/)，感谢提供免费的开源诗词数据接口。

| 端点 | 方法 | 用途 |
|------|------|------|
| `/token` | GET | 获取用户令牌（以 `X-User-Token` 请求头携带） |
| `/sentence` | GET | 获取每日诗句 |

> 该接口按日返回同一首诗句，因此「换一句」走的是本地历史而非重新请求。

## 贡献指南

欢迎提交 Issue 和 Pull Request！

1. Fork 本项目
2. 创建功能分支 (`git checkout -b feature/xxx`)
3. 提交更改 (`git commit -m 'Add xxx'`)
4. 推送分支 (`git push origin feature/xxx`)
5. 创建 Pull Request

### 改动依赖之后

项目开启了 Gradle 依赖校验（`gradle/verification-metadata.xml`，
buildSrc 还有一份），构建时会核对每个构件的 SHA-256。
新增或升级依赖后，需要重新生成校验文件，否则构建会报
「Dependency verification failed」：

```bash
./gradlew --write-verification-metadata sha256 :app:assembleDebug
./gradlew -p buildSrc --write-verification-metadata sha256 build
```

生成的文件要一起提交 —— 它是校验的「期望值」，不是构建中间产物。

### 改动 Gradle 版本之后

Gradle 发行包走腾讯镜像下载，根项目与 `buildSrc` 两处 `gradle-wrapper.properties`
都带 `distributionSha256Sum`，wrapper 会比对下载物摘要，不符即中止。
摘要取自官方 `gradle-9.9.3-bin.zip.sha256`。

**升级 Gradle 版本时，根项目与 buildSrc 两处的版本号与摘要要一起改** ——
漏改任一处，IDE 为 buildSrc 解析发行版时会回落官方源，或摘要比对直接失败。

## 许可证

本项目基于 Apache License 2.0 许可证开源。

---

<div align="center">

**让每一次打开手机，都遇见一首诗**

</div>
