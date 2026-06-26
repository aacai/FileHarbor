# CodeMirror 编辑器详细文档

## 核心事实

项目使用 **CodeMirror 5** 嵌入 WebView 的方案，**并非 Acode 框架**。代码库中无任何 `acode` / `Acode` 引用。Acode 是独立的 Android 开源代码编辑器应用（基于 Cordova + CodeMirror 6），本项目未集成它。

---

## 架构层次

```
┌─────────────────────────────────────────────────────────┐
│  Compose UI 层 (TextEditorScreen)                       │
│  ├─ EditorTopBar                                        │
│  ├─ SearchReplacePanel                                  │
│  ├─ EditorWebView (expect/actual)                       │
│  └─ EditorStatusBar                                     │
├─────────────────────────────────────────────────────────┤
│  ViewModel 层 (TextEditorViewModel)                     │
│  ├─ EditorJsBridge 接口                                 │
│  ├─ jsExecutor / jsEvaluator                            │
│  └─ State: TextEditorState                              │
├─────────────────────────────────────────────────────────┤
│  平台桥接层                                             │
│  ├─ Android: AndroidEditorBridge (@JavascriptInterface) │
│  └─ JVM/Desktop: WebViewJsBridge (IJsMessageHandler)   │
├─────────────────────────────────────────────────────────┤
│  WebView + CodeMirror 5 (index.html)                    │
│  ├─ NativeBridge (JS→Native 通信)                       │
│  ├─ CodeMirror 核心 + 语法模式 + 插件                   │
│  └─ 自定义 UI (滚动条/选择工具栏/搜索)                   │
└─────────────────────────────────────────────────────────┘
```

### 关键文件路径

| 文件 | 路径 |
|------|------|
| common 期望声明 | `shared/src/commonMain/kotlin/.../components/EditorWebView.kt` |
| Android 实际实现 | `shared/src/androidMain/kotlin/.../components/EditorWebView.kt` |
| JVM/Desktop 实际实现 | `shared/src/jvmMain/kotlin/.../components/EditorWebView.kt` |
| ViewModel | `shared/src/commonMain/kotlin/.../TextEditorViewModel.kt` |
| HTML (common) | `shared/src/commonMain/resources/editor/index.html` |
| HTML (Android assets) | `androidApp/src/main/assets/editor/index.html` |
| CodeMirror 库文件 | `*/libs/codemirror.min.js` 及各 addon/mode |

---

## CodeMirror 5 初始化配置

```javascript
editor = CodeMirror.fromTextArea(document.getElementById('editor'), {
    lineNumbers: true,          // 行号
    matchBrackets: true,        // 括号匹配
    autoCloseBrackets: true,    // 自动关闭括号
    styleActiveLine: true,      // 当前行高亮
    foldGutter: true,           // 代码折叠槽
    gutters: ['CodeMirror-linenumbers','CodeMirror-foldgutter'],
    tabSize: 4,
    indentUnit: 4,
    indentWithTabs: false,
    lineWrapping: false,
    mode: 'text/plain',
    indentOnPaste: true,
    inputStyle: 'contenteditable',  // 移动端友好的文本选择输入方式
    extraKeys: {
        'Ctrl-S': function() { NativeBridge.onSaveRequest(); },
        'Cmd-S':  function() { NativeBridge.onSaveRequest(); },
        'Ctrl-F': function(cm) { CodeMirror.commands.find(cm); },
        'Ctrl-H': function(cm) { CodeMirror.commands.replace(cm); },
        'Ctrl-G': function(cm) { CodeMirror.commands.jumpToLine(cm); }
    }
});
```

---

## 支持的语法模式（30+）

| 类别 | 扩展名 | CodeMirror Mode |
|------|---------|-----------------|
| JavaScript | js, mjs, cjs, jsx, ts, tsx | `javascript` |
| JSON | json | `javascript {json: true}` |
| HTML | html, htm, vue, svelte | `htmlmixed` |
| CSS | css, scss, less | `css` |
| XML | xml, xsl, svg | `xml` |
| Java/Kotlin | java, kt, kts | `text/x-java` |
| C | c, h | `text/x-csrc` |
| C++ | cpp, cc, cxx, hpp | `text/x-c++src` |
| C# | cs | `text/x-csharp` |
| Swift | swift | `text/x-swift` |
| Dart | dart | `text/x-csrc` |
| Scala | scala | `text/x-scala` |
| Groovy/Gradle | gradle, groovy | `text/x-groovy` |
| Python | py, pyw | `python` |
| Go | go | `go` |
| Rust | rs | `rust` |
| Ruby | rb | `ruby` |
| PHP | php | `php` |
| Markdown | md, markdown | `markdown` |
| SQL | sql | `sql` |
| Shell | sh, bash, zsh, bat | `shell` |
| YAML | yaml, yml | `yaml` |
| Diff | diff, patch | `diff` |
| Lua | lua | `lua` |
| Smali | smali | 自定义 `smali` mode |
| Properties | properties | `text/x-properties` |
| INI/TOML | ini, cfg, conf, toml, env | `text/x-ini` |
| 纯文本 | txt, log, csv, tsv | `text/plain` |

