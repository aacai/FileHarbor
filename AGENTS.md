# 项目约定

## Git 历史与分支

- **禁止创建任何 backup / 备份分支**（如 `backup/*`、`*-backup` 等）。历史改写、压缩 commit 时不再保留备份分支，直接改写。
- 压缩、rebase、改写 commit 历史无需事先征求同意，直接执行；本仓库由用户一人维护。
- 远端只保留 `master` 分支，其余分支合并后即可删除。
- `git push --force-with-lease origin master` 由用户自行执行，除非用户明确要求代为执行。

## App 响应式界面规范

适用于 FileHarbor 的页面、对话框、工具栏和重复使用的组件。新增界面和修改到的界面区域遵循本节，现有页面可以逐步迁移。

- **根据可用宽度安排界面。** 页面使用 `ui.util.rememberWindowSizeClass()` 判断布局密度。现有分级为 `COMPACT`（小于 600 dp）、`MEDIUM`（600 至不足 840 dp）和 `EXPANDED`（840 dp 起）。双栏中的单个文件窗格、弹窗、侧栏等组件使用自身的可用宽度（例如 `BoxWithConstraints` 的 `maxWidth`），因为整个窗口宽敞时，单个组件仍可能很窄。布局随窗口缩放、旋转和分屏变化。
- **从主题和共享尺寸令牌取值。** 正文、标题、标签和辅助文字使用 `OinkTheme.textStyles` 中对应的语义样式，保留系统字体缩放和用户设置的编辑器字号。页面边距、组间距、工具栏密度等响应式尺寸集中在共享的样式或 Defaults 中，按尺寸类别选择，并复用 `OinkMetrics` 或现有 App 令牌。避免在页面散写 `fontSize = …sp`、`padding(…dp)` 或各自维护一套通用断点。分隔线、画布几何、触控目标最小值等有独立意义的固定尺寸放在命名常量或相应令牌中。
- **紧凑尺寸优先保证内容和操作可用。** 空间不足时先收紧外边距和组间距，再考虑换行、单栏堆叠或把低频操作放进「更多」。主要操作要看得见、点得到。保留可读字号和足够大的触控目标，避免靠缩小文字和按钮填进一行。紧凑横屏和键盘弹出时也要能滚动到确认、保存等操作，并正确处理系统安全区域和键盘边距。
- **改动后检查窄屏和缩放。** 验证至少一个 320–360 dp 的窄屏和一个较宽窗口，涉及断点时检查断点两侧。用长文件名、长文案和放大的系统字号检查截断、重叠、滚动与点击区域。涉及编辑器、文件管理或对话框时，确认窄屏仍能完成主要流程。

## UI 组件规范（不使用 Material 3）

