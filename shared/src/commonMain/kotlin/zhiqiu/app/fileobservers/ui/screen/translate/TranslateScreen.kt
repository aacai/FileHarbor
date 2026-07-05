package zhiqiu.app.fileobservers.ui.screen.translate

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.translate_action
import fileobserverskm.shared.generated.resources.translate_input_hint
import fileobserverskm.shared.generated.resources.translate_result
import fileobserverskm.shared.generated.resources.translate_service
import fileobserverskm.shared.generated.resources.translate_source
import fileobserverskm.shared.generated.resources.translate_target
import fileobserverskm.shared.generated.resources.translate_title
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.launch
import zhiqiu.app.fileobservers.core.util.TranslateProvider
import zhiqiu.app.fileobservers.core.util.TranslateProviders
import zhiqiu.app.fileobservers.core.util.TranslateUtils
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository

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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.translate_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            val providers = remember { TranslateProviders.all }
            val currentProvider = remember(providerId) {
                providers.firstOrNull { it.id == providerId } ?: providers.first()
            }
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
                    Icon(
                        Icons.Default.SwapHoriz,
                        contentDescription = "swap languages"
                    )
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

            OutlinedTextField(
                value = sourceText,
                onValueChange = {
                    sourceText = it
                    errorMessage = null
                },
                label = { Text(stringResource(Res.string.translate_input_hint)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                maxLines = 10
            )

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = {
                    if (sourceText.isBlank()) return@Button
                    isTranslating = true
                    errorMessage = null
                    translatedText = ""
                    scope.launch {
                        TranslateUtils.translate(sourceText, sourceLang.code, targetLang.code, providerId)
                            .onSuccess { result ->
                                translatedText = result
                            }
                            .onFailure { e ->
                                errorMessage = e.message ?: "Unknown error"
                            }
                        isTranslating = false
                    }
                },
                enabled = !isTranslating && sourceText.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isTranslating) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .height(20.dp)
                            .width(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(stringResource(Res.string.translate_action))
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = translatedText,
                onValueChange = {},
                label = { Text(stringResource(Res.string.translate_result)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                maxLines = 10,
                readOnly = true
            )

            Spacer(modifier = Modifier.height(16.dp))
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
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            providers.forEachIndexed { index, provider ->
                SegmentedButton(
                    selected = provider.id == selected.id,
                    onClick = { onSelected(provider) },
                    shape = SegmentedButtonDefaults.itemShape(index, providers.size),
                    label = { Text(provider.displayName) }
                )
            }
        }
    }
}