### Smali 自定义语法模式

项目内嵌了一个 Smali（Android 反汇编）语法高亮模式，定义在 `index.html` 中，支持：
- 指令关键字（`.class`, `.method`, `.field` 等）
- 访问修饰符（`public`, `private`, `static` 等）
- 类型引用（`Lcom/example/Class;`）
- 寄存器引用（`v0`, `p1` 等）
- 十六进制/十进制数字
- 字符串字面量

---

## 加载的 CodeMirror 插件（Addon）

| 插件文件 | 功能 |
|----------|------|
| `addon-matchbrackets.min.js` | 括号匹配高亮 |
| `addon-closebrackets.min.js` | 自动闭合括号 |
| `addon-active-line.min.js` | 当前行高亮 |
| `addon-search.min.js` | 搜索功能 |
| `addon-searchcursor.min.js` | 搜索光标底层 |
| `addon-jump-to-line.min.js` | 跳转到指定行 |
| `addon-dialog.min.js` | 搜索/跳转对话框 UI |
| `addon-foldcode.min.js` | 代码折叠核心 |
| `addon-foldgutter.min.js` | 折叠槽 UI |
| `addon-brace-fold.min.js` | 大括号折叠 |
| `addon-comment-fold.min.js` | 注释折叠 |
| `addon-indent-fold.min.js` | 缩进折叠 |
| `addon-comment.min.js` | 注释切换 |
| `addon-simple-mode.min.js` | 简单模式定义工具 |

---

## 主题

| 主题 | CSS 文件 | 说明 |
|------|----------|------|
| 亮色 (default) | `codemirror.min.css` | CodeMirror 内置默认主题 |
| 暗色 (dracula) | `dracula.min.css` | Dracula 配色方案 |

切换逻辑：`editorSetTheme(isDark)` → 暗色使用 `dracula`，亮色使用 `default`。同时切换 `document.documentElement.className` 和 `document.body.className`。

---

## NativeBridge 通信协议

### JS → Native 回调

| 方法 | 参数 | 用途 |
|------|------|------|
| `onEditorReady` | 无 | 编辑器初始化完成 |
| `onContentChanged` | 无 | 内容被修改 |
| `onContentReverted` | 无 | 内容恢复到原始状态 |
| `onHistoryChanged` | canUndo: Boolean, canRedo: Boolean | 撤销/重做状态变化 |
| `onSaveRequest` | 无 | 用户触发保存 (Ctrl+S) |
| `onCursorInfo` | line, column, lineCount, charCount, languageName | 光标位置信息 |
| `onSearchResult` | count, currentIndex | 搜索结果数量和当前索引 |
| `onTranslateRequest` | selectedText | 请求翻译选中文本 |
| `onCopyRequest` | selectedText | 请求复制选中文本 |

### Native → JS 调用

