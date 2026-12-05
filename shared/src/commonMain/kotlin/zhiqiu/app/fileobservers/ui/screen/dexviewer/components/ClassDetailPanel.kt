package zhiqiu.app.fileobservers.ui.screen.dexviewer.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import zhiqiu.app.fileobservers.core.util.DexClassInfo
import zhiqiu.app.fileobservers.core.util.DexFieldInfo
import zhiqiu.app.fileobservers.core.util.DexMethodInfo

@Composable
fun ClassDetailPanel(
    cls: DexClassInfo,
    onBack: () -> Unit
) {
    val fullClassName = cls.name
        .removePrefix("L")
        .removeSuffix(";")
        .replace('/', '.')

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = OinkTheme.colors.accent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            BasicText(
                text = fullClassName,
                style = OinkTheme.textStyles.label.copy(fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current)
            )
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            if (cls.superClass != null) {
                item {
                    SectionHeader("Super Class")
                    CodeLine(
                        cls.superClass!!.removePrefix("L").removeSuffix(";").replace('/', '.'),
                        indent = 1
                    )
                }
            }

            if (cls.interfaces.isNotEmpty()) {
                item { SectionHeader("Interfaces") }
                items(cls.interfaces) { iface ->
                    CodeLine(
                        iface.removePrefix("L").removeSuffix(";").replace('/', '.'),
                        indent = 1
                    )
                }
            }

            if (cls.fields.isNotEmpty()) {
                item { SectionHeader("Fields") }
                items(cls.fields) { field -> FieldLine(field) }
            }

            if (cls.methods.isNotEmpty()) {
                item { SectionHeader("Methods") }
                items(cls.methods) { method -> MethodLine(method) }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    BasicText(
        text = title,
        modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp),
        style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.accent, fontWeight = FontWeight.Bold)
    )
}

@Composable
private fun CodeLine(text: String, indent: Int = 0) {
    BasicText(
        text = "  ".repeat(indent) + text,
        modifier = Modifier.padding(start = 16.dp, top = 2.dp, bottom = 2.dp),
        style = OinkTheme.textStyles.caption.copy(fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current)
    )
}

@Composable
private fun FieldLine(field: DexFieldInfo) {
    val typeStr = formatType(field.type)
    val modifier = formatAccessFlags(field.access)
    Row(
        modifier = Modifier.padding(start = 16.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (modifier.isNotEmpty()) {
            BasicText(
                text = "$modifier ",
                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.accent, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
            )
        }
        BasicText(
            text = typeStr,
            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.accent, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        )
        BasicText(
            text = " ${field.name}",
            style = OinkTheme.textStyles.caption.copy(fontSize = 12.sp, fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current)
        )
    }
}

@Composable
private fun MethodLine(method: DexMethodInfo) {
    val returnStr = formatType(method.returnType)
    val paramStr = method.parameterTypes.joinToString(", ") { formatType(it) }
    val modifier = formatAccessFlags(method.access)
    Row(
        modifier = Modifier.padding(start = 16.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (modifier.isNotEmpty()) {
            BasicText(
                text = "$modifier ",
                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.accent, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
            )
        }
        BasicText(
            text = returnStr,
            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.accent, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        )
        BasicText(
            text = " ${method.name}($paramStr)",
            style = OinkTheme.textStyles.caption.copy(fontSize = 12.sp, fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current)
        )
    }
}
