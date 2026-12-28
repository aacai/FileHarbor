#!/bin/bash
# 在 WSL 中把 fh_apk_rs 只编译 release 并交叉编译为鸿蒙 aarch64 静态库，尽量缩小产物。
# 前置：Rust >= 1.88（国内源安装）、aarch64-unknown-linux-ohos target、OHOS NDK。
set -e
export PATH="$HOME/.cargo/bin:$PATH"
cd "$(dirname "$0")"
ROOT=$(pwd)

cargo build --target aarch64-unknown-linux-ohos --release
SRC="$ROOT/target/aarch64-unknown-linux-ohos/release/libfh_apk_rs.a"

# 交付路径：在 Windows 侧 cpp/fh_apk_rs 下运行时取 ../thirdparty；否则落到工程 thirdparty。
if [ -d "$ROOT/../thirdparty/fh_apk_rs" ]; then
    DST="$ROOT/../thirdparty/fh_apk_rs/libfh_apk_rs.a"
else
    DST="/mnt/c/Pjs/FileHarbor/ohos/ohosApp/entry/src/main/cpp/thirdparty/fh_apk_rs/libfh_apk_rs.a"
fi

# Cargo 的 strip 选项对 staticlib(.a) 不生效：.a 里保留了超长的 Rust mangled 符号与调试信息。
# 逐个成员用 OHOS NDK 的 llvm-strip --strip-unneeded 剥离（保留重定位与 fh_* 导出符号），再重打包。
LLVM_BIN="/mnt/d/soft-tool/DevEco Studio/sdk/default/openharmony/native/llvm/bin"
WORK=/mnt/c/fh_apk_rs_strip_tmp
rm -rf "$WORK"
mkdir -p "$WORK"
(cd "$WORK" && ar x "$SRC")
for f in "$WORK"/*.o; do
    "$LLVM_BIN/llvm-strip.exe" --strip-unneeded "$(wslpath -w "$f")" 2>/dev/null || true
done
rm -f "$DST"
(cd "$WORK" && ar rcs "$DST" *.o)
rm -rf "$WORK"

echo "orig: $(stat -c%s "$SRC") bytes -> stripped: $(stat -c%s "$DST") bytes"
echo "built $DST"
