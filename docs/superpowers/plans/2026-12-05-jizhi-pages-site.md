# 几枝介绍页（GitHub Pages）实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在 `site/` 下做出一个面向普通用户的中文单页介绍站，并用 GitHub Actions 发布到 `https://wen-carl.github.io/JiZhi/`。

**Architecture:** 纯静态 HTML/CSS/JS，一个 `index.html`、一个 `styles.css`、一个 `main.js`，没有构建步骤。截图是真实 App 截图，由 `adb` 采集。部署走 `actions/upload-pages-artifact` + `actions/deploy-pages`，Pages 源切到 GitHub Actions。

**Tech Stack:** HTML5 / CSS（自定义属性、Grid、`prefers-reduced-motion`）/ 原生 JS（`fetch` GitHub Releases API）/ Python 3 标准库（验收脚本）/ Node 24（JS 语法检查、通过 CDP 做运行时检查）/ Bash + adb（截图采集）。

**Spec:** `docs/superpowers/specs/2026-12-05-jizhi-pages-design.md`

## 执行结果（2026-12-05）

Task 1–9 已在工作区完成，`python3 tools/check_site.py` 与 `node tools/check_runtime.mjs` 均通过。
与计划相比的偏差：

- 截图资产 `shot-theme.png` 改为 `shot-custom-theme.png`：App 的配色选择器是纯文字列表，
  没有色块，唯一有颜色的是自定义主题页的四个槽位。
- 采集脚本加了三处适配：模拟器屏幕实际是 1080×2424，用 `wm size 1080x2400` 覆盖；
  配色弹层要上拖把手才露出「自定义」入口；`adb shell` 会把参数重新拼接，
  写文件必须用整串 `adb shell "run-as $PKG sh -c 'cat > ...'"`。
- `tools/check_runtime.mjs` 额外断言：六张图全部加载成功、六张功能卡齐全、
  320px 无横向滚动、离线与禁用 JS 时下载区仍可用。
- 站点文案把「种子色 / HCT」等术语换成「基础色」，面向普通用户。

## Global Constraints

- 站点在 `/JiZhi/` 子路径下：所有站内资源引用必须是相对路径（`assets/x.png`、`styles.css`），**禁止**以 `/` 开头。
- 不引入前端框架、构建工具、包管理器依赖；`site/` 里只有 HTML/CSS/JS/图片。
- 不加载任何外部字体、CDN、统计脚本。允许的外部域名只有 `github.com`、`api.github.com`、`www.jinrishici.com`。
- 文案只用中文（`<html lang="zh-CN">`），事实以 `README.md` 为准，不编造功能。
- 页面必须无 JS 也能读到全部内容并下载 APK（下载按钮静态指向 `https://github.com/wen-carl/JiZhi/releases/latest`，JS 只负责升级为直链）。
- 图片：每张 ≤ 420KB，`site/assets/` 合计 ≤ 2MB，全部带 `width` / `height` / 非空 `alt`。
- 视觉令牌：纸色 `#F7F3EA`、墨色 `#1C1B19`、次要文字 `#6B655C`、分隔线 `#DCD3C2`、朱砂 `#B23A2F`、竹青 `#3B7A57`、金 `#B08A4A`。
- 六套传统色（取自 `PresetPalettes`，不得改值）：
  `qinghua #1E5AA8/#4A90D9/#C9DCEF/#F2F5F7`、
  `yanzhi #9D2933/#D75B6A/#E8A0A8/#FBF3F0`、
  `zhuansha #C1352A/#E05A47/#F0A08A/#FBF4E8`、
  `zhuqing #3B7A57/#5E9C73/#A8C9A0/#F1F6F2`、
  `dunhuang #C56A2A/#4A6E8A/#D4A24C/#F7F1E4`、
  `qiuxiang #8C7A3F/#B5A05A/#D8C99B/#F8F4E6`。
- 动画必须在 `prefers-reduced-motion: reduce` 下全部关闭。
- **不提交任何改动**：本计划的每一步只改工作区，`git commit` / `push` / PR 只在用户明确要求后执行（AGENTS.md 规则 2）。
- 改完 Android 工程文件（`AGENTS.md`、`README.md`）后必须跑 `./gradlew assembleDebug`（AGENTS.md 规则 3）。

## Review Focus

