# 原生编辑器输入闪退：排查与自动测试全流程

> 场景：预览 `TextView.java`（约 1.6 万行）→ 点击编辑区 → 一输入就闪退，且全局错误页不出现。  
> 结论：真因是 `HandleLayer.colX` 在「新光标列 > 旧 TextLayoutResult 长度」时调用 `getCursorRect` 抛 `IllegalArgumentException`，进程被系统直接杀掉。  
> 日期：2026-07-11

本文记录可复用的排查套路：从「猜 TextField」到「模拟器复现 + adb 自动输入 + logcat 抓真栈 + UI 回归测试 + 装包复验」。

> **跑 Gradle 不要 sleep、不要再写 sh：** 见 [gradle-realtime-output-for-agents.md](./gradle-realtime-output-for-agents.md)（`--console=plain` + 足够等待 / 匹配 `BUILD SUCCESSFUL`）。

---

## 1. 现象与误判

| 表象 | 容易误判成 | 实际 |
|------|------------|------|
| 一点击输入就闪退 | Compose `BasicTextField(TextFieldValue)` / IME `PartialGapBuffer` | `HandleLayer` 画插入符时 `getCursorRect` 越界 |
| 错误页不出现 | 全局异常捕捉没挂上 | 主线程未捕获异常 → `AndroidRuntime` → `Force finishing` → SIGKILL，Compose 边界来不及切页 |
| JVM UI 测试绿 | 问题已修好 | 桌面 `performKeyInput` 跑不到 Android 上「输入后 layout 尚未刷新」的那一帧竞态 |

**关键教训：**

1. `RootCrashBoundary` / `GlobalCrashState` 只能接协程 `report` / `CoroutineExceptionHandler`，**接不住** Activity 主线程 `FATAL EXCEPTION`。
2. 没有设备上的 FATAL 堆栈，就不要验收「输入不崩」。
3. 规格里写的根因（TextFieldValue）可以当线索，但必须以 logcat 为准。

---

## 2. 全流程总览

```mermaid
flowchart TD
  A[用户反馈: TextView 预览输入闪退] --> B[读规格/代码: InputLayer / HandleLayer / CrashBoundary]
  B --> C[启动模拟器 + 装 debug 包]
  C --> D[临时启动页直达 NativeEditor + 推送 TextView.java]
  D --> E[adb 点击 + input text 自动输入]
  E --> F{进程还在?}
  F -->|否| G[logcat 抓 FATAL EXCEPTION 全文]
  G --> H[按栈定位到 HandleLayer.colX]
  H --> I[最小修复 + 补 UI 回归测试]
  I --> J[jvmTest + 重新装包 + 同样自动输入复验]
  J --> K[还原临时启动页]
  F -->|是且无 FATAL| K
```

---

## 3. 环境准备

构建请直接：

```bash
./gradlew :androidApp:assembleDebug --console=plain
```

不要 `sleep` 等构建、不要为 Gradle 包一层 sh。细节见 [gradle-realtime-output-for-agents.md](./gradle-realtime-output-for-agents.md)。

### 3.1 模拟器（真机同时在线时必须指定 SERIAL）

```bash
adb devices -l
# emulator-5554          ... emu64a...     ← 模拟器
# adb-xxxx._adb-tls...   ... pipa          ← 真机（不要误用）

# 所有命令加 -s emulator-5554，或：
export SERIAL=emulator-5554
```

验收脚本已默认优先选 `emulator-*`：

```bash
./scripts/verify-native-editor-input.sh
# 或强制
SERIAL=emulator-5554 ./scripts/verify-native-editor-input.sh
```

### 3.2 构建、安装、权限、测试文件

```bash
./gradlew :androidApp:assembleDebug

adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk

# 大文件访问（Android 11+）
adb shell appops set zhiqiu.app.fileobservers MANAGE_EXTERNAL_STORAGE allow

# 推送复现文件（仓库根目录 TextView.java）
adb push TextView.java /sdcard/Download/TextView.java
adb shell ls -lh /sdcard/Download/TextView.java
```

### 3.3 临时直达编辑器（仅调试用）

