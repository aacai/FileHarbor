# Agent / Cursor：Gradle 实时输出，不要 sleep、不要写 sh

> 给其它 AI / 自己用：在本仓库跑 `./gradlew` 时，**禁止**用 `sleep` 空等、**禁止**为跑 Gradle 再写一层 `.sh`。  
> 要让日志一行行出来，用对命令参数 + Shell 工具的等待方式即可。

---

## 1. 错误做法（其它 AI 常卡很久的原因）

| 做法 | 为什么烂 |
|------|----------|
| `sleep 60` / `sleep 120` 等 Gradle | 构建 10 秒结束也要干等；构建 3 分钟又不够，还看不到进度 |
| 先写 `build.sh` 再执行 | 多一层文件、难复用、输出再被脚本缓冲 |
| `./gradlew … \| tail -20` | 管道可能缓冲；你只能看到结尾，中间失败原因被吃掉 |
| `./gradlew … > /tmp/x.log` 然后轮询 `sleep` 读文件 | 典型「假后台 + sleep」；不如直接阻塞到结束或用工具的输出通知 |
| `block_until_ms: 5000` 跑 `assembleDebug` | 5 秒必超时，任务被丢进后台，Agent 又去 sleep 轮询 |

**原则：Gradle 自己会往 stdout 打日志；你要做的是「别挡输出、别用 sleep 代替等待」。**

---

## 2. 推荐命令（实时、一行一行）

在项目根目录直接跑（**不要**包一层脚本）：

```bash
# 关闭富文本进度条，改成纯文本行输出（CI / Agent 最友好）
./gradlew :androidApp:assembleDebug --console=plain --no-daemon

# 只要看失败原因时可以加
./gradlew :shared:jvmTest --console=plain --stacktrace

# 指定测试类（示例）
./gradlew :shared:jvmTest --console=plain \
  --tests "zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeCodeEditorTest"
```

常用参数说明：

| 参数 | 作用 |
|------|------|
| `--console=plain` | **关键**：不用花活进度条，日志按行刷，Agent/终端都能实时看到 |
| `--no-daemon` | 可选；Agent 短任务有时更干净，少「daemon 还在」的错觉（日常本机可去掉加快） |
| `--stacktrace` / `--info` | 失败时加；不要默认 `--debug`（太吵） |
| 不要乱加 `\| tee` / `\| tail` | 除非你明确要落盘；实时看构建过程时直接跑裸命令 |

本机日常想快一点可以去掉 `--no-daemon`：

```bash
./gradlew :androidApp:assembleDebug --console=plain
```

---

## 3. 在 Cursor Agent 里怎么等（不用 sleep）

用 **Shell 工具直接跑 `./gradlew … --console=plain`**，按任务设够 `block_until_ms`：

| 任务量级 | 建议 `block_until_ms` |
|----------|----------------------|
| `compileKotlinJvm` / 单测小模块 | `120000`（2 min） |
| `:androidApp:assembleDebug` | `180000`～`300000`（3～5 min） |
| 全量 / 清缓存后首次 | `600000`（10 min） |

工具会把 stdout/stderr **边跑边写进 terminal 文件**，不必 `sleep`。

### 3.1 仍想「后台跑、完成后通知」时

不要：

```bash
./gradlew assembleDebug &
sleep 90
```

应：

1. Shell：`block_until_ms: 0` 启动命令（立即转后台）
2. 同一命令加 `--console=plain`
3. 用工具的 **输出匹配通知**（`notify_on_output`）或结束时的 completion 通知，匹配例如：
   - `BUILD SUCCESSFUL`
   - `BUILD FAILED`
4. 真正被下一步卡住时，再用 `AwaitShell` **按正则等输出**，而不是 `sleep 60`

示例（概念上，由 Agent 调工具，不是手写 sh）：

```text
command: ./gradlew :androidApp:assembleDebug --console=plain
block_until_ms: 0
notify_on_output.pattern: BUILD (SUCCESSFUL|FAILED)
notify_on_output.reason: Gradle 结束
```

需要卡在结果上时：

```text
AwaitShell
pattern: BUILD (SUCCESSFUL|FAILED)
block_until_ms: 300000
```

---

## 4. 和「设备自动输入」怎么分开

| 步骤 | 等什么 | 怎么等 |
|------|--------|--------|
| Gradle 构建 | `BUILD SUCCESSFUL` / 进程退出码 | `--console=plain` + 足够的 `block_until_ms` 或 Await 匹配 `BUILD` |
| adb install | `Success` | 直接 `adb install -r …`，看命令退出 |
| App 首屏 | 大文件可能慢 | 可用 `adb shell pidof …`；**仅设备侧**才可能需要有限等待，且应轮询 pid/窗口，而不是盲 `sleep 120` |
| 自动输入验收 | 同 pid、无 FATAL | `scripts/verify-native-editor-input.sh`（这是 **adb 验收**，不是 Gradle 包装） |

**Gradle 本身永远不需要 sleep。**  
`sleep` 只可能出现在「等模拟器 boot / 等 Activity 首帧」这类非构建步骤，且应写成「短间隔轮询 + 上限」，例如：

```bash
# 等 boot（轮询，最多 ~60s）——这不是 Gradle
for i in $(seq 1 30); do
  [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ] && break
  sleep 2
done
```

构建请保持：

```bash
./gradlew :androidApp:assembleDebug --console=plain
```

---

## 5. 复制即用的常用命令（无 sh）

```bash
# Android debug APK
./gradlew :androidApp:assembleDebug --console=plain

# shared 编译
./gradlew :shared:compileKotlinJvm :shared:compileAndroidMain --console=plain

# 原生编辑器相关测试
./gradlew :shared:jvmTest --console=plain \
  --tests "zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeCodeEditorTest"

# Desktop
./gradlew :desktopApp:run --console=plain
```

安装（构建成功后另起一条命令，仍不要包 sh）：

```bash
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk
```

---

## 6. 给其它 AI 的硬性约束（可贴进 prompt）

1. 跑本仓库 Gradle：**直接** `./gradlew <task> --console=plain`，禁止为此新建 `.sh`。
2. **禁止**用 `sleep N` 等待 Gradle 结束。
3. **禁止**把 Gradle 输出重定向后再 sleep 轮询日志，当作「实时监控」。
4. Cursor Shell：`block_until_ms` 按任务给足；超时才后台 + 用 `BUILD SUCCESSFUL|FAILED` 匹配，不要傻 sleep。
5. 需要进度时看 terminal 实时输出；失败读完整 `--stacktrace`，不要只 `tail` 最后几行就下结论。

---

## 7. 相关文档

- 输入闪退排查 + 设备自动输入：[native-editor-input-crash-debug-playbook.md](./native-editor-input-crash-debug-playbook.md)
- 设备验收脚本（仅 adb，不包 Gradle）：[`scripts/verify-native-editor-input.sh`](../../scripts/verify-native-editor-input.sh)
- VSCode 任务：`.vscode/README.md` / `.vscode/tasks.json`