- **禁止 Material 3（m3）视觉与实现。** 不引入 `androidx.compose.material3`，不使用 M3 的圆角、色调、容器色、elevation、shape scale 等效果，也不保留无用的 M3 遗留 API。主题色板/字体/尺寸一律取 `OinkTheme.textStyles`、`OinkTheme.colors` 与 `OinkMetrics`，与 okui 风格保持一致。
- **优先使用 okui 组件。** 写界面时先从 `okui/oink`（`zhiqiu.applewidgets.kmp.oink.*`，如 `OinkButton`、`OinkText`、`OinkIcon`、`OinkTextField`、`OinkCard`、`OinkDivider`、`OinkProgress`、`OinkDialog`、`OinkMenu`、`OinkTheme` 等）和 `okui/applewidgets-ui`（`zhiqiu.applewidgets.kmp.*`）中查找可用组件并直接使用。
- **`shared/.../ui/m3` 代理层的约束。** 该层是面向存量调用方的简名代理（`Button`、`Text`、`Icon`、`Scaffold`、`TopAppBar`、`OutlinedTextField` 等），内部**只用 Compose 基础组件**（`Box`、`Row`、`Column`、`Canvas`、`BasicText`、`BasicTextField`、`Image`、`Popup`、`Dialog` 等）实现，**不得调用 `OinkXxx(...)` 组件、也不得引入 Material 3**；配色/字体/尺寸仍取 `OinkTheme` 与 `OinkMetrics` 令牌。新代码不要依赖这一层，直接用 okui 组件。
- **缺失组件按性质补建。** 需要新组件时：属于**基础通用组件**（按钮、输入、文本、容器、布局、反馈、主题令牌等）补在 `okui/oink`（或 `okui/applewidgets-ui`）对应包下；属于**业务/领域通用组件**（如某类设置项、专用面板、组合控件）就在 `shared/.../ui/component` 下创建可复用组件。所有组件都遵循 `OinkTheme` 色彩/字体与 `OinkMetrics` 尺寸令牌。
- **文件类型图标统一取 `ui/util/FileTypeIcons.kt`。** 任何「按文件类型取矢量图标」的场景（文件列表、操作菜单、搜索结果、搜索范围、目录选择器、导航等）一律调用 `FileTypeIcons.iconFor(file)` 或 `iconFor(name, mimeType, isDirectory)`，禁止在页面里手写 `if (isDirectory) Folder else Description` 之类的类型映射；新类型按「先特化后泛化」在 `RULES` 中追加规则。注意与应用图标/缩略图（`AppIconRepository` 的 `ImageBitmap`，由 `FileThumbnail` 优先展示、失败回退到本映射）是两条正交链路。

## App 弹窗（Dialog）管理规范

适用于 `shared` 模块内所有模态弹窗、抽屉、菜单浮层与全局反馈。新增或修改弹窗时遵循本节，存量按第七节顺序逐步收敛。典型业务弹窗参考 `shared/src/commonMain/kotlin/zhiqiu/app/fileharbor/ui/component/AppDialogs.kt`，底座参考同目录 `DialogBuilders.kt`。

### 一、设计基点（Compose 哲学 + 业界通行做法）

- **声明式：弹窗是状态，不是动作。** 不调 `showDialog()` 命令，而是由「当前 UI 状态」推导出「屏幕上是否存在弹窗、是哪一种、携带什么参数」。状态回到 `None` / `null` 即消失。
- **单向数据流（UDF）。** 事件上行（用户操作 → 回调 / Intent），状态下行（状态拥有者重组出弹窗）。弹窗 Composable 是纯展示 + 回调出口，不直接读写存储、不发起网络/IO、不直接改 ViewModel 内部状态。
- **状态提升与单一可信源。** 「是否显示」与「弹窗参数」必须收敛为**一个**不可变值（`sealed interface` / `data class`），禁止多个 `showXxx: Boolean` 与散落的 `xxxTarget` 并行表达同一个弹窗。
- **组合优于继承、插槽优于参数爆炸。** 弹窗由「纸面底座 + 标题插槽 + 内容插槽 + 按钮插槽」组合而成；业务差异放内容插槽，不靠不断增加布尔参数或继承基类。
- **一切皆状态，不靠一次性事件流驱动弹窗。** 遵循 Google 官方「ViewModel events should always result in a UI state update」：后台回调触发的「需要弹窗」也立即归约为 UI state（如 `pendingDialog: XxxDialog?`），由 UI 渲染并在消费后回调 `dismiss()` 清除；**禁止用 `Channel<Effect>` / `SharedFlow` 向 UI 发送弹窗或提示事件**——producer 寿命长于 consumer 时无法保证投递，配置变更会丢事件或重复消费，且难以测试。
- **业界做法落点：** 页面级「sealed dialog state + `when` 分发」为主、ViewModel 暴露不可变 dialog state、`App` 根级 `AppDialogHost` 仅承载跨页面弹窗。**不引入全局命令式 `DialogManager.show(...)`，也不引入 Slack Circuit 式集中 `OverlayHost` / overlay 栈**——后者需配套替换导航架构，而本项目痛点是重复代码与状态不一致，用状态驱动 + 小范围宿主即可低成本解决；仅当出现「多弹窗栈、弹窗带返回值给上一层、深链接直达弹窗」等强组合需求时再评估。

