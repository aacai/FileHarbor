#!/bin/bash
# 在 macOS 或 WSL 中把 fh_apk_rs 只编译 release 并交叉编译为鸿蒙 aarch64 静态库，尽量缩小产物。
# 前置：Rust >= 1.95、aarch64-unknown-linux-ohos target、OHOS NDK。
set -e
export PATH="$HOME/.cargo/bin:$PATH"
cd "$(dirname "$0")"
ROOT=$(pwd)

export CARGO_TARGET_DIR="${CARGO_TARGET_DIR:-$ROOT/../../../../../build/rust}"
if [ -n "${OHOS_SDK_HOME:-}" ]; then
    export CARGO_TARGET_AARCH64_UNKNOWN_LINUX_OHOS_LINKER="$OHOS_SDK_HOME/native/llvm/bin/aarch64-unknown-linux-ohos-clang"
    export CC_aarch64_unknown_linux_ohos="$CARGO_TARGET_AARCH64_UNKNOWN_LINUX_OHOS_LINKER"
    export AR_aarch64_unknown_linux_ohos="$OHOS_SDK_HOME/native/llvm/bin/llvm-ar"
fi
# Pass --features smali for standalone Smali conversion (GPL-3.0-only).
cargo build --locked --target aarch64-unknown-linux-ohos --release "$@"
SRC="$CARGO_TARGET_DIR/aarch64-unknown-linux-ohos/release/libfh_apk_rs.a"
if [ "$(uname -s)" = Darwin ]; then
    mkdir -p "$ROOT/../thirdparty/fh_apk_rs"
    cp "$SRC" "$ROOT/../thirdparty/fh_apk_rs/"
    exit 0
fi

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
