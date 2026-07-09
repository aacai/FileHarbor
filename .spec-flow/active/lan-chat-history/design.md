# Design: 局域网聊天记录与聊天页增强

## 存储模型
新增 `data/LanChatStore.kt`（commonMain，object）：
- 序列化容器 `ChatHistory(conversations: Map<peerId, List<TextMessage>>, protocols: Map<peerId, String>)`（`@Serializable`，复用 `TextMessage`/`LanDevice` 既有可序列化定义）。
- 持久化：经 `LanSettingsPersistence.load/save`，键 `lan_chat_history`，JSON 字符串。
- 内部 `Mutex` 保护内存缓存 `cache`，提供 `load / allMessages / appendMessage / deleteMessage / clearConversation / clearAll / getProtocol / setProtocol`（均 suspend）。

## ViewModel 交互（`LanViewModel`）
- `init` 中 `viewModelScope.launch { loadChatHistory() }`：载入全部消息到 `state.messages`，载入协议覆盖到 `protocolOverrides: MutableMap`。
- 收消息（`subscribeWebSocketMessages`）/ 发消息成功（`handleSendMessage`）：调用 `persistMessage(msg)`，按 `peerIdOf(msg)` 落盘（系统消息返回 null 不存）。
- 新增事件：`DeleteMessage(peerId, messageId)`、`ClearConversation(peerId)`、`ClearAllMessages`、`SetProtocol(peerId, protocol)`。
- `deviceWithOverride(device)`：若 `protocolOverrides` 含该 peerId 则替换 `protocol`，供 `handleConnectToDevice` / `handleSendFile` 使用。
- `LanViewModelHolder` 增加 `current(): LanViewModel?` 供设置页在实例已存在时通知清空。

## UI 改动
- **LanScreen**：删除 `BugReport` 自测 `IconButton` 及其 import；`debugExpanded` 初值 `true`。
- **DeviceTransferScreen**：
  - 顶栏 `⋮` 改为 `DropdownMenu`：含「连接协议」分段（HTTP/HTTPS，显示当前）、「清空与 TA 的聊天记录」（二次确认 `AlertDialog`）。
  - `TextBubbleRow` / `FileBubbleRow` 外包 `Box`，内层 `SelectionContainer{ Text }` 支持选取复制；`combinedClickable(onLongClick)` 触发同气泡 `DropdownMenu`（复制 / 删除）。
  - 发送文本时，若用户设定过协议，`peer` 经 `deviceWithOverride` 应用后传入。
- **LanSettingsScreen**：新增「聊天记录」分区与「清空所有聊天记录」`FilledTonalButton`（错误色），确认后 `LanChatStore.clearAll()` + `LanViewModelHolder.current()?.onEvent(ClearAllMessages)`。

## i18n 新增键
`lan_chat_protocol` / `lan_chat_protocol_http` / `lan_chat_protocol_https` / `lan_chat_clear_conversation` / `lan_chat_clear_all` / `lan_chat_clear_all_confirm` / `lan_chat_delete_message` / `lan_chat_copy` / `lan_debug_info`。均补 values 与 values-zh。
