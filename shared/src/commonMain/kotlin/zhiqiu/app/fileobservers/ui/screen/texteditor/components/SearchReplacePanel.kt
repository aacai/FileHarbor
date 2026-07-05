package zhiqiu.app.fileobservers.ui.screen.texteditor.components

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.editor_match_case
import fileobserverskm.shared.generated.resources.editor_no_results
import fileobserverskm.shared.generated.resources.editor_option_off
import fileobserverskm.shared.generated.resources.editor_option_on
import fileobserverskm.shared.generated.resources.editor_regex
import fileobserverskm.shared.generated.resources.editor_replace_hint
import fileobserverskm.shared.generated.resources.editor_search_hint
import fileobserverskm.shared.generated.resources.editor_whole_word
import org.jetbrains.compose.resources.stringResource

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.SyncAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorState
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorViewModel
import zhiqiu.app.fileobservers.ui.component.AppDialog
import zhiqiu.app.fileobservers.ui.component.DialogTextButton
import zhiqiu.app.fileobservers.ui.component.DialogTitle

@Composable
fun SearchReplacePanel(
    state: TextEditorState,
    viewModel: TextEditorViewModel,
    modifier: Modifier = Modifier
) {
    val matchCaseLabel = stringResource(Res.string.editor_match_case)
    val wholeWordLabel = stringResource(Res.string.editor_whole_word)
    val regexLabel = stringResource(Res.string.editor_regex)
    val onFormat = stringResource(Res.string.editor_option_on)
    val offFormat = stringResource(Res.string.editor_option_off)

    var notificationText by remember { mutableStateOf("") }

    LaunchedEffect(notificationText) {
        if (notificationText.isNotBlank()) {
            delay(1500)
            notificationText = ""
        }
    }

    if (isDesktopPlatform()) {
        if (state.isSearchOpen) {
            EditorSearchDialog(state = state, viewModel = viewModel)
        }
        return
    }

    AnimatedVisibility(
        visible = state.isSearchOpen,
        enter = expandVertically(),
        exit = shrinkVertically(),
        modifier = modifier
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 2.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
                HorizontalDivider(thickness = 0.5.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp, top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.toggleReplace() },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (state.isReplaceExpanded)
                                Icons.Default.KeyboardArrowDown
                            else
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Toggle replace",
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = { viewModel.updateSearchQuery(it) },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text(
                                stringResource(Res.string.editor_search_hint),
                                fontSize = 13.sp
                            )
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp)
                    )

                    Text(
                        text = if (state.searchMatchCount > 0)
                            "${state.searchCurrentIndex}/${state.searchMatchCount}"
                        else
                            stringResource(Res.string.editor_no_results),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    IconButton(
                        onClick = { viewModel.findPrev() },
                        modifier = Modifier.size(28.dp),
                        enabled = state.searchMatchCount > 0
                    ) {
                        Icon(
                            Icons.Default.KeyboardArrowUp,
                            contentDescription = "Previous",
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    IconButton(
                        onClick = { viewModel.findNext() },
                        modifier = Modifier.size(28.dp),
                        enabled = state.searchMatchCount > 0
                    ) {
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = "Next",
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    IconButton(
                        onClick = { viewModel.closeSearch() },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close",
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 36.dp, end = 4.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SearchOptionButton(
                        selected = state.isCaseSensitive,
                        onClick = {
                            viewModel.toggleCaseSensitive()
                            val willBeOn = !state.isCaseSensitive
                            notificationText = if (willBeOn) onFormat.format(matchCaseLabel) else offFormat.format(matchCaseLabel)
                        }
                    ) {
                        Text(
                            text = "Aa",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Serif,
                            lineHeight = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(2.dp))
                    SearchOptionButton(
                        selected = state.isWholeWord,
                        onClick = {
                            viewModel.toggleWholeWord()
                            val willBeOn = !state.isWholeWord
                            notificationText = if (willBeOn) onFormat.format(wholeWordLabel) else offFormat.format(wholeWordLabel)
                        }
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "ab",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Serif,
                                lineHeight = 14.sp
                            )
                            Box(
                                modifier = Modifier
                                    .background(
                                        color = if (state.isWholeWord) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    .size(width = 14.dp, height = 1.5.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(2.dp))
                    SearchOptionButton(
                        selected = state.isRegex,
                        onClick = {
                            viewModel.toggleRegex()
                            val willBeOn = !state.isRegex
                            notificationText = if (willBeOn) onFormat.format(regexLabel) else offFormat.format(regexLabel)
                        }
                    ) {
                        Text(
                            text = ".*",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 14.sp
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    AnimatedVisibility(
                        visible = notificationText.isNotBlank(),
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Text(
                            text = notificationText,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = state.isReplaceExpanded,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Spacer(modifier = Modifier.width(32.dp))

                        OutlinedTextField(
                            value = state.replaceQuery,
                            onValueChange = { viewModel.updateReplaceQuery(it) },
                            modifier = Modifier.weight(1f),
                            placeholder = {
                                Text(
                                    stringResource(Res.string.editor_replace_hint),
                                    fontSize = 13.sp
                                )
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp)
                        )

                        IconButton(
                            onClick = { viewModel.replaceNext() },
                            modifier = Modifier.size(32.dp),
                            enabled = state.searchMatchCount > 0
                        ) {
                            Icon(
                                Icons.Default.SyncAlt,
                                contentDescription = "Replace",
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = { viewModel.replaceAll() },
                            modifier = Modifier.size(32.dp),
                            enabled = state.searchMatchCount > 0
                        ) {
                            Icon(
                                Icons.Default.SyncAlt,
                                contentDescription = "Replace all",
                                modifier = Modifier.size(18.dp),
                                tint = if (state.searchMatchCount > 0)
                                    MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface.copy(0.38f)
                            )
                        }

                        Spacer(modifier = Modifier.width(32.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchOptionButton(
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(28.dp),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = containerColor
        )
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Box(
                contentAlignment = Alignment.Center,
                content = { content() }
            )
        }
    }
}

@Composable
fun EditorSearchDialog(
    state: TextEditorState,
    viewModel: TextEditorViewModel,
    onDismiss: () -> Unit = { viewModel.closeSearch() }
) {
    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle("搜索") },
        buttons = {
            DialogTextButton(label = "关闭", onClick = onDismiss)
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = { viewModel.updateSearchQuery(it) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(stringResource(Res.string.editor_search_hint), fontSize = 13.sp)
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (state.searchMatchCount > 0) {
                        "${state.searchCurrentIndex}/${state.searchMatchCount}"
                    } else {
                        stringResource(Res.string.editor_no_results)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { viewModel.findPrev() },
                    enabled = state.searchMatchCount > 0
                ) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Previous")
                }
                IconButton(
                    onClick = { viewModel.findNext() },
                    enabled = state.searchMatchCount > 0
                ) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Next")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SearchOptionButton(
                    selected = state.isCaseSensitive,
                    onClick = { viewModel.toggleCaseSensitive() }
                ) {
                    Text("Aa", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(4.dp))
                SearchOptionButton(
                    selected = state.isWholeWord,
                    onClick = { viewModel.toggleWholeWord() }
                ) {
                    Text("ab", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(4.dp))
                SearchOptionButton(
                    selected = state.isRegex,
                    onClick = { viewModel.toggleRegex() }
                ) {
                    Text(".*", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}