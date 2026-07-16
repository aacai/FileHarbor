# File List Screen 功能说明

> 描述 `FileListScreen` 及其两种界面形态（移动端双栏 / 访达单栏）的所有功能。改动时请对照本清单逐条核对，遵守末尾「约束」一节，以免丢失功能。
>
> 相关文件：
> - `filelist/FileListScreen.kt`：入口 + 移动端双栏布局 `FileListScreenContent`
> - `finder/FinderScreenContent.kt`：访达单栏布局
> - `filelist/FileManagerViewModel.kt` / `FileActionDispatcher.kt` / `FileActionDialogs.kt`：共享的文件操作逻辑与弹窗
> - `screen/AppDrawer.kt`：侧边抽屉

## 界面形态切换（重要）

`FileListScreen.Content()` 根据 `settingsRepository.uiStyle` 分发到两套完全不同的界面，**两套都必须保留**：

- `VALUE_UI_FINDER` → `FinderScreenContent`（访达风格：侧边栏 + 单主内容区 + 列表/分栏视图）。
- 其它（默认 `VALUE_UI_MOBILE`）→ `FileListScreenContent`（移动端双栏文件管理器）。

两套界面**共享同一套** `FileManagerViewModel` / `FileActionDispatcher` / 弹窗逻辑，只是布局与交互不同；访达模式只用 panel 0。

---

## 一、移动端双栏界面（`FileListScreenContent`）

### 界面布局

- **顶栏 `FileListTopBar`**：显示激活面板路径；菜单（开抽屉）、返回上级、搜索、排序、扫码按钮。
- **双栏面板区**：左右两个 `FilePanel` 始终并排显示（`Modifier.weight(1f)` 严格平分，无间距以避免滑动冲突）；各自可下拉刷新；激活面板高亮（桌面端鼠标进入即激活，移动端点按激活）。
- **底栏 `FileListBottomBar`**：有选中项时显示「已选 N 项」+ 复制/移动/重命名/删除；无选中项时只显示「同步」按钮（把另一面板导航到激活面板目录）。
- **侧边抽屉 `AppDrawer`**：见「侧边抽屉」一节。

### 键盘快捷键（焦点在内容 `BoxWithConstraints` 时）

- `Backspace`：有选中清选中，否则返回上级。
- `Back`：有选中清选中；否则可返回则返回上级；已在根目录时 2s 内再按提示「再按一次返回键退出应用」，第二次放行退出。
- `Escape`：有选中清选中，否则返回上级。
- `Delete`：删除选中（走 `onBatchDelete`）。
- `F5`：刷新激活面板。
- `↑/↓`：移动选中项。
- `Enter`/`NumPadEnter`：打开选中项。
- `Ctrl/Cmd+A`：全选。

---

## 二、访达单栏界面（`FinderScreenContent`，仅用 panel 0）

### 界面布局

- **左侧边栏 `FinderSidebar`**（固定 180dp）：常用目录 + 最近使用路径（最多 8 条，路径变化时记录）。
- **顶部工具栏 `FinderToolbar`**：后退/前进（`FinderViewModel` 维护历史）、面包屑（可点任意段跳转，压缩包内点段跳内部目录）、搜索框（实时过滤，聚焦状态会屏蔽部分快捷键）、视图模式切换（列表/分栏）、设置入口。
- **主内容区**：
  - **列表视图 `ListViewContent`**：单击选中/进入、双击打开、长按弹操作、滑动连选、拖放。
  - **分栏视图 `ColumnViewContent`**：多列级联浏览，点子目录截断到当前列再追加新列；每列独立异步加载（`loadColumnState`，文件夹优先再按名称排序）。
- **底部状态栏 `FinderStatusBar`**：显示当前目录统计与选中项信息。

### 访达特有规则

- **压缩包预览时强制列表视图**并重置分栏列；退出预览后分栏列重置为当前实际路径。
- 拖放仅在非压缩包、非 FTP 路径下启用。
- 路径持久化与双栏模式共享同一份（仅 panel 0，见持久化说明）。

### 访达键盘快捷键（`handleFinderKeyEvent`）