- **GitHub API 不可用 / 被限流 / 离线**：下载区必须仍显示可用按钮，指向 Releases 页面，不出现错误文案、不出现禁用按钮、不留下「正在获取…」。
- **JS 被禁用**：首屏、功能、主题、下载四个区块内容完整，下载按钮可用，色卡退化为静态色块。
- **窄屏 320px**：没有横向滚动，手机截图不溢出，导航不遮挡内容。
- **系统没有衬线中文字体（Windows）**：标题回落到 `SimSun`/`serif`，字号与行高不跳变，不出现豆腐块。
- **键盘 / 读屏**：Tab 可依次到达导航、下载按钮与六张色卡；色卡有可见焦点与 `aria-pressed`；装饰图 `alt=""`，内容图 `alt` 说清画面。

---

### Task 1: 验收脚本与站点骨架

**Files:**
- Create: `tools/check_site.py`
- Create: `site/index.html`
- Create: `site/styles.css`
- Create: `site/main.js`

**Interfaces:**
- Produces: 站点根 `site/`；`index.html` 的锚点 `#features`、`#themes`、`#download`；`data-download`（下载按钮）、`data-fallback`（下载区兜底地址）、`data-palette`（色卡）；CSS 令牌 `--paper --paper-soft --ink --ink-soft --line --accent --accent-ink --gold`；`main.js` 的 `initPalettes()` / `initDownload()` / `initReveal()`。
- 后续任务只往这三个文件里加区块，不改令牌名与 data 属性名。

- [ ] **Step 1: 写验收脚本（先失败）**

创建 `tools/check_site.py`，只用标准库，断言下面全部条件；任何一条不满足就打印 `FAIL: <原因>` 并以 1 退出，全通过打印 `OK: all site checks passed`：

1. `site/index.html`、`site/styles.css`、`site/main.js` 存在。
2. `<html lang="zh-CN">`；`<title>` 含「几枝」；`<meta name="description">` 非空；`<meta name="viewport" content="width=device-width...">`。
3. 站内 `src` / `href`（排除 `#`、`mailto:`、`http(s):`）：不以 `/` 开头，且目标文件存在（去掉 `?`/`#` 之后）。
4. 所有外部 `http(s)` URL 的 host 属于 `github.com`、`api.github.com`、`www.jinrishici.com`、`jinrishici.com`。
5. 每个 `<img>`：`alt` 非空、有 `width` 和 `height`、文件存在、单张 ≤ 420KB；`site/assets/` 合计 ≤ 2MB。
6. 页面含 `id="features"`、`id="themes"`、`id="download"`；至少 6 个 `data-palette` 按钮，取值恰为 `qinghua yanzhi zhuansha zhuqing dunhuang qiuxiang`；至少一个 `data-download` 链接、一个 `data-fallback` 元素。
7. 6 个功能卡（`.feature-card`）与 5 个截图文件名齐全：`shot-home-light.png shot-home-dark.png shot-detail.png shot-history.png shot-custom-theme.png shot-picker.png`，PNG 宽高为 1080×2400。
8. `styles.css` 含 `--paper`、`--ink`、`--accent`、`@media (max-width: 860px)`、`prefers-reduced-motion: reduce`。
9. `main.js` 含 `https://api.github.com/repos/wen-carl/JiZhi/releases/latest`、`browser_download_url`、`releases/latest` 兜底，以及六个色值的 CSS 变量写入（`--accent`）。
10. `main.js` 与 `index.html` 都不含 `fonts.googleapis.com`、`cdn.`、`unpkg.com`、`jsdelivr`。

PNG 尺寸用 `struct.unpack(">II", data[16:24])` 读 IHDR，不引第三方库。

- [ ] **Step 2: 运行，确认失败**

Run: `python3 tools/check_site.py`
Expected: 非 0 退出，第一行 `FAIL: site/index.html 不存在`。

- [ ] **Step 3: 建骨架**

`site/index.html`：`<!doctype html>`、`html lang="zh-CN"`、charset、viewport、`title 几枝 · 每天，一首好诗`、description、`<link rel="stylesheet" href="styles.css">`、`<script src="main.js" defer>`、跳转链接「跳到正文」、`<header class="site-header">` 里放字标与导航（功能 / 主题 / 下载 / GitHub）、`<main id="main">` 空壳、`<footer>` 只写版权行。

