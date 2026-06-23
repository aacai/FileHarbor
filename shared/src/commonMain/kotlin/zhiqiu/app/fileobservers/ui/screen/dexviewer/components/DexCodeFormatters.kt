package zhiqiu.app.fileobservers.ui.screen.dexviewer.components

fun formatType(type: String): String {
    return when {
        type == "V" -> "void"
        type == "Z" -> "boolean"
        type == "B" -> "byte"
        type == "C" -> "char"
        type == "S" -> "short"
        type == "I" -> "int"
        type == "J" -> "long"
        type == "F" -> "float"
        type == "D" -> "double"
        type.startsWith("L") && type.endsWith(";") ->
            type.removePrefix("L").removeSuffix(";").replace('/', '.')
        type.startsWith("[") -> "${formatType(type.removePrefix("["))}[]"
        else -> type
    }
}

fun formatAccessFlags(access: Int): String {
    val flags = mutableListOf<String>()
    if (access and 0x1 != 0) flags.add("public")
    if (access and 0x2 != 0) flags.add("private")
    if (access and 0x4 != 0) flags.add("protected")
    if (access and 0x8 != 0) flags.add("static")
    if (access and 0x10 != 0) flags.add("final")
    if (access and 0x20 != 0) flags.add("synchronized")
    if (access and 0x40 != 0) flags.add("volatile")
    if (access and 0x80 != 0) flags.add("transient")
    if (access and 0x200 != 0) flags.add("interface")
    if (access and 0x400 != 0) flags.add("abstract")
    if (access and 0x1000 != 0) flags.add("synthetic")
    if (access and 0x20 != 0 && access and 0x8 == 0) flags.remove("synchronized")
    return flags.joinToString(" ")
}
