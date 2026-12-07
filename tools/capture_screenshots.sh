#!/usr/bin/env bash
# 从 Android 模拟器采集介绍页用的八张真机截图。
#
# 前置条件：
#   - 已启动一台 1080x2400 的模拟器（默认 jizhi_api37，可用 AVD=... 覆盖）
#   - 已构建 debug 包（脚本会自动查找 app/build/outputs/apk/debug/*.apk 并安装）
#
# 用法：bash tools/capture_screenshots.sh
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="$ROOT/site/assets"
TMP="${TMPDIR:-/tmp}/jizhi-shots"
PKG="com.jizhi.debug"
ACTIVITY="$PKG/com.jizhi.ui.main.MainActivity"
AVD="${AVD:-jizhi_api37}"
UI_XML="$TMP/ui.xml"

# 截图用哪套配色。改这里就能整批换色 —— 站点上的截图与文案都按它来描述。
PALETTE="${PALETTE:-竹青}"

mkdir -p "$OUT" "$TMP"

say() { printf '[shots] %s\n' "$*"; }
die() { printf 'FAIL: %s\n' "$*" >&2; exit 1; }

adb_() { adb "$@"; }

wait_boot() {
  adb_ wait-for-device
  local i
  for i in $(seq 1 90); do
    [ "$(adb_ shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ] && return 0
    sleep 2
  done
  die "模拟器在 180s 内没有完成启动"
}

ensure_emulator() {
  if ! adb_ devices | grep -q "emulator-.*device$"; then
    say "启动模拟器 $AVD"
    pkill -9 -f "qemu-system-x86_64.*$AVD" 2>/dev/null || true
    rm -f "$HOME/.android/avd/$AVD.avd"/*.lock 2>/dev/null || true
    nohup "$HOME/Library/Android/sdk/emulator/emulator" -avd "$AVD" \
      -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect \
      -no-snapshot-save -dns-server 223.5.5.5,119.29.29.29 \
      > "$TMP/emulator.log" 2>&1 &
    wait_boot
  fi
}

dump() {
  adb_ shell uiautomator dump /sdcard/jz_ui.xml >/dev/null 2>&1 || true
  adb_ pull /sdcard/jz_ui.xml "$UI_XML" >/dev/null 2>&1 || die "无法获取 uiautomator dump"
}

assert_clean() {
  # 各页面的加载态文案都要拦下来：首页、历史页、英文兜底都算。
  if grep -qE '无响应|isn.t responding|正在获取|Fetching today|正在加载历史记录|Loading history' "$UI_XML"; then
    die "界面处于加载态或弹窗中（$1），拒绝截图"
  fi
}

# 在 dump 中查找 text / content-desc 包含给定串的节点，输出其中心坐标。
center_of() {
  python3 - "$UI_XML" "$1" <<'PY'
import re
import sys
from xml.etree import ElementTree as ET

path, want = sys.argv[1], sys.argv[2]
for node in ET.parse(path).iter("node"):
    values = (node.get("text") or "", node.get("content-desc") or "")
    if any(want in value for value in values):
        numbers = [int(n) for n in re.findall(r"\d+", node.get("bounds", ""))]
        if len(numbers) == 4:
            x1, y1, x2, y2 = numbers
            print((x1 + x2) // 2, (y1 + y2) // 2)
            sys.exit(0)
sys.exit(3)
PY
}

tap_text() {
  dump
  local coords
  coords="$(center_of "$1")" || die "找不到界面元素：$1"
  # shellcheck disable=SC2086
  adb_ shell input tap $coords
  sleep 1.5
}

tap_poem() {
  dump
  local coords
  coords="$(python3 - "$UI_XML" <<'PY'
import re
import sys
from xml.etree import ElementTree as ET

for node in ET.parse(sys.argv[1]).iter("node"):
    text = (node.get("text") or "").strip()
    numbers = [int(n) for n in re.findall(r"\d+", node.get("bounds", ""))]
    if len(numbers) != 4:
        continue
    x1, y1, x2, y2 = numbers
    if len(text) >= 8 and y1 > 420 and (y2 - y1) > 40:
        print((x1 + x2) // 2, (y1 + y2) // 2)
        sys.exit(0)
sys.exit(3)
PY
)" || die "首页找不到可点的诗句卡片"
  # shellcheck disable=SC2086
  adb_ shell input tap $coords
  sleep 2
}

wait_for_poem() {
  local i
  for i in $(seq 1 40); do
    dump
    if ! grep -qE '正在获取|Fetching today' "$UI_XML"; then
      assert_clean "等待诗词"
      return 0
    fi
    sleep 2
  done
  die "诗词内容 80s 内没有加载出来（检查模拟器网络）"
}

wait_focus() {
  local i
  for i in $(seq 1 45); do
    if adb_ shell dumpsys window 2>/dev/null | grep -q "mCurrentFocus.*$PKG"; then
      return 0
    fi
    sleep 2
  done
  die "应用没有进入前台（$PKG）"
}

# 底部弹层默认只露出上半截，向上拖动手柄才能看到最后的「自定义」入口。
expand_sheet() {
  dump
  local handle
  handle="$(python3 - "$UI_XML" <<'PY'
import re
import sys
from xml.etree import ElementTree as ET

for node in ET.parse(sys.argv[1]).iter("node"):
    if "拖动手柄" in (node.get("content-desc") or ""):
        numbers = [int(n) for n in re.findall(r"\d+", node.get("bounds", ""))]
        if len(numbers) == 4:
            x1, y1, x2, y2 = numbers
            print((x1 + x2) // 2, (y1 + y2) // 2)
            sys.exit(0)
sys.exit(3)
PY
)" || return 0
  local x y
  read -r x y <<< "$handle"
  # 向上拖 560px：半展开的弹层会升到全展开，末行的「以当前配色为基础自定义」才露出来
  adb_ shell input swipe "$x" "$y" "$x" "$((y - 560))" 400
  sleep 1.5
}

# 设置页是一整页可滚动的长列表，「关于」在最后一组。
scroll_settings_down() {
  adb_ shell input swipe 540 1800 540 900 300
  sleep 1.2
}

shot() {
  local name="$1"
  local file="$OUT/shot-$name.png"
  adb_ exec-out screencap -p > "$file"
  python3 - "$file" <<'PY'
import struct
import sys
from pathlib import Path

path = Path(sys.argv[1])
data = path.read_bytes()
assert data[:8] == b"\x89PNG\r\n\x1a\n", f"{path.name} 不是 PNG"
width, height = struct.unpack(">II", data[16:24])
assert (width, height) == (1080, 2400), f"{path.name} 尺寸 {width}x{height}，应为 1080x2400"
assert len(data) > 30 * 1024, f"{path.name} 只有 {len(data) // 1024}KB，疑似空白页"
assert len(data) <= 420 * 1024, f"{path.name} 有 {len(data) // 1024}KB，超过 420KB"
PY
  say "已采集 shot-$name.png（$(du -h "$file" | cut -f1 | tr -d ' ')）"
}

restart_app() {
  adb_ shell am force-stop "$PKG"
  sleep 1
  adb_ shell am start -W -n "$ACTIVITY" >/dev/null
  wait_focus
  sleep 2
  wait_for_poem
}

# 往本地历史写入五条真实诗词。
#
# 只替换主库文件，**不写 -wal**：设备上还留着旧 WAL 的话，
# SQLite 打开时会把 WAL 里的旧页盖回来，种子数据就凭空消失了。
seed_history() {
  say "向本地历史写入五条真实诗词"
  adb_ shell am force-stop "$PKG"
  sleep 1
  local dir="$TMP/db"
  rm -rf "$dir"; mkdir -p "$dir"
  local name
  for name in $(adb_ shell "run-as $PKG ls databases/" 2>/dev/null | tr -d '\r'); do
    case "$name" in
      # -shm 是共享内存索引，跟着拷回来只会干扰 SQLite 判定
      jizhi_database.db|jizhi_database.db-wal)
        adb_ exec-out run-as "$PKG" cat "databases/$name" > "$dir/$name"
        ;;
    esac
  done
  [ -s "$dir/jizhi_database.db" ] || die "无法读取应用数据库（app 是否已安装并启动过？）"

  python3 - "$dir/jizhi_database.db" <<'PY'
import json
import sqlite3
import sys
import time

db = sqlite3.connect(sys.argv[1])
rows = [
    ("seed-jingyesi", "床前明月光，疑是地上霜。", ["床前明月光，疑是地上霜。", "举头望明月，低头思故乡。"],
     "静夜思", "唐", "李白"),
    ("seed-chunxiao", "春眠不觉晓，处处闻啼鸟。", ["春眠不觉晓，处处闻啼鸟。", "夜来风雨声，花落知多少。"],
     "春晓", "唐", "孟浩然"),
    ("seed-dengguequelou", "白日依山尽，黄河入海流。", ["白日依山尽，黄河入海流。", "欲穷千里目，更上一层楼。"],
     "登鹳雀楼", "唐", "王之涣"),
    ("seed-jiangxue", "千山鸟飞绝，万径人踪灭。", ["千山鸟飞绝，万径人踪灭。", "孤舟蓑笠翁，独钓寒江雪。"],
     "江雪", "唐", "柳宗元"),
    ("seed-shanjuqiuming", "空山新雨后，天气晚来秋。", ["空山新雨后，天气晚来秋。", "明月松间照，清泉石上流。"],
     "山居秋暝", "唐", "王维"),
]
now = int(time.time() * 1000)
for index, (sid, content, origin, title, dynasty, author) in enumerate(rows):
    db.execute(
        "INSERT OR IGNORE INTO sentences (id, content, originContentList, translateList, popularity,"
        " title, dynasty, author, matchTags, recommendedReason, cacheAt, createdAt, isFavorite)"
        " VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
        (sid, content, json.dumps(origin, ensure_ascii=False), "[]", 90 - index,
         title, dynasty, author, "", "经典诗词", "", now - index * 3_600_000,
         # 留一条收藏：历史页要能看出「已喜欢」与「未喜欢」两种状态
         1 if sid == "seed-jingyesi" else 0),
    )
db.commit()
db.close()
PY

  # 旧 WAL 必须先删掉，否则它会把种子数据盖回去
  adb_ shell "run-as $PKG rm -f databases/jizhi_database.db-wal databases/jizhi_database.db-shm"
  adb_ shell "run-as $PKG sh -c 'cat > databases/jizhi_database.db'" < "$dir/jizhi_database.db"
  say "历史数据已写入"
}

configure_device() {
  adb_ shell settings put global hide_error_dialogs 1
  adb_ shell settings put global policy_control 'immersive.full=*'
  adb_ shell settings put system screen_off_timeout 2147483647
  adb_ shell wm size 1080x2400
  adb_ shell wm density 420
  adb_ shell input keyevent KEYCODE_WAKEUP
  adb_ shell wm dismiss-keyguard >/dev/null 2>&1 || true
}

ensure_app() {
  # 每次都装最新的 debug 包 —— 留着旧包的话，截出来的是上一版的界面
  local apk
  apk="$(ls -t "$ROOT"/app/build/outputs/apk/debug/*.apk 2>/dev/null | head -1 || true)"
  [ -n "$apk" ] || die "找不到 debug APK，请先运行 ./gradlew assembleDebug"
  say "安装 $(basename "$apk")"
  adb_ install -r "$apk" >/dev/null

  if ! adb_ shell "run-as $PKG cat shared_prefs/jizhi_prefs.xml" 2>/dev/null | grep -q "language_setting"; then
    say "把应用语言固定为中文"
    adb_ shell "run-as $PKG mkdir -p shared_prefs"
    printf '<?xml version="1.0" encoding="utf-8" standalone="yes" ?>\n<map>\n    <string name="language_setting">chinese</string>\n</map>\n' \
      | adb_ shell "run-as $PKG sh -c 'cat > shared_prefs/jizhi_prefs.xml'"
    adb_ shell "run-as $PKG cat shared_prefs/jizhi_prefs.xml" | grep -q "chinese" \
      || die "写入应用语言设置失败"
  fi
}

# 切到指定配色 —— 截图必须固定配色，否则每次跑出来的颜色都不一样。
select_palette() {
  tap_text "设置"
  tap_text "配色主题"
  tap_text "$PALETTE"
  dump
  grep -q "$PALETTE" "$UI_XML" || die "配色切换失败：$PALETTE"
  say "配色已切到 $PALETTE"
}

main() {
  ensure_emulator
  configure_device
  ensure_app
  restart_app
  seed_history
  restart_app

  # 首页、详情、历史共用同一首「今日诗词」—— 一次会话里拍完，别中途重启
  shot home-light

  tap_text "历史记录"
  sleep 1
  dump
  assert_clean "历史记录"
  shot history
  adb_ shell input keyevent KEYCODE_BACK
  sleep 2

  tap_poem
  dump
  assert_clean "诗词详情"
  shot detail
  adb_ shell input keyevent KEYCODE_BACK
  sleep 2

  tap_text "设置"
  sleep 1
  dump
  assert_clean "设置"
  shot settings

  select_palette

  # 「关于几枝」在设置页最底下的分组里
  scroll_settings_down
  scroll_settings_down
  tap_text "关于几枝"
  sleep 1
  dump
  assert_clean "关于"
  shot about
  adb_ shell input keyevent KEYCODE_BACK
  sleep 2

  tap_text "配色主题"
  expand_sheet
  tap_text "以当前配色为基础自定义"
  sleep 1
  dump
  assert_clean "自定义主题"
  shot custom-theme

  tap_text "主色"
  sleep 1
  dump
  assert_clean "取色器"
  shot picker

  # 深色模式走应用内的「常暗」，而不是改系统深浅色：
  # 改系统要重启应用，重启会重新拉一次今日诗词，首页两张图就成两首诗了
  adb_ shell input keyevent KEYCODE_BACK
  sleep 1
  adb_ shell input keyevent KEYCODE_BACK
  sleep 1
  tap_text "设置"
  tap_text "常暗"
  adb_ shell input keyevent KEYCODE_BACK
  sleep 2
  dump
  assert_clean "深色首页"
  shot home-dark

  # 收尾：把亮暗模式放回「跟随系统」
  tap_text "设置"
  tap_text "跟随系统"
  adb_ shell input keyevent KEYCODE_BACK

  say "完成：$OUT"
}

main "$@"