`site/styles.css`：`*, *::before, *::after { box-sizing: border-box }`；`:root` 写入 Global Constraints 的令牌（`--accent` 默认 `#B23A2F`、`--accent-ink` `#FFF8F3`）；`body` 用纸色/墨色与正文无衬线栈，标题用衬线栈；`.wrap { max-width: 1120px; margin-inline: auto; padding-inline: 24px }`；移动端 `@media (max-width: 860px)` 只放 `padding-inline: 18px`。

`site/main.js`：`(() => { "use strict"; })();`。

- [ ] **Step 4: 跑检查，确认只剩后续任务的失败**

Run: `python3 tools/check_site.py`
Expected: 退出 1，报错只剩截图缺失、功能卡缺失、`data-palette` 缺失、JS 关键串缺失；不再报「index.html 不存在」。

- [ ] **Step 5: 起本地服务器确认可访问**

Run: `python3 -m http.server 8080 --directory site`（后台），`curl -s -o /dev/null -w "%{http_code}" http://127.0.0.1:8080/`
Expected: `200`。

---

### Task 2: 真实截图资产

**Files:**
- Create: `site/assets/shot-home-light.png`、`shot-home-dark.png`、`shot-detail.png`、`shot-history.png`、`shot-custom-theme.png`、`shot-picker.png`
- Create: `tools/capture_screenshots.sh`

**Interfaces:**
- Produces: 六张 1080×2400 PNG，文件名固定，供 Task 3/4/5 的 `<img>` 使用。

- [ ] **Step 1: 启动可用的模拟器**

Run:
```bash
pkill -9 -f qemu-system-x86_64-headless 2>/dev/null
nohup ~/Library/Android/sdk/emulator/emulator -avd jizhi_api37 \
  -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect \
  -no-snapshot-save -dns-server 223.5.5.5,119.29.29.29 \
  > /tmp/jz_emulator.log 2>&1 &
adb wait-for-device
```
Expected: `adb devices` 显示 `emulator-5554 device`，`getprop sys.boot_completed` 为 `1`。

- [ ] **Step 2: 固定环境（语言、错误弹窗、系统栏）**

```bash
adb shell settings put global hide_error_dialogs 1
adb shell settings put global policy_control immersive.full=*
adb root; adb wait-for-device
adb shell setprop persist.sys.locale zh-CN
adb shell setprop ctl.restart zygote
adb wait-for-device
```
Expected: 重启后 `adb shell getprop persist.sys.locale` 为 `zh-CN`；桌面为中文。

- [ ] **Step 3: 安装并确认能取到今日诗词**

```bash
adb install -r app/build/outputs/apk/debug/JiZhi-00.00.03-1796460399-debug.apk
adb shell am start -n com.jizhi.debug/com.jizhi.ui.main.MainActivity
sleep 12
adb shell dumpsys window | grep mCurrentFocus
```
Expected: 焦点是 `com.jizhi.ui.main.MainActivity`；`uiautomator dump` 里没有「正在获取」/「无响应」/`isn't responding`，有中文诗句文本。

- [ ] **Step 4: 写采集脚本 `tools/capture_screenshots.sh`**

脚本做四件事，任何一步失败就非 0 退出：
1. `dump()` 拉 `uiautomator dump` 到 `/tmp/jz_ui.xml`；`assert_clean` 检查其中不含 `无响应`、`isn't responding`、`正在获取`、`Fetching`。
2. `tap_desc "<文字>"`：从 dump 里按 `content-desc` 找节点，取 `bounds` 中点 `adb shell input tap`。
3. `shot <名字>`：`adb exec-out screencap -p > site/assets/shot-<名字>.png`，然后 `sips -g pixelWidth -g pixelHeight` 断言 1080×2400，文件 ≤ 420KB。
4. 流程：首页浅色（`shot-home-light`）→ 点「历史记录」→（若列表为空先回首页刷新）→ `shot-history` → 返回 → 点诗句卡片 → `shot-detail` → 返回 → 点「设置」→ 找「主题」入口 → 进「自定义主题」并截 `shot-custom-theme` → 点任一槽位进选色页 → `shot-picker` → 返回两级 → 首页切深色（`adb shell cmd uimode night yes`，等 2s 重进 App）→ `shot-home-dark`。

- [ ] **Step 5: 逐张验收**