| JS 函数 | 参数 | 用途 |
|---------|------|------|
| `editorSetContent(jsonStr)` | `JSON.stringify({c: "内容"})` | 设置编辑器内容 |
| `editorGetContent()` | 无 | 获取编辑器全部内容 |
| `editorGetSelection()` | 无 | 获取选中文本 |
| `editorSetLanguage(ext)` | 文件扩展名如 `"kt"` | 设置语法模式 |
| `editorSetTheme(isDark)` | `true`/`false` | 切换主题 |
| `editorSetFontSize(size)` | 像素值如 `14` | 设置字体大小 |
| `editorSetReadOnly(ro)` | `true`/`false` | 设置只读模式 |
| `editorSetLineWrapping(wrap)` | `true`/`false` | 设置自动换行 |
| `editorSetTabSize(size)` | 整数如 `4` | 设置 Tab 大小 |
| `editorUndo()` | 无 | 撤销 |
| `editorRedo()` | 无 | 重做 |
| `editorCanUndo()` | 无 | 查询是否可撤销 |
| `editorCanRedo()` | 无 | 查询是否可重做 |
| `editorOpenSearch()` | 无 | 打开搜索对话框 |
| `editorOpenReplace()` | 无 | 打开替换对话框 |
| `editorPerformSearch(query, caseSensitive, useRegex, wholeWord)` | 搜索参数 | 执行搜索 |
| `editorCloseSearch()` | 无 | 关闭搜索 |
| `editorFindNext()` | 无 | 查找下一个 |
| `editorFindPrev()` | 无 | 查找上一个 |
| `editorReplaceNext(query)` | 替换文本 | 替换当前匹配 |
| `editorReplaceAll(query)` | 替换文本 | 替换所有匹配 |
| `editorJumpToLine()` | 无 | 跳转到行对话框 |
| `editorToggleComment()` | 无 | 切换注释 |
| `editorCopySelection()` | 无 | 复制选中内容到剪贴板 |
| `editorIsModified()` | 无 | 查询内容是否被修改 |
| `__scrollBy(deltaY)` | 像素偏移量 | 外部触发滚动 |

---

## 自定义 UI 组件

### 自定义滚动条 (`#scrollbar-thumb`)

替代 WebView 原生滚动条，位于右侧固定位置：
- 宽度 8px，圆角 4px
- 半透明灰色，hover/拖拽时加深
- 支持触摸拖拽和鼠标拖拽
- 根据 CodeMirror 滚动位置实时更新 thumb 位置和高度
- 使用 `requestAnimationFrame` 优化渲染性能

### 选择工具栏 (`#selection-toolbar`)

文本选中后弹出的浮动工具栏：

| 平台 | 按钮 | 定位方式 |
|------|------|----------|
| Android | Translate | `position: absolute` |
| Desktop | Copy + Translate | `position: fixed` |

### 自动滚动（拖拽选择时）

当用户拖拽选择文本靠近屏幕边缘时自动滚动：
- 边缘区域 60px
- 滚动速度 2~8px，距离边缘越近越快
- 使用 `requestAnimationFrame` 实现平滑滚动
- 监听 `beforeSelectionChange` 事件

---

## 两套 HTML 的差异

| 特性 | commonMain (Desktop) | androidApp (Android) |
|------|---------------------|---------------------|
| 选择工具栏按钮 | Copy + Translate | 仅 Translate |
| 选择工具栏定位 | `position: fixed` | `position: absolute` |
| NativeBridge 通信方式 | `kmpJsBridge.callNative` | `window.NativeBridge` (JavascriptInterface) |
| 复制功能实现 | 通过 `onCopyRequest` 回调 | 通过 Android ActionMode 拦截系统菜单 |
| ActionMode 拦截 | 无 | 拦截 copy/cut/selectAll，添加 Translate 菜单项 |

---

## Android 平台特殊处理

### ActionMode 拦截

Android 端重写了 WebView 的 `startActionMode` 方法（两个重载），实现：
1. 隐藏软键盘（防止选择时弹出）
2. 添加 "Translate" 菜单项
3. 拦截 `copy` / `cut` 操作，通过 `editorCopySelection()` 获取选中内容后写入系统剪贴板
4. 拦截 `selectAll`，调用 `editor.execCommand('selectAll')`

### 只读模式

当 `isReadOnly = true` 时：
- `requestFocus` 返回 `false`，阻止 WebView 获取焦点
- `isFocusableInTouchMode = false`
- 如果已有焦点则 `clearFocus()`
- CodeMirror 设置 `readOnly: true`

---

## Desktop (JVM) 平台特殊处理

### 资源加载

Desktop 端使用 KCEF (Chromium Embedded Framework)，无法加载 `jar:` 协议资源，需要：
1. 检测资源是否在 jar 内
2. 如果是 jar 内资源，解压整个 `editor/` 目录到临时目录 (`java.io.tmpdir/fileobservers-editor`)
3. 返回 `file://` URL

### JS Bridge

Desktop 端使用 `multiplatform-webview` 库的 `WebViewJsBridge` + `IJsMessageHandler`，每个回调注册一个独立的 handler，通过 JSON 解析参数。

### 兜底机制

如果 1.5 秒后 `onEditorReady` 未触发，ViewModel 会强制调用 `bridge.onEditorReady()`。

