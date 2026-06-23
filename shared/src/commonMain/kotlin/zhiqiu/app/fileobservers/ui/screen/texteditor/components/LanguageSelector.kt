package zhiqiu.app.fileobservers.ui.screen.texteditor.components

import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSelector(
    currentLanguage: String,
    onLanguageSelected: (String) -> Unit
) {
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
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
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