Run: `bash tools/capture_screenshots.sh && python3 tools/check_site.py`
Expected: 六张图存在、尺寸 1080×2400、每张 ≤ 420KB；`check_site.py` 不再报图片缺失（仍会报功能卡与色卡，那是 Task 3–5 的事）。

---

### Task 3: 首屏与页脚

**Files:**
- Modify: `site/index.html`、`site/styles.css`

**Interfaces:**
- Consumes: `site/assets/shot-home-light.png`
- Produces: `<section class="hero">`；主下载按钮 `<a class="btn btn-primary" data-download href="https://github.com/wen-carl/JiZhi/releases/latest">下载 APK</a>`；`#themes` 的预览卡容器 `.preview-card`（Task 5 往里填色）。

- [ ] **Step 1: 写首屏结构**

首屏左侧：`<h1>每天，一首好诗</h1>`；`<p class="hero-sub">几枝把一首精选诗词放在你的桌面。晨起读一句，通勤看一眼，睡前抄一遍。</p>`；按钮组（`下载 APK` 主按钮 + `在 GitHub 上查看` 次按钮，后者 `href="https://github.com/wen-carl/JiZhi"`）；`<p class="hero-meta">Android 7.0 及以上 · 免费 · 无广告 · 开源</p>`。
右侧：`.phone` 里 `<img src="assets/shot-home-light.png" width="1080" height="2400" alt="几枝首页：青花瓷配色下的今日诗词与作者朝代">`；`.phone` 上叠一条竖排诗句 `<span class="hero-poem" aria-hidden="true">帘外五更风，消受晓寒时节。</span>`。

- [ ] **Step 2: 写首屏样式**

`.hero { display:grid; grid-template-columns: 1.05fr .95fr; gap: 64px; align-items:center; padding-block: 96px 72px }`；h1 `font-size: clamp(40px, 5vw, 68px); line-height:1.15; letter-spacing:.02em`；`.btn-primary` 用 `--accent` 底、`--accent-ink` 字、`border-radius: 999px`、`padding: 14px 28px`，`hover` 时加深 6%；`.phone { aspect-ratio: 1080/2400; border-radius: 36px; overflow:hidden; box-shadow: 0 30px 70px rgba(28,27,25,.22), 0 0 0 1px rgba(28,27,25,.08) }`，图片 `width:100%;height:100%;object-fit:cover`；`.hero-poem` 用 `writing-mode: vertical-rl`、`font-family: 衬线栈`、`color: rgba(28,27,25,.28)`、绝对定位在手机左侧外沿。
`@media (max-width: 860px)`：单列，手机宽度 `min(86vw, 380px)`，`.hero-poem` 隐藏。

- [ ] **Step 3: 页脚**

`<footer>` 放三行：`几枝 · 今日诗词`；链接 `今日诗词 API`（`https://www.jinrishici.com/`）、`GitHub`、`问题反馈`（`https://github.com/wen-carl/JiZhi/issues`）；`Apache-2.0 · © 2026 几枝`。样式：上方 1px `--line`，字号 13px，`--ink-soft`。

- [ ] **Step 4: 验证**

Run: `node --check site/main.js && python3 tools/check_site.py`
Expected: JS 语法通过；检查脚本不再报首屏图片缺失；`grep -c "data-download" site/index.html` 至少 1。

- [ ] **Step 5: 目测（截图存档）**

Run:
```bash
python3 -m http.server 8080 --directory site &
"/Applications/Google Chrome.app/Contents/MacOS/Google Chrome" --headless --disable-gpu \
  --window-size=1440,1000 --screenshot=/tmp/site-hero.png http://127.0.0.1:8080/
sips -g pixelWidth -g pixelHeight /tmp/site-hero.png
```
Expected: 生成 1440×1000 截图；`/tmp/site-hero.png` 中纸色区域占比最高（可用 `python3 -c` 统计 PNG 主色确认无大面积黑/白/错误页）。

---

### Task 4: 功能六卡与截图条

**Files:**
- Modify: `site/index.html`、`site/styles.css`

**Interfaces:**
- Consumes: `shot-detail.png`、`shot-history.png`、`shot-custom-theme.png`、`shot-home-dark.png`
- Produces: `<section id="features">` 内 6 个 `.feature-card`、`.shots` 横排（4 张图）。

