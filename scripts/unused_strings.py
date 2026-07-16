#!/usr/bin/env python3
#
# unused_strings.py —— 查找并（可选）清理未使用的 Compose Multiplatform 字符串资源
#
# 扫描项目中所有 composeResources/**/values*/strings.xml 里定义的 <string name="X">，
# 检测其是否在源码里被引用。引用模式覆盖全部常见写法：
#   - Res.string.X
#   - R.string.X                       (android 端)
#   - import ...generated.resources.X  (直接 import 生成标识符)
#   - @string/X                        (xml 布局)
#   - stringResource(X)                (X 为已定义资源名时)
#
# 默认仅报告（dry-run，不改动文件）；加 --delete 才真正删除，并从所有语言文件
# 同步删除同名键，保证 values/、values-zh/ 等键集合始终一致。
# 扫描排除 build/bin/.gradle 等生成目录，避免被生成的 Res.kt 干扰。
#
# 运行（项目根目录下）：
#   python3 scripts/unused_strings.py            # 报告未使用字符串
#   python3 scripts/unused_strings.py --delete   # 删除并同步多语言
#   python3 scripts/unused_strings.py /path/proj # 指定项目根

import argparse
import os
import re
import sys

EXCLUDE_DIRS = {"build", "bin", ".gradle", ".idea", "node_modules"}
SRC_EXTS = {".kt", ".kts", ".java", ".xml", ".js", ".css", ".html"}


def find_string_files(root):
    result = []
    for dp, dn, fn in os.walk(root):
        dn[:] = [d for d in dn if d not in EXCLUDE_DIRS]
        for f in fn:
            if f == "strings.xml" and "composeResources" in dp:
                result.append(os.path.join(dp, f))
    return result


def parse_keys(path):
    keys = []
    with open(path, encoding="utf-8") as fh:
        for line in fh:
            m = re.search(r'<string\s+name="([^"]+)"', line)
            if m:
                keys.append(m.group(1))
    return keys


def collect_source_files(root):
    files = []
    for dp, dn, fn in os.walk(root):
        dn[:] = [d for d in dn if d not in EXCLUDE_DIRS]
        for f in fn:
            if os.path.splitext(f)[1] in SRC_EXTS:
                files.append(os.path.join(dp, f))
    return files


def collect_used(root, defined):
    used = set()
    pats = [
        re.compile(r'Res\.string\.([A-Za-z0-9_]+)'),
        re.compile(r'(?<![.\w])R\.string\.([A-Za-z0-9_]+)'),
        re.compile(r'import\s+[\w.]*generated\.resources\.([A-Za-z0-9_]+)'),
        re.compile(r'@string/([A-Za-z0-9_]+)'),
    ]
    sr_pat = re.compile(r'stringResource\(\s*([A-Za-z0-9_]+)\s*\)')
    for f in collect_source_files(root):
        if "composeResources" in f and f.endswith("strings.xml"):
            continue
        try:
            txt = open(f, encoding="utf-8", errors="ignore").read()
        except OSError:
            continue
        for p in pats:
            for m in p.findall(txt):
                used.add(m)
        for m in sr_pat.findall(txt):
            if m in defined:
                used.add(m)
    return used


def main():
    ap = argparse.ArgumentParser(description="Find unused Compose string resources")
    default_root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    ap.add_argument("root", nargs="?", default=default_root)
    ap.add_argument("--delete", action="store_true",
                    help="delete unused strings (synced across all language files)")
    args = ap.parse_args()

    root = os.path.abspath(args.root)
    files = find_string_files(root)
    if not files:
        print("No strings.xml found under composeResources/.", file=sys.stderr)
        return 1

    base = next((f for f in files
                 if (os.sep + "values" + os.sep) in f and not re.search(r"values-", f)), None)
    if base is None:
        base = max(files, key=lambda f: len(parse_keys(f)))

    defined = parse_keys(base)
    used = collect_used(root, set(defined))
    unused = [k for k in defined if k not in used]

    if not unused:
        print("No unused strings. (%d strings defined, all referenced.)" % len(defined))
        return 0

    print("Unused strings (%d):" % len(unused))
    for k in unused:
        print("  " + k)

    if not args.delete:
        print("\nDry-run only. Re-run with --delete to remove them from all language files.")
        return 0

    removed_total = 0
    for f in files:
        out, rem = [], 0
        for line in open(f, encoding="utf-8").read().split("\n"):
            m = re.search(r'<string\s+name="([^"]+)"', line)
            if m and m.group(1) in unused:
                rem += 1
                continue
            out.append(line)
        if rem:
            open(f, "w", encoding="utf-8").write("\n".join(out))
            removed_total += rem
            print("Removed %d from %s" % (rem, os.path.relpath(f, root)))
    print("\nTotal removed: %d (synced across %d language file(s))."
          % (removed_total, len(files)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