手动点抽屉选文件难自动化时，可临时把 `App.kt` 启动页改成：

```kotlin
Navigator(NativeEditorScreen(filePath = "/sdcard/Download/TextView.java")) { ... }
```

**复测通过后必须还原为 `FileListScreen()`。** 本次已还原。

---

## 4. 自动输入复现（adb）

> 提示：部分 IME 对字母不稳定，**数字更稳**（如 `999`、`12345`）。

```bash
PKG=zhiqiu.app.fileobservers
ACT=$PKG/.MainActivity
ADB=adb

$ADB logcat -c
$ADB shell am force-stop $PKG
$ADB shell am start -n $ACT

# 大文件首屏可能很慢（甚至 ANR 对话框），先等 15~25s
sleep 20

echo "PID_before=$($ADB shell pidof $PKG || echo DEAD)"

# 点编辑区中部拿焦点（按设备分辨率调整；Pixel 约 1344x2992）
$ADB shell input tap 700 1400
sleep 2

# 自动输入数字（触发「行变长 + 光标右移」）
$ADB shell input text "999"
sleep 2
$ADB shell input text "12345"
sleep 3

echo "PID_after=$($ADB shell pidof $PKG || echo DEAD)"

# 抓崩溃
$ADB logcat -d | rg -i "FATAL EXCEPTION|IllegalArgumentException|offset\(|Force finishing|ANR in zhiqiu" | tail -80
```

**成功复现时的标志：**

- `PID_after=DEAD`
- logcat 出现 `FATAL EXCEPTION: main`
- `Force finishing activity ...MainActivity`

**修复后的标志：**

- `PID_before` 与 `PID_after` 同为同一 pid
- 无 `FATAL EXCEPTION` / `IllegalArgumentException: offset(...)`

---

## 5. 本次抓到的真栈（摘要）

```
FATAL EXCEPTION: main
Process: zhiqiu.app.fileobservers
java.lang.IllegalArgumentException: offset(24) is out of bounds [0, 23]
  at androidx.compose.ui.text.MultiParagraph.getCursorRect
  at androidx.compose.ui.text.TextLayoutResult.getCursorRect
  at ...NativeCodeEditorKt.HandleLayer$colX(NativeCodeEditor.kt:…)
  at ...NativeCodeEditorKt.HandleLayer(NativeCodeEditor.kt:…)
  ...
  Force finishing activity zhiqiu.app.fileobservers/.MainActivity
  Process ... has died
```

### 5.1 竞态时序

```
帧 N:   行文本长度=23，TextLayoutResult 长度=23，光标列=23  → 正常
输入:   文本变为长度=24（或更长），state.cursorColumn=24
帧 N+1: HandleLayer 用「新光标列」+「旧 TextLayoutResult」算插入符 X
        colX 旧逻辑: col.coerceIn(0, 新文本长度) = 24
        getCursorRect(24) 但 layout 只有 [0,23] → 抛异常 → 闪退
```

错误页不出现的原因：这是 **composition / 布局阶段** 的未捕获异常，走 `AndroidRuntime` 杀进程，不是协程里的 `GlobalCrashState.report`。

---

## 6. 修复要点

文件：`shared/.../nativeeditor/NativeCodeEditor.kt` → `HandleLayer.colX`

**原则：** 光标列必须同时钳制在「当前行文本长度」和「TextLayoutResult.layoutInput.text.length」的较小值；必要时 `runCatching` 兜底，宁可一帧插入符略偏，也不能闪退。

```kotlin
fun colX(line: Int, col: Int): Float? {
    val lr = effectiveLayouts()[line] ?: return null
    val textLen = lines.getOrNull(line)?.length ?: 0
    val layoutLen = lr.layoutInput.text.length
    val safeCol = col.coerceIn(0, minOf(textLen, layoutLen))
    return runCatching { lr.getCursorRect(safeCol).left - horizontalScrollOffset }
        .getOrNull()
}
```

附带：此前将 `InputLayer` 迁到 `TextFieldState` 仍保留（规避另一类 IME 已知问题），但**本次闪退的致命栈不是 TextField**。

---

