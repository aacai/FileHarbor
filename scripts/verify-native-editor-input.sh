#!/usr/bin/env bash
# 原生编辑器输入闪退 — 设备侧自动点按/输入验收
# 文档：shared/docs/native-editor-input-crash-debug-playbook.md
#
# 用法（模拟器或真机已连上，且已 install debug）：
#   ./scripts/verify-native-editor-input.sh
#
# 可选环境变量：
#   PACKAGE   默认 zhiqiu.app.fileobservers
#   FILE      默认 /sdcard/Download/TextView.java（需已 adb push）
#   TAP_X/Y   点击编辑区坐标，默认 700 1400
#   WAIT_SEC  启动后等待秒数，默认 20
#   ADB       adb 路径，默认 adb

set -euo pipefail

PACKAGE="${PACKAGE:-zhiqiu.app.fileobservers}"
ACTIVITY="${ACTIVITY:-$PACKAGE/.MainActivity}"
FILE="${FILE:-/sdcard/Download/TextView.java}"
TAP_X="${TAP_X:-700}"
TAP_Y="${TAP_Y:-1400}"
WAIT_SEC="${WAIT_SEC:-20}"
ADB="${ADB:-adb}"

die() { echo "FAIL: $*" >&2; exit 1; }

command -v "$ADB" >/dev/null || die "找不到 adb：$ADB"
"$ADB" devices | awk 'NR>1 && $2=="device"{found=1} END{exit found?0:1}' \
  || die "没有在线 device（adb devices）"

echo "==> 检查测试文件 $FILE"
"$ADB" shell "test -f '$FILE'" || die "设备上没有 $FILE，请先: adb push TextView.java $FILE"

echo "==> 清空 logcat / 冷启动"
"$ADB" logcat -c
"$ADB" shell am force-stop "$PACKAGE"
"$ADB" shell am start -n "$ACTIVITY" >/dev/null

echo "==> 等待首屏 ${WAIT_SEC}s（大文件可能较慢）"
sleep "$WAIT_SEC"

BEFORE="$("$ADB" shell pidof "$PACKAGE" | tr -d '\r' || true)"
[[ -n "$BEFORE" ]] || die "启动后进程不存在（可能启动即崩/ANR）"
echo "PID_before=$BEFORE"

echo "==> tap ($TAP_X,$TAP_Y) + input text 999 / 12345"
"$ADB" shell input tap "$TAP_X" "$TAP_Y"
sleep 2
"$ADB" shell input text "999"
sleep 2
"$ADB" shell input text "12345"
sleep 3

AFTER="$("$ADB" shell pidof "$PACKAGE" | tr -d '\r' || true)"
echo "PID_after=${AFTER:-DEAD}"

FATAL="$("$ADB" logcat -d | rg -n "FATAL EXCEPTION: main|IllegalArgumentException: offset\\(" || true)"

if [[ -z "$AFTER" ]]; then
  echo "$FATAL" | tail -40
  die "输入后进程消失"
fi

if [[ "$BEFORE" != "$AFTER" ]]; then
  echo "$FATAL" | tail -40
  die "输入前后 pid 变化（$BEFORE -> $AFTER）"
fi

if [[ -n "$FATAL" ]]; then
  echo "$FATAL" | tail -40
  die "logcat 仍有 FATAL / offset 越界"
fi

echo "PASS: 同 pid=$AFTER，无 FATAL。输入闪退验收通过。"
