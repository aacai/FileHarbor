# Desktop Panel Design for FileObservers

## 整体布局 (ASCII Art)

```
┌──────────────────────────────────────────────────────────────────────────────┐
│  Menu Bar:  File │ Edit │ View │ Tools │ Navigate │ Help                     │
├──────────────────────────────────────────────────────────────────────────────┤
│  Toolbar:  [←] [→] [↑] [Refresh] │ [New Folder] [Copy] [Move] [Delete]      │
│            [Rename] [Properties] │ [Select All] [Invert Selection]           │
├──────────────────────────────────────────────────────────────────────────────┤
│  ┌─ Drive Sidebar ──┬─ Address Bar (Left Panel) ────────────────────────────┐│
│  │ 📁 / (root)      │ [/] > [home] > [user] > [Documents] > [Projects]      ││
│  │  ├─ 📁 /home      │                                                       ││
│  │  │  ├─ 📁 user    ├─ Address Bar (Right Panel) ──────────────────────────┤│
│  │  │  │  ├─ 📁 Docs │ [/] > [home] > [user] > [Downloads]                  ││
│  │  │  │  ├─ 📁 DLs  │                                                       ││
│  │  ├─ 📁 /mnt       │                                                       ││
│  │  ├─ 📁 /tmp       │                                                       ││
│  │                   │                                                       ││
│  │ Quick Access      │                                                       ││
│  │  ⭐ Work Dir      │                                                       ││
│  │  ⭐ Downloads     │                                                       ││
│  │  ⭐ Desktop       │                                                       ││
│  └───────────────────┴───────────────────────────────────────────────────────┘│
├──────────────────────────────────────────────────────────────────────────────┤
│  ┌─ Left Panel (tab: Projects) ──┬─ Right Panel (tab: Downloads) ───────────┐│
│  │                               │                                           ││
│  │  Name          Size    Date   │  Name          Size    Date               ││
│  │  ─────────────────────────    │  ─────────────────────────                ││
│  │  📁 ..              <UP>      │  📁 ..              <UP>                  ││
│  │  📁 android-app/    4.2 GB    │  📄 file.pdf       2.3 MB   06/24         ││
│  │  📁 backend/        1.8 GB    │  📄 image.png      1.1 MB   06/23         ││
│  │  📄 README.md       12 KB     │  📁 temp/          856 MB   06/22         ││
│  │  📄 build.gradle    8 KB      │  📄 archive.zip    45 MB    06/21         ││
│  │  📄 settings.gradle 2 KB      │  📄 notes.txt      3 KB     06/20         ││
│  │  ...                          │  ...                                       ││
│  │                               │                                           ││
│  │  5 files, 3 folders           │  4 files, 1 folder                        ││
│  │  [Tab1] [Tab2] [+]            │  [Tab1] [+]                               ││
│  └───────────────────────────────┴───────────────────────────────────────────┘│
├──────────────────────────────────────────────────────────────────────────────┤
│  Status Bar:  8 files selected (5.2 MB) │ Free: 128 GB / 256 GB │ F3 View   │
│                F4 Edit  F5 Copy  F6 Move  F7 MkDir  F8 Delete  Alt+F4 Exit   │
└──────────────────────────────────────────────────────────────────────────────┘
```

---

## 1. Menu Bar（菜单栏）

### 1.1 File（文件）
| 菜单项 | 快捷键 | 功能 |
|--------|--------|------|
| New Folder | `F7` / `Ctrl+Shift+N` | 在当前活跃面板创建新文件夹 |
| New File | `Ctrl+N` | 创建新空文件 |
| Open | `Enter` / `F3` | 打开选中文件/进入文件夹 |
| Open With... | `Ctrl+O` | 选择程序打开文件 |
| Edit | `F4` | 用内置编辑器打开文本文件 |
| Copy | `F5` | 复制选中文件到另一面板 |
| Move | `F6` | 移动选中文件到另一面板 |
| Delete | `F8` / `Del` | 删除选中文件（弹出确认框） |
| Rename | `F2` / `Ctrl+R` | 重命名选中文件 |
| Properties | `Alt+Enter` | 查看文件/文件夹属性 |
| Exit | `Alt+F4` / `Ctrl+Q` | 退出应用 |

