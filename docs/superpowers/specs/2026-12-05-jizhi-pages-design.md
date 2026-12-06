# 几枝项目介绍页（GitHub Pages）设计

日期：2026-12-05
状态：已确认（方案 B）

## 意图与原因

「几枝」是一个面向普通用户的 Android 诗词应用，但仓库只有一个 README。
现在 `https://wen-carl.github.io/JiZhi/` 已经在跑，源是 `main` 根目录，Jekyll 只是把
README 渲染成网页 —— 能打开，但不是介绍页：没有截图、没有下载入口、没有视觉设计。

用户要的是一个**给普通用户看的、好看的介绍页**：打开后知道这是什么、为什么值得装、
在哪里下载。不是给开发者/面试官看的项目展示页。

成功的标志：一个没用过的人打开页面，30 秒内明白「每天一首诗词，放在桌面」，
并且能点到最新 APK 下载。

## 目标

1. 一个单页介绍站：首屏、功能、主题演示、下载、页脚。
2. 视觉上有明确的「中国传统」气质，不是通用 SaaS 模板。
3. 下载按钮指向**最新 Release 的签名 APK**，版本号/大小自动更新，失败有兜底。
4. 页面只用真实 App 截图，不用拼贴假 UI。
5. 纯静态 HTML/CSS/JS，无前端构建链，`site/` 独立于 Android 工程。
6. 通过 GitHub Actions 部署到 Pages，与现有 CI / Release 工作流并列。

## 非目标

- 不做技术架构展示（架构图、代码片段、测试覆盖率）。
- 不做多语言切换。App 有中英双语，但介绍页 v1 只做中文。
- 不接 Play 商店，不做应用内截图上传，不做评论/统计（不引入第三方脚本）。
- 不做博客、文档站、更新日志页。

## 反目标（这样做算失败）

- 看起来像模板换了个标题。
- 首屏先讲 Jetpack Compose、MVI、1237 条词牌库。
- 截图是模拟器里的空白页、加载中、ANR 弹窗，或带着测试用的悬浮层。
- 下载按钮 404，或者下载到未签名/旧版本 APK。
- 为了几个静态页面引入 Node/Vite/Astro 构建链。

## 约束

- Pages 站点在 `/JiZhi/` 子路径下，所有资源必须用**相对路径**，不能以 `/` 开头。
- `main` 已有分支保护：改动必须走分支 + PR，不能直接 push。
- 仓库目前**没有 LICENSE 文件**，但 README 与工程都声明 Apache-2.0。
  页脚要写许可证，因此设计里附带一个补 `LICENSE`（Apache-2.0 全文）的小改动。
- App 最低 Android 7.0（minSdk 24），下载页要写清。
- 页面不加载外部字体/CDN：GitHub Pages 在国内访问不稳定，外部字体失败会退化得很难看。
- 截图来自 1080×2400 / 420dpi 的模拟器（`jizhi_api37`），开启沉浸模式后整屏采集。

## 方案（已选定 B）

| 方案 | 做法 | 取舍 |
|---|---|---|
| A. `docs/` + 现有 Pages | Pages 源改 `main /docs`，站点 `docs/index.html` | 零 workflow，但站点与设计文档混在一起，以后迁移麻烦 |
| **B. `site/` + Actions（选定）** | 站点放 `site/`，新增 Pages 部署 workflow，Pages 源切到 GitHub Actions | 与 Android 工程彻底分开，仍是纯静态；多一条 workflow |
| C. 根目录 `index.html` | Pages 源保持 `/` | 零配置，但根目录变乱，截图资源会散落 |

选 B：仓库已经有 CI / Release 两条 workflow，再加一条 Pages 部署是同一套模式；
`site/` 里的截图、图标、样式不会混进 Android 工程。

## 站点设计

### 页面结构（单页，自上而下）

1. **顶栏**（sticky，半透明纸色 + 毛玻璃）：`几枝` 字标；右侧「功能 / 主题 / 下载 / GitHub」。
   移动端收成两行或只留「下载」。
