package zhiqiu.app.fileobservers.ui.screen.ai.model

object MessageDeleteHelper {

    fun isSearchResultMessage(message: AiMessage): Boolean {
        return message.role == AiRole.SYSTEM && message.content.startsWith("[联网搜索结果]")
    }

    /** 获取与目标消息同属一轮的一问一答（含联网搜索系统消息）。 */
    fun qaTurnMessageIds(messages: List<AiMessage>, messageId: String): List<String> {
        val index = messages.indexOfFirst { it.id == messageId }
        if (index < 0) return emptyList()

        return when (messages[index].role) {
            AiRole.ASSISTANT -> collectAssistantTurn(messages, index)
            AiRole.USER -> collectUserTurn(messages, index)
            AiRole.SYSTEM -> listOf(messageId)
        }
    }

    private fun collectAssistantTurn(messages: List<AiMessage>, assistantIndex: Int): List<String> {
        val ids = mutableListOf(messages[assistantIndex].id)
        var i = assistantIndex - 1
        while (i >= 0) {
            when (messages[i].role) {
                AiRole.USER -> {
                    ids.add(0, messages[i].id)
                    i--
                    while (i >= 0 && isSearchResultMessage(messages[i])) {
                        ids.add(0, messages[i].id)
                        i--
                    }
                    break
                }
                AiRole.SYSTEM -> {
                    if (isSearchResultMessage(messages[i])) {
                        ids.add(0, messages[i].id)
                        i--
                    } else break
                }
                AiRole.ASSISTANT -> break
            }
        }
        return ids
    }

    private fun collectUserTurn(messages: List<AiMessage>, userIndex: Int): List<String> {
        val ids = mutableListOf<String>()
        var i = userIndex - 1
        while (i >= 0 && isSearchResultMessage(messages[i])) {
            ids.add(0, messages[i].id)
            i--
        }
        ids.add(messages[userIndex].id)
        var j = userIndex + 1
        while (j < messages.size && messages[j].role == AiRole.ASSISTANT) {
            ids.add(messages[j].id)
            j++
        }
        return ids
    }

    fun canDeleteAsQaPair(messages: List<AiMessage>, messageId: String): Boolean {
        return qaTurnMessageIds(messages, messageId).size > 1
    }
}
