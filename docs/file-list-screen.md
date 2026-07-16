# File List Screen 功能说明

> 描述 `FileListScreen`（双栏文件管理器主界面）的所有功能。改动时请遵守末尾「约束」一节，以免丢失功能。

## 界面布局

- **顶栏**：显示激活面板路径；菜单（开抽屉）、返回上级、搜索、排序、扫码按钮。
- **双栏面板区**：左右两个 `FilePanel` 始终并排显示，中间用分隔线隔开；各自可下拉刷新；激活面板有边框高亮（桌面端鼠标进入即激活，移动端点按激活）。
- **底栏**：有选中项时显示「已选 N 项」+ 复制/移动/重命名/删除；无选中项时只显示「同步」按钮（把另一面板导航到激活面板目录）。
- **侧边抽屉**：设置/翻译/FTP/AI/APK 提取/文本编辑器入口 + FTP 挂载列表。

## 功能清单

### 1. 双栏浏览
左右面板各自维护路径、选中集、排序、压缩包预览状态；操作作用于激活面板；「同步」可让另一面板跳转到激活面板目录（压缩包内则同步到压缩包所在目录）。

### 2. 目录导航
- 进入目录：点击/双击文件夹。
- 返回上级：顶栏返回键、键盘 `Backspace`/`Back`/`Escape`、面板 `..` 项。
- 压缩包内导航：进入后显示内部条目，逐级向上直到根目录再返回原目录。
- 路径记忆：两个面板的路径与压缩包状态用文件持久化（`PanelStateManager`，存于 `getTempDir()/fileobservers_panel_state.txt`），重启后恢复。**FTP 路径不持久化**。

### 3. 排序
字段：名称 / 大小 / 最后修改时间；同字段重复点击切换升/降序；通过 `_sortConfig` 流实时作用于所有已加载面板，隐藏文件开关变化、加载文件后都会按当前排序重排。

### 4. 搜索（两套，互不冲突）
- **列表内实时过滤**：顶栏输入 300ms 防抖，按名称过滤当前面板（支持大小写敏感/正则）。
- **深度搜索 `FileSearchDialog`**：
  - 来源：本地目录递归、压缩包内递归、FTP 缓存搜索。
  - 支持大小写敏感、正则（非法正则会提示）。
  - 搜索历史最多 20 条，可下拉选择。
  - 最多返回 500 条，显示进度且可「停止」。
  - 点击结果跳转到对应目录/压缩包内位置。

### 5. 文件选择
- 单选：点击打开并选中该行。
- 多选：长按（移动端）/ 选中态点击（桌面端）切换。
- 滑动连选：文件行水平滑动批量选中/取消区间（以 `swipeAnchorPath` 为锚点；Android 禁用垂直滑动触发以免与滚动冲突）。
- 全选：`Ctrl/Cmd+A` 或底栏选择态逻辑。
- 键盘移动选中：`↑/↓`。
- 清除选中：`Backspace`/`Escape`（无选中时用于返回上级）。

### 6. 基础文件操作（本地 & 跨 FTP）
- **新建文件夹**：默认「New Folder」，重名自动加 `(1)`。
- **重命名**：单文件，目标已存在则忽略。
- **批量重命名**：模板占位符 `{S}`=原名(去扩展名)、`{Index}`=序号、`{P}`=扩展名。
- **复制/移动**：跨面板直接到另一面板目录；另一面板为空则弹 `DirectoryPickerDialog` 选目标；跨 FTP 自动下载/上传并显示进度与速度。
- **删除**：单文件确认框；多选删除前确认并显示数量与总大小，失败会列出失败项及原因。

### 7. 拖放
由 `dnd/` 下三个 `expect` 函数实现（android + jvm 两套 actual）：
- `fileItemDragSource`：文件项作为拖拽源（桌面=鼠标，移动端=长按）。
- `filePanelDropTarget`：面板作为放置目标（应用内跨面板复制/移动 + 桌面外部文件管理器拖入）。
- `fileArchiveDropTarget`：压缩包文件项作为目标 → 把内容**复制写入**压缩包（不移动源文件，仅可写 zip）。
- 拖拽悬停面板/条目高亮；同面板内拖到自己目录忽略，跨面板/跨 FTP 走复制/移动逻辑。

### 8. 压缩包操作
支持 zip/7z/rar/tar 等可预览格式：
- **预览**：点击在面板内浏览内部条目，可逐级进入子目录。
- **解压**：解压到同名目录；密码保护时弹 `ArchivePasswordDialog`，错误重新询问。
- **压缩**：`ArchiveOptionsDialog` 设格式/名称，进度对话框可取消。
- **删除内部条目**：仅标记到 `deletedEntries`，不改文件。
- **编辑回写**：打开压缩包内文件解压到临时目录；退出若检测到改动（MD5+大小比对）弹 `ArchiveSaveConfirmDialog`：可选备份(`.bak`)+回写修改项+移除删除项；若为 APK 则自动重签名(`signApkFile`)；可丢弃/取消。
- 同一时刻只允许一个归档任务。