2. **首屏**：左侧标题「每天，一首好诗」+ 一句说明 + 两个按钮（下载 APK / 看源码），
   右侧一台手机的正面截图（首页），旁边一条竖排诗句做装饰。
   底下一条小字：`Android 7.0+ · 免费 · 无广告 · 开源`。
3. **功能**：六张卡片，内联 SVG 图标 + 标题 + 两行说明：
   每日一诗 / 换一句 / 词牌识别 / 精确高亮 / 历史与收藏 / 桌面小组件。
   卡片下方是四张并排的手机截图：详情、历史、主题、深色首页。
4. **主题**：六套传统色（青花瓷、胭脂、朱砂、竹青、敦煌、秋香）做成可点的色卡。
   点色卡 → 页面强调色、示例诗词卡片的配色**实时切换**（CSS 变量 + 过渡），
   旁边是自定义主题页的真实截图。这是全页唯一的交互演示。
5. **细节**（三条，短）：跟随壁纸取色（Android 12+）/ 亮暗一次配置同时成立 /
   离线也能翻历史。
6. **下载**：墨色卡片。左边版本号、大小、发布日期、直链按钮；右边三步安装说明
   （下载 → 允许安装未知来源 → 打开）。
   版本信息由页面 JS 请求 GitHub Releases API 填充；请求失败就退化为
   「前往 Releases 页面下载」的静态链接，不显示错误。
7. **页脚**：数据来源今日诗词 API、开源地址、问题反馈、Apache-2.0。

### 视觉方向

- **底色**：宣纸米白 `#F7F3EA`；深色区块用墨黑 `#1C1B19`。
- **文字**：正文墨色 `#1C1B19`，次要 `#6B655C`。
- **强调**：朱砂 `#B23A2F`（按钮、链接、下划线），竹青 `#3B7A57` 做第二强调，金 `#B08A4A` 做细线/点缀。
- **字体**：标题/诗句用衬线栈 `"Songti SC", "Noto Serif CJK SC", "Source Han Serif SC", "SimSun", serif`；
  正文用 `"PingFang SC", "Noto Sans CJK SC", "Microsoft YaHei", system-ui, sans-serif`。
  不下载字体文件，靠系统字体；行高 1.7，正文 17px。
- **质感**：纸面用 CSS 渐变 + 极淡噪点（内联 SVG data URI），不能靠大图。
- **装饰**：首屏右侧一条竖排诗句（`writing-mode: vertical-rl`），半透明墨色。
- **动效**：滚动进入时淡入上移（IntersectionObserver，一次），
  主题切换用 400ms 颜色过渡；`prefers-reduced-motion` 下全部关闭。
- **手机框**：CSS 画的圆角机身（1px 内描边 + 投影），截图 `object-fit: cover`。

### 下载逻辑

- 页面加载后请求 `https://api.github.com/repos/wen-carl/JiZhi/releases/latest`。
- 取 `tag_name`、`published_at`、第一个 `.apk` 资产的 `name` / `size` / `browser_download_url`。
- 直链按钮指向该 `browser_download_url`；旁边显示 `v{tag_name} · {size} MB · {date}`。
- 任何一步失败：按钮退回 `https://github.com/wen-carl/JiZhi/releases/latest`，
  说明文字退化为「前往 Releases 页面下载最新版本」。
- 不做 API 缓存、不写 localStorage；GitHub 未认证额度 60 次/小时/IP，够用。

### 文件布局

```
site/
├── index.html
├── styles.css
├── main.js
└── assets/
    ├── shot-home-light.png
    ├── shot-home-dark.png
    ├── shot-detail.png
    ├── shot-history.png
    ├── shot-settings.png
    ├── shot-about.png
    ├── shot-custom-theme.png
    └── shot-picker.png
.github/workflows/pages.yml      # 构建 → upload-pages-artifact → deploy-pages
LICENSE                          # Apache-2.0 全文
```

