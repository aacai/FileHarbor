package zhiqiu.app.fileobservers.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import zhiqiu.app.fileobservers.currentTimeMillis
import zhiqiu.codeeditor.EditorLanguage
import zhiqiu.codeeditor.EditorSession
import zhiqiu.codeeditor.text.LineSeparator
import zhiqiu.codeeditor.text.SelectionRange

/**
 * 编辑器会话持久化：重开同一个文件时回到上次的浏览位置，未保存的草稿不再随屏幕销毁而丢失。
 *
 * 沿用 [LanChatStore] 的惯例——全部会话编码成一个 JSON 存进单个键值行（Room 的
 * `SettingsPersistence`），读改写串行化避免并发覆盖。坐标越界、失效折叠都由编辑器库在应用
 * 会话时自行钳制（见 `EditorSession`），这里只负责存与取。
 */
@Serializable
data class StoredSelection(
    val startLine: Int,
    val startCol: Int,
    val endLine: Int,
    val endCol: Int,
    /** 列（盒）选区。默认值让升级前写下的旧行继续按线性选区解码。 */
    val columnar: Boolean = false,
)

@Serializable
data class EditorSessionEntry(
    val documentId: String,
    val cursorLine: Int = 0,
    val cursorColumn: Int = 0,
    val selection: StoredSelection? = null,
    val collapsedFoldStarts: List<Int> = emptyList(),
    /** [EditorLanguage] 的枚举名；用户没手动切过语言就为 null，重开时按扩展名重新探测。 */
    val language: String? = null,
    /** 仅随草稿一起生效：未保存的 LF/CRLF 选择。 */
    val lineSeparator: String? = null,
    val fileName: String = "",
    val lineCount: Int = 0,
    /** 未保存草稿全文；null 表示离开时没有改动。 */
    val draft: String? = null,
    val savedAt: Long = 0,
)

/**
 * 存储策略：条数与草稿体积的硬上限。纯函数，不碰磁盘，因此在 commonTest 里直接可验。
 *
 * 草稿是全文，写进设置表就是每行一条大字段；大文件的草稿既慢又可能撑爆存储，
 * 而且那份内容本来就更值得「保存」而不是「悄悄留着」。
 */
object EditorSessionPolicy {
    /** 保留的文档数上限，超出按最后访问时间淘汰。 */
    const val MAX_SESSIONS = 60

    /** 超过这个字符数就不存草稿：位置照样恢复，正文交给用户自己保存。 */
    const val MAX_DRAFT_CHARS = 512 * 1024

    fun sanitize(entry: EditorSessionEntry): EditorSessionEntry =
        if ((entry.draft?.length ?: 0) <= MAX_DRAFT_CHARS) {
            entry
        } else {
            entry.copy(draft = null)
        }

    fun prune(entries: Map<String, EditorSessionEntry>): Map<String, EditorSessionEntry> {
        if (entries.size <= MAX_SESSIONS) return entries
        return entries.values
            .sortedByDescending { it.savedAt }
            .take(MAX_SESSIONS)
            .associateBy { it.documentId }
    }
}

object EditorSessionStore {
    private const val KEY = "editor_sessions"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        prettyPrint = false
    }

    private val mutex = Mutex()

    /** 上次的会话；没有记录（首次打开）时返回 null。 */
    suspend fun load(documentId: String): EditorSessionEntry? =
        mutex.withLock { entries()[documentId] }

    /**
     * 一次读取同时拿到会话与草稿：屏幕据此决定走正常载入（只有浏览位置）
     * 还是草稿恢复（内容本身也没保存过）。
     */
    suspend fun peek(documentId: String): Pair<EditorSession, String?>? =
        load(documentId)?.let { EditorSessionPolicyCodec.toSession(it) to it.draft }

    /**
     * 写入一条会话。[draft] 传 null 表示这次离开没有未保存改动，同时清掉旧草稿——
     * 用户存盘后离开就该把基线交回磁盘那份，不能继续拿着过期草稿当「未保存」。
     */
    suspend fun store(
        documentId: String,
        session: EditorSession,
        draft: String?,
    ) {
        mutex.withLock {
            val entry =
                EditorSessionPolicy.sanitize(
                    EditorSessionPolicyCodec.encode(
                        documentId = documentId,
                        session = session,
                        draft = draft,
                        savedAt = currentTimeMillis(),
                    ),
                )
            write(entries() + (documentId to entry))
        }
    }

    /** 文件被删掉后清记录，免得会话表里长孤儿。 */
    suspend fun clear(documentId: String) {
        mutex.withLock {
            val map = entries()
            if (documentId in map) write(map - documentId)
        }
    }

    // 解析/序列化都发生在 Default：整表 JSON 带着草稿可以有几十 MB，
    // 放在组合线程上就是每次停笔后卡一下
    private suspend fun entries(): Map<String, EditorSessionEntry> =
        withContext(Dispatchers.Default) {
            EditorSessionPolicyCodec.decode(SettingsPersistence.load()[KEY].orEmpty(), json)
        }

    private suspend fun write(entries: Map<String, EditorSessionEntry>) {
        withContext(Dispatchers.Default) {
            val pruned = EditorSessionPolicy.prune(entries)
            if (pruned.isEmpty()) {
                SettingsPersistence.delete(KEY)
            } else {
                SettingsPersistence.save(KEY, EditorSessionPolicyCodec.encodeAll(pruned, json))
            }
        }
    }
}

