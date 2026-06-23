package zhiqiu.app.fileobservers.ui.screen.dexviewer.components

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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
        Surface(
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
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
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = fullClassName,
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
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
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp)
    )
}

@Composable
private fun CodeLine(text: String, indent: Int = 0) {
    Text(
        text = "  ".repeat(indent) + text,
        style = MaterialTheme.typography.bodySmall,
        fontFamily = FontFamily.Monospace,
        modifier = Modifier.padding(start = 16.dp, top = 2.dp, bottom = 2.dp)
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
            Text(
                text = "$modifier ",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 12.sp
            )
        }
        Text(
            text = typeStr,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.tertiary,
            fontSize = 12.sp
        )
        Text(
            text = " ${field.name}",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp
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
            Text(
                text = "$modifier ",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 12.sp
            )
        }
        Text(
            text = returnStr,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.tertiary,
            fontSize = 12.sp
        )
        Text(
            text = " ${method.name}($paramStr)",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp
        )
    }
}
