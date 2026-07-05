package zhiqiu.app.fileobservers.ui.screen.texteditor.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import zhiqiu.app.fileobservers.getPlatform
import zhiqiu.app.fileobservers.ui.component.AppDialog
import zhiqiu.app.fileobservers.ui.component.DialogTextButton
import zhiqiu.app.fileobservers.ui.component.DialogTitle

data class LanguageOption(
    val extension: String,
    val displayName: String
)

val LANGUAGE_OPTIONS = listOf(
    LanguageOption("", "Plain Text"),
    LanguageOption("js", "JavaScript"),
    LanguageOption("ts", "TypeScript"),
    LanguageOption("json", "JSON"),
    LanguageOption("html", "HTML"),
    LanguageOption("css", "CSS"),
    LanguageOption("xml", "XML"),
    LanguageOption("java", "Java"),
    LanguageOption("kt", "Kotlin"),
    LanguageOption("py", "Python"),
    LanguageOption("c", "C"),
    LanguageOption("cpp", "C++"),
    LanguageOption("cs", "C#"),
    LanguageOption("go", "Go"),
    LanguageOption("rs", "Rust"),
    LanguageOption("rb", "Ruby"),
    LanguageOption("php", "PHP"),
    LanguageOption("sql", "SQL"),
    LanguageOption("sh", "Shell"),
    LanguageOption("md", "Markdown"),
    LanguageOption("yaml", "YAML"),
    LanguageOption("diff", "Diff"),
    LanguageOption("scala", "Scala"),
    LanguageOption("gradle", "Groovy/Gradle"),
    LanguageOption("smali", "Smali"),
)

fun languageDisplayNameForExtension(ext: String): String =
    LANGUAGE_OPTIONS.find { it.extension == ext }?.displayName ?: "Plain Text"

internal fun isDesktopPlatform(): Boolean = !getPlatform().name.startsWith("Android")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSelector(
    currentLanguage: String,
    onLanguageSelected: (String) -> Unit
) {
    if (isDesktopPlatform()) {
        LanguageSelectorDialog(
            currentLanguage = currentLanguage,
            onLanguageSelected = onLanguageSelected
        )
        return
    }

    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            value = currentLanguage,
            onValueChange = {},
            readOnly = true,
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .widthIn(max = 120.dp),
            textStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedBorderColor = MaterialTheme.colorScheme.outline,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            singleLine = true
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            LANGUAGE_OPTIONS.forEach { lang ->
                DropdownMenuItem(
                    text = {
                        Text(
                            lang.displayName,
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 13.sp
                        )
                    },
                    onClick = {
                        onLanguageSelected(lang.extension)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun LanguageSelectorDialog(
    currentLanguage: String,
    onLanguageSelected: (String) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .clickable { showDialog = true }
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = currentLanguage,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Icon(
            imageVector = Icons.Default.ArrowDropDown,
            contentDescription = null,
            modifier = Modifier.padding(start = 2.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    if (showDialog) {
        AppDialog(
            onDismiss = { showDialog = false },
            title = { DialogTitle("Language") },
            buttons = {
                DialogTextButton(label = "Cancel", onClick = { showDialog = false })
            }
        ) {
            LANGUAGE_OPTIONS.forEach { lang ->
                val selected = lang.displayName == currentLanguage
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onLanguageSelected(lang.extension)
                            showDialog = false
                        }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = lang.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
