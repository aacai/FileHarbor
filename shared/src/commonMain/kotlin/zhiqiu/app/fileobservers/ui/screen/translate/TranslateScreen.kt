package zhiqiu.app.fileobservers.ui.screen.translate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import zhiqiu.app.fileobservers.ui.component.ProgressOverlay
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.launch
import zhiqiu.app.fileobservers.core.util.TranslateProvider
import zhiqiu.app.fileobservers.core.util.TranslateProviders
import zhiqiu.app.fileobservers.core.util.TranslateUtils
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.translate_action
import fileobserverskm.shared.generated.resources.translate_auto
import fileobserverskm.shared.generated.resources.translate_chars
import fileobserverskm.shared.generated.resources.translate_clear
import fileobserverskm.shared.generated.resources.translate_copy
import fileobserverskm.shared.generated.resources.translate_input_hint
import fileobserverskm.shared.generated.resources.translate_result
import fileobserverskm.shared.generated.resources.translate_result_placeholder
import fileobserverskm.shared.generated.resources.translate_service
import fileobserverskm.shared.generated.resources.translate_source
import fileobserverskm.shared.generated.resources.translate_swap
import fileobserverskm.shared.generated.resources.translate_target
import fileobserverskm.shared.generated.resources.translate_title
import org.jetbrains.compose.resources.stringResource

class TranslateScreen : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val settingsRepository = LocalSettingsRepository.current
        TranslateScreenContent(
            onBack = { navigator.pop() },
            settingsRepository = settingsRepository
        )
    }
}

