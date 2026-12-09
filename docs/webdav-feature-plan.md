# WebDAV 挂载功能规划

## 目标

在现有“网络挂载”体系中新增 WebDAV / WebDAVs 挂载：

1. 用户可自行填写远端地址、认证信息、远端路径并测试连接。
2. 用户可在文件列表中浏览、打开、上传、下载、重命名、删除、新建目录。
3. 已接入的 LAN 对端可通过本机代理访问该挂载内容（默认只读，写入需显式授权）。
4. 文件 item 对话框与文案同步适配，避免把远端文件当本地文件处理。

## 现状

- 挂载实体 `FtpMountEntity` 已包含 `protocol/host/port/username/password/root_path/display_name`，可复用承载 WebDAV 配置，无需立即改表。
- 路径格式 `protocol://mountId/remotePath`，解析在 `FtpPathUtils`。
- 上传/下载方向由 `TransferSemantics` 根据路径判定。
- 已有 Ktor CIO client，可自定义 `PROPFIND/MKCOL/MOVE/DELETE/PUT/GET`。
- 无 WebDAV 代码、无 OkHttp。

## 阶段划分

### 阶段 1：路径与表单

- `FtpPathUtils` 正则扩展为 `ftp|sftp|webdav|webdavs`。
- `AddFtpMountDialog` 增加协议选项，WebDAV 模式下 host 作为完整 base URL，rootPath 作为挂载根路径。
- `FtpMountRepository` 补 `update`，支持编辑已有挂载。
- 中英文文案同步新增 WebDAV 相关字符串。

### 阶段 2：WebDAV 客户端

新增 `core/webdav/WebDavClientManager`：

- `testConnection`：OPTIONS / PROPFIND 根路径。
- `listFiles`：PROPFIND Depth:1，解析 multistatus 为 `FileInfo`。
- `downloadFile`：GET + 进度。
- `uploadFile`：PUT + 进度。
- `mkdir`：MKCOL。
- `delete`：DELETE。
- `rename/move`：MOVE + Destination。
- 认证：Basic（用户名/密码），Digest 后续扩展。

### 阶段 3：文件列表与文件操作

- `FileManagerViewModel.loadFtpFiles` 按 mount.protocol 分派到 WebDAV client。
- `FileOperationManager` 上传/下载分派支持 WebDAV 四象限。
- 远程文件打开/编辑复用“先下载到临时文件，再回传”的 resolver 链路。
- 文件 item 对话框：`isFtp` 判断扩展为远端判断，隐藏本地专用操作，保留上传/下载语义。

### 阶段 4：对端访问

- 在 `HttpFileServer` 增加 `/dav/{mountId}/...` 代理路由。
- 复用 LAN 配对、TLS、设备鉴权。
- 默认只读，写入需用户显式开启。
- LAN 发现广播新增能力标记。

### 阶段 5：测试与验收

- 路径解析、传输方向、WebDAV client MockEngine 单测。
- Room migration/兼容测试。
- FileActionDialogs UI 测试。
- Android/Desktop 手测：挂载、浏览、上传、下载、重命名、删除；对端通过代理访问。

## 风险

- Basic 明文凭证依赖 HTTPS；HTTP 场景需提示。
- `PROPFIND` XML 命名空间复杂，不应用正则硬解析。
- Android 默认禁止明文 HTTP，需优先 HTTPS 或配置 network security config。
- 对端代理默认只读，避免配对设备误改远端数据。

## 实施状态

- 已完成：阶段 1（路径/表单/Repository update）、阶段 2（WebDAV client）、阶段 3（列表/上传下载/编辑回写）、阶段 4 的对话框与文案部分。
- 待完成：阶段 4 的 LAN 对端代理路由（`/fh/dav/{mountId}/...`）及 LAN 发现能力标记。
- 验证：`./gradlew :shared:compileKotlinJvm` 构建通过。