- `Cmd/Ctrl+↑`：返回上级；`Cmd/Ctrl+↓`：打开选中项。
- `Cmd/Ctrl+[` 或 `Cmd/Ctrl+←`：后退；`Cmd/Ctrl+]` 或 `Cmd/Ctrl+→`：前进。
- `Cmd/Ctrl+A`：全选。
- `Backspace` / `Escape`：返回上级（搜索框聚焦时 `Backspace` 放行给输入）。
- `Delete`：删除选中项（弹确认框；搜索框聚焦时放行）。
- `F5`：刷新当前目录。

---

## 三、共享功能清单（两套界面通用）

### 1. 目录导航
- 进入目录：点击/双击文件夹。
- 返回上级：顶栏/工具栏返回键、快捷键、面板 `..` 项。
- 压缩包内导航：进入后显示内部条目，逐级向上直到根目录再返回原目录。
- 路径记忆：路径与压缩包状态用文件持久化（`PanelStateManager`，存于 `getTempDir()/fileobservers_panel_state.txt`），重启后恢复；从压缩包内文件返回时（`isReturningFromArchiveFile`）恢复压缩包浏览状态。**FTP 路径不持久化**。

### 2. 排序
字段：名称 / 大小 / 最后修改时间；同字段重复点击切换升/降序；通过 `_sortConfig` 流实时作用于所有已加载面板；隐藏文件开关变化、加载文件后都会按当前排序重排。（访达分栏列固定「文件夹优先 + 名称升序」。）

### 3. 搜索（两套，互不冲突）
- **列表内实时过滤**：顶栏/工具栏输入防抖，按名称过滤当前面板（支持大小写敏感/正则）。
- **深度搜索 `FileSearchDialog`**（双栏模式顶栏搜索按钮触发）：
  - 来源：本地目录递归、压缩包内递归、FTP 缓存搜索。
  - 支持大小写敏感、正则（非法正则会提示）。
  - 搜索历史最多 20 条，可下拉选择。
  - 最多返回 500 条，显示进度且可「停止」。
  - 点击结果跳转到对应目录/压缩包内位置。

### 4. 文件选择
- 单选：点击打开并选中该行。
- 多选：长按（移动端）/ 选中态点击（桌面端）切换。
- 滑动连选：文件行水平滑动批量选中/取消区间（以 `swipeAnchorPath` 为锚点；Android 禁用垂直滑动触发以免与滚动冲突）。
- 全选：`Ctrl/Cmd+A`。
- 键盘移动选中：`↑/↓`（双栏模式）。
- 清除选中：`Backspace`/`Escape`（无选中时用于返回上级）。

### 5. 基础文件操作（本地 & 跨 FTP）
- **新建文件夹**：默认「New Folder」，重名自动加 `(1)`。
- **重命名**：单文件，目标已存在则忽略。
- **批量重命名**：模板占位符 `{S}`=原名(去扩展名)、`{Index}`=序号、`{P}`=扩展名。
- **复制/移动**：跨面板直接到另一面板目录；另一面板为空则弹 `DirectoryPickerDialog` 选目标；跨 FTP 自动下载/上传并显示进度与速度。
- **删除**：单文件确认框；多选删除前确认并显示数量与总大小，失败会列出失败项及原因。

### 6. 拖放
由 `dnd/` 下三个 `expect` 函数实现（android + jvm 两套 actual）：
- `fileItemDragSource`：文件项作为拖拽源（桌面=鼠标，移动端=长按）。
- `filePanelDropTarget`：面板作为放置目标（应用内跨面板复制/移动 + 桌面外部文件管理器拖入）。
- `fileArchiveDropTarget`：压缩包文件项作为目标 → 把内容**复制写入**压缩包（不移动源文件，仅可写 zip）。
- 拖拽悬停面板/条目高亮；同面板内拖到自己目录忽略，跨面板/跨 FTP 走复制/移动逻辑。
- 访达模式：列表/分栏均支持拖放（`onDropFiles`/`onDropFilesToPath`/`onDropFilesOntoArchive`/`onExternalMoveCompleted`），drop 后刷新受影响的列。

