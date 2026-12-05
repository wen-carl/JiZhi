# 几枝 - 今日诗词

<div align="center">

![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-blue?logo=kotlin)
![Jetpack Compose](https://img.shields.io/badge/Compose-BOM%202026.12.00-blue)
![License](https://img.shields.io/badge/License-Apache%202.0-green)
![Min SDK](https://img.shields.io/badge/Min%20SDK-24-orange)

</div>

「几枝」是一款优雅的 Android 诗词展示应用，每日为你推荐一首经典诗词。应用采用纯 Kotlin 开发，结合 Jetpack Compose 现代 UI 框架，带来流畅自然的阅读体验。

## 功能特点

### 核心功能
- **每日诗词**：每日自动获取并展示精选诗词名句
- **换一句**：从本地历史中随机翻阅，离线也能看
- **刷新**：重新拉取服务端今日推荐
- **历史记录**：自动保存浏览过的诗词，支持查看、删除与收藏
- **诗词详情**：展示完整诗词、作者、朝代、推荐理由与标签
- **翻译展示**：提供诗词的白话文翻译
- **喜欢收藏**：一键收藏喜欢的诗词

### 智能识别
- **词牌名检测**：智能识别词牌名，自动切换排版样式（诗 vs 词）
- **1200+ 词牌名库**：内置完整词牌名数据库（含别体映射）
- **精确高亮**：只把今日短句那几个字标出来，而非整段加粗

### 桌面小组件
- **桌面常驻**：以 Glance 小组件形式展示今日诗词，点击直达 App
- **定时更新**：支持 15 分钟到 1 天的自定义更新频率
- **离线兜底**：无网络时自动回落到本地历史记录
- **背景色配置**：提供 12 种预设背景色，支持自定义颜色
- **文字色配置**：提供 8 种预设文字色
- **字体配置**：支持系统字体切换（衬线 / 无衬线 / 等宽 / 默认）

> 小组件尺寸由系统桌面决定，可自由拉伸。

### 个性化设置
- **多语言支持**：支持中文、英文、跟随系统
- **换行模式**：默认、智能标点、强制标点三种模式
- **应用字体**：4 种系统字体 + 自定义 ttf/otf 文件（仅作用于 App 内，不影响小组件）
- **历史保留条数**：可设置保留 100 / 200 / 500 / 1000 条或永久保留
- **主题适配**：深色/浅色主题自动适配，支持 Material You 动态取色

## 技术栈

| 类别 | 技术 |
|------|------|
| **语言** | Kotlin 2.4.21 |
| **UI 框架** | Jetpack Compose (BOM 2026.12.00) |
| **依赖注入** | Hilt 2.61 |
| **本地存储** | Room 2.8.5 + DataStore 1.3.0 |
| **网络请求** | Retrofit 2.12.0 + OkHttp 4.12.1 |
| **后台任务** | WorkManager 2.12.0 |
| **架构模式** | MVI（State / Intent / SideEffect）+ 纯归约状态机 |
| **构建** | AGP 9.4.1 / Gradle 9.9.3 / compileSdk 37 / minSdk 24 |

## 项目结构

```
JiZhi/
├── core/
│   ├── model/            纯 Kotlin/JVM，零 Android 依赖
│   │   ├── Sentence.kt           领域模型
│   │   ├── PoemTypeDetector.kt   诗/词判定
│   │   ├── LineFormatter.kt      三档换行（唯一实现）
│   │   ├── Highlighter.kt        短句精确高亮
│   │   ├── WidgetOptions.kt      字体/颜色/周期等选项
│   │   └── resources/ci_titles.json   词牌库（1200+ 条）
│   └── data/             Android Library
│       ├── db/           Room：实体 / DAO / 数据库
│       ├── prefs/        DataStore：token / 小组件缓存 / 用户设置
│       ├── remote/       Retrofit API 与 DTO
│       ├── repo/         仓库接口与实现
│       └── di/           Hilt 模块
└── app/                  Android Application
    ├── ui/               四个页面（主屏 / 详情 / 历史 / 设置）
    │   └── theme/        主题与字体
    ├── ui/navigation/    Compose Navigation
    ├── widget/           Glance 桌面小组件
    └── worker/           WorkManager 定时更新
```

依赖方向单向：`app → core:data → core:model`。

## 测试

```bash
# 单元测试（core:model 纯 JVM，毫秒级；core:data 含 Room 转换器）
./gradlew :core:model:test :core:data:testDebugUnitTest

# UI 测试（需要设备或模拟器）
./gradlew connectedDebugAndroidTest
```

词牌判定、换行规则、高亮定位、更新周期换算、Room 类型转换器均有单元测试覆盖。

## 快速开始

### 环境要求

- Android Studio Arctic Fox 或更高版本
- JDK 17+
- Android SDK 37

### 构建项目

```bash
# Debug 构建
./gradlew assembleDebug

# Debug 构建并安装到设备
./gradlew installDebug

# Release 构建（需先配置签名，见下）
./gradlew assembleRelease
```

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

## 许可证

本项目基于 Apache License 2.0 许可证开源。

---

<div align="center">

**让每一次打开手机，都遇见一首诗**

</div>
