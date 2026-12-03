#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
从现有 PoemType.kt 提取词牌库，重建为扁平 JSON 结构。

输出:
  titles   —— 唯一裸词牌名列表（不含「词牌·副标题」形态）
  variants —— 别名 -> 规范词牌名 的映射（自引用已剔除）

用途: 一次性迁移工具 + 可复现的审计脚本。
运行期不依赖本脚本 —— 运行期由 core/model 的 PoemTypeDetector 读取生成好的 JSON。

用法:
  python3 tools/build_ci_titles.py \
      --source app/src/main/java/com/jizhi/data/PoemType.kt \
      --output core/model/src/main/resources/ci_titles.json
"""
import argparse
import json
import re
import sys
from pathlib import Path

# 必须补齐的高频词牌（实测缺失，见方案文档 附录 A）
REQUIRED = """
一丛花令 三姝媚 东风第一枝 中兴乐 传言玉女 夜合花 婆罗门引 寿楼春
帝台春 庆春宫 归田乐 拜星月慢 月上海棠 望春楼 桃源忆故人 洞仙春
洞仙歌 浪淘沙 浪淘沙令 潇湘夜雨 琐窗寒 瑞鹤仙 瑞龙吟 石州慢 破阵乐
祝英台近 解语花 调笑令 迷神引 醉蓬莱 采茶歌 采莲令 采莲子 金盏子
隔浦莲近拍 雨中慢 雨中花 霜天晓角
""".split()


def extract_sets(src: str) -> dict:
    """抓取 4 个命名集合"""
    out = {}
    for name in (
        "CI_TITLES_2_CHAR",
        "CI_TITLES_3_CHAR",
        "CI_TITLES_4_CHAR",
        "CI_TITLES_MULTI",
    ):
        m = re.search(r"val %s\s*=\s*setOf\((.*?)\n\)" % name, src, re.S)
        if not m:
            sys.exit("未找到集合: %s" % name)
        body = re.sub(r"//.*", "", m.group(1))
        out[name] = re.findall(r'"([^"]*)"', body)
    return out


def extract_variants(src: str) -> dict:
    """抓取 别名映射: 规范名 -> setOf(别名)"""
    m = re.search(r"val CI_TITLE_VARIANTS\s*=\s*mapOf\((.*?)\n\)", src, re.S)
    if not m:
        sys.exit("未找到 CI_TITLE_VARIANTS")
    body = re.sub(r"//.*", "", m.group(1))
    result = {}
    for key, val in re.findall(r'"([^"]*)"\s*to\s*setOf\(([^)]*)\)', body, re.S):
        result[key] = set(re.findall(r'"([^"]*)"', val))
    return result


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--source", required=True)
    ap.add_argument("--output", required=True)
    args = ap.parse_args()

    src = Path(args.source).read_text(encoding="utf-8")
    sets = extract_sets(src)
    variants_raw = extract_variants(src)

    titles = set()
    # 普通集合：直接是裸词牌名
    for key in ("CI_TITLES_2_CHAR", "CI_TITLES_3_CHAR", "CI_TITLES_4_CHAR"):
        titles.update(sets[key])

    # MULTI 集合：形如「词牌·副标题」，只取词牌名
    multi_bases = set()
    for item in sets["CI_TITLES_MULTI"]:
        base = item.split("·")[0].strip()
        if base:
            multi_bases.add(base)
    titles.update(multi_bases)

    # 别名映射：键是规范名，值里含别名（可能也含自身）
    variants = {}
    for canonical, alts in variants_raw.items():
        titles.add(canonical)
        for alt in alts:
            if alt == canonical:
                continue  # 剔除自引用
            titles.add(alt)
            # 别名 -> 规范名；一个别名若已指向别的规范名，保持先到先得
            variants.setdefault(alt, canonical)

    # 补齐必需项
    missing_before = [t for t in REQUIRED if t not in titles]
    titles.update(REQUIRED)

    titles_sorted = sorted(titles)

    payload = {
        "titles": titles_sorted,
        "variants": dict(sorted(variants.items())),
    }
    out = Path(args.output)
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(
        json.dumps(payload, ensure_ascii=False, indent=1) + "\n", encoding="utf-8"
    )

    # 自检
    dup = len(titles) - len(titles_sorted)
    bad_variant_keys = [k for k in payload["variants"] if k not in titles_sorted]
    print("词牌总数        : %d" % len(titles_sorted))
    print("重复条目        : %d" % dup)
    print("别名条目        : %d" % len(payload["variants"]))
    print("别名键不在titles: %d %s" % (len(bad_variant_keys), bad_variant_keys[:5]))
    print("补齐前缺失      : %d 项 -> %s" % (len(missing_before), missing_before))
    print("输出            : %s" % out)
    return 0 if (dup == 0 and not bad_variant_keys) else 1


if __name__ == "__main__":
    sys.exit(main())