图片统一 1080×2400（沉浸模式整屏），保留 PNG，单张 ≤ 420KB，总资源 < 2MB。

### 截图清单与采集

在 `jizhi_api37` 模拟器上安装最新 debug 包，逐屏用 `adb exec-out screencap -p` 采集。
采集脚本是 `tools/capture_screenshots.sh`；配色由脚本顶部的 `PALETTE` 变量决定
（默认「竹青」），站点的截图与文案都按它来描述。

| 文件 | 页面 | 状态 |
|---|---|---|
| shot-home-light.png | 首页 | 竹青配色，浅色中文界面 |
| shot-home-dark.png | 首页 | 深色模式（走应用内「常暗」，不重启应用） |
| shot-detail.png | 详情 | 完整诗词，今日那一句高亮 |
| shot-history.png | 历史 | 五条左右记录，其中一条已收藏 |
| shot-settings.png | 设置 | 外观与阅读 / 小组件 / 数据与语言 / 关于，四个分组 |
| shot-about.png | 关于 | 应用图标、版本号、源码与开源许可 |
| shot-custom-theme.png | 自定义主题 | 四个种子色槽位，预设选择器带色块 |
| shot-picker.png | 取色器 | 色相 × 四档色盘 + 传统色名 |

历史列表在全新模拟器上只有一条，采集前用 `run-as` 把本地 Room 库拉到电脑，
用 Python `sqlite3` 插入几条真实古诗词记录再推回（App 已停止），让截图里的历史页
有内容可看。**推回前先删掉设备上的 `-wal` 与 `-shm`**：旧 WAL 里的页会把刚写入的
种子数据盖回去，表现为「插进去了但界面里没有」。

同一批截图里的首页、详情、历史必须是同一首「今日诗词」——一次会话里拍完，
中途不要重启应用（重启会重新拉一次诗）。深色模式也用应用内的「常暗」而不是改系统
深浅色，原因同上。采集后检查每张图：无弹窗、无加载态、无键盘、文字完整。不合格就重采。

### 部署

`pages.yml`：

- 触发：`push` 到 `main` 且 `paths: site/**`、`.github/workflows/pages.yml`；`workflow_dispatch`。
- 权限：`contents: read`、`pages: write`、`id-token: write`。
- `concurrency: group: pages, cancel-in-progress: false`。
- 步骤：`checkout` → `configure-pages` → `upload-pages-artifact`（path `site`）→ `deploy-pages`。
- 仓库设置：Pages 源从「Deploy from a branch / main /」改为「GitHub Actions」。
  通过 `gh api -X PUT repos/wen-carl/JiZhi/pages -f build_type=workflow` 完成。

### 交付方式

新分支 `feat/pages-site` → PR → 合并到 `main`（分支保护要求 PR）。
合并后 Actions 自动发布，人工打开线上地址复核首屏、下载按钮、手机宽度。

## 已定的取舍

- 中文单语，不做语言切换（App 用户以中文为主，英文版内容翻倍且没人维护）。
- 不打包 webfont，用系统衬线栈（避免字体文件、FOUT 与版权问题）。
- 不做二维码（链接随版本变化，静态二维码会过期）。
- 不做暗色介绍页（App 有暗色，页面保持纸色；深色截图只作为图片出现）。
- 六套色卡用 `PresetPalettes` 的**种子色**，不预计算派生整套配色 —— 色卡要的是辨识度，
  与 App 截图的一致性交给截图本身。
- `LICENSE` 用 Apache-2.0 官方全文，附录里的版权占位符保留原样，不擅自填人名。
- 首屏不做自动轮播/视频，静态截图更稳，也更符合「安静读诗」的调性。

## 留给实现者

- 具体文案措辞（以 README 事实为准，不夸大、不编造功能）。
- 卡片图标的 SVG 造型、间距、字号微调。
- 手机框的圆角半径、投影强度。
- 移动端断点（建议 860px）与首屏在窄屏下的堆叠顺序。
- 噪点纹理的强度（要极淡，不能影响文字对比度）。