- [ ] **Step 1: 六个功能卡（文案定稿）**

标题与小字逐字使用：
1. 每日一诗 / 每天自动取一首精选诗词，附作者、朝代与推荐理由。
2. 换一句 / 从读过的诗词里随机翻一句，不会连着重复，离线也能用。
3. 词牌识别 / 内置 1237 个词牌名与 272 条别名，自动分辨诗与词，排版随之不同。
4. 精确高亮 / 只标出今天那一句，不把整段正文加粗。
5. 历史与收藏 / 浏览过的自动留存；收藏的诗词永远不会被历史裁剪。
6. 桌面小组件 / 把今日诗词放在桌面，15 分钟到 1 天自动更新。

每卡一个内联 `<svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">` 图标（日、循环、印章、笔、书、方块），图标不引外部资源。

- [ ] **Step 2: 卡片样式**

`#features { padding-block: 72px }`；`.feature-grid { display:grid; grid-template-columns: repeat(3, 1fr); gap: 1px; background: var(--line); border:1px solid var(--line); border-radius: 18px; overflow:hidden }`；`.feature-card { background: var(--paper); padding: 28px 26px }`；标题 17px 衬线、正文 14.5px/1.75 `--ink-soft`；移动端 1 列。

- [ ] **Step 3: 截图条**

`.shots { display:grid; grid-template-columns: repeat(4, 1fr); gap: 20px; margin-top: 40px }`，四张图各带 `figcaption`：`诗词详情，含完整原文与翻译` / `历史记录，翻过的都留着` / `自定义主题：四个种子色决定整套配色` / `深色模式，夜里读也不刺眼`。`img` 统一 `width="1080" height="2400"`、`loading="lazy"`、`decoding="async"`，`alt` 与 caption 同义；`.shots img { width:100%; height:auto; border-radius: 18px; box-shadow: ... }`。移动端横向 `overflow-x:auto` + `scroll-snap-type: x mandatory`，每张 `flex: 0 0 62%`。

- [ ] **Step 4: 验证**

Run: `python3 tools/check_site.py`
Expected: 不再报 `.feature-card` 数量不足、截图缺失；仍可能报色卡（Task 5）与 JS（Task 6）。

---

### Task 5: 六套传统色的交互演示

**Files:**
- Modify: `site/index.html`、`site/styles.css`、`site/main.js`

**Interfaces:**
- Consumes: `.preview-card`、`--accent` 令牌、`shot-custom-theme.png`
- Produces: `initPalettes()`；六个 `button[data-palette]`；`.preview-card` 内 `<p class="preview-poem">`、`<cite>`、`.preview-swatches` 四个色块；`aria-pressed` 跟随选中。

- [ ] **Step 1: 结构**

`<section id="themes">`：标题「六套中国传统色」；说明「青花瓷、胭脂、朱砂、竹青、敦煌、秋香。每套只给四个种子色，其余由 Material HCT 算法派生——亮暗两套，一次配置同时成立。」；提示「点一下色卡，整页会跟着换色。」；
`.palette-list` 里六个 `<button type="button" class="swatch" data-palette="qinghua" aria-pressed="false"><span class="chip"></span>青花瓷</button>`（顺序与名称同上，chip 背景用该套 primary）；
`.preview-card` 内容：`<p class="preview-poem">山中何事？松花酿酒，春水煎茶。</p><cite>张可久《人月圆·山中书事》</cite>` + `.preview-swatches` 四块 + `<img src="assets/shot-custom-theme.png" ...>` 放在旁边说明「自定义主题的四个槽位」。

- [ ] **Step 2: `initPalettes()`**

`main.js` 里定义 `const PALETTES = { qinghua: ["#1E5AA8", "#4A90D9", "#C9DCEF", "#F2F5F7"], ... }`（六套，值照抄 Global Constraints）；函数对每个按钮：点击时把 `--accent` 设为 `primary`、`--accent-ink` 设为 `#FFF8F3`、`document.documentElement.style.setProperty` 写 `.preview-card` 的背景为第 4 色、`.preview-swatches` 四块依次写四色；按钮 `aria-pressed` 只保留一个 `true`；首次进入默认 `zhuansha`。
无 JS 时 `.preview-card` 已有默认朱砂配色，色卡按钮仍可读。

- [ ] **Step 3: 样式**