### 7. 压缩包操作
支持 zip/7z/rar/tar 等可预览格式：
- **预览**：点击在面板内浏览内部条目，可逐级进入子目录。
- **解压**：解压到同名目录；密码保护时弹 `ArchivePasswordDialog`，错误重新询问。
- **压缩**：`ArchiveOptionsDialog` 设格式/名称，进度对话框（`ArchiveTaskDialog`）可取消。
- **删除内部条目**：仅标记到 `deletedEntries`，不改文件。
- **编辑回写**：打开压缩包内文件解压到临时目录；退出若检测到改动（MD5+大小比对）弹 `ArchiveSaveConfirmDialog`：可选备份(`.bak`)+回写修改项+移除删除项；若为 APK 则自动重签名(`signApkFile`)；可丢弃/取消。
- 同一时刻只允许一个归档任务。

### 8. APK 专属
- 点击 `.apk` → 快速信息 + 后台补全包名/版本/图标/SDK（`isLoadingApkInfo` 显示 loading）→ `ApkInfoDialog`：查看特性、作为压缩包查看、安装(仅 Android)。
- **安装与签名校验**：
  - 已签名且与已装版本不一致 → 三种选择（强行安装 / 取消 / 卸载后安装）。
  - 未签名 → 三种选择（仍安装 / 取消 / 去签名）。
- **APK 特性对话框 `ApkFeaturesDialog`**（四项）：
  1. **DEX 合并**：解出全部 dex 后弹 `DexMergeDialog`。
  2. **整包控制流混淆**：跳 `ControlFlowObfuscateScreen`（传 apkPath，dexFiles 为空）。
  3. **签名 APK**：弹 `ApkSignDialog`。
  4. **反编译**：`ApkDecompileViewModel.decompile` 输出到 APK 提取目录；进行中显示 `ProgressOverlay`；成功底部弹 `ExtractionResultCard`（可定位/关闭）；失败 Toast；资源解码失败（`resources_decode_failed`）仅提示「仅反编译 Java」。
- **APK 签名 `ApkSignDialog`**：从 `KeystoreRepository` 选/导入/创建/删除密钥库(jks/keystore/bks/pk8)，配 v1/v2/v3 后签名输出 `_sign.apk`；进行中 `apk_signing` loading。

### 9. DEX 操作
长按 DEX → `DexActionDialog`：
- **查看**：自动聚合同目录全部 dex（受 `settings.autoLoadAllDex` 控制，否则弹选框）→ `DexViewerScreen`（APK 场景注册资源映射）。
- **转 JAR**：dex2jar，结果提示。
- **合并**：`DexMergeDialog`，合并后可选替换源文件；进行中 `dex_merge_merging` loading，结果弹 `MessageDialog`。
- **控制流混淆**：`ControlFlowObfuscateScreen`。

### 10. 文件类型分发（顺序敏感，勿调整）
`openResolvedFile` 按以下顺序路由：
1. APK → 信息对话框
2. 可预览压缩包 → 压缩包预览
3. JKS/Keystore/BKS → 密钥库导入
4. 音频 → `AudioPlayerDialog`
5. 视频 → 平台视频播放（`openVideoFile`）
6. 图片 → `ImagePreviewScreen`（聚合同目录图片，压缩包内走 `prepareArchiveImagePreview`）
7. ARSC → `ArscViewerScreen`
8. XML → APK 内二进制 XML 走 `BinaryXmlEditorScreen`，否则解码二进制 XML/ARSC 后当文本打开
9. DEX → DEX 动作对话框
10. SO → `SoViewerScreen`（也用于十六进制打开普通文件）
11. 可编辑文本 → `TextEditorScreen`
12. 其它 → `RegularFileActionDialog`（文本/十六进制/音频三种方式）
- FTP 文件：先经 `FtpFileResolver` 下载临时文件并显示进度，再走本地分发。

### 11. FTP 挂载
- 抽屉添加挂载（`AddFtpMountDialog`，host/port/user/pass/path）。
- 点击挂载先测连接（`FtpClientManager.testConnection`），成功后导航到 `{protocol}://{id}/{rootPath}`，失败 Toast 提示「FTP 不可达」。
- 长按挂载项移除。
- 复制/移动支持本地↔FTP 双向。**FTP 路径不持久化**。