---

## 搜索功能实现

### 自定义搜索 (`editorPerformSearch`)

项目实现了自定义搜索覆盖层（overlay），而非完全依赖 CodeMirror 内置搜索：

- 支持大小写敏感 / 正则表达式 / 全词匹配
- 使用 `editor.getSearchCursor()` 遍历所有匹配
- 通过 `editor.addOverlay()` 高亮所有匹配项（`.cm-searching` 类）
- 高亮颜色：亮色 `rgba(255,200,0,0.4)`，暗色 `rgba(100,150,255,0.4)`
- 自动选中并滚动到第一个匹配

### 搜索状态管理

搜索状态保存在 `editor.state.search` 对象中：
```javascript
{
    query: searchQuery,        // 搜索查询（字符串或正则）
    overlay: overlay,          // 高亮覆盖层
    rawQuery: query,           // 原始查询字符串
    caseSensitive: boolean,    // 大小写敏感
    useRegex: boolean,         // 正则模式
    wholeWord: boolean         // 全词匹配
}
```

---

## 内容修改追踪

```javascript
var isModified = false;
var origContent = '';
var isSettingContent = false;

editor.on('change', function() {
    if (isSettingContent) return;  // 忽略程序设置内容时的 change 事件
    if (!isModified && editor.getValue() !== origContent) {
        isModified = true;
        NativeBridge.onContentChanged();
    } else if (isModified && editor.getValue() === origContent) {
        isModified = false;
        NativeBridge.onContentReverted();
    }
});
```

- `isSettingContent` 标志防止 `editorSetContent` 触发误报
- 内容与原始内容对比，精确追踪修改状态

---

## 性能优化

1. **GPU 加速**: `.CodeMirror`, `.CodeMirror-scroll`, `.CodeMirror-sizer` 均设置 `will-change: transform; -webkit-transform: translateZ(0)`
2. **滚动优化**: `overscroll-behavior: none` 防止过度滚动
3. **ResizeObserver**: 监听编辑器容器大小变化，延迟 150ms 后 `editor.refresh()`
4. **多次 refresh**: 内容设置后分 0ms/100ms/300ms 三次 refresh，确保渲染完成
5. **RAF 节流**: 滚动条更新使用 `requestAnimationFrame` 节流

---

## 与 Acode 的对比

| 特性 | 本项目 | Acode |
|------|--------|-------|
| CodeMirror 版本 | **5** | **6**（新版本已迁移） |
| 架构 | WebView + 原生桥接 | Cordova + 插件系统 |
| 扩展性 | 硬编码功能 | 插件化架构 |
| LSP 支持 | 无 | 有 |
| 语法模式 | 30+ 内置 | 100+ 通过插件扩展 |
| 输入方式 | `contenteditable` | CodeMirror 6 原生 |
| 主题 | 2 个（default + dracula） | 数十个社区主题 |
| 文件管理 | 外部 Compose 实现 | 内置文件浏览器 |
| 终端 | 无 | 内置终端模拟器 |

### CodeMirror 5 vs 6 关键差异

| 方面 | CM5 | CM6 |
|------|-----|-----|
| API 风格 | 命令式 (`editor.setValue()`) | 函数式/状态驱动 (`view.dispatch()`) |
| 位置表示 | `{line, ch}` 对象 | 数字偏移量 |
| 模块化 | 全局 `CodeMirror` 对象 | ES6 模块导入 |
| 状态管理 | 可变状态 | 不可变状态 |
| 维护状态 | 维护模式（仅安全修复） | 活跃开发 |
| 性能 | 良好 | 更优（虚拟 DOM 渲染） |

---

## 升级到 CodeMirror 6 的注意事项

如果未来计划升级，需要重写以下部分：

1. **整个 `index.html`**: CM6 使用 ES6 模块，需要构建工具（Vite/esbuild）
2. **所有 JS 交互函数**: `editorSetValue()` → `view.dispatch()`, `editor.getValue()` → `view.state.doc.toString()`
3. **语法模式**: CM6 使用 `@codemirror/lang-*` 包，模式注册方式完全不同
4. **Addon 替换**: CM5 addon → CM6 Extension，API 完全不同
5. **搜索功能**: CM6 使用 `@codemirror/search` 包
6. **主题系统**: CM6 使用 `EditorView.theme()` 和 `ThemeExtension`
7. **NativeBridge 通信**: 基本可保留，但回调参数格式需调整