### 9. APK 专属
- 点击 `.apk` → 快速信息 + 后台补全包名/版本/图标/SDK → `ApkInfoDialog`（查看特性、作为压缩包查看、安装(仅 Android)）。
- **安装与签名校验**：已签名且与已装版本不一致 → 三种选择(强行安装/取消/卸载后安装)；未签名 → 三种选择(仍安装/取消/去签名)。
- **APK 签名 `ApkSignDialog`**：从 `KeystoreRepository` 选/导入/创建/删除密钥库(jks/keystore/bks/pk8)，配 v1/v2/v3 后签名输出 `_sign.apk`。

### 10. DEX 操作
长按 DEX → `DexActionDialog`：
- **查看**：自动聚合同目录全部 dex（受 `settings.autoLoadAllDex` 控制，否则弹选框）→ `DexViewerScreen`（APK 场景注册资源映射）。
- **转 JAR**：dex2jar，结果提示。
- **合并**：`DexMergeDialog`，合并后可选替换源文件。
- **控制流混淆**：`ControlFlowObfuscateScreen`。

### 11. 文件类型分发（顺序敏感，勿调整）
`openResolvedFile` 按以下顺序路由：
1. APK → 信息对话框
2. 可预览压缩包 → 压缩包预览
3. JKS/Keystore/BKS → 密钥库导入
4. 音频 → `AudioPlayerDialog`
5. 视频 → 平台视频播放
6. 图片 → `ImagePreviewScreen`（聚合同目录图片，压缩包内走 `prepareArchiveImagePreview`）
7. ARSC → `ArscViewerScreen`
8. XML → APK 内二进制 XML 走 `BinaryXmlEditorScreen`，否则解码二进制 XML/ARSC 后当文本打开
9. DEX → DEX 动作对话框
10. SO → `SoViewerScreen`（也用于十六进制打开普通文件）
11. 可编辑文本 → `TextEditorScreen`
12. 其它 → `RegularFileActionDialog`（文本/十六进制/音频三种方式）
- FTP 文件：先经 `FtpFileResolver` 下载临时文件并显示进度，再走本地分发。

### 12. FTP 挂载
- 抽屉添加挂载（`AddFtpMountDialog`，host/port/user/pass/path）。
- 点击挂载测试连接成功后导航到 `ftp://{id}/{rootPath}`，可逐级浏览/返回。
- 复制/移动支持本地↔FTP 双向。**FTP 路径不持久化**。

### 13. 隐藏文件开关
由 `settingsRepository.showHiddenFiles` 控制；变化时对所有面板重新加载（压缩包内重新预览）；关闭时过滤以 `.` 开头的文件。

### 14. 键盘快捷键（焦点在内容时）
`Backspace`：有选中清选中，否则返回上级；`Back`/`Escape`：清选中或返回，根目录 2s 内再按提示退出；`Delete`：删除选中；`F5`：刷新；`↑/↓`：移动选中；`Enter`/`NumPadEnter`：打开选中；`Ctrl/Cmd+A`：全选。

### 15. 提示与反馈
- `CustomToastHost` + `snackbarMessage`：操作结果统一 Toast（复制完成/失败、移动、删除失败列表等）。
- 进入欢迎 Toast：「欢迎使用 FileObservers」。
- 进度对话框：`ProgressLoadingDialog`（加载/解压/压缩/DEX 转换/APK 签名/资源解码），资源解码不可取消。

## 约束（改动时必须遵守，否则丢功能或崩溃）

1. **双栏并存**：永远渲染两个 `FilePanel`，任何单栏化改动破坏复制/移动/同步。
2. **面板状态用文件持久化**：`PanelStateManager` 是 Desktop 恢复状态的唯一手段，保存时跳过 FTP 路径。
3. **压缩包改动追踪**：删/改只更新 `ArchivePreviewState`（`deletedEntries`/`extractedEntries`，MD5+大小判 `hasChanged`），回写仅在退出确认时发生，APK 必须重签名。
4. **三个 DnD `expect` 契约**：`fileItemDragSource`/`filePanelDropTarget`/`fileArchiveDropTarget` 在 android 与 jvm 都需 actual 实现，语义一致。
5. **复制/移动目标解析**：另一面板为空必须回退 `DirectoryPickerDialog`，不可直接报错；跨 FTP 自动下载/上传显示进度。
6. **类型分发顺序**：`openResolvedFile` 分支顺序有意义，勿调整。
7. **两套搜索并存**：列表内过滤与深度搜索独立，勿合并/覆盖。
8. **激活面板语义**：顶栏/底栏/键盘均作用于 `activePanel`，点击面板/文件都 `setActivePanel`。
9. **排序流全局生效**：`_sortConfig` 重排所有已加载面板，新加载文件也须按序。
10. **平台能力隔离**：安装 APK、扫码等仅 Android，勿放到 Desktop。
11. **DEX 自动加载开关**：`settings.autoLoadAllDex` 决定自动聚合或弹选框，保留该开关。
12. **并发安全**：归档任务互斥；面板读写经 `PanelContextProvider.updatePanel`，勿直接改 `_panels.value`。
