#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

if [ -z "${OHOS_SDK_HOME:-}" ]; then
  echo "请先设置 OHOS_SDK_HOME 指向 DevEco 的 openharmony SDK 目录" >&2
  exit 1
fi

./gradlew :kuikly-shared:linkDebugSharedOhosArm64 "$@"

OUT="kuikly-shared/build/bin/ohosArm64/sharedDebugShared"
mkdir -p ohosApp/entry/libs/arm64-v8a ohosApp/entry/src/main/cpp/thirdparty/biz_entry
cp "$OUT/libshared.so" ohosApp/entry/libs/arm64-v8a/
cp "$OUT/libshared_api.h" ohosApp/entry/src/main/cpp/thirdparty/biz_entry/
echo "已同步 libshared.so 与 libshared_api.h 到 ohosApp/entry"
