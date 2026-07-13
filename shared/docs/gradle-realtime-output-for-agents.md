# Agent / Cursor：本仓库 Gradle 与测试规范

> 给在本仓库改代码的 AI / Agent 用。目标：**快速拿到可信结论**，不要假等、不要跑错测试、不要把「卡住」当成构建失败。

---

## 0. 三条硬性规则

1. **Gradle 直接跑**：`./gradlew <task> --console=plain`，禁止为此再包一层 `.sh`。
2. **禁止用 `sleep` 等 Gradle**：构建结束看 `BUILD SUCCESSFUL` / `BUILD FAILED` 或 Shell 工具退出码；不要用 `sleep 60` 轮询日志。
3. **默认跑快测，慢测要点名**：改 `nativeeditor` 后，**不要**默认跑全量 `:shared:jvmTest`，也**不要**把 Compose UI 测试和单元测试混在一趟命令里。

---

## 1. 测试分层（最重要）

`:shared:jvmTest` 会同时跑 **commonTest（快）** 和 **jvmTest（慢）**。Agent 常误以为「jvmTest 挂了」，其实是 **Compose 桌面 UI 测试在跑 Skiko + `runComposeUiTest`**，单类就可能 3～10 分钟，看起来像死锁。

| 层级 | 源码位置 | 典型类 | 耗时 | 何时跑 |
|------|----------|--------|------|--------|
| **A. 逻辑单测（默认）** | `shared/src/commonTest/` | `NativeEditorViewModelTest`、`GapBufferTest`、`SelectionRangeTest`、`CutSelectionLogicTest`、`SelectionDragTest` | 通常 **30s～2min** | 每次改 ViewModel / 选区 / GapBuffer / 粘贴撤销 等业务逻辑 |
| **B. Compose UI 测（慢）** | `shared/src/jvmTest/` | `NativeCodeEditorTest`（`runComposeUiTest`） | 单类常 **3～10min** | 仅当改了 `NativeCodeEditor` 手势、手柄、焦点、InputLayer 等 **UI 交互** 且需要 UI 回归 |
| **C. 压力测（很慢）** | `shared/src/jvmTest/` | `NativeEditorStressTest` | 数分钟 | 用户明确要求做健壮性/压力验证时再跑 |

**改完 nativeeditor 的推荐默认命令（复制即用）：**

```bash
./gradlew :shared:jvmTest --console=plain \
  --tests "zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorViewModelTest" \
  --tests "zhiqiu.app.fileobservers.ui.screen.nativeeditor.GapBufferTest" \
  --tests "zhiqiu.app.fileobservers.ui.screen.nativeeditor.SelectionRangeTest" \
  --tests "zhiqiu.app.fileobservers.ui.screen.nativeeditor.CutSelectionLogicTest" \
  --tests "zhiqiu.app.fileobservers.ui.screen.nativeeditor.SelectionDragTest"
```

只改某一类时，用 `--tests` **精确到类或方法**，例如：

```bash
./gradlew :shared:jvmTest --console=plain \
  --tests "zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorViewModelTest.testSelectionHandle*"
```

**需要 UI 回归时（单独一趟，给足时间）：**

```bash
./gradlew :shared:jvmTest --console=plain \
  --tests "zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeCodeEditorTest"
```

失败时再加 `--stacktrace`，不要默认 `--debug`。

---

## 2. Gradle 命令规范

### 2.1 必带参数

| 参数 | 作用 |
|------|------|
| `--console=plain` | 纯文本按行输出；Agent 能实时看进度，避免富文本进度条「假卡死」 |
| `--stacktrace` | **仅失败时**加，查根因 |
| `--no-daemon` | 可选；Agent 短任务更干净。本机日常可去掉以加速 |

### 2.2 禁止写法

| 禁止 | 原因 |
|------|------|
| `sleep N` 等构建 | 浪费时间；构建 10s 也要干等，5min 又不够 |
| `./gradlew … \| tail -20` | 吃掉中间失败信息 |
| `./gradlew … > log` 再 sleep 轮询 | 假监控；应直接看 terminal 实时输出 |
| `block_until_ms: 5000` 跑 `assembleDebug` | 必然进后台，Agent 又去 sleep 猜结果 |
| 无 `--tests` 跑全量 `jvmTest` | 把 A+B+C 全拉上，极易「卡住」 |