data class LanguageOption(val code: String, val displayName: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranslateScreenContent(
    onBack: () -> Unit,
    settingsRepository: SettingsRepository
) {
    val languages = remember {
        listOf(
            LanguageOption("zh-CN", "中文"),
            LanguageOption("en", "English"),
            LanguageOption("ja", "日本語"),
            LanguageOption("ko", "한국어"),
            LanguageOption("fr", "Français"),
            LanguageOption("de", "Deutsch"),
            LanguageOption("es", "Español"),
            LanguageOption("ru", "Русский"),
            LanguageOption("pt", "Português"),
            LanguageOption("it", "Italiano"),
            LanguageOption("ar", "العربية"),
        )
    }

    val savedSourceLang by settingsRepository.translateSourceLang.collectAsState(initial = SettingsRepository.VALUE_TRANSLATE_SOURCE_LANG_DEFAULT)
    val savedTargetLang by settingsRepository.translateTargetLang.collectAsState(initial = SettingsRepository.VALUE_TRANSLATE_TARGET_LANG_DEFAULT)
    val savedProviderId by settingsRepository.translateProvider.collectAsState(initial = SettingsRepository.VALUE_TRANSLATE_PROVIDER_DEFAULT)

    var sourceLang by remember {
        mutableStateOf(languages.find { it.code == savedSourceLang } ?: languages[1])
    }
    var targetLang by remember {
        mutableStateOf(languages.find { it.code == savedTargetLang } ?: languages[0])
    }
    var providerId by remember { mutableStateOf(savedProviderId) }
    var sourceText by remember { mutableStateOf("") }
    var translatedText by remember { mutableStateOf("") }
    var isTranslating by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    val providers = remember { TranslateProviders.all }
    val currentProvider = remember(providerId) {
        providers.firstOrNull { it.id == providerId } ?: providers.first()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.translate_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "back")
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            val isWide = maxWidth >= 600.dp

            Column(modifier = Modifier.fillMaxWidth()) {
                ProviderSelector(
                    providers = providers,
                    selected = currentProvider,
                    onSelected = {
                        providerId = it.id
                        scope.launch { settingsRepository.setTranslateProvider(it.id) }
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LanguageSelector(
                        label = stringResource(Res.string.translate_source),
                        languages = languages,
                        selected = sourceLang,
                        onSelected = {
                            sourceLang = it
                            scope.launch { settingsRepository.setTranslateSourceLang(it.code) }
                        },
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = {
                            val temp = sourceLang
                            sourceLang = targetLang
                            targetLang = temp
                            scope.launch {
                                settingsRepository.setTranslateSourceLang(sourceLang.code)
                                settingsRepository.setTranslateTargetLang(targetLang.code)
                            }
                            if (translatedText.isNotBlank()) {
                                sourceText = translatedText
                                translatedText = ""
                            }
                        }
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = stringResource(Res.string.translate_swap))
                    }

                    LanguageSelector(
                        label = stringResource(Res.string.translate_target),
                        languages = languages,
                        selected = targetLang,
                        onSelected = {
                            targetLang = it
                            scope.launch { settingsRepository.setTranslateTargetLang(it.code) }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (isWide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SourceCard(
                            text = sourceText,
                            onTextChange = {
                                sourceText = it
                                errorMessage = null
                            },
                            charCount = sourceText.length,
                            hasContent = sourceText.isNotBlank(),
                            onClear = { sourceText = "" },
                            modifier = Modifier.weight(1f).align(Alignment.Top)
                        )
                        TargetCard(
                            text = translatedText,
                            isLoading = isTranslating,
                            error = errorMessage,
                            hasContent = translatedText.isNotBlank(),
                            onCopy = { clipboard.setText(AnnotatedString(translatedText)) },
                            modifier = Modifier.weight(1f).align(Alignment.Top)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SourceCard(
                            text = sourceText,
                            onTextChange = {
                                sourceText = it
                                errorMessage = null
                            },
                            charCount = sourceText.length,
                            hasContent = sourceText.isNotBlank(),
                            onClear = { sourceText = "" }
                        )
                        TargetCard(
                            text = translatedText,
                            isLoading = isTranslating,
                            error = errorMessage,
                            hasContent = translatedText.isNotBlank(),
                            onCopy = { clipboard.setText(AnnotatedString(translatedText)) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        if (sourceText.isBlank()) return@Button
                        isTranslating = true
                        errorMessage = null
                        translatedText = ""
                        scope.launch {
                            TranslateUtils.translate(sourceText, sourceLang.code, targetLang.code, providerId)
                                .onSuccess { result -> translatedText = result }
                                .onFailure { e -> errorMessage = e.message ?: "Unknown error" }
                            isTranslating = false
                        }
                    },
                    enabled = !isTranslating && sourceText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isTranslating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(stringResource(Res.string.translate_action))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageSelector(
    label: String,
    languages: List<LanguageOption>,
    selected: LanguageOption,
    onSelected: (LanguageOption) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selected.displayName,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            languages.forEach { lang ->
                DropdownMenuItem(
                    text = { Text(lang.displayName) },
                    onClick = {
                        onSelected(lang)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun ProviderSelector(
    providers: List<TranslateProvider>,
    selected: TranslateProvider,
    onSelected: (TranslateProvider) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.translate_service),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            providers.forEachIndexed { index, provider ->
                SegmentedButton(
                    selected = provider.id == selected.id,
                    onClick = { onSelected(provider) },
                    shape = SegmentedButtonDefaults.itemShape(index, providers.size),
                    label = { Text(provider.displayName) },
                    modifier = Modifier.widthIn(min = 72.dp)
                )
            }
        }
    }
}

@Composable
private fun SourceCard(
    text: String,
    onTextChange: (String) -> Unit,
    charCount: Int,
    hasContent: Boolean,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    TranslationCard(
        modifier = modifier,
        title = stringResource(Res.string.translate_source),
        actions = {
            if (hasContent) {
                TextButton(onClick = onClear) { Text(stringResource(Res.string.translate_clear)) }
            }
        }
    ) {
        TextField(
            value = text,
            onValueChange = onTextChange,
            placeholder = { Text(stringResource(Res.string.translate_input_hint)) },
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            textStyle = MaterialTheme.typography.bodyLarge,
            colors = transparentTextFieldColors(),
            maxLines = 12
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(Res.string.translate_chars, charCount),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun TargetCard(
    text: String,
    isLoading: Boolean,
    error: String?,
    hasContent: Boolean,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    TranslationCard(
        modifier = modifier,
        title = stringResource(Res.string.translate_result),
        actions = {
            if (hasContent && error == null) {
                TextButton(onClick = onCopy) { Text(stringResource(Res.string.translate_copy)) }
            }
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                isLoading -> ProgressOverlay(progress = null)
                error != null -> Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                hasContent -> SelectionContainer {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                else -> Text(
                    text = stringResource(Res.string.translate_result_placeholder),
                    color = MaterialTheme.colorScheme.outline,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun TranslationCard(
    modifier: Modifier,
    title: String,
    actions: @Composable RowScope.() -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.weight(1f))
                actions()
            }
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun transparentTextFieldColors() = TextFieldDefaults.colors(
    unfocusedContainerColor = Color.Transparent,
    focusedContainerColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    focusedIndicatorColor = MaterialTheme.colorScheme.primary,
    disabledContainerColor = Color.Transparent
)
