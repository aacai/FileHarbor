package zhiqiu.app.fileobservers.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import zhiqiu.app.fileobservers.domain.model.TextMessage

/**
 * 局域网聊天记录持久化存储。
 * 复用现有 LanSettingsPersistence 键值存储，将全部会话序列化成一个 JSON 存于单一键。
 * 会话按对端设备 id（peerId）分桶，并记录每个对端的连接协议覆盖。
 */
@Serializable
data class ChatHistory(
    val conversations: Map<String, List<TextMessage>> = emptyMap(),
    val protocols: Map<String, String> = emptyMap()
)

object LanChatStore {
    private const val KEY = "lan_chat_history"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        prettyPrint = false
    }

    private val mutex = Mutex()
    private var cache: ChatHistory? = null

    private suspend fun ensureLoaded() {
        if (cache == null) {
            cache = runCatching {
                val raw = LanSettingsPersistence.load()[KEY].orEmpty()
                if (raw.isBlank()) ChatHistory() else json.decodeFromString(ChatHistory.serializer(), raw)
            }.getOrDefault(ChatHistory())
        }
    }

    private suspend fun persist() {
        val c = cache ?: ChatHistory()
        LanSettingsPersistence.save(KEY, json.encodeToString(ChatHistory.serializer(), c))
    }

    /** 载入全部会话（首次访问时从磁盘读取） */
    suspend fun load(): ChatHistory = mutex.withLock {
        ensureLoaded()
        cache!!
    }

    /** 全部消息扁平列表（用于刷新内存态） */
    suspend fun allMessages(): List<TextMessage> = mutex.withLock {
        ensureLoaded()
        cache!!.conversations.values.flatten()
    }

    /** 读取某对端的连接协议覆盖（null 表示未设定，沿用发现到的协议） */
    suspend fun getProtocol(peerId: String): String? = mutex.withLock {
        ensureLoaded()
        cache!!.protocols[peerId]
    }

    /** 设定某对端的连接协议覆盖 */
    suspend fun setProtocol(peerId: String, protocol: String) = mutex.withLock {
        ensureLoaded()
        cache = cache!!.copy(protocols = cache!!.protocols + (peerId to protocol))
        persist()
    }

    /** 追加（或更新）一条消息到指定对端会话 */
    suspend fun appendMessage(peerId: String, msg: TextMessage) = mutex.withLock {
        ensureLoaded()
        val list = (cache!!.conversations[peerId] ?: emptyList())
            .filter { it.messageId != msg.messageId } + msg
        cache = cache!!.copy(conversations = cache!!.conversations + (peerId to list))
        persist()
    }

    /** 删除指定对端会话中的某条消息 */
    suspend fun deleteMessage(peerId: String, messageId: String) = mutex.withLock {
        ensureLoaded()
        val list = (cache!!.conversations[peerId] ?: emptyList())
            .filter { it.messageId != messageId }
        cache = cache!!.copy(conversations = cache!!.conversations + (peerId to list))
        persist()
    }

    /** 清空指定对端的全部聊天记录 */
    suspend fun clearConversation(peerId: String) = mutex.withLock {
        ensureLoaded()
        cache = cache!!.copy(conversations = cache!!.conversations - peerId)
        persist()
    }

    /** 清空所有聊天记录 */
    suspend fun clearAll() = mutex.withLock {
        cache = ChatHistory()
        persist()
    }
}
