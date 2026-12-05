# UI 响应式原则

本项目的“小屏 / 大屏”判断统一使用 `WindowSizeClass`，**不要用平台类型（Android / Desktop / iOS）或设备名称代替窗口宽度判断**。

同一个 App 在桌面窗口可以被拖窄，在 Android 平板或折叠屏上也可以很宽；布局只应该关心“当前可用窗口有多宽”。

## 1. 唯一尺寸来源

统一使用项目内工具：

```kotlin
zhiqiu.app.fileobservers.ui.util.rememberWindowSizeClass()
```

它基于 `LocalWindowInfo.current.containerSize` 和 `LocalDensity` 换算成 dp，不依赖 `material3-adaptive`。

断点定义：

| 类别 | 宽度 | 典型场景 |
| --- | --- | --- |
| `COMPACT` | `< 600.dp` | 手机竖屏、窄桌面窗口 |
| `MEDIUM` | `600.dp - 840.dp` | 手机横屏、小平板、分屏 |
| `EXPANDED` | `>= 840.dp` | 平板横屏、桌面宽窗口 |

不要在业务代码里另写 `if (width >= 640.dp)` 之类的魔法数字。需要新断点时先改 `WindowSizeClass.kt` 并更新本文档。

## 2. 计算一次，向下传递

在页面或面板顶层计算一次：

```kotlin
@Composable
fun SomeScreen() {
    val windowSizeClass = rememberWindowSizeClass()
    val compact = windowSizeClass == WindowSizeClass.COMPACT
    val wide = windowSizeClass == WindowSizeClass.EXPANDED

    Child(compact = compact, wide = wide)
}
```

不要在每个 `FileItem`、每个列表行、每个文字组件里重复调用 `rememberWindowSizeClass()`。列表行应接收 `compact` / `isWideLayout` 之类的布尔值。

当前 `FilePanel` 已经按这个原则处理：

- 顶层计算 `windowSizeClass`
- `isWideLayout = windowSizeClass != WindowSizeClass.COMPACT`
- 把 `compact = windowSizeClass == WindowSizeClass.COMPACT` 传给 `FileItem`
- 把 `compact` 传给 `PathBreadcrumb`

## 3. 这些变化必须跟 `WindowSizeClass` 走

| 场景 | COMPACT | MEDIUM / EXPANDED |
| --- | --- | --- |
| 文件 item 文件名 | 13.sp | 15.sp |
| 文件 item 元信息（大小/日期） | 10.sp | 11.sp |
| 面包屑文字 | 11.sp | 13.sp |
| 面包屑箭头图标 | 14.dp | 16.dp |
| 双栏文件面板 | 通常单栏 / 切换 | 可双栏并排 |
| 选择区域 gutter | 隐藏 | 显示 |
| 顶部操作按钮 | 精简，必要时进 overflow | 可展开显示 |
| 卡片/列表间距 | 收紧 | 正常 |

字号缩放只解决“可读性密度”，不要通过全局 `fontScale` 改主题字号；具体组件按 `compact` 覆盖即可。

## 4. 禁止事项

- 不要用 `isAndroid()` / `isDesktop()` 判断是否小屏。
- 不要用屏幕物理尺寸、设备型号、横竖屏直接替代宽度判断；横屏手机可能仍然很窄。
- 不要写死 `600` / `840` 之外的断点；先改 `WindowSizeClass.kt`。
- 不要在 `LazyColumn` 的每个 item 中读取窗口信息。
- 不要用 `WindowSizeClass` 决定颜色/主题；深色模式由主题系统负责，`BasicText` 必须显式使用 `LocalContentColor.current` 或主题色。
- 不要因为窗口宽就省略系统 insets；合适的位置仍要使用 `imePadding`、`navigationBarsPadding`、`statusBarsPadding`、`safeDrawingPadding` 等。

## 5. 验收清单

新增或修改响应式 UI 时，至少检查：

- 手机竖屏（`< 600.dp`）：文件 item、面包屑字号是否为 compact 值，是否没有溢出。
- 手机横屏 / 小平板（`600 - 840.dp`）：布局是否仍可操作。
- 桌面窗口拖窄到 `< 600.dp`：行为应与手机竖屏一致。
- 桌面宽窗口（`>= 840.dp`）：双栏/展开态是否生效。
- 深色模式：所有文字是否跟随主题内容色，不能出现黑字。
- 带键盘/底部导航栏时：输入框和底部操作栏是否处理了 insets。

## 6. 相关实现

- `shared/src/commonMain/kotlin/zhiqiu/app/fileobservers/ui/util/WindowSizeClass.kt`
- `shared/src/commonMain/kotlin/zhiqiu/app/fileobservers/ui/screen/filelist/components/FilePanel.kt`
- `shared/src/commonMain/kotlin/zhiqiu/app/fileobservers/ui/screen/filelist/components/FileItem.kt`
- `shared/src/commonMain/kotlin/zhiqiu/app/fileobservers/ui/screen/filelist/components/PathBreadcrumb.kt`
