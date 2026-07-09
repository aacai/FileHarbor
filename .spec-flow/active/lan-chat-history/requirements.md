# Requirements: 局域网聊天记录与聊天页增强

## 功能需求
- **FR-1 持久化聊天记录**：发送与接收的文本消息落盘，按 peerId 分桶；ViewModel 初始化时载入到 `state.messages`。
- **FR-2 账号名身份**：发送方设备名取 `SettingsRepository.lanDeviceName`；系统提示类消息（收发方均为本机）不计入任何对端会话、不持久化。
- **FR-3 设置页清空全部**：`LanSettingsScreen` 增加「清空所有聊天记录」项，弹确认框后调用 `LanChatStore.clearAll()`，并通知已存在的 ViewModel 清空内存态。
- **FR-4 聊天页协议设置**：顶部 `⋮` 菜单提供「连接协议」子项，可选 HTTP / HTTPS，按 peerId 持久化覆盖，作用于后续文件传输 scheme。
- **FR-5 删除单条消息**：聊天页长按消息气泡 → 菜单含「删除」，按 messageId 从内存与磁盘移除。
- **FR-6 清空与某人会话**：顶部菜单「清空与 TA 的聊天记录」→ 确认后删除该 peerId 的全部消息。
- **FR-7 文本复制**：文本气泡包 `SelectionContainer` 支持选取与复制；长按菜单额外提供「复制」整条；长按需可选取部分文本复制。
- **FR-8 发现页**：移除顶栏自测（BugReport）图标；`LanDebugSection` 默认展开。

## 兼容性 / i18n
- 新增文案全部接入 `strings.xml`（values / values-zh）。
- 存储层沿用 `expect/actual` 的 `LanSettingsPersistence`，无需新增平台代码。

## 验收
- 重启应用后聊天记录仍在；设置页可清空全部；聊天页可删单条 / 清会话 / 设协议 / 复制文本。
- `./gradlew :shared:compileKotlinJvm` 通过。