### 二、分类与选型

先定「归属」，再定「形态」，按表选型。

**按归属（决定状态放在哪一层）**

| 归属 | 典型场景 | 状态位置 |
|---|---|---|
| 应用级 | 崩溃报告、全局更新提示、存储权限申请等跨页面、生命周期长于单个 screen | `App.kt` 根级宿主（`AppDialogHost`，待补建） |
| 页面 / 面板级 | 文件操作、压缩/解压、签名、编辑器交互等 | 页面局部 `remember` / `ViewModel` / `FileActionDispatcher` |
| 组件内部级 | 仅服务于某个可复用组件、不涉及业务决策 | 组件内部 `remember`，不向调用方暴露 |

**按形态（决定用哪个底座）**

| 类别 | 语义 | 首选实现 | 禁止 |
|---|---|---|---|
| 确认 / 决策 | 二选一或「取消 / 确认 / 危险确认」 | `ConfirmDialog`（`ui/component/AppDialogs.kt:316`）、`MessageDialog`（`DialogBuilders.kt:669`） | 页面内手写 `AppDialog` 重做「标题+消息+取消/确认」 |
| 输入 / 表单 | 单字段 | `InputDialog`（`DialogBuilders.kt:389`，含 `validate` 与错误态） | 重复实现校验与错误态 |
| 输入 / 表单 | 多字段 / 领域专用 | `AppDialog` + `DialogInputField` 等字段组件，落位 `screen/<feature>/components/` | 把大表单继续堆进 `AppDialogs.kt` |
| 选择 | 单选列表 | 直接用 `AppDialogLayout` 填 `OinkRadioLabel` 列表（如 `SettingsScreen.kt` 的 `RadioOptionList` 页面内私有 helper） | 复制 `ui.m3.AlertDialog` + 选项行模板 |
| 选择 | 目录选择 / 动作网格 | `DirectoryPickerDialog`（`DialogBuilders.kt:703`）、`ActionMenuDialog` / `ActionGridDialog`（`ActionMenuDialog.kt:51`、`AppDialogs.kt:258`） | 自造选择器与网格 |
| 进度 / 任务 | 不可中断或可取消的异步任务 | `LoadingDialog` / `ProgressLoadingDialog`（`DialogBuilders.kt:610,630`）、`ArchiveTaskDialog` | 任务态与弹窗态分离导致进度不同步 |
| 详情 / 展示 | 只读信息、结果、播放 | `AppDialog` + 只读内容，如 `FileDetailDialog`、`ApkInfoDialog` | 在展示弹窗里直接执行业务操作 |
| 非模态反馈 | 轻提示、锚定菜单、抽屉 | `OinkToastHost`（`App.kt:118`）、`OinkMenu` / `OinkPopover` / `OinkSheet` / `OinkDrawer`（`okui/oink/.../overlay/`） | 用模态 `AppDialog` 冒充 Toast 或菜单 |

### 三、职责划分（三层，单向依赖）

1. **底座层 `ui/component/DialogBuilders.kt`：** `AnimatedDialog`、`AppDialogLayout`（通用弹窗布局骨架）、`AppDialog`（固定「标题+内容+按钮行」的常用入口）、`AppDialogSurface`、`OinkDialogPaper`、`DialogTitle`、`Dialog*Field`、`Dialog*Button`。只管遮罩（`LiquidGlassScrim`）、进出场动画、返回键/点遮罩关闭策略（`dismissible`）、响应式宽度与内边距（`ResponsiveLayout.dialogWidthFraction` / `dialogPadding`）、`imePadding()` 与标题/内容/按钮插槽。**不含业务文案、业务判断、IO。**
2. **通用成品层 `DialogBuilders.kt` + `AppDialogs.kt`（通用部分）+ `ActionMenuDialog.kt`：** `ConfirmDialog`、`InputDialog`、`MessageDialog`、`LoadingDialog`、`ProgressLoadingDialog`、`DirectoryPickerDialog`、`ActionMenuDialog` / `ActionGridDialog`。与具体业务无关，仅参数化文案、初值与回调，全 App 复用。注意**不预置「单选列表」「表单」这类半成品成品组件**，由各页面基于 `AppDialogLayout` 填 composable（重复部分抽页面内私有 helper 即可）。
3. **业务弹窗层 `AppDialogs.kt`（领域部分）+ `screen/<feature>/*Dialogs.kt` / `components/*Dialog.kt`：** 把领域模型渲染成表单/详情，通过 `onConfirm(T)` / `onSelect(T)` / `onDismiss()` 上抛用户意图；业务副作用由状态拥有者（页面 / ViewModel / Dispatcher）执行。

