# Tasks: 局域网聊天记录与聊天页增强

- [x] T-001 `LanChatStore.kt`：ChatHistory 模型 + load/append/delete/clear/protocol 持久化 API（复用 LanSettingsPersistence）
- [x] T-002 `LanEvent` 增加 `DeleteMessage` / `ClearConversation` / `ClearAllMessages` / `SetProtocol` / `RemoveTransfer`
- [x] T-003 `LanViewModel`：init 载入历史；收发消息落盘；事件处理；`deviceWithOverride`；`protocolOverridesView`；`LanViewModelHolder.current()`
- [x] T-004 `LanScreen`：移除自测图标；调试信息默认展开
- [x] T-005 `DeviceTransferScreen`：顶栏菜单（协议设置 / 清空会话）；气泡长按菜单（复制 / 删除）；文本 `SelectionContainer` 复制
- [x] T-006 `LanSettingsScreen`：清空所有聊天记录（确认弹窗）
- [x] T-007 新增 i18n 字符串（values / values-zh）
- [x] T-008 编译验证 `:shared:compileKotlinJvm` 通过（仅存量弃用警告）

> 实现完成，JVM 目标编译通过，相关文件 lint 0 错误。