/**
 * 会话身份：同一段编辑内容无论从哪个屏幕进去，都必须落到同一个键，否则「上次看到哪」会串档。
 */
object EditorDocuments {
    /** 便签（无文件路径）全局只有一份。 */
    const val NOTE = "note"

    /**
     * 磁盘文件。APK 内解出来的 XML 用「APK + 条目名」做键：解压出来的临时路径每次都不一样，
     * 按路径存等于每次都是新档。
     */
    fun file(
        filePath: String,
        sourceApkPath: String? = null,
        sourceEntryName: String? = null,
    ): String =
        if (sourceApkPath != null && sourceEntryName != null) {
            "apk!$sourceApkPath!$sourceEntryName"
        } else {
            "file!$filePath"
        }

    /** DEX 反汇编出来的 smali。 */
    fun smali(
        dexPath: String,
        className: String,
    ): String = "smali!$dexPath!$className"

    /** DEX 反编译出的 Java：两种反编译模式内容不同，键里要带上。 */
    fun java(
        dexPath: String,
        className: String,
        decompileType: String,
        jadxMode: String,
    ): String = "java!$dexPath!$className!$decompileType!$jadxMode"

    /** ARSC 资源表里某个 type 的生成 XML。 */
    fun arsc(
        arscPath: String,
        pkgId: Int,
        typeName: String,
    ): String = "arsc!$arscPath!$pkgId!$typeName"
}

/**
 * JSON 编解码：把库的 [EditorSession] 落成可跨版本读取的字段。
 *
 * 语言与换行符按枚举名存字符串，读到不认识的名字（库升级后删了某个模式）就当没设过，
 * 而不是让整条会话作废。
 */
object EditorSessionPolicyCodec {
    fun encode(
        documentId: String,
        session: EditorSession,
        draft: String?,
        savedAt: Long,
    ): EditorSessionEntry =
        EditorSessionEntry(
            documentId = documentId,
            cursorLine = session.cursorLine,
            cursorColumn = session.cursorColumn,
            selection =
                session.selection?.let {
                    StoredSelection(it.startLine, it.startCol, it.endLine, it.endCol, it.columnar)
                },
            collapsedFoldStarts = session.collapsedFoldStarts.sorted(),
            language = session.language?.name,
            lineSeparator = session.lineSeparator?.name,
            fileName = session.fileName,
            lineCount = session.lineCount,
            draft = draft,
            savedAt = savedAt,
        )

    fun toSession(entry: EditorSessionEntry): EditorSession =
        EditorSession(
            cursorLine = entry.cursorLine,
            cursorColumn = entry.cursorColumn,
            selection =
                entry.selection?.let {
                    SelectionRange(
                        it.startLine,
                        it.startCol,
                        it.endLine,
                        it.endCol,
                        it.columnar,
                    )
                },
            collapsedFoldStarts = entry.collapsedFoldStarts.toSet(),
            language = languageOf(entry.language),
            lineSeparator = separatorOf(entry.lineSeparator),
            fileName = entry.fileName,
            lineCount = entry.lineCount,
        )

    fun decode(
        raw: String,
        json: Json,
    ): Map<String, EditorSessionEntry> {
        if (raw.isBlank()) return emptyMap()
        val list =
            runCatching { json.decodeFromString<List<EditorSessionEntry>>(raw) }.getOrNull()
                ?: return emptyMap()
        return list.associateBy { it.documentId }
    }

    fun encodeAll(
        entries: Map<String, EditorSessionEntry>,
        json: Json,
    ): String = json.encodeToString(entries.values.toList())

    private fun languageOf(name: String?): EditorLanguage? {
        if (name.isNullOrBlank()) return null
        return runCatching { EditorLanguage.valueOf(name) }.getOrNull()
    }

    private fun separatorOf(name: String?): LineSeparator? {
        if (name.isNullOrBlank()) return null
        return runCatching { LineSeparator.valueOf(name) }.getOrNull()
    }
}