## 7. 自动化测试

### 7.1 JVM Compose UI 测试（可 CI）

位置：`shared/src/jvmTest/.../NativeCodeEditorTest.kt`

| 测试 | 覆盖点 |
|------|--------|
| `keyboardTyping_updatesContentWithoutCrash` | 普通按键 |
| `rapidKeyboardInput_doesNotCrash` | 连按 |
| `javaFileKeyboardInput_doesNotCrash` | Java 片段 + 输入 |
| `lengtheningCurrentLine_handleLayerSurvivesStaleLayout` | **专门回归**：行突然变长、光标越过旧 layout 长度，HandleLayer 不得崩 |

运行：

```bash
./gradlew :shared:jvmTest \
  --tests "zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeCodeEditorTest"
```

说明：JVM 测试无法 100% 模拟 Android IME，但「变长行 + 光标越界」状态注入能锁住本次真因。

### 7.2 ViewModel / 压力测试（可选）

```bash
./gradlew :shared:jvmTest \
  --tests "zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorViewModelTest" \
  --tests "zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorStressTest"
```

### 7.3 设备侧「自动输入验收脚本」

仓库已提供可执行脚本：[`scripts/verify-native-editor-input.sh`](../../scripts/verify-native-editor-input.sh)

```bash
# 先装包并推送 TextView.java（见第 3 节）
./gradlew :androidApp:assembleDebug
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk
adb push TextView.java /sdcard/Download/TextView.java

# 一键：冷启动 → 等待 → tap → input text 数字 → 断言同 pid 且无 FATAL
./scripts/verify-native-editor-input.sh
```

通过标准：输入前后 **同一 pid**，且 logcat **无** `FATAL EXCEPTION: main` / `IllegalArgumentException: offset(`。

说明：脚本默认从桌面启动进 `MainActivity`（`FileListScreen`）。若要用「直达 TextView 编辑器」做无点击导航的复现，需临时改 `App.kt` 启动页（第 3.3 节），跑完再还原。

---

## 8. 排查清单（下次同类问题可照抄）

1. **先问清路径**：哪个入口、哪个文件、编辑还是只读、点哪里、输入什么。
2. **不要迷信「错误边界」**：闪退无错误页 → 优先查主线程 FATAL / Native crash / ANR 杀进程。
3. **必须有设备**：模拟器或真机；`assembleDebug` → `install -r` → 复现。
4. **自动输入优先数字**：`adb shell input text "123"`；焦点用 `input tap`。
5. **logcat 要全文 FATAL 块**：`rg -A 80 "FATAL EXCEPTION: main"`，认准第一个 `at zhiqiu.app...`。
6. **对照代码行号**：本次是 `HandleLayer$colX`，不是 InputLayer。
7. **最小修复 + 回归测试**：修越界钳制；加「状态竞态」UI 测试。
8. **同样脚本复验**：同 pid、无 FATAL；再还原临时调试入口。
9. **区分 ANR 与 FATAL**：大文件首屏卡顿（Davey / ANR）是性能问题；本次用户感知的「一输入就嗝屁」是 FATAL。

---

## 9. 相关文件

| 路径 | 作用 |
|------|------|
| `shared/.../nativeeditor/NativeCodeEditor.kt` | `InputLayer` / `HandleLayer.colX` |
| `shared/.../nativeeditor/EditorCrashScreen.kt` | 全局错误页（协程层） |
| `shared/.../App.kt` | `RootCrashBoundary` 包裹导航 |
| `shared/src/jvmTest/.../NativeCodeEditorTest.kt` | Compose UI 回归 |
| `TextView.java`（仓库根） | 大文件复现样本 |
| `.trae/specs/fix-editor-input-crash-v3/` | 早期 TextField 方向规格（需与本文真栈对照，勿只信规格） |

---

## 10. 一句话总结

**用模拟器装包 + adb 自动点按/输入数字复现 → logcat 抓 FATAL → 修 `colX` 对 stale layout 的钳制 → jvmTest 锁回归 → 同一套 adb 脚本验收。** 没有设备上的 FATAL 堆栈，就不算修完输入闪退。
