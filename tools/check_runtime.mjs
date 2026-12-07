#!/usr/bin/env node
// 运行时验收：用 headless Chrome + CDP 检查交互与降级路径。
// 用法：node tools/check_runtime.mjs

import { createServer } from "node:http";
import { readFile, realpath } from "node:fs/promises";
import { existsSync, lstatSync } from "node:fs";
import { spawn } from "node:child_process";
import { fileURLToPath } from "node:url";
import { dirname, extname, join, normalize, relative, resolve, isAbsolute } from "node:path";
import { mkdtemp, rm } from "node:fs/promises";
import { tmpdir } from "node:os";

const ROOT = normalize(join(dirname(fileURLToPath(import.meta.url)), ".."));
const SITE = join(ROOT, "site");
const CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome";
const DEBUG_PORT = Number(process.env.CDP_PORT || 9333);
const FALLBACK = "https://github.com/wen-carl/JiZhi/releases/latest";
const EXPECTED_PALETTES = [
  ["qinghua", ["#1E5AA8", "#4A90D9", "#C9DCEF", "#F2F5F7"]],
  ["yanzhi", ["#9D2933", "#D75B6A", "#E8A0A8", "#FBF3F0"]],
  ["zhuansha", ["#C1352A", "#E05A47", "#F0A08A", "#FBF4E8"]],
  ["zhuqing", ["#3B7A57", "#5E9C73", "#A8C9A0", "#F1F6F2"]],
  ["dunhuang", ["#C56A2A", "#4A6E8A", "#D4A24C", "#F7F1E4"]],
  ["qiuxiang", ["#8C7A3F", "#B5A05A", "#D8C99B", "#F8F4E6"]],
];

const MIME = {
  ".html": "text/html; charset=utf-8",
  ".css": "text/css; charset=utf-8",
  ".js": "text/javascript; charset=utf-8",
  ".png": "image/png",
  ".svg": "image/svg+xml",
};

const failures = [];
const check = (ok, message) => {
  if (!ok) failures.push(message);
};
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

