# FileHarbor

Kotlin Multiplatform + Compose 文件管理器，支持 Android 与 Desktop。

## 功能

- 本地文件浏览、编辑、搜索、排序、批量操作
- 压缩包预览与编辑，APK / DEX / ARSC / SO 查看
- 内置代码编辑器，支持多语言语法高亮
- FTP / SFTP / WebDAV 网络挂载
- FTP / WebDAV 局域网共享
- 图片预览、文本对比、AI 助手等工具

## 主要模块

- `shared`：共用业务、UI 与平台接口
- `androidApp` / `desktopApp`：平台入口
- `codeeditor`：Compose 代码编辑器子模块
- `okui`：UI 组件子模块
