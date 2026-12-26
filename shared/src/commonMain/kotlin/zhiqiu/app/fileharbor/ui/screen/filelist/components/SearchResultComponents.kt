package zhiqiu.app.fileharbor.ui.screen.filelist.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileharbor.domain.model.FileInfo
import zhiqiu.app.fileharbor.ui.m3.Icon
import zhiqiu.app.fileharbor.ui.m3.IconButton
import zhiqiu.app.fileharbor.ui.m3.IconButtonDefaults
import zhiqiu.app.fileharbor.ui.m3.LocalContentColor
import zhiqiu.app.fileharbor.ui.util.FileTypeIcons
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

@Composable
internal fun SearchToggleButton(
    selected: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val containerColor =
        if (selected) OinkTheme.colors.accentSoft
        else OinkTheme.colors.raised
    val contentColor =
        if (selected) OinkTheme.colors.accentText
        else OinkTheme.colors.text2
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(32.dp),
        colors = IconButtonDefaults.iconButtonColors(containerColor = containerColor),
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Box(contentAlignment = Alignment.Center, content = { content() })
        }
    }
}

@Composable
internal fun SearchResultItem(
    file: FileInfo,
    query: String,
    caseSensitive: Boolean,
    useRegex: Boolean,
    onClick: () -> Unit
) {
    val matchStyle = SpanStyle(
        color = OinkTheme.colors.accentText,
        background = OinkTheme.colors.accentSoft,
        fontWeight = FontWeight.SemiBold,
    )
    val nameHighlight = rememberHighlighted(file.name, query, caseSensitive, useRegex, matchStyle)
    val pathHighlight = rememberHighlighted(file.path, query, caseSensitive, useRegex, matchStyle)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(OinkTheme.colors.well)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = FileTypeIcons.iconFor(file),
            contentDescription = null,
            tint = if (file.isDirectory) OinkTheme.colors.accent
            else OinkTheme.colors.text2,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = nameHighlight,
                style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            BasicText(
                text = pathHighlight,
                style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun rememberHighlighted(
    text: String,
    query: String,
    caseSensitive: Boolean,
    useRegex: Boolean,
    matchStyle: SpanStyle,
): AnnotatedString = remember(text, query, caseSensitive, useRegex, matchStyle) {
    buildHighlighted(text, query, caseSensitive, useRegex, matchStyle)
}

private fun buildHighlighted(
    text: String,
    rawQuery: String,
    caseSensitive: Boolean,
    useRegex: Boolean,
    matchStyle: SpanStyle,
): AnnotatedString {
    val ranges = mutableListOf<IntRange>()
    if (rawQuery.isNotEmpty()) {
        runCatching {
            if (useRegex) {
                val regex = Regex(rawQuery, if (caseSensitive) setOf() else setOf(RegexOption.IGNORE_CASE))
                regex.findAll(text).forEach { ranges += it.range }
            } else {
                var start = 0
                while (start <= text.length - rawQuery.length) {
                    val idx = if (caseSensitive) text.indexOf(rawQuery, start)
                    else text.indexOf(rawQuery, start, ignoreCase = true)
                    if (idx < 0) break
                    ranges += idx until (idx + rawQuery.length)
                    start = idx + maxOf(rawQuery.length, 1)
                }
            }
        }
    }
    return buildAnnotatedString {
        append(text)
        ranges.forEach { range ->
            if (range.first in text.indices && range.last in text.indices) {
                addStyle(matchStyle, range.first, range.last + 1)
            }
        }
    }
}
