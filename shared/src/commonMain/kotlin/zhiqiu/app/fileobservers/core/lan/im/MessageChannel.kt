package zhiqiu.app.fileobservers.core.lan.im

import kotlinx.coroutines.flow.Flow
import zhiqiu.app.fileobservers.domain.model.LanDevice
import zhiqiu.app.fileobservers.domain.model.TextMessage

/**
 * 消息通道抽象接口
 *
 * 定义消息通信的标准接口，支持连接管理、消息收发和状态查询。
 * 设计时考虑兼容多种 IM SDK 实现（如腾讯 IM、环信、融云等）。
 */
interface MessageChannel {

    /**
     * 连接到目标设备
     *
     * @param targetDevice 目标设备信息
     * @return 连接是否成功
     */
    suspend fun connect(targetDevice: LanDevice): Boolean

    /**
     * 发送消息
     *
     * @param message 要发送的文本消息
     * @return 发送是否成功
     */
    suspend fun sendMessage(message: TextMessage): Boolean

    /**
     * 接收消息流
     *
     * @return 消息流，持续监听接收到的消息
     */
    fun receiveMessages(): Flow<TextMessage>

    /**
     * 断开连接
     */
    suspend fun disconnect()

    /**
     * 检查连接状态
     *
     * @return 是否已连接
     */
    fun isConnected(): Boolean
}
