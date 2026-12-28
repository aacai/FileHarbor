#!/bin/bash
# 在 WSL 中编译 fileharbor-abc（JNI cdylib，给 Android / Desktop 加载）。
# 用法：
#   bash build.sh host                      # host x86_64，本机自测
#   bash build.sh android                   # Android arm64-v8a（需 cargo-ndk + ANDROID_NDK_HOME）
#   bash build.sh desktop <out-dir>         # Desktop x86_64，输出到指定目录
set -e
export PATH=/home/ubuntu/.cargo/bin:$PATH
cd "$(dirname "$0")"
MODE=${1:-host}

case "$MODE" in
  host)
    cargo build --release
    echo "built target/release/libfileharbor_abc.so"
    ;;
  desktop)
    OUT=${2:-/tmp}
    cargo build --release
    cp target/release/libfileharbor_abc.so "$OUT/"
    echo "copied libfileharbor_abc.so -> $OUT"
    ;;
  android)
    : "${ANDROID_NDK_HOME:?set ANDROID_NDK_HOME}"
    cargo ndk -t arm64-v8a -o "$(pwd)/jniLibs" build --release
    echo "built jniLibs/arm64-v8a/libfileharbor_abc.so"
    ;;
  *)
    echo "usage: $0 {host|desktop <dir>|android}" >&2
    exit 1
    ;;
esac
