package zhiqiu.app.fileharbor.core.util

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import net.dongliu.apk.parser.parser.BinaryXmlParser
import net.dongliu.apk.parser.parser.ResourceTableParser
import net.dongliu.apk.parser.parser.XmlTranslator
import net.dongliu.apk.parser.struct.xml.XmlNodeStartTag
import net.dongliu.apk.parser.struct.resource.ResourcePackage
import net.dongliu.apk.parser.struct.resource.ResourceTable
import net.dongliu.apk.parser.struct.resource.TypeSpec
import zhiqiu.codeeditor.text.XmlPrettyPrinter

object AndroidResourceDecoder {

    private const val BINARY_XML_MAGIC = 0x00080003
    private const val ARSC_MAGIC = 0x00080001

    fun isBinaryXml(file: File): Boolean {
        if (!file.exists() || file.length() < 4) return false
        val ext = file.name.substringAfterLast('.', "").lowercase()
        if (ext != "xml") return false
        return runCatching {
                    file.inputStream().buffered().use { input ->
                        val bytes = ByteArray(4)
                        input.read(bytes)
                        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).int ==
                                BINARY_XML_MAGIC
                    }
                }
                .getOrDefault(false)
    }

    fun isArscFile(file: File): Boolean {
        if (!file.exists() || file.length() < 4) return false
        val ext = file.name.substringAfterLast('.', "").lowercase()
        if (ext != "arsc") return false
        return runCatching {
                    file.inputStream().buffered().use { input ->
                        val bytes = ByteArray(4)
                        input.read(bytes)
                        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).int == ARSC_MAGIC
                    }
                }
                .getOrDefault(false)
    }

    fun decodeBinaryXml(file: File, resourceTable: ResourceTable? = null): String =
            runCatching { decodeBinaryXml(file.readBytes(), resourceTable) }
                .getOrElse { e -> "Failed to decode binary XML: ${e.message}" }

    internal fun decodeBinaryXml(bytes: ByteArray, resourceTable: ResourceTable?): String =
            runCatching {
                val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
                val parser = BinaryXmlParser(buffer, resourceTable)
                // apk-parser 默认 Locales.any 会把引用展开为字符串内容；locale=null 才输出 @type/name
                if (resourceTable != null) {
                    runCatching {
                        val localeField = BinaryXmlParser::class.java.getDeclaredField("locale")
                        localeField.isAccessible = true
                        localeField.set(parser, null)
                    }
                }
                val typed = runCatching { BinaryXmlSchema(bytes).valuesByElement.iterator() }.getOrNull()
                val translator = object : XmlTranslator() {
                    override fun onStartTag(tag: XmlNodeStartTag) {
                        if (typed?.hasNext() == true) {
                            val values = typed.next()
                            tag.attributes.values().forEachIndexed { index, attribute ->
                                val actual = values.getOrNull(index) ?: return@forEachIndexed
                                AndroidRecompileGuard.renderPrimitive(actual.type, actual.data)?.let {
                                    attribute.value = it
                                }
                            }
                        }
                        super.onStartTag(tag)
                    }
                }
                parser.xmlStreamer = translator
                parser.parse()
                var xml = translator.xml
                if (resourceTable != null) {
                    val resMap = ResourceIdResolver.buildResourceMapFromTable(resourceTable)
                    xml = resolveResourceReferences(xml, resMap)
                }
                xml = resolveFlagAttributes(xml)
                // apk-parser 默认把属性挤在一行；格式化为缩进 + 多属性分行，便于阅读/编辑
                XmlPrettyPrinter.format(xml)
            }
                    .getOrElse { e -> "Failed to decode binary XML: ${e.message}" }

    // resourceId:0x7f… / @0x7f… / @7f… / ?0x… / ?7f…
    private val HEX_REF_PATTERN =
            Regex("""(?:resourceId:0x([0-9a-fA-F]{7,8}))|([?@])(?:0x)?([0-9a-fA-F]{7,8})\b""")

    private fun resolveResourceReferences(
            xml: String,
            resourceMap: Map<Int, ResourceInfo>
    ): String {
        // 仅把资源 ID 字面量映射为 @type/name 符号名，不展开为真实内容
        return HEX_REF_PATTERN.replace(xml) { match ->
            val resourceIdHex = match.groups[1]?.value
            val prefix: String
            val hexBody: String
            if (resourceIdHex != null) {
                prefix = "@"
                hexBody = resourceIdHex
            } else {
                prefix = match.groupValues[2]
                hexBody = match.groupValues[3]
            }
            val resId = runCatching { java.lang.Long.decode("0x$hexBody").toInt() }.getOrNull()
            val info = resId?.let { resourceMap[it] }
            if (info != null) "$prefix${info.typeName}/${info.entryName}" else match.value
        }
    }

    // AOSP ActivityInfo.CONFIG_* / attrs_manifest.xml configChanges 标志位
    private val CONFIG_CHANGE_FLAGS =
            listOf(
                    0x00000001L to "mcc",
                    0x00000002L to "mnc",
                    0x00000004L to "locale",
                    0x00000008L to "touchscreen",
                    0x00000010L to "keyboard",
                    0x00000020L to "keyboardHidden",
                    0x00000040L to "navigation",
                    0x00000080L to "orientation",
                    0x00000100L to "screenLayout",
                    0x00000200L to "uiMode",
                    0x00000400L to "screenSize",
                    0x00000800L to "smallestScreenSize",
                    0x00001000L to "density",
                    0x00002000L to "layoutDirection",
                    0x00004000L to "colorMode",
                    0x00008000L to "grammaticalGender",
                    0x08000000L to "resourcesUnused",
                    0x10000000L to "fontWeightAdjustment",
                    0x40000000L to "fontScale",
                    0x80000000L to "assetsPaths",
            )

    private val SOFT_INPUT_STATE_NAMES =
            mapOf(
                    0x0L to "stateUnspecified",
                    0x1L to "stateUnchanged",
                    0x2L to "stateHidden",
                    0x3L to "stateAlwaysHidden",
                    0x4L to "stateVisible",
                    0x5L to "stateAlwaysVisible",
            )

    private val SOFT_INPUT_ADJUST_NAMES =
            mapOf(
                    0x00L to "adjustUnspecified",
                    0x10L to "adjustResize",
                    0x20L to "adjustPan",
                    0x30L to "adjustNothing",
            )

    private val FLAG_ATTR_PATTERN =
            Regex("""([\w.-]+:)?(configChanges|windowSoftInputMode)\s*=\s*"(0[xX][0-9a-fA-F]+|\d+)""")

    private fun resolveFlagAttributes(xml: String): String =
            FLAG_ATTR_PATTERN.replace(xml) { match ->
                val attrName = match.groupValues[2]
                val value =
                        runCatching { java.lang.Long.decode(match.groupValues[3]) }
                                .getOrNull()
                                ?.and(0xffffffffL)
                                ?: return@replace match.value
                val formatted =
                        when (attrName) {
                            "configChanges" -> formatConfigChanges(value)
                            "windowSoftInputMode" -> formatWindowSoftInputMode(value)
                            else -> null
                        }
                if (formatted == null) match.value else "${match.groupValues[1]}$attrName=\"$formatted"
            }

    internal fun parseFlagValue(attribute: String, text: String): Int? {
        val names = when (attribute) {
            "configChanges" -> CONFIG_CHANGE_FLAGS.associate { (value, name) -> name to value.toInt() }
            "windowSoftInputMode" -> (SOFT_INPUT_STATE_NAMES + SOFT_INPUT_ADJUST_NAMES.filterKeys { it != 0L })
                .map { (value, name) -> name to value.toInt() }.toMap() + ("adjustUnspecified" to 0)
            else -> return null
        }
        var mask = 0
        val tokens = text.split('|').map(String::trim)
        if (attribute == "windowSoftInputMode" &&
            (tokens.count { it.startsWith("adjust") } > 1 || tokens.count { it.startsWith("state") } > 1)
        ) return null
        for (token in tokens) {
            mask = mask or (names[token] ?: AndroidRecompileGuard.integer(token) ?: return null)
        }
        return mask
    }

    private fun formatConfigChanges(value: Long): String? {
        val names = CONFIG_CHANGE_FLAGS.filter { value and it.first == it.first }.map { it.second }
        if (names.isEmpty()) return null
        val knownMask = CONFIG_CHANGE_FLAGS.fold(0L) { acc, flag -> acc or flag.first }
        return appendUnknownBits(names.joinToString("|"), value and knownMask.inv())
    }

    private fun formatWindowSoftInputMode(value: Long): String? {
        val state = SOFT_INPUT_STATE_NAMES[value and 0x0f] ?: return null
        val adjust = SOFT_INPUT_ADJUST_NAMES[value and 0xf0] ?: return null
        return appendUnknownBits("$adjust|$state", value and 0xffffff00L)
    }

    private fun appendUnknownBits(resolved: String, unknown: Long): String =
            if (unknown == 0L) resolved else "$resolved|0x${unknown.toString(16)}"

    fun decodeArsc(file: File): String =
            runCatching {
                val buffer = ByteBuffer.wrap(file.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
                val parser = ResourceTableParser(buffer)
                parser.parse()
                val resourceTable = parser.resourceTable
                buildArscText(resourceTable)
            }
                    .getOrElse { e -> "Failed to decode resources.arsc: ${e.message}" }

    private fun buildArscText(resourceTable: ResourceTable): String {
        val sb = StringBuilder()
        sb.appendLine("<?xml version=\"1.0\" encoding=\"utf-8\"?>")
        sb.appendLine("<!-- Decoded from resources.arsc -->")
        sb.appendLine("<resources>")

        // Iterate packages using known package IDs (0x7f=127 is standard app, 0x01=1 is system)
        for (pkgId in listOf(127, 1, 2, 3, 126, 125)) {
            val pkg: ResourcePackage? =
                    runCatching { resourceTable.getPackage(pkgId.toShort()) }.getOrNull()
            if (pkg == null) continue

            sb.appendLine()
            val pkgName = pkg.name ?: ""
            sb.appendLine(
                    "  <package name=\"${escapeXml(pkgName)}\" id=\"0x${Integer.toHexString(pkgId)}\">"
            )

            val typeSpecMap = pkg.typeSpecMap

            for ((typeId, typeSpec: TypeSpec) in typeSpecMap) {
                val typeName = typeSpec.name ?: "type_$typeId"

                sb.appendLine("    <type name=\"${escapeXml(typeName)}\">")

                val types = pkg.getTypes(typeId)
                if (types != null && types.isNotEmpty()) {
                    val type = types[0]
                    val offsets = type.offsets
                    for (i in offsets.indices) {
                        if (offsets[i] == -1L) continue
                        val entry = type.getResourceEntry(i) ?: continue
                        val entryName = entry.key ?: "entry_$i"
                        val resId = (pkgId shl 24) or (typeId.toInt() shl 16) or i
                        val hexId = "0x${Integer.toHexString(resId)}"
                        val valueStr =
                                runCatching {
                                            entry.toStringValue(resourceTable, Locale.getDefault())
                                        }
                                        .getOrNull()
                        val valueAttr =
                                if (!valueStr.isNullOrEmpty()) " value=\"${escapeXml(valueStr)}\""
                                else ""
                        sb.appendLine(
                                "      <public type=\"${escapeXml(typeName)}\" name=\"${escapeXml(entryName)}\" id=\"$hexId\"$valueAttr />"
                        )
                    }
                }

                sb.appendLine("    </type>")
            }

            sb.appendLine("  </package>")
        }

        sb.appendLine("</resources>")
        return sb.toString()
    }

    private fun escapeXml(text: String): String {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;")
    }
}
