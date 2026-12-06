#!/usr/bin/env python3
"""site/ 静态站点验收脚本（只用标准库）。

用法：python3 tools/check_site.py
全部通过打印 OK，否则逐条打印 FAIL 并以 1 退出。
"""

from __future__ import annotations

import os
import struct
import sys
from html.parser import HTMLParser
from urllib.parse import urlparse

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SITE = os.path.join(ROOT, "site")
INDEX = os.path.join(SITE, "index.html")
STYLES = os.path.join(SITE, "styles.css")
SCRIPT = os.path.join(SITE, "main.js")

PALETTES = {"qinghua", "yanzhi", "zhuansha", "zhuqing", "dunhuang", "qiuxiang"}
SHOTS = [
    "shot-home-light.png",
    "shot-home-dark.png",
    "shot-detail.png",
    "shot-history.png",
    "shot-settings.png",
    "shot-about.png",
    "shot-custom-theme.png",
    "shot-picker.png",
]
ALLOWED_HOSTS = {"github.com", "api.github.com", "www.jinrishici.com", "jinrishici.com"}
IMG_BUDGET = 420 * 1024
TOTAL_BUDGET = 2 * 1024 * 1024
FORBIDDEN_MARKERS = ("fonts.googleapis.com", "cdn.", "unpkg.com", "jsdelivr")

failures: list[str] = []


def fail(message: str) -> None:
    failures.append(message)


class Collector(HTMLParser):
    def __init__(self) -> None:
        super().__init__(convert_charrefs=True)
        self.lang: str | None = None
        self.tags: list[tuple[str, dict[str, str]]] = []
        self.ids: set[str] = set()
        self.classes: list[str] = []
        self.palettes: list[str] = []
        self.in_title = False
        self.title_parts: list[str] = []

    def handle_starttag(self, tag: str, attrs: list[tuple[str, str | None]]) -> None:
        attr = {k: (v or "") for k, v in attrs}
        self.tags.append((tag, attr))
        if tag == "html":
            self.lang = attr.get("lang")
        if tag == "title":
            self.in_title = True
        if attr.get("id"):
            self.ids.add(attr["id"])
        if attr.get("class"):
            self.classes.extend(attr["class"].split())
        if "data-palette" in attr:
            self.palettes.append(attr["data-palette"])

    def handle_endtag(self, tag: str) -> None:
        if tag == "title":
            self.in_title = False

    def handle_data(self, data: str) -> None:
        if self.in_title:
            self.title_parts.append(data)


def png_size(path: str) -> tuple[int, int] | None:
    with open(path, "rb") as handle:
        head = handle.read(24)
    if len(head) < 24 or head[:8] != b"\x89PNG\r\n\x1a\n":
        return None
    return struct.unpack(">II", head[16:24])


def local_target(ref: str) -> str | None:
    ref = ref.strip()
    if not ref or ref.startswith("#") or ref.startswith("mailto:"):
        return None
    if ref.startswith("http://") or ref.startswith("https://"):
        return None
    if ref.startswith("//"):
        return None
    return ref.split("?")[0].split("#")[0]


def check_files() -> None:
    for path in (INDEX, STYLES, SCRIPT):
        if not os.path.isfile(path):
            fail(f"{os.path.relpath(path, ROOT)} 不存在")


