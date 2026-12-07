(() => {
  "use strict";

  document.documentElement.classList.add("js");

  const RELEASE_API = "https://api.github.com/repos/wen-carl/JiZhi/releases/latest";
  const FALLBACK_URL = "https://github.com/wen-carl/JiZhi/releases/latest";
  const TIMEOUT_MS = 5000;

  const PALETTES = {
    qinghua: {
      primary: "#1E5AA8",
      secondary: "#4A90D9",
      tertiary: "#C9DCEF",
      background: "#F2F5F7",
    },
    yanzhi: {
      primary: "#9D2933",
      secondary: "#D75B6A",
      tertiary: "#E8A0A8",
      background: "#FBF3F0",
    },
    zhuansha: {
      primary: "#C1352A",
      secondary: "#E05A47",
      tertiary: "#F0A08A",
      background: "#FBF4E8",
    },
    zhuqing: {
      primary: "#3B7A57",
      secondary: "#5E9C73",
      tertiary: "#A8C9A0",
      background: "#F1F6F2",
    },
    dunhuang: {
      primary: "#C56A2A",
      secondary: "#4A6E8A",
      tertiary: "#D4A24C",
      background: "#F7F1E4",
    },
    qiuxiang: {
      primary: "#8C7A3F",
      secondary: "#B5A05A",
      tertiary: "#D8C99B",
      background: "#F8F4E6",
    },
  };

  function applyPalette(id) {
    const palette = PALETTES[id];
    if (!palette) {
      return;
    }

    const root = document.documentElement;
    root.style.setProperty("--accent", palette.primary);
    root.style.setProperty("--accent-ink", "#FFF8F3");

    const card = document.querySelector(".preview-card");
    if (card) {
      card.style.setProperty("--pc-bg", palette.background);
      card.style.setProperty("--pc-ink", "#1C1B19");
      card.style.setProperty("--pc-accent", palette.primary);
      card.style.setProperty("--pc-1", palette.primary);
      card.style.setProperty("--pc-2", palette.secondary);
      card.style.setProperty("--pc-3", palette.tertiary);
      card.style.setProperty("--pc-4", palette.background);
    }
  }

  function initPalettes() {
    const buttons = Array.from(document.querySelectorAll("[data-palette]"));
    if (buttons.length === 0) {
      return;
    }

    buttons.forEach((button) => {
      button.addEventListener("click", () => {
        buttons.forEach((other) => {
          other.setAttribute("aria-pressed", other === button ? "true" : "false");
        });
        applyPalette(button.dataset.palette);
      });
    });
  }

  function formatSize(bytes) {
    if (typeof bytes !== "number" || !Number.isFinite(bytes) || bytes <= 0) {
      return "";
    }
    return (bytes / 1048576).toFixed(1) + " MB";
  }

  function formatDate(value) {
    if (!value) {
      return "";
    }
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) {
      return "";
    }
    return date.toLocaleDateString("zh-CN", {
      year: "numeric",
      month: "long",
      day: "numeric",
    });
  }

  function isAllowedDownloadUrl(url) {
    try {
      const parsed = new URL(url);
      if (parsed.protocol !== "https:") {
        return false;
      }
      const host = parsed.hostname.toLowerCase();
      return (
        host === "github.com" ||
        host === "www.github.com" ||
        host.endsWith(".githubusercontent.com")
      );
    } catch (error) {
      return false;
    }
  }

  function setDownloadUrl(url) {
    // 只放行 GitHub 自家的 https 直链 —— 接口返回什么就写进 href，
    // 等于把「点下去会发生什么」的决定权交给远端
    const safeUrl = isAllowedDownloadUrl(url) ? url : FALLBACK_URL;
    document.querySelectorAll("[data-download]").forEach((link) => {
      link.setAttribute("href", safeUrl);
    });
  }

  async function initDownload() {
    const link = document.getElementById("dl-link");
    const card = document.querySelector(".download-card");
    if (!link) {
      return;
    }

    const fallback = (card && card.dataset.fallback) || FALLBACK_URL;
    const version = document.getElementById("dl-version");
    const size = document.getElementById("dl-size");
    const date = document.getElementById("dl-date");
    const note = document.getElementById("dl-note");

    const controller = new AbortController();
    const timer = window.setTimeout(() => controller.abort(), TIMEOUT_MS);

    try {
      const response = await fetch(RELEASE_API, {
        headers: { Accept: "application/vnd.github+json" },
        signal: controller.signal,
      });
      if (!response.ok) {
        throw new Error("HTTP " + response.status);
      }

      const release = await response.json();
      const assets = Array.isArray(release.assets) ? release.assets : [];
      const apk = assets.find((asset) => {
        return typeof asset.name === "string" && asset.name.toLowerCase().endsWith(".apk");
      });

      if (!apk || !apk.browser_download_url) {
        throw new Error("no apk asset");
      }

      setDownloadUrl(apk.browser_download_url);
      if (version && release.tag_name) {
        const tag = String(release.tag_name);
        version.textContent = "版本 " + (tag.startsWith("v") ? tag : "v" + tag);
      }
      if (size) {
        size.textContent = formatSize(apk.size);
      }
      if (date) {
        date.textContent = formatDate(release.published_at);
      }
      if (note) {
        note.textContent = "直链来自 GitHub Releases，签名由 GitHub Actions 完成";
      }
    } catch (error) {
      setDownloadUrl(fallback);
      if (note) {
        note.textContent = "将前往 Releases 页面选择最新版本";
      }
    } finally {
      window.clearTimeout(timer);
    }
  }

  function showAll(items) {
    items.forEach((item) => item.classList.add("is-visible"));
  }

  function initReveal() {
    const items = Array.from(document.querySelectorAll(".reveal"));
    if (items.length === 0) {
      return;
    }

    try {
      const reduced = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
      if (reduced || !("IntersectionObserver" in window)) {
        showAll(items);
        return;
      }

      const observer = new IntersectionObserver(
        (entries) => {
          entries.forEach((entry) => {
            if (entry.isIntersecting) {
              entry.target.classList.add("is-visible");
              observer.unobserve(entry.target);
            }
          });
        },
        { threshold: 0.12 }
      );

      items.forEach((item) => observer.observe(item));
    } catch (error) {
      // 观察器出问题就全部显示，绝不能让内容一直停在 opacity 0。
      console.error("滚动渐显初始化失败", error);
      showAll(items);
    }
  }

  function start() {
    // initReveal 排第一：.reveal 区块靠它去掉初始隐藏，
    // 万一别的初始化抛异常，也不能让整块内容停在 opacity 0。
    initReveal();
    try {
      initPalettes();
    } catch (error) {
      console.error("配色切换初始化失败", error);
    }
    try {
      initDownload();
    } catch (error) {
      console.error("下载信息初始化失败", error);
    }
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", start, { once: true });
  } else {
    start();
  }
})();
