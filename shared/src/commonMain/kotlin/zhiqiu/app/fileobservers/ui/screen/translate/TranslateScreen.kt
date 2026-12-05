package zhiqiu.app.fileobservers.ui.screen.translate
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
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
import zhiqiu.app.fileobservers.ui.m3.Button
import zhiqiu.app.fileobservers.ui.m3.Card
import zhiqiu.app.fileobservers.ui.m3.CardDefaults
import zhiqiu.app.fileobservers.ui.m3.CircularProgressIndicator
import zhiqiu.app.fileobservers.ui.component.ProgressOverlay
import zhiqiu.app.fileobservers.ui.m3.DropdownMenuItem
import zhiqiu.app.fileobservers.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileobservers.ui.m3.ExposedDropdownMenu
import zhiqiu.app.fileobservers.ui.m3.ExposedDropdownMenuBox
import zhiqiu.app.fileobservers.ui.m3.ExposedDropdownMenuDefaults
import zhiqiu.app.fileobservers.ui.m3.ExposedDropdownMenuAnchorType
import zhiqiu.app.fileobservers.ui.m3.menuAnchor
import zhiqiu.app.fileobservers.ui.m3.HorizontalDivider
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import zhiqiu.app.fileobservers.ui.m3.OutlinedTextField
import zhiqiu.app.fileobservers.ui.m3.Scaffold
import zhiqiu.app.fileobservers.ui.m3.SegmentedButton
import zhiqiu.app.fileobservers.ui.m3.SegmentedButtonDefaults
import zhiqiu.app.fileobservers.ui.m3.SingleChoiceSegmentedButtonRow
import zhiqiu.app.fileobservers.ui.m3.TextButton
import zhiqiu.app.fileobservers.ui.m3.TextField
import zhiqiu.app.fileobservers.ui.m3.TextFieldDefaults
import zhiqiu.app.fileobservers.ui.m3.TopAppBar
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
                title = { BasicText(
                    text = stringResource(Res.string.translate_title),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                ) },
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
                            color = OinkTheme.colors.onAccent
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    BasicText(
                        text = stringResource(Res.string.translate_action),
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    )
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
            label = { BasicText(
                text = label,
                style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
            ) },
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
                    text = { BasicText(
                        text = lang.displayName,
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    ) },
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
        BasicText(
            text = stringResource(Res.string.translate_service),
            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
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
                    label = { BasicText(
                        text = provider.displayName,
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    ) },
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
                TextButton(onClick = onClear) { BasicText(
                    text = stringResource(Res.string.translate_clear),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                ) }
            }
        }
    ) {
        TextField(
            value = text,
            onValueChange = onTextChange,
            placeholder = { BasicText(
                text = stringResource(Res.string.translate_input_hint),
                style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
            ) },
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            textStyle = OinkTheme.textStyles.bodyLarge,
            colors = transparentTextFieldColors(),
            maxLines = 12
        )
        Spacer(modifier = Modifier.height(4.dp))
        BasicText(
            text = stringResource(Res.string.translate_chars, charCount),
            modifier = Modifier.fillMaxWidth(),
            style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2, textAlign = TextAlign.End)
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
                TextButton(onClick = onCopy) { BasicText(
                    text = stringResource(Res.string.translate_copy),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                ) }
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
                error != null -> BasicText(
                    text = error,
                    modifier = Modifier.fillMaxWidth(),
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.danger, textAlign = TextAlign.Center)
                )
                hasContent -> SelectionContainer {
                    BasicText(
                        text = text,
                        modifier = Modifier.fillMaxWidth(),
                        style = OinkTheme.textStyles.bodyLarge.copy(color = LocalContentColor.current)
                    )
                }
                else -> BasicText(
                    text = stringResource(Res.string.translate_result_placeholder),
                    modifier = Modifier.fillMaxWidth(),
                    style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.line2, textAlign = TextAlign.Center)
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
            containerColor = OinkTheme.colors.well.copy(alpha = 0.6f)
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = title,
                    style = OinkTheme.textStyles.label.copy(color = OinkTheme.colors.text2)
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
    focusedIndicatorColor = OinkTheme.colors.accent,
    disabledContainerColor = Color.Transparent
)