def check_document(html: str, doc: Collector) -> None:
    if doc.lang != "zh-CN":
        fail(f'html lang 应为 zh-CN，实际为 {doc.lang!r}')
    title = "".join(doc.title_parts).strip()
    if "几枝" not in title:
        fail(f"title 应包含「几枝」，实际为 {title!r}")

    metas = [a for tag, a in doc.tags if tag == "meta"]
    if not any(a.get("name") == "description" and a.get("content", "").strip() for a in metas):
        fail('缺少非空的 <meta name="description">')
    if not any(a.get("name") == "viewport" and "width=device-width" in a.get("content", "") for a in metas):
        fail("缺少 width=device-width 的 viewport")

    for required in ("features", "themes", "download", "main"):
        if required not in doc.ids:
            fail(f'缺少 id="{required}"')

    missing = PALETTES - set(doc.palettes)
    if missing:
        fail(f"缺少色卡 data-palette: {sorted(missing)}")
    if len(doc.palettes) != len(PALETTES):
        fail(f"color buttons 数量应为 6，实际 {len(doc.palettes)}")

    links = [a for tag, a in doc.tags if tag == "a"]
    if not any("data-download" in a for a in links):
        fail("缺少 data-download 下载链接")
    if not any("data-fallback" in attr for _, attr in doc.tags):
        fail("缺少 data-fallback 兜底地址")

    cards = sum(1 for cls in doc.classes if cls == "feature-card")
    if cards < 6:
        fail(f".feature-card 应有 6 个，实际 {cards}")

    refs: list[str] = []
    for tag, attr in doc.tags:
        for key in ("src", "href"):
            if key in attr:
                refs.append(attr[key])

    for ref in refs:
        parsed = urlparse(ref)
        # 协议相对 URL（//host/path）的 scheme 是空的，只能靠 netloc 判断来源，
        # 否则会绕过外部域名白名单。
        if parsed.scheme in ("http", "https") or parsed.netloc:
            if parsed.hostname not in ALLOWED_HOSTS:
                fail(f"不允许的外部资源: {ref}")
            continue
        target = local_target(ref)
        if target is None:
            continue
        if target.startswith("/"):
            fail(f"站内资源不能以 / 开头: {ref}")
            continue
        if not os.path.isfile(os.path.join(SITE, target)):
            fail(f"引用的文件不存在: {ref}")

    for tag, attr in doc.tags:
        if tag != "img":
            continue
        src = attr.get("src", "")
        if not attr.get("alt", "").strip():
            fail(f"img 缺少 alt: {src or '(无 src)'}")
        if not attr.get("width") or not attr.get("height"):
            fail(f"img 缺少 width/height: {src or '(无 src)'}")
        target = local_target(src)
        if target and not os.path.isfile(os.path.join(SITE, target)):
            fail(f"img 文件不存在: {src}")

    for marker in FORBIDDEN_MARKERS:
        if marker in html:
            fail(f"index.html 不得引用外部 CDN/字体: {marker}")


def check_assets() -> None:
    assets_dir = os.path.join(SITE, "assets")
    total = 0
    if not os.path.isdir(assets_dir):
        fail("site/assets 目录不存在")
        return
    for name in os.listdir(assets_dir):
        path = os.path.join(assets_dir, name)
        if os.path.isfile(path):
            total += os.path.getsize(path)
    if total > TOTAL_BUDGET:
        fail(f"site/assets 合计 {total / 1024:.0f}KB，超过 2MB 预算")

    for name in SHOTS:
        path = os.path.join(assets_dir, name)
        if not os.path.isfile(path):
            fail(f"缺少截图 assets/{name}")
            continue
        size = os.path.getsize(path)
        if size > IMG_BUDGET:
            fail(f"assets/{name} {size / 1024:.0f}KB，超过 420KB")
        dimensions = png_size(path)
        if dimensions is None:
            fail(f"assets/{name} 不是可解析的 PNG")
        elif dimensions != (1080, 2400):
            fail(f"assets/{name} 尺寸应为 1080x2400，实际 {dimensions[0]}x{dimensions[1]}")


def check_css(css: str) -> None:
    for token in ("--paper", "--ink", "--accent"):
        if token not in css:
            fail(f"styles.css 缺少令牌 {token}")
    if "@media (max-width: 860px)" not in css:
        fail("styles.css 缺少 860px 断点")
    if "prefers-reduced-motion: reduce" not in css:
        fail("styles.css 缺少 prefers-reduced-motion: reduce")


def check_js(js: str) -> None:
    required = (
        "https://api.github.com/repos/wen-carl/JiZhi/releases/latest",
        "browser_download_url",
        "releases/latest",
        "--accent",
    )
    for marker in required:
        if marker not in js:
            fail(f"main.js 缺少关键串: {marker}")
    for palette in PALETTES:
        if palette not in js:
            fail(f"main.js 缺少配色 {palette}")


def main() -> int:
    check_files()
    if not os.path.isfile(INDEX):
        for message in failures:
            print(f"FAIL: {message}")
        print(f"\n{len(failures)} 项失败")
        return 1

    with open(INDEX, encoding="utf-8") as handle:
        html = handle.read()
    doc = Collector()
    doc.feed(html)
    check_document(html, doc)

    with open(STYLES, encoding="utf-8") as handle:
        check_css(handle.read())
    with open(SCRIPT, encoding="utf-8") as handle:
        check_js(handle.read())

    check_assets()

    if failures:
        for message in failures:
            print(f"FAIL: {message}")
        print(f"\n{len(failures)} 项失败")
        return 1
    print("OK: all site checks passed")
    return 0


if __name__ == "__main__":
    sys.exit(main())