**通用布局骨架 `AppDialogLayout`（新增弹窗的推荐入口）：** 统一遮罩、动画、纸面、响应式宽度/内边距、键盘边距，只暴露 `header` / `content` / `actions` 三个 composable 插槽；调用方只需「填内容」，不重复写布局代码：

```kotlin
AppDialogLayout(
    onDismiss = onDismiss,
    header = { DialogTitle(title) },
    actions = { DialogActions { DialogTextButton(label = cancel, onClick = onDismiss) } },
    scrollContent = true,
) {
    // 只填本弹窗独有的 composable 内容，并可复用 Dialog*Field / Dialog*Button / Oink* 组件
}
```

`AppDialog` 是它的常用简化封装（给固定标题行 + `contextLine` + 按钮行），二者同源；`SettingsScreen.kt` 的 6 个单选弹窗示范了直接基于 `AppDialogLayout` 填 `header` / `actions` / `content` 插槽（列表与取消按钮抽成页面私有 `RadioOptionList` / `CancelDialogActions`）。任何新弹窗若三段插槽装不下（如自定义头部图标+关闭按钮），直接用 `AppDialogLayout` 或复用 `AppDialogSurface`，**禁止另起 `Popup` / `LiquidGlassScrim` / `OinkDialogPaper`**。

**文件落位约束：** `AppDialogs.kt`（约 2591 行，聚集了压缩、APK、签名、详情等大量业务弹窗）按域逐步拆分到 `screen/<feature>/components/`，**只减不增**；新业务弹窗不要再写进该文件。`OinkDialog` 是 okui 组件库 API，`AppDialog` / `AppDialogLayout` 是 App 侧唯一模态入口，二者纸面视觉同源（`OinkDialogPaper` 对齐 `OinkDialog`），**不得再出现第三套手写纸面**（`Popup` + `LiquidGlassScrim` + `OinkShape` 的组合只允许出现在 `DialogBuilders.kt`）。

### 四、状态管理方式

统一原则：**一个弹窗 = 一个不可变状态值；关闭 = 该值回到 `None` / `null`。**

| 场景 | 做法 | 范例 / 现状 |
|---|---|---|
| 页面内单个弹窗 | `var dialog by remember { mutableStateOf<XxxDialog?>(null) }`，携带参数；触发即赋值，关闭即置 `null` | `FtpServerScreen.kt:159 MountDialogState` |
| 页面内互斥的一组操作 | `sealed interface FileDialog { None; data class Delete(...); ... }` + 单个 `var fileDialog` + `when` 分发 + 回调统一置 `None` | `FileActionDispatcher.kt:104-125` |
| ViewModel 持有的弹窗（依赖业务状态、需与加载态协调） | ViewModel 暴露 `StateFlow<XxxDialogState>`；UI `collectAsState()` 后渲染；关闭由 UI 回调调 ViewModel 的 `dismiss()` 清状态 | `FileManagerViewModel.kt:148 ApkUiState`、`FileListDialogs.kt:74-144` |
| 后台回调触发弹窗（如接口失败、异步任务结束） | ViewModel 把触发**立即归约为 UiState 字段**（如 `pendingDialog: XxxDialogState?`），UI 渲染后回调 `dismiss()` 置 `null`；**禁止 `Channel<Effect>` / `SharedFlow`** | `LanViewModel.kt:117 Channel<LanEffect>` 为存量反模式，按第七节迁移 |
| 应用级全局弹窗 | `App.kt` 根级 `AppDialogHost` 持有 `StateFlow<AppDialogState>`（sealed interface），经 CompositionLocal / 控制器提供；仅放跨页面弹窗，控制在个位数 | `App.kt:122 CrashReportDialog`（待收敛为宿主） |