`.palette-list { display:grid; grid-template-columns: repeat(3, minmax(0,1fr)); gap:12px }`；`.swatch` 是 1px `--line` 边框的胶囊按钮，`:focus-visible { outline: 2px solid var(--accent); outline-offset: 3px }`；`.chip { width: 18px; height: 18px; border-radius: 50% }`；`[aria-pressed="true"]` 背景 `var(--accent)`、文字 `var(--accent-ink)`；`.preview-card` 背景过渡 `background-color .4s ease`、内部 `--accent` 生效；`@media (prefers-reduced-motion: reduce) { * { transition: none !important; animation: none !important } }`。

- [ ] **Step 4: 运行时验证**

创建 `tools/check_runtime.mjs`：用 Node 24 全局 `WebSocket` 连 headless Chrome 的 CDP（`--remote-debugging-port=9222`），断言：
1. 页面无 `Runtime.exceptionThrown`、无 `Log.entryAdded` 的 error。
2. `document.querySelectorAll('[data-palette]').length === 6`。
3. 依次对六个按钮 `el.click()`，读取 `getComputedStyle(document.documentElement).getPropertyValue('--accent')`，六个值分别等于 `#1E5AA8 #9D2933 #C1352A #3B7A57 #C56A2A #8C7A3F`（比较前 trim、转大写）。
4. 点击后只有一个按钮 `aria-pressed="true"`。
5. 用 `Emulation.setDeviceMetricsOverride` 设 320×640 后，`document.documentElement.scrollWidth <= 320`。

Run: `python3 -m http.server 8080 --directory site & node tools/check_runtime.mjs`
Expected: `OK: runtime checks passed`。

---

### Task 6: 下载区与版本信息

**Files:**
- Modify: `site/index.html`、`site/styles.css`、`site/main.js`

**Interfaces:**
- Consumes: `.btn-primary[data-download]`、`data-fallback`
- Produces: `initDownload()`；`<section id="download">` 内 `.download-card`，含 `#dl-version`、`#dl-size`、`#dl-date`、`#dl-link`、`#dl-note`。

- [ ] **Step 1: 结构（无 JS 也完整）**

```html
<section id="download">
  <div class="download-card" data-fallback="https://github.com/wen-carl/JiZhi/releases/latest">
    <h2>下载几枝</h2>
    <p>从 GitHub Releases 获取最新签名版本，装到 Android 7.0 及以上的手机上。</p>
    <p class="dl-meta"><span id="dl-version">最新版本</span><span id="dl-size"></span><span id="dl-date"></span></p>
    <a id="dl-link" class="btn btn-primary" data-download
       href="https://github.com/wen-carl/JiZhi/releases/latest">下载 APK</a>
    <p id="dl-note" class="dl-note">将前往 Releases 页面</p>
    <ol class="install-steps">
      <li>下载 APK 文件</li>
      <li>在系统提示里允许「安装未知应用」</li>
      <li>安装并打开几枝</li>
    </ol>
  </div>
</section>
```

- [ ] **Step 2: `initDownload()`**

`fetch("https://api.github.com/repos/wen-carl/JiZhi/releases/latest", { headers: { Accept: "application/vnd.github+json" } })`，`AbortController` 5 秒超时。成功且 `assets` 里有 `.apk`：`#dl-link.href = asset.browser_download_url`；`#dl-version.textContent = "版本 v" + json.tag_name`；`#dl-size.textContent = (asset.size / 1048576).toFixed(1) + " MB"`；`#dl-date.textContent = new Date(json.published_at).toLocaleDateString("zh-CN")`；`#dl-note.textContent = "直链来自 GitHub Releases，由 GitHub 签名发布"`。
任何失败（网络、非 200、无 apk 资产、解析异常）：全部保持 HTML 里的静态值与兜底链接，`#dl-note` 改为「将前往 Releases 页面选择最新版本」。**禁止**把按钮置灰或写「获取失败」。

- [ ] **Step 3: 样式**

`.download-card` 用墨色底 `#1C1B19`、纸色文字，圆角 22px，内边距 `clamp(28px, 5vw, 56px)`，两列：左文案右安装步骤；`.dl-meta` 13px `rgba(247,243,234,.66)`，项之间 `·`；`.install-steps` 用 `counter` 画 1/2/3 的圆圈；移动端单列。

