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
