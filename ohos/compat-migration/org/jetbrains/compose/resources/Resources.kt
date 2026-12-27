package org.jetbrains.compose.resources

import androidx.compose.runtime.Composable

class StringResource(val en: String, val zh: String) {
    companion object {
        var locale: String = "zh"
    }
    fun resolve(): String = if (locale == "zh") zh else en
}

fun getString(resource: StringResource, vararg formatArgs: Any?): String {
    val raw = resource.resolve()
    if (formatArgs.isEmpty()) return raw
    var result = Regex("%(\\d+)\\$[sd]").replace(raw) { m ->
        val idx = m.groupValues[1].toIntOrNull()?.minus(1) ?: -1
        if (idx in formatArgs.indices) formatArgs[idx].toString() else m.value
    }
    var i = 0
    result = Regex("%[sd]").replace(result) { m ->
        if (i < formatArgs.size) formatArgs[i++].toString() else m.value
    }
    return result
}

@Composable
fun stringResource(resource: StringResource, vararg formatArgs: Any?): String =
    getString(resource, *formatArgs)
