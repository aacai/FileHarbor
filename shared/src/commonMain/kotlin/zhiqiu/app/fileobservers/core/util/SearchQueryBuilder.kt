package zhiqiu.app.fileobservers.core.util

import zhiqiu.app.fileobservers.ui.screen.ai.model.AiMessage
import zhiqiu.app.fileobservers.ui.screen.ai.model.AiRole

object SearchQueryBuilder {

    private val PRONOUNS = listOf(
        "他们", "她们", "它们", "这位", "那位", "这个", "那个", "这人", "那人",
        "上述", "上面", "刚才", "之前", "此前", "他", "她", "它", "其", "该"
    )

    private val CONTINUATION_MARKERS = listOf(
        "呢", "继续", "还有", "另外", "再说", "那么", "然后呢", "后来"
    )

    private val GENERIC_HEADS = setOf(
        "最新", "今天", "现在", "最近", "当前", "什么", "怎么", "为什么", "如何",
        "能否", "可以", "是不是", "有没有", "请", "帮", "我", "你"
    )

    private val STOP_WORDS = setOf(
        "一个", "什么", "怎么", "为什么", "如何", "是否", "是不是", "能不能",
        "可以", "请问", "告诉", "介绍", "了解", "知道", "查询", "搜索", "帮我",
        "的人", "的事", "的话", "相关", "关于", "最新", "目前", "现在", "今天"
    )

    fun build(text: String, priorMessages: List<AiMessage>): String {
        val cleaned = cleanQuery(text)
        if (priorMessages.isEmpty() || !needsContext(cleaned, priorMessages)) {
            return cleaned
        }
        val subject = extractConversationSubject(priorMessages) ?: return cleaned
        val resolved = resolveWithSubject(cleaned, subject)
        AppLogger.logger.d(tag = "SearchQueryBuilder") {
            "context resolve: '$cleaned' + subject='$subject' -> '$resolved'"
        }
        return resolved.ifBlank { cleaned }
    }

    private fun needsContext(query: String, priorMessages: List<AiMessage>): Boolean {
        if (priorMessages.none { it.role == AiRole.USER || it.role == AiRole.ASSISTANT }) {
            return false
        }
        if (PRONOUNS.any { query.contains(it) }) return true
        if (CONTINUATION_MARKERS.any { query.contains(it) } && query.length <= 20) return true
        if (query.length <= 14 && lacksStandaloneTopic(query)) return true
        return false
    }

    private fun lacksStandaloneTopic(query: String): Boolean {
        val head = Regex("^([\\u4e00-\\u9fa5A-Za-z·・]{2,10})").find(query)?.groupValues?.get(1) ?: return true
        if (head in GENERIC_HEADS) return true
        if (STOP_WORDS.any { head.contains(it) }) return true
        return query.length <= 8
    }

    private fun extractConversationSubject(messages: List<AiMessage>): String? {
        val recent = messages
            .filter { it.role == AiRole.USER || it.role == AiRole.ASSISTANT }
            .takeLast(6)
            .reversed()

        for (msg in recent) {
            val subject = when (msg.role) {
                AiRole.USER -> extractFromUserMessage(msg.content)
                AiRole.ASSISTANT -> extractFromAssistantMessage(msg.content)
                else -> null
            }
            if (!subject.isNullOrBlank()) return subject
        }
        return null
    }

    private fun extractFromUserMessage(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return null

        Regex("[「『\"']([^」』\"']{2,20})[」』\"']").find(trimmed)?.groupValues?.get(1)?.let {
            return normalizeSubject(it)
        }

        val questionPatterns = listOf(
            Regex("^(.{2,12}?)(是一个|是什么|是谁|是什么样的|怎么样|如何|能不能|可不可以|算不算)"),
            Regex("^(.{2,12}?)[的是有在]")
        )
        for (pattern in questionPatterns) {
            pattern.find(trimmed)?.groupValues?.get(1)?.let { candidate ->
                normalizeSubject(candidate)?.let { return it }
            }
        }

        Regex("^([\\u4e00-\\u9fa5A-Za-z·・\\s]{2,12})").find(trimmed)?.groupValues?.get(1)?.let {
            normalizeSubject(it)?.let { subject -> return subject }
        }
        return null
    }

    private fun extractFromAssistantMessage(text: String): String? {
        val snippet = text.lines()
            .firstOrNull { it.isNotBlank() }
            ?.replace(Regex("[#*`>\\-\\d.\\[\\]]"), " ")
            ?.trim()
            ?.take(120)
            ?: return null

        extractFromUserMessage(snippet)?.let { return it }

        Regex("[「『\"']([^」』\"']{2,20})[」』\"']").find(snippet)?.groupValues?.get(1)?.let {
            return normalizeSubject(it)
        }

        return Regex("[\\u4e00-\\u9fa5A-Za-z·・]{2,8}")
            .findAll(snippet)
            .map { it.value }
            .mapNotNull { normalizeSubject(it) }
            .firstOrNull()
    }

    private fun normalizeSubject(raw: String): String? {
        var s = raw.trim()
            .replace(Regex("\\s+"), "")
            .trim('，', '。', '、', '：', ':', '？', '?', '！', '!')

        val stripPrefixes = listOf("介绍一下", "介绍", "说说", "讲讲", "聊聊", "关于", "请问")
        for (prefix in stripPrefixes.sortedByDescending { it.length }) {
            if (s.startsWith(prefix)) {
                s = s.removePrefix(prefix)
            }
        }

        if (s.length !in 2..12) return null
        if (s in STOP_WORDS || s in GENERIC_HEADS) return null
        if (STOP_WORDS.any { s == it || s.endsWith(it) && s.length <= 4 }) return null
        return s
    }

    private fun resolveWithSubject(query: String, subject: String): String {
        var result = query
        for (pronoun in PRONOUNS.sortedByDescending { it.length }) {
            result = result.replace(pronoun, subject)
        }

        result = cleanQuery(result)
        result = result
            .replace(Regex("(是一个|是不是|是否是|算不算|属不属于|有没有|能不能)"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        if (!result.contains(subject)) {
            result = "$subject $result".trim()
        }

        result = result.replace("$subject $subject", subject)
        return result.take(50).trim()
    }

    private fun cleanQuery(text: String): String {
        var query = text.trim()
        val prefixes = listOf(
            "请帮我查一下", "请帮我搜索", "请帮我", "帮我查一下", "帮我搜索", "帮我",
            "请问", "能不能", "可以", "我想知道", "我想了解", "我想", "告诉我",
            "查一下", "搜索一下", "搜一下", "联网查", "联网搜索"
        )
        val suffixes = listOf("吗", "呢", "吧", "？", "?")
        for (prefix in prefixes.sortedByDescending { it.length }) {
            if (query.startsWith(prefix)) {
                query = query.removePrefix(prefix).trim()
                break
            }
        }
        for (suffix in suffixes) {
            if (query.endsWith(suffix)) {
                query = query.removeSuffix(suffix).trim()
            }
        }
        return query.ifBlank { text.trim() }
    }
}