### 1.2 Edit（编辑）
| 菜单项 | 快捷键 | 功能 |
|--------|--------|------|
| Select All | `Ctrl+A` | 全选当前面板文件 |
| Deselect All | `Ctrl+D` | 取消全选 |
| Invert Selection | `Ctrl+I` / `*` | 反选 |
| Select by Pattern | `+` (NumPad) | 按通配符选择文件 |
| Deselect by Pattern | `-` (NumPad) | 按通配符取消选择 |

### 1.3 View（视图）
| 菜单项 | 快捷键 | 功能 |
|--------|--------|------|
| Brief | `Ctrl+F1` | 简洁列表视图（仅文件名，多列） |
| Detailed | `Ctrl+F2` | 详细列表视图（当前默认） |
| Thumbnails | `Ctrl+F3` | 缩略图视图（图片/视频预览） |
| Show Hidden Files | `Ctrl+H` | 切换显示/隐藏 . 开头文件 |
| Sort by Name | `Ctrl+F5` | 按名称排序 |
| Sort by Extension | `Ctrl+F6` | 按扩展名排序 |
| Sort by Size | `Ctrl+F7` | 按大小排序 |
| Sort by Date | `Ctrl+F8` | 按修改时间排序 |
| Refresh | `F5` / `Ctrl+R` | 刷新当前面板 |

### 1.4 Tools（工具）
| 菜单项 | 快捷键 | 功能 |
|--------|--------|------|
| Compress... | `Alt+F5` | 压缩选中文件 |
| Extract... | `Alt+F6` | 解压压缩包 |
| APK Info | `Ctrl+I` | 查看 APK 信息 |
| DEX Viewer | — | 打开 DEX 查看器 |
| Translate | — | 打开翻译面板 |
| Settings | `Ctrl+,` | 打开设置 |

### 1.5 Navigate（导航）
| 菜单项 | 快捷键 | 功能 |
|--------|--------|------|
| Parent Directory | `Backspace` / `Ctrl+Up` | 返回上级目录 |
| Root Directory | `Ctrl+\` | 跳转到根目录 |
| Home Directory | `Ctrl+~` | 跳转到用户主目录 |
| Work Directory | `Ctrl+W` | 跳转到工作目录 |
| Swap Panels | `Ctrl+U` | 交换左右面板路径 |
| Sync Panels | `Ctrl+Y` | 将非活跃面板同步到活跃面板路径 |
| Go to Path... | `Ctrl+G` | 手动输入路径跳转 |

### 1.6 Help（帮助）
| 菜单项 | 快捷键 | 功能 |
|--------|--------|------|
| Keyboard Shortcuts | `F1` | 显示快捷键列表 |
| About | — | 关于信息 |

---

## 2. Toolbar（工具栏）

水平工具栏，位于菜单栏下方，提供常用操作的一键访问。

```
[← Back] [→ Forward] [↑ Up] [↻ Refresh]  │  [📁 New Folder] [📋 Copy] [📦 Move] [🗑 Delete]
[✏ Rename] [ℹ Properties]                  │  [☑ Select All] [⊘ Invert]
```

### 2.1 导航按钮组
- **← Back**：后退到上一个浏览的目录（维护导航历史栈）
- **→ Forward**：前进到下一个目录
- **↑ Up**：返回上级目录（同 Backspace）
- **↻ Refresh**：刷新当前面板（同 F5）

### 2.2 操作按钮组
- **📁 New Folder**：弹出输入框，创建新文件夹
- **📋 Copy**：复制选中文件到另一面板（同 F5）
- **📦 Move**：移动选中文件到另一面板（同 F6）
- **🗑 Delete**：删除选中文件（同 F8 / Del）

### 2.3 选择按钮组
- **☑ Select All**：全选（同 Ctrl+A）
- **⊘ Invert**：反选（同 Ctrl+I）

---

## 3. Sidebar（侧边栏）

左侧可折叠面板，宽度约 200-250px，包含：

### 3.1 设备/驱动器树
```
📁 / (Filesystem Root)
 ├─ 📁 /home
 │   ├─ 📁 /home/user
 │   │   ├─ 📁 Documents
 │   │   ├─ 📁 Downloads
 │   │   ├─ 📁 Desktop
 │   │   ├─ 📁 Music
 │   │   └─ 📁 Pictures
 ├─ 📁 /mnt
 │   └─ 📁 /mnt/sdcard
 ├─ 📁 /tmp
 └─ 📁 /var