### 2.3 常用构建（无测试）

```bash
# Android debug APK
./gradlew :androidApp:assembleDebug --console=plain

# shared 仅编译
./gradlew :shared:compileKotlinJvm :shared:compileAndroidMain --console=plain

# Desktop
./gradlew :desktopApp:run --console=plain
```

安装 APK（构建成功后另起一条，不要包进 sh）：

```bash
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk
```

---

## 3. Cursor Shell 怎么等（不用 sleep）

在项目根目录 **直接** 跑 Gradle，按任务设够 `block_until_ms`：

| 任务 | 建议 `block_until_ms` |
|------|----------------------|
| 逻辑单测（§1 默认那一组） | `120000`（2 min） |
| 单个 `NativeCodeEditorTest` 类 | `600000`（10 min） |
| 全量 `:shared:jvmTest` | `900000`（15 min），**非必要不跑** |
| `:androidApp:assembleDebug` | `300000`（5 min） |
| 清缓存后首次全量编译 | `600000`（10 min） |

工具会把 stdout/stderr **边跑边写入 terminal 文件**，直接读即可，不必 `sleep`。

### 3.1 必须后台跑时

1. `block_until_ms: 0` 启动，命令仍带 `--console=plain`
2. 用 `Await` / 输出通知匹配 `BUILD (SUCCESSFUL|FAILED)`
3. **禁止** `sleep 90` 再去看日志

---

## 4. 和「设备验收」分开

| 步骤 | 等什么 | 命令 |
|------|--------|------|
| 编译 | `BUILD SUCCESSFUL` | `./gradlew :androidApp:assembleDebug --console=plain` |
| 安装 | 退出码 0 | `adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk` |
| 输入/闪退验收 | logcat 无 FATAL | 见 [native-editor-input-crash-debug-playbook.md](./native-editor-input-crash-debug-playbook.md) |

**Gradle 步骤永远不需要 sleep。** 只有 adb / 模拟器 boot 等才允许「短间隔轮询 + 上限」，且与 Gradle 无关。

---

## 5. nativeeditor 改动后的检查清单

按改动类型选，不要全套默认跑：

| 改了什么 | 最少要跑 | 真机还要 |
|----------|----------|----------|
| ViewModel / GapBuffer / 选区逻辑 | §1 默认快测 | 相关手势点一下 |
| `NativeCodeEditor` 手柄/拖选/焦点 | 快测 + **单独** `NativeCodeEditorTest` | 拖手柄、边缘滚屏 |
| 键盘输入 / `colX` / layout 钳制 | `NativeCodeEditorTest.lengtheningCurrentLine_*` + adb 验收 | 同 playbook |
| 仅 UI 文案 / Screen 布局 | `compileKotlinJvm` 或 `assembleDebug` | 目视 |

---

## 6. 给其它 AI 的 prompt 片段（可整段粘贴）

```text
在本仓库跑 Gradle 时：
1. 一律 ./gradlew <task> --console=plain，禁止包 sh，禁止 sleep 等构建。
2. 改 nativeeditor 后默认只跑 commonTest 逻辑单测（NativeEditorViewModelTest 等），约 2 分钟内应结束。
3. NativeCodeEditorTest 是 jvmTest 里的 Compose UI 慢测，单类可 10 分钟，禁止与快测混在同一趟无超时限制的命令里。
4. block_until_ms：快测 120000，NativeCodeEditorTest 600000，assembleDebug 300000。
5. 失败加 --stacktrace，禁止只 tail 最后几行。
```

---

## 7. 相关文档

- 输入闪退 + adb 验收：[native-editor-input-crash-debug-playbook.md](./native-editor-input-crash-debug-playbook.md)
- adb 脚本（不包 Gradle）：[`scripts/verify-native-editor-input.sh`](../../scripts/verify-native-editor-input.sh)