- [ ] **Step 4: 验证（含失败路径）**

扩展 `tools/check_runtime.mjs`：
1. 正常加载后 `#dl-link` 的 `href` 要么指向 `browser_download_url`，要么等于 `data-fallback`（离线时）。
2. `Page.addScriptToEvaluateOnNewDocument` 注入 `window.fetch = () => Promise.reject(new Error("offline"))` 重载页面后：`#dl-link.href === data-fallback`，`#dl-note` 含「Releases」，按钮 `disabled` 为 `false`。
3. 禁用 JS（`Emulation.setScriptExecutionDisabled`）重载后：`#download` 可见，`#dl-link.href` 仍为 `https://github.com/wen-carl/JiZhi/releases/latest`。

Run: `node tools/check_runtime.mjs`
Expected: `OK: runtime checks passed`。

---

### Task 7: 响应式、动效与无障碍收尾

**Files:**
- Modify: `site/styles.css`、`site/main.js`、`site/index.html`

**Interfaces:**
- Consumes: 现有 `initPalettes()` / `initDownload()`
- Produces: `initReveal()`；`.reveal` / `.is-visible` 类；跳转正文链接与 `:focus-visible` 规则。

- [ ] **Step 1: `initReveal()`**

`IntersectionObserver`（阈值 .12，只触发一次）给 `#features`、`#themes`、`#download` 加 `.is-visible`；初始 `.reveal { opacity: 0; transform: translateY(14px) }`，`.is-visible { opacity: 1; transform: none; transition: opacity .6s ease, transform .6s ease }`。`matchMedia("(prefers-reduced-motion: reduce)")` 为真时直接加 `.is-visible` 且不注册观察器。JS 失败时（无脚本）内容必须可见 —— 因此把初始隐藏写在 `<html class="js">` 选择器下：`.js .reveal { ... }`，`main.js` 第一行给 `document.documentElement.classList.add("js")`。

- [ ] **Step 2: 无障碍**

`<a class="skip-link" href="#main">跳到正文</a>` 聚焦时出现在左上角；全站 `:focus-visible { outline: 2px solid var(--accent); outline-offset: 3px }`；装饰图 `alt=""`（手机框里的截图有实际信息，保留描述）；色卡按钮有 `aria-pressed`；导航 `<nav aria-label="主导航">`；`main` 只有一个 `<h1>`，区块标题用 `<h2>`。

- [ ] **Step 3: 320px 与对比度**

320px 下：`.feature-grid` 变 1 列、`.palette-list` 变 2 列、`.download-card` 单列、`.hero` 单列、`.shots` 横向滚动；正文与背景对比度 ≥ 4.5（墨 `#1C1B19` 对纸 `#F7F3EA` 满足；`--ink-soft` 只用于 ≥ 14px 的辅助文字）。用 `python3 tools/check_site.py` 保证没有绝对路径。

- [ ] **Step 4: 验证**

Run: `node tools/check_runtime.mjs && python3 tools/check_site.py`
Expected: 320px 无横向滚动；运行时检查全过；静态检查除部署相关外全过。

---

### Task 8: Pages 部署、许可证与文档

**Files:**
- Create: `.github/workflows/pages.yml`
- Create: `LICENSE`
- Modify: `AGENTS.md`（CI/CD 表 + 构建命令）
- Modify: `README.md`（顶部加一行站点链接）

**Interfaces:**
- Produces: 合并到 `main` 后自动部署的 workflow，artifact 路径为 `site`。

- [ ] **Step 1: 写 workflow**

```yaml
name: Pages

on:
  push:
    branches: [main, master]
    paths:
      - "site/**"
      - ".github/workflows/pages.yml"
  workflow_dispatch:

permissions:
  contents: read
  pages: write
  id-token: write

concurrency:
  group: pages
  cancel-in-progress: false

jobs:
  deploy:
    runs-on: ubuntu-latest
    environment:
      name: github-pages
      url: ${{ steps.deployment.outputs.page_url }}
    steps:
      - uses: actions/checkout@v5
      - uses: actions/configure-pages@v5
      - uses: actions/upload-pages-artifact@v3
        with:
          path: site
      - id: deployment
        uses: actions/deploy-pages@v4
```

- [ ] **Step 2: 补 LICENSE**