```

- 点击目录节点：在活跃面板中导航到该路径
- 双击或 Enter：展开/折叠子目录
- 右键菜单：在新标签页打开、复制路径、设为工作目录

### 3.2 快速访问（Quick Access / Favorites）
```
⭐ Work Directory     → /home/user/Projects
⭐ Downloads          → /home/user/Downloads
⭐ Desktop            → /home/user/Desktop
⭐ APK Work Area      → /home/user/apk-tools
─────────────────────────────────
+ Add Current Folder
```

- 用户可拖拽目录到此处收藏
- 右键可移除、重命名收藏项
- "+" 按钮将当前活跃面板路径添加为收藏

### 3.3 最近访问（Recent）
```
🕐 /home/user/Projects/android-app
🕐 /home/user/Downloads
🕐 /mnt/sdcard/Download
🕐 /tmp/extracted
```

- 自动记录最近 20 个访问过的目录
- 点击直接跳转

---

## 4. Address Bar（地址栏）

每个面板顶部有独立的地址栏，支持两种模式：

### 4.1 Breadcrumb 模式（默认）
```
[/] > [home] > [user] > [Documents] > [Projects]
```
- 每个面包屑可点击，跳转到对应层级
- 面包屑之间的 `>` 点击可展开该层级下的兄弟目录下拉菜单
- 右侧有切换按钮：`[≡]` 切换到文本模式

### 4.2 文本模式（可编辑）
```
┌──────────────────────────────────────────────────┐
│ /home/user/Documents/Projects              [∨]   │
└──────────────────────────────────────────────────┘
```
- 直接输入或粘贴路径
- 回车跳转
- 支持 Tab 自动补全
- 下拉显示历史路径

### 4.3 地址栏右侧按钮
- **📋 Copy Path**：复制当前路径到剪贴板
- **⭐ Add to Favorites**：收藏当前路径
- **🔍 Find**：在当前目录搜索文件（同 Ctrl+F）

---

## 5. File Panel（文件面板）

### 5.1 列模式（当前默认）
```
┌─ Name           │ Size     │ Modified ─┐
│  📁 ..          │ <UP>     │           │
│  📁 android-app │ 4.2 GB   │ 06/24/26  │
│  📄 README.md   │ 12 KB    │ 06/20/26  │
│  📄 build.gradle│ 8 KB     │ 06/18/26  │
└─────────────────────────────────────────┘
```

- 列宽可拖拽调整
- 列头点击排序（升序/降序切换）
- 列头右键可选择显示/隐藏列
- 颜色编码：文件夹蓝色、可执行文件绿色、压缩包橙色、APK 紫色

### 5.2 多列模式（Brief View）
```
📁 ..            📁 backend/      📄 README.md
📁 android-app/  📄 build.gradle  📄 settings.gradle
📁 docs/         📄 gradlew        📄 local.properties
```
- 文件名横向排列，适合快速浏览
- 不显示大小和日期

### 5.3 缩略图模式（Thumbnail View）
```
┌──────────┐ ┌──────────┐ ┌──────────┐
│ [IMG]    │ │ [IMG]    │ │ [IMG]    │
│ photo1   │ │ photo2   │ │ photo3   │
│ 2.3 MB   │ │ 1.1 MB   │ │ 3.4 MB   │
└──────────┘ └──────────┘ └──────────┘
```
- 图片显示缩略图预览
- 视频显示首帧
- APK 显示应用图标
- 普通文件显示类型图标

### 5.4 文件排序
- 文件夹始终排在文件前面（当前行为，保持）
- 支持多级排序：先按类型，再按名称/大小/时间
- 排序状态在列头显示 ▲/▼ 指示器

### 5.5 选择模式
- 单击：选中文件（高亮）
- Ctrl+Click：追加/取消选择
- Shift+Click：范围选择
- 空格键：切换选中/取消选中当前文件，并移动到下一个
- 右键拖拽：矩形框选

### 5.6 拖放支持
- 拖拽文件到另一面板：移动文件
- Ctrl+拖拽：复制文件
- 拖拽到侧边栏收藏：添加收藏
- 拖拽到地址栏：导航到该文件所在目录

---

## 6. Bottom Bar / Status Bar（状态栏）

### 6.1 左侧：文件信息
```
8 objects (5 files, 3 folders) | 3 selected (2.5 MB)
```
- 显示当前面板的文件/文件夹数量
- 有选中时显示选中数量和总大小

### 6.2 中间：磁盘信息
```
Free: 128 GB / 256 GB  [████████░░░░░░░░] 50%
```
- 直观的磁盘使用进度条
- 显示当前分区可用空间

### 6.3 右侧：功能键提示栏
```
F3 View  F4 Edit  F5 Copy  F6 Move  F7 MkDir  F8 Delete  Alt+F4 Exit
```
- 经典双面板文件管理器的功能键栏
- 点击可触发对应操作（桌面端）
- 移动端可隐藏此行

---

## 7. Tab System（标签页系统）

每个面板支持多标签页：

```
┌─ Left Panel ──────────────────────────────────────────────────────┐
│ [📁 Projects] [📁 Downloads] [📁 apk-tools] [+]                   │
│                                                                    │
│  ... file list ...                                                 │
└────────────────────────────────────────────────────────────────────┘
```

### 7.1 标签页操作
- **+ 按钮**：新建标签页（默认打开工作目录）
- **Ctrl+T**：新建标签页
- **Ctrl+W**：关闭当前标签页
- **Ctrl+Tab**：切换到下一个标签页
- **Ctrl+Shift+Tab**：切换到上一个标签页
- **中键点击标签**：关闭标签页
- **拖拽标签**：重新排序
- **拖拽标签到另一面板**：在另一面板中打开该路径
- **右键标签**：关闭、关闭其他、关闭右侧、复制路径

### 7.2 标签页状态
- 当前活跃标签高亮显示
- 标签页保存其独立的排序、选择、滚动状态
- 关闭最后一个标签页时保留一个空标签页

---

## 8. 键盘快捷键完整映射

### 8.1 导航
| 快捷键 | 操作 |
|--------|------|
| `Backspace` | 返回上级目录 |
| `Ctrl+\` | 跳转到根目录 |
| `Ctrl+~` | 跳转到主目录 |
| `Ctrl+W` | 跳转到工作目录 |
| `Ctrl+G` | 输入路径跳转 |
| `Alt+←` | 后退（导航历史） |
| `Alt+→` | 前进（导航历史） |
| `Tab` | 切换活跃面板 |
| `Ctrl+U` | 交换左右面板 |
| `Ctrl+Y` | 同步面板路径 |

### 8.2 文件操作
| 快捷键 | 操作 |
|--------|------|
| `F3` | 查看文件（内置预览器） |
| `F4` | 编辑文件（内置编辑器） |
| `F5` | 复制到另一面板 |
| `F6` | 移动到另一面板 |
| `F7` | 新建文件夹 |
| `F8` / `Delete` | 删除（弹出确认框） |
| `Shift+F8` / `Shift+Delete` | 直接删除（不确认） |
| `F2` / `Ctrl+R` | 重命名 |
| `Alt+Enter` | 文件属性 |
| `Enter` | 打开文件/进入文件夹 |
| `Ctrl+Enter` | 在新标签页打开文件夹 |

### 8.3 选择
| 快捷键 | 操作 |
|--------|------|
| `Ctrl+A` | 全选 |
| `Ctrl+D` / `Escape` | 取消全选 |
| `Ctrl+I` | 反选 |
| `Space` | 切换选中并下移 |
| `Shift+Space` | 切换选中并上移 |
| `+` (NumPad) | 按模式选择 |
| `-` (NumPad) | 按模式取消选择 |

### 8.4 视图
| 快捷键 | 操作 |
|--------|------|
| `Ctrl+F1` | 简洁视图 |
| `Ctrl+F2` | 详细视图 |
| `Ctrl+F3` | 缩略图视图 |
| `Ctrl+H` | 切换隐藏文件 |
| `F5` / `Ctrl+R` | 刷新 |

### 8.5 标签页
| 快捷键 | 操作 |
|--------|------|
| `Ctrl+T` | 新建标签页 |
| `Ctrl+W` | 关闭标签页 |
| `Ctrl+Tab` | 下一个标签页 |
| `Ctrl+Shift+Tab` | 上一个标签页 |

---

## 9. 实现计划

### Phase 1: 基础桌面工具栏（优先级：高）
- [ ] 实现 `DesktopToolbar` 组件（New Folder, Copy, Move, Delete, Rename 按钮）
- [ ] 集成到 `FileListScreen` 桌面布局中
- [ ] 确保按钮与现有 `FileActionDispatcher` 配合

### Phase 2: 地址栏增强（优先级：高）
- [ ] 实现 Breadcrumb 地址栏组件
- [ ] 支持点击导航和路径编辑
- [ ] 路径复制和收藏按钮

### Phase 3: 侧边栏（优先级：中）
- [ ] 实现 `DriveSidebar` 组件
- [ ] 目录树（懒加载子节点）
- [ ] 快速访问/收藏夹（持久化到 SettingsRepository）
- [ ] 最近访问记录

### Phase 4: 状态栏（优先级：中）
- [ ] 实现 `StatusBar` 组件
- [ ] 文件计数和选中信息
- [ ] 磁盘空间显示
- [ ] 功能键提示栏

### Phase 5: 标签页系统（优先级：中）
- [ ] 改造 `PanelState` 支持 `List<TabState>`
- [ ] 实现 `TabBar` 组件
- [ ] 标签页的创建、关闭、切换逻辑
- [ ] 标签页独立状态管理

### Phase 6: 拖放和高级交互（优先级：低）
- [ ] 文件拖放到另一面板
- [ ] 拖放到侧边栏收藏
- [ ] 右键框选
- [ ] 列宽拖拽调整

### Phase 7: 视图模式（优先级：低）
- [ ] 简洁多列视图
- [ ] 缩略图视图
- [ ] 视图模式切换

---

## 10. 平台差异化

| 特性 | Android | Desktop (JVM) |
|------|---------|---------------|
| 菜单栏 | 使用 Drawer | 原生 MenuBar |
| 工具栏 | 底部 FAB/浮动按钮 | 水平 Toolbar |
| 侧边栏 | Drawer 内 | 常驻左侧面板 |
| 地址栏 | 简化为标题 | 完整 Breadcrumb |
| 功能键栏 | 隐藏 | 显示在状态栏 |
| 标签页 | 可选 | 推荐启用 |
| 拖放 | 不支持 | 完整支持 |
| 右键菜单 | 长按代替 | 原生右键菜单 |
| 键盘快捷键 | 部分支持 | 完整支持 |

---

## 11. 数据模型扩展

```kotlin
// 新增到 PanelState
data class PanelState(
    val path: String = "",
    val fileListState: FileListState = FileListState.Loading,
    val selectedFiles: Set<String> = emptySet(),
    val searchQuery: String = "",
    val swipeAnchorPath: String? = null,
    val isMultiSelectMode: Boolean = false,
    val archivePreview: ArchivePreviewState? = null,
    // 新增
    val tabs: List<TabState> = listOf(TabState()),
    val activeTabIndex: Int = 0,
    val navigationHistory: List<String> = emptyList(),
    val navigationHistoryIndex: Int = -1
)

data class TabState(
    val path: String = "",
    val title: String = "",
    val fileListState: FileListState = FileListState.Loading,
    val selectedFiles: Set<String> = emptySet(),
    val searchQuery: String = "",
    val sortConfig: SortConfig = SortConfig()
)

// 新增到 SettingsRepository
data class QuickAccessItem(
    val name: String,
    val path: String,
    val order: Int
)

data class ViewMode {
    enum class Mode { BRIEF, DETAILED, THUMBNAILS }
}
```

---

## 12. 总结

这个桌面面板设计将 FileObservers 从一个移动优先的文件管理器，升级为一个功能完整的桌面级双面板文件管理器。核心设计理念：

1. **双面板保持不变**：这是项目最核心的交互模式
2. **渐进增强**：桌面端增加菜单栏、工具栏、侧边栏、状态栏
3. **键盘优先**：完整的快捷键映射，Total Commander 用户可无缝迁移
4. **平台自适应**：通过 `expect/actual` 或 `Platform` 检测，Android 端保持当前简洁 UI
5. **向后兼容**：所有新功能为可选增强，不影响现有代码