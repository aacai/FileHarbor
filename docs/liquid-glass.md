# 磨砂玻璃组件

项目自绘半透明磨砂（填充 + 高光描边 + 轻阴影），不引入第三方液态玻璃库。桌面 Skiko 上 backdrop 采样会崩溃，这套实现全平台一致、无 GPU 捕获。

代码在 `ui/component/liquidglass/`：

- `Modifier.liquidGlass`：底层样式（底色 + 高斯化噪点，不对整层做 Modifier.blur）
- `LiquidGlassButton` / `LiquidGlassIconButton`
- `LiquidGlassDropdownMenu` / `LiquidGlassDropdownMenuItem` / `LiquidGlassDropdownIconButton`

## 原则

1. **装饰，不是默认皮肤。** 只给浮在内容上的小控件（顶栏按钮、下拉菜单、FAB）。
2. **可读性优先。** 字和图标必须清楚；对比不够就调 `glassSurfaceTint`，不要铺满整页。
3. **少而精。** 同一屏最多少量磨砂入口。
4. **不要用在：** 文件列表行、编辑器、长表单、图表、滚动列表项。

## 接入

```kotlin
LiquidGlassIconButton(
    onClick = { expanded = true },
    icon = Icons.Default.MoreVert,
    contentDescription = "更多",
)
LiquidGlassDropdownMenu(expanded, onDismissRequest = { expanded = false }) {
    LiquidGlassDropdownMenuItem(text = { Text("复制路径") }, onClick = { })
}
```

表格/表单里的 `ExposedDropdownMenuBox` 继续用 Material3。

下拉菜单不要用 Material3 `DropdownMenu`（会 Surface + 内部 Column 叠两层），也不要把带 `shadowElevation` 的 `liquidGlass` 套上去。自绘 `Popup` + `liquidGlassMenu`（圆角路径里一次画底，不要阴影层）。

桌面无法对菜单背后的列表做真正的 backdrop 高斯模糊（采样会崩）。菜单是一层半透明圆角面板，不是 iOS 那种糊背景。
