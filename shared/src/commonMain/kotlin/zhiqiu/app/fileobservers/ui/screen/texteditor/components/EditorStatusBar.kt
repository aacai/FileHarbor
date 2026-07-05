package zhiqiu.app.fileobservers.ui.screen.texteditor.components

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.editor_chars
import fileobserverskm.shared.generated.resources.editor_read_only
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorState
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorViewModel

@Composable
fun EditorStatusBar(
    state: TextEditorState,
    viewModel: TextEditorViewModel,
    showLanguageSelector: Boolean = true,
    fixedLanguageLabel: String? = null
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val cursor = state.cursorInfo
            StatusItem("Ln ${cursor.line}, Col ${cursor.column}")
            Spacer(modifier = Modifier.width(8.dp))
            StatusItem(stringResource(Res.string.editor_chars, cursor.charCount))
            Spacer(modifier = Modifier.width(8.dp))
            StatusItem(state.encoding)
            Spacer(modifier = Modifier.width(8.dp))

            // Language selector dropdown
            if (showLanguageSelector) {
                LanguageSelector(
                    currentLanguage = state.currentLanguage,
                    onLanguageSelected = { viewModel.setLanguage(it) }
                )
            } else if (fixedLanguageLabel != null) {
                StatusItem(fixedLanguageLabel)
            }

            if (state.isReadOnly) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    stringResource(Res.string.editor_read_only),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun StatusItem(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontSize = 11.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}