从 `https://www.apache.org/licenses/LICENSE-2.0.txt` 取全文写入根目录 `LICENSE`，不改字。

- [ ] **Step 3: 文档**

`AGENTS.md`：CI/CD 表加一行 `pages.yml | push to main（site/** 变更）或手动触发 | 纯静态介绍页部署到 GitHub Pages`；构建命令块加 `python3 tools/check_site.py`、`node tools/check_runtime.mjs`、`bash tools/capture_screenshots.sh` 三行说明。
`README.md`：标题下方加一行 `> 介绍页：https://wen-carl.github.io/JiZhi/`。

- [ ] **Step 4: 验证**

```bash
ruby -ryaml -e 'YAML.load_file(".github/workflows/pages.yml"); puts "yaml ok"'
head -3 LICENSE | tr -d '\r'
python3 tools/check_site.py
./gradlew assembleDebug
```
Expected: `yaml ok`；LICENSE 首行 `Apache License`、第二行 `Version 2.0, January 2004`；站点检查通过；`assembleDebug` BUILD SUCCESSFUL（文档改动不破坏构建）。

---

### Task 9: 全站验收

**Files:** 无新增（只跑检查）

- [ ] **Step 1: 静态 + 运行时 + 预算**

```bash
python3 tools/check_site.py
node tools/check_runtime.mjs
du -sh site/assets
```
Expected: `OK: all site checks passed`；`OK: runtime checks passed`；`site/assets` ≤ 2MB。

- [ ] **Step 2: 全资源可达**

```bash
python3 -m http.server 8080 --directory site &
for p in $(grep -oE '(src|href)="[^"#]+"' site/index.html | cut -d'"' -f2 | grep -v '^http' | sort -u); do
  printf '%s %s\n' "$(curl -s -o /dev/null -w '%{http_code}' "http://127.0.0.1:8080/$p")" "$p"
done
```
Expected: 每行都是 `200`。

- [ ] **Step 3: 两个宽度的渲染检查**

```bash
"/Applications/Google Chrome.app/Contents/MacOS/Google Chrome" --headless --disable-gpu \
  --window-size=1440,1000 --virtual-time-budget=5000 --dump-dom http://127.0.0.1:8080/ > /tmp/site-dom.html
grep -c 'data-palette' /tmp/site-dom.html
```
Expected: `--dump-dom` 里六张色卡与 `#download` 都在；`grep -c` 为 6。再用 `--window-size=390,844` 截一张 `/tmp/site-mobile.png`，尺寸 390×844。

---

### Task 10: 分支、PR 与上线（等用户点头）

**Files:** 无（Git 与仓库设置操作）

- [ ] **Step 1:** `git checkout -b feat/pages-site`，提交上述改动（`git add site tools .github/workflows/pages.yml LICENSE AGENTS.md README.md docs/superpowers/...`）。
- [ ] **Step 2:** `git push -u origin feat/pages-site`；`gh pr create --base main --title "feat: 项目介绍页与 Pages 部署" --body ...`。
- [ ] **Step 3:** `gh pr merge --merge --delete-branch`（分支保护要求 PR，0 审批即可合并）。
- [ ] **Step 4:** `gh api -X PUT repos/wen-carl/JiZhi/pages -f build_type=workflow`；`gh run watch`。
- [ ] **Step 5:** `curl -s -o /dev/null -w "%{http_code}" https://wen-carl.github.io/JiZhi/`，Expected `200`；打开页面确认首屏、色卡、下载按钮。

---

## 自检

- 规格里的目标 1–6 分别落在 Task 3/4/5/6（页面）、Task 2（真实截图）、Task 9（验收）、Task 8（部署）。
- 反目标逐条对应：首屏不讲技术栈（Task 3 文案无框架名）、无模板感（Task 3–5 的字体/纸色/竖排）、截图有明确验收（Task 2）、下载有失败路径测试（Task 6）、无构建链（Global Constraints）。
- 接口名前后一致：`data-download` / `data-fallback` / `data-palette` / `initPalettes` / `initDownload` / `initReveal` / `#dl-*`。
- Review Focus 的五条各有对应验证：Task 6 Step 4（离线）、Task 6 Step 4.3（无 JS）、Task 5 Step 4.5 与 Task 7（窄屏）、Task 7 字体栈（Windows）、Task 7（键盘/读屏）。