**状态驱动的标准写法（ViewModel → UI）：**

```kotlin
// ViewModel：弹窗是 UiState 的一部分，不是发出的事件
data class XxxUiState(val pendingDialog: XxxDialog? = null)
sealed interface XxxDialog {
    data class ConfirmDelete(val name: String) : XxxDialog
    data object PinInput : XxxDialog
}
fun onDeleteClicked(name: String) { uiState = uiState.copy(pendingDialog = XxxDialog.ConfirmDelete(name)) }
fun dismissDialog() { uiState = uiState.copy(pendingDialog = null) }

// UI：只渲染状态，结果经回调上抛并清除状态
when (val dialog = uiState.pendingDialog) {
    null -> Unit
    is XxxDialog.ConfirmDelete -> ConfirmDialog(..., onConfirm = { viewModel.delete(dialog.name); viewModel.dismissDialog() }, onDismiss = viewModel::dismissDialog)
    is XxxDialog.PinInput -> PinInputDialog(..., onDismiss = viewModel::dismissDialog)
}
```

补充约束：

- **默认同一作用域同时最多一个模态弹窗**；互斥由状态机天然保证。确需「确认后再确认」时建模为状态机里的下一步状态，不叠加两层 `Dialog`。
- **输入态归属弹窗自身**：表单初值由状态参数传入，弹窗内 `remember(initialValue)`；同一弹窗切换目标时以目标 id 作 `key` 重置，避免上次输入残留。
- **生命周期与资源**：弹窗销毁时释放其专用资源（播放器、轮询、监听器），用 `DisposableEffect`；不得在 `onDismiss` 之外留下悬挂协程。
- **`dismissible = false` 仅用于不可中断任务**，且必须提供明确取消/完成出口；普通确认、输入、详情一律允许点遮罩与返回键关闭。

### 五、复用与组合原则

- 参数顺序与 okui 对齐：必需功能/回调优先 → `Modifier` → 布尔/视觉参数（取 `XxxDefaults`）→ `content` 最后。调用方需要覆盖样式时用可空参数，null 表示走主题令牌。
- **一律走共享令牌**：宽度与边距用 `ResponsiveLayout.dialogWidthFraction` / `dialogPadding`；标题用 `DialogTitle`，按钮用 `DialogTextButton` / `DialogOutlinedButton` / `DialogPrimaryButton`，字段用 `Dialog*Field`；字体、颜色、圆角、间距取 `OinkTheme.textStyles` / `OinkTheme.colors` / `OinkMetrics`。禁止在弹窗内散写 `fontSize`、`padding(...dp)`、`560.dp`、`RoundedCornerShape(16.dp)`，或反复复制 `OinkTheme.textStyles.body.copy(color = LocalContentColor.current)` 这类标题/按钮模板。
- **文案一律 `stringResource`**，不在 Composable 中硬编码 UI 字符串；`OinkDialog` 库默认 `"Confirm"` / `"Cancel"` 不得直接暴露给 App 用户。
- **组合而非复制**：把「标题 + 摘要 + 关闭按钮」「重复选项行」「表单字段 + 错误提示」等抽成私有 `@Composable` 或 `ui/component` 下的业务通用组件，供多个弹窗共用。
- **可访问性与尺寸**：主操作始终可见可点；内容区可滚动（`scrollContent = true` 或 `Column(verticalScroll(...))`），键盘弹出与系统导航栏安全区用 `imePadding()` / `navigationBarsPadding()`（必要时 `safeNavigationBarsPadding()`、`statusBarPadding()`），紧凑横屏下也能滚到确认/保存按钮。危险操作用 `isDestructive = true` 表达，不靠自定义红色文本。
- **可测试性**：关键操作项提供 `testTag`（如 `ActionItem.testTag`），并保留窄屏按钮可达性测试（参考 `TextEditorScreenTest.kt:174`）。