### 12. 隐藏文件开关
由 `settingsRepository.showHiddenFiles` 控制；变化时对所有面板重新加载（压缩包内重新预览）；关闭时过滤以 `.` 开头的文件。

### 13. 提示与反馈
- `CustomToastHost` + `toastState` / `snackbarMessage`：操作结果统一 Toast（复制完成/失败、移动、删除失败列表、FTP 不可达、反编译结果等）。
- 进入欢迎 Toast：「欢迎使用 FileObservers」。
- 进度对话框：`ProgressLoadingDialog`（加载/解压/压缩/DEX 转换/合并/APK 签名/资源解码/APK 详情加载）；资源解码不可取消；`ProgressOverlay`（反编译）；`ArchiveTaskDialog`（压缩/解压，可取消）。

### 14. 与 APK 提取页联动（`ApkExtractorBus`）
- `viewApkAsArchive`：把指定 APK 作为压缩包在当前面板打开。
- `locateFile`：在当前面板定位到指定文件。

---

## 四、侧边抽屉 `AppDrawer`

- 顶部：标题 + 深浅色切换按钮（`ThemeToggleButton`，带主题切换动画）。
- **主功能组**：工作目录（跳 `workDir`）、翻译、AI Chat、APK 提取（**仅 Android**）、文本编辑器（`TextEditorScreen`）。
- **工具组**：局域网（`LanScreen`）、FTP 服务器（`FtpServerScreen`）、设置。
- **FTP 挂载组**：挂载列表（点击连接、长按移除）+「添加 FTP 挂载」。

---

## 约束（改动时必须遵守，否则丢功能或崩溃）

1. **两套界面并存**：`uiStyle` 分发的移动双栏与访达单栏都必须保留，共享同一 `FileManagerViewModel`/`FileActionDispatcher`/弹窗，勿把逻辑写死进任一布局。
2. **双栏并存**：移动模式永远渲染两个 `FilePanel`（`weight(1f)` 平分），任何单栏化改动破坏复制/移动/同步。
3. **面板状态用文件持久化**：`PanelStateManager` 是恢复状态（尤其 Desktop）的唯一手段，保存时跳过 FTP 路径；两套界面共享同一份持久化（访达只用 panel 0）。
4. **压缩包改动追踪**：删/改只更新 `ArchivePreviewState`（`deletedEntries`/`extractedEntries`，MD5+大小判 `hasChanged`），回写仅在退出确认时发生，APK 必须重签名；访达进入压缩包预览须强制列表视图。
5. **三个 DnD `expect` 契约**：`fileItemDragSource`/`filePanelDropTarget`/`fileArchiveDropTarget` 在 android 与 jvm 都需 actual 实现，语义一致。
6. **复制/移动目标解析**：另一面板为空必须回退 `DirectoryPickerDialog`，不可直接报错；跨 FTP 自动下载/上传显示进度。
7. **类型分发顺序**：`openResolvedFile` 分支顺序有意义，勿调整。
8. **两套搜索并存**：列表内过滤与深度搜索独立，勿合并/覆盖。
9. **激活面板语义**：双栏顶栏/底栏/键盘均作用于 `activePanel`，点击面板/文件都 `setActivePanel`。
10. **排序流全局生效**：`_sortConfig` 重排所有已加载面板，新加载文件也须按序。
11. **平台能力隔离**：安装 APK、扫码、APK 提取入口等仅 Android，勿放到 Desktop。
12. **DEX 自动加载开关**：`settings.autoLoadAllDex` 决定自动聚合或弹选框，保留该开关。
13. **并发安全**：归档任务互斥；面板读写经 `PanelContextProvider.updatePanel`，勿直接改 `_panels.value`。
14. **APK 特性四项齐全**：`ApkFeaturesDialog` 的 DEX 合并 / 整包控制流混淆 / 签名 / 反编译四个入口均须保留。
15. **抽屉入口完整**：主功能组 + 工具组 + FTP 挂载组的所有入口须保留，APK 提取入口仅 Android 显示。