async function startServer() {
  // 站点目录的真实路径 —— 拿它当授权基准，不能用未解析的 SITE。
  // SITE 里可能带符号链接（比如 macOS 上 /tmp 指向 /private/tmp），
  // 拿未解析的路径去比对真实路径会误判。
  const siteReal = await realpath(SITE);

  const server = createServer(async (req, res) => {
    // 畸形百分号编码（如 "/%"）会让 decodeURIComponent 抛 URIError ——
    // 放在 async 处理器里就是未捕获异常，能把服务打崩。解析失败当 404 处理。
    let path;
    try {
      path = decodeURIComponent((req.url || "/").split("?")[0]);
    } catch {
      res.writeHead(404);
      res.end("not found");
      return;
    }

    // 解析出站内的候选路径，再按真实路径复核一遍。
    const candidate = resolve(siteReal, "." + normalize(path));
    const rel = relative(siteReal, candidate);
    // rel 以 ".." 开头 = 逃出了站点目录；rel 为绝对路径 = 换了个盘符
    if (rel.startsWith("..") || resolve(siteReal, rel) !== candidate) {
      res.writeHead(404);
      res.end("not found");
      return;
    }

    // 符号链接指向站外 —— 路径看着在站内，内容却是站外的文件。
    // 站点是自带的静态资源，不该有软链，一律拒绝。
    let file = candidate;
    if (rel === "" || rel === ".") {
      file = join(candidate, "index.html");
    }
    try {
      if (lstatSync(file).isSymbolicLink()) {
        res.writeHead(404);
        res.end("not found");
        return;
      }
    } catch {
      res.writeHead(404);
      res.end("not found");
      return;
    }

    // 复核真实路径：万一中间目录是软链，realpath 会把它解析到站外
    const fileReal = await realpath(file).catch(() => null);
    if (!fileReal) {
      res.writeHead(404);
      res.end("not found");
      return;
    }
    const relReal = relative(siteReal, fileReal);
    if (relReal.startsWith("..") || isAbsolute(relReal)) {
      res.writeHead(404);
      res.end("not found");
      return;
    }

    if (!existsSync(fileReal)) {
      res.writeHead(404);
      res.end("not found");
      return;
    }
    const body = await readFile(fileReal);
    res.writeHead(200, { "content-type": MIME[extname(fileReal)] || "application/octet-stream" });
    res.end(body);
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  return { server, url: `http://127.0.0.1:${server.address().port}/` };
}

class CDP {
  constructor(ws) {
    this.ws = ws;
    this.id = 0;
    this.pending = new Map();
    this.events = [];
    ws.addEventListener("message", (event) => {
      const message = JSON.parse(event.data);
      if (message.id && this.pending.has(message.id)) {
        const { resolve, reject } = this.pending.get(message.id);
        this.pending.delete(message.id);
        if (message.error) reject(new Error(message.error.message));
        else resolve(message.result);
      } else if (message.method) {
        this.events.push(message);
      }
    });
  }

  send(method, params = {}) {
    const id = ++this.id;
    return new Promise((resolve, reject) => {
      this.pending.set(id, { resolve, reject });
      this.ws.send(JSON.stringify({ id, method, params }));
    });
  }

  async eval(expression) {
    const result = await this.send("Runtime.evaluate", {
      expression,
      returnByValue: true,
      awaitPromise: true,
    });
    if (result.exceptionDetails) {
      throw new Error(result.exceptionDetails.text || "evaluate failed");
    }
    return result.result.value;
  }
}

async function waitForTarget(url) {
  for (let attempt = 0; attempt < 100; attempt += 1) {
    try {
      const response = await fetch(`http://127.0.0.1:${DEBUG_PORT}/json/list`);
      const targets = await response.json();
      const page = targets.find((target) => target.type === "page" && target.url.startsWith(url));
      if (page) return page;
    } catch {
      // Chrome 还没起来
    }
    await sleep(150);
  }
  throw new Error("headless Chrome 没有在超时内就绪");
}

async function connect(page) {
  const ws = new WebSocket(page.webSocketDebuggerUrl);
  await new Promise((resolve, reject) => {
    ws.addEventListener("open", resolve, { once: true });
    ws.addEventListener("error", reject, { once: true });
  });
  return new CDP(ws);
}

async function reload(cdp) {
  cdp.events.length = 0;
  await cdp.send("Page.reload", { ignoreCache: true });
  await sleep(2600);
}

async function main() {
  if (!existsSync(join(SITE, "index.html"))) {
    console.error("FAIL: site/index.html 不存在");
    process.exit(1);
  }
  if (!existsSync(CHROME)) {
    console.error(`FAIL: 找不到 Chrome：${CHROME}`);
    process.exit(1);
  }

  const { server, url } = await startServer();
  const profile = await mkdtemp(join(tmpdir(), "jizhi-cdp-"));
  const chrome = spawn(
    CHROME,
    [
      "--headless",
      "--disable-gpu",
      "--no-first-run",
      "--no-default-browser-check",
      `--remote-debugging-port=${DEBUG_PORT}`,
      `--user-data-dir=${profile}`,
      "--window-size=1440,1000",
      url,
    ],
    { stdio: "ignore" }
  );

  let cdp;
  try {
    const page = await waitForTarget(url);
    cdp = await connect(page);
    await cdp.send("Runtime.enable");
    await cdp.send("Log.enable");
    await cdp.send("Page.enable");
    await sleep(2600);

    const exceptions = cdp.events.filter((event) => event.method === "Runtime.exceptionThrown");
    check(exceptions.length === 0, `页面抛出未捕获异常：${JSON.stringify(exceptions.slice(0, 2))}`);
    const logErrors = cdp.events.filter(
      (event) => event.method === "Log.entryAdded" && event.params.entry.level === "error"
    );
    check(logErrors.length === 0, `控制台有 error：${JSON.stringify(logErrors.slice(0, 2))}`);

    const swatchCount = await cdp.eval("document.querySelectorAll('[data-palette]').length");
    check(swatchCount === 6, `色卡数量应为 6，实际 ${swatchCount}`);

    await cdp.eval(`(async () => {
      const step = window.innerHeight;
      for (let y = 0; y < document.body.scrollHeight; y += step) {
        window.scrollTo(0, y);
        await new Promise((resolve) => setTimeout(resolve, 120));
      }
      window.scrollTo(0, 0);

      // 逐张滚进视口，等它真的加载完再走。
      // 快速滚一遍是不够的：Chrome 的懒加载按候选列表发请求，
      // 一次猛跳会让某张图进了候选又被丢掉，请求始终没发出去，
      // 之后它就永远停在「未加载」状态 —— 页面看着没事，检查却会误报。
      for (const img of [...document.images]) {
        img.scrollIntoView({ block: 'center' });
        await new Promise((resolve) => setTimeout(resolve, 60));
        if (img.complete) {
          continue;
        }
        await Promise.race([
          new Promise((resolve) => {
            img.addEventListener('load', resolve, { once: true });
            img.addEventListener('error', resolve, { once: true });
          }),
          new Promise((resolve) => setTimeout(resolve, 5000))
        ]);
      }

      window.scrollTo(0, 0);
      await Promise.all([...document.images].map((img) => img.decode().catch(() => {})));
    })()`);

    const images = await cdp.eval(`(() => {
      const imgs = [...document.images];
      return {
        total: imgs.length,
        broken: imgs.filter((img) => !img.complete || img.naturalWidth === 0).map((img) => img.getAttribute('src')),
        cards: document.querySelectorAll('#features .feature-card').length
      };
    })()`);
    check(images.total >= 6, `页面图片数量应为 6 张以上，实际 ${images.total}`);
    check(images.broken.length === 0, `有图片没加载成功：${images.broken.join(", ")}`);
    check(images.cards === 6, `功能卡应为 6 张，实际 ${images.cards}`);

    // 渲染宽高比必须和原图一致：HTML 里的 height="2400" 在没有 height:auto 时
    // 会变成真实的 height:2400px，把图拉成细长条。
    const ratios = await cdp.eval(`(() => {
      return [...document.images]
        .filter((img) => getComputedStyle(img).objectFit !== 'cover')
        .map((img) => {
          const rect = img.getBoundingClientRect();
          return {
            src: img.getAttribute('src'),
            width: Math.round(rect.width),
            height: Math.round(rect.height),
            naturalWidth: img.naturalWidth,
            naturalHeight: img.naturalHeight
          };
        });
    })()`);
    const distorted = ratios.filter((img) => {
      if (!img.naturalHeight) {
        return false;
      }
      return Math.abs(img.width / img.height - img.naturalWidth / img.naturalHeight) > 0.03;
    });
    check(
      distorted.length === 0,
      `有图片被拉伸变形：${distorted.map((img) => `${img.src}(${img.width}x${img.height})`).join(", ")}`
    );

    for (const [palette, colors] of EXPECTED_PALETTES) {
      const actual = await cdp.eval(`(() => {
        const button = document.querySelector('[data-palette="${palette}"]');
        button.click();
        const pressed = [...document.querySelectorAll('[data-palette][aria-pressed="true"]')];
        const card = getComputedStyle(document.querySelector('.preview-card'));
        return {
          accent: getComputedStyle(document.documentElement).getPropertyValue('--accent').trim().toUpperCase(),
          pressed: pressed.length,
          swatches: [1, 2, 3, 4].map((index) => card.getPropertyValue('--pc-' + index).trim().toUpperCase()),
          background: card.getPropertyValue('--pc-bg').trim().toUpperCase()
        };
      })()`);
      check(actual.accent === colors[0], `点击 ${palette} 后 --accent 应为 ${colors[0]}，实际 ${actual.accent}`);
      check(actual.pressed === 1, `点击 ${palette} 后 aria-pressed=true 的按钮数为 ${actual.pressed}`);
      check(
        JSON.stringify(actual.swatches) === JSON.stringify(colors),
        `点击 ${palette} 后四个色块应为 ${colors.join("/")}，实际 ${actual.swatches.join("/")}`
      );
      check(actual.background === colors[3], `点击 ${palette} 后示例卡片底色应为 ${colors[3]}，实际 ${actual.background}`);
    }

    const downloadHref = await cdp.eval("document.getElementById('dl-link').href");
    check(
      downloadHref === FALLBACK || downloadHref.includes("github.com/wen-carl/JiZhi/releases"),
      `下载链接异常：${downloadHref}`
    );

    await cdp.send("Emulation.setDeviceMetricsOverride", {
      width: 320,
      height: 640,
      deviceScaleFactor: 1,
      mobile: true,
    });
    await sleep(400);
    const scrollWidth = await cdp.eval("document.documentElement.scrollWidth");
    check(scrollWidth <= 320, `320px 视口出现横向滚动：scrollWidth=${scrollWidth}`);
    await cdp.send("Emulation.clearDeviceMetricsOverride");

    await cdp.send("Page.addScriptToEvaluateOnNewDocument", {
      source: "window.fetch = () => Promise.reject(new Error('offline'));",
    });
    await reload(cdp);
    const offline = await cdp.eval(`(() => {
      const link = document.getElementById('dl-link');
      return {
        href: link.href,
        note: document.getElementById('dl-note').textContent,
        disabled: link.hasAttribute('disabled') || link.getAttribute('aria-disabled') === 'true'
      };
    })()`);
    check(offline.href === FALLBACK, `离线时下载链接应回落到 Releases，实际 ${offline.href}`);
    check(offline.note.includes("Releases"), `离线时说明应提到 Releases，实际 ${offline.note}`);
    check(offline.disabled === false, "离线时下载按钮不应被禁用");

    await cdp.send("Emulation.setScriptExecutionDisabled", { value: true });
    await reload(cdp);
    const noJs = await cdp.eval(`(() => {
      const link = document.getElementById('dl-link');
      const section = document.getElementById('download');
      return {
        href: link.getAttribute('href'),
        visible: section.getBoundingClientRect().height > 0
      };
    })()`);
    check(noJs.href === FALLBACK, `禁用 JS 后下载链接应为 Releases 页面，实际 ${noJs.href}`);
    check(noJs.visible === true, "禁用 JS 后下载区不可见");

    const dom = await cdp.eval("document.querySelectorAll('#features, #themes, #download').length");
    check(dom === 3, `禁用 JS 后缺少区块：找到 ${dom}/3`);
  } finally {
    if (cdp) {
      try {
        cdp.ws.close();
      } catch {
        // 忽略
      }
    }
    chrome.kill("SIGKILL");
    server.close();
    await sleep(400);
    try {
      await rm(profile, { recursive: true, force: true });
    } catch {
      // Chrome 退出时可能还在写 profile，清理失败不影响验收结果
    }
  }

  if (failures.length > 0) {
    failures.forEach((message) => console.error(`FAIL: ${message}`));
    console.error(`\n${failures.length} 项失败`);
    process.exit(1);
  }
  console.log("OK: runtime checks passed");
}

main().catch((error) => {
  console.error(`FAIL: ${error.message}`);
  process.exit(1);
});