### 六、避免重复与难以维护的硬约束（Code Review 检查项）

1. **先查表再新建**：`ConfirmDialog` / `MessageDialog` / `InputDialog` / `DirectoryPickerDialog` / `ActionMenuDialog` / `LoadingDialog` / `ProgressLoadingDialog` 已覆盖的语义，禁止在页面里手写 `AppDialog` 实现第二份。
2. **禁止新增 `ui.m3.AlertDialog` 与直接 `androidx.compose.ui.window.Dialog` / `Popup` 调用**：`ui/m3/AlertDialog` 仅存量兼容（约 10 个文件、20 处调用），新代码一律 `AppDialog` 体系；直接 `Popup` 只允许在 `DialogBuilders.kt` 底座内。
3. **禁止并行布尔状态**：一个弹窗不允许出现 `showXxx: Boolean` + `xxxTarget: T?` 两个变量；互斥弹窗组必须用 `sealed interface` 单变量。
4. **禁止 `Channel<Effect>` / `SharedFlow` 驱动弹窗或提示**：ViewModel 的一次性触发必须归约为 UiState 字段，消费后回调清除；不得新增此类事件通道（存量 `LanViewModel.kt:117` 按第七节迁移）。
5. **禁止弹窗内做业务副作用**：不写文件、不调 Repository、不启动业务协程；统一经回调上抛给状态拥有者。
6. **控制体量**：单个弹窗 Composable 超过约 120 行时按「标题区 / 内容区 / 操作区」拆私有函数；单个弹窗文件超过约 400 行时按 feature 拆分；`AppDialogs.kt` 只减不增。
7. **关闭语义一致**：`onDismiss` = 取消/关闭，`onConfirm` / `onSelect` = 提交；所有入口（按钮、遮罩、返回键）最终收敛到同一个状态清理函数，避免「关不掉」或「关了但状态还在」。
8. **禁止硬编码样式与文案**：见第五节；Review 时以 `OinkTheme` / `OinkMetrics` / `ResponsiveLayout` / `stringResource` 为准。
9. **改动后按响应式规范自检**：至少 320–360 dp 窄屏与一个较宽窗口，含长文件名、长文案、放大字号、键盘弹出与紧凑横屏。

### 七、存量收敛顺序（按收益排序）

1. **P0**：新代码与本次改动区域严格执行上述约束；禁止继续扩大 `ui.m3.AlertDialog`、页面内手写确认框，以及新增 `Channel<Effect>` / `SharedFlow` 驱动的弹窗触发。
2. **P1（已完成）**：已建 `AppDialogLayout` 通用骨架，`SettingsScreen.kt` 九个弹窗已收敛为 `SettingsDialog` sealed 状态机 + 直接填 `AppDialogLayout` 插槽（单选抽页面私有 `RadioOptionList` / `CancelDialogActions`）+ `ConfirmDialog` / `InputDialog`。待办：把 `TextEditorScreen.kt:410`、`SoViewerScreen.kt:120`、`ArscViewerScreen.kt:81`、`ArscXmlEditorScreen.kt:286`、`ConversationList.kt:50` 等手写确认框收敛到 `ConfirmDialog` / `UnsavedChangesDialog`。
3. **P2**：把 sealed-class 弹窗状态机推广到其余多弹窗页面（如 `FtpServerScreen`）；将 `LanViewModel.kt:117 Channel<LanEffect>` 与 `LanScreen.kt:153-176` 的弹窗触发迁移为 UiState 字段 + `dismiss()` 清除；`AppDialogs.kt` 按域拆分。
4. **P3**：`App.kt` 引入根级 `AppDialogHost` 收敛应用级弹窗（与 `OinkToastHost` 并列），逐步下线 `ui/m3` 的 `AlertDialog` / `ModalBottomSheet` 代理。
