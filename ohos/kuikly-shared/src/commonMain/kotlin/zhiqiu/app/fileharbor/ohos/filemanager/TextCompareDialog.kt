package zhiqiu.app.fileharbor.ohos.filemanager

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.tencent.kuikly.compose.foundation.background
import com.tencent.kuikly.compose.foundation.clickable
import com.tencent.kuikly.compose.foundation.layout.Box
import com.tencent.kuikly.compose.foundation.layout.Column
import com.tencent.kuikly.compose.foundation.layout.Row
import com.tencent.kuikly.compose.foundation.layout.Spacer
import com.tencent.kuikly.compose.foundation.layout.fillMaxSize
import com.tencent.kuikly.compose.foundation.layout.fillMaxWidth
import com.tencent.kuikly.compose.foundation.layout.height
import com.tencent.kuikly.compose.foundation.layout.padding
import com.tencent.kuikly.compose.foundation.layout.width
import com.tencent.kuikly.compose.foundation.lazy.LazyColumn
import com.tencent.kuikly.compose.foundation.lazy.itemsIndexed
import com.tencent.kuikly.compose.foundation.lazy.rememberLazyListState
import com.tencent.kuikly.compose.foundation.shape.RoundedCornerShape
import com.tencent.kuikly.compose.ui.Alignment
import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.compose.ui.graphics.Color
import com.tencent.kuikly.compose.ui.text.font.FontWeight
import com.tencent.kuikly.compose.ui.text.style.TextOverflow
import com.tencent.kuikly.compose.ui.unit.dp
import com.tencent.kuikly.compose.ui.unit.sp
import zhiqiu.app.fileharbor.ohos.Text

internal enum class DiffKind { Same, Added, Removed }

internal data class DiffRow(
    val kind: DiffKind,
    val leftNumber: Int,
    val rightNumber: Int,
    val text: String,
)

internal data class CompareContent(
    val leftName: String,
    val rightName: String,
    val rows: List<DiffRow>,
    val truncated: Boolean,
)

/** 行级 LCS 差异，按「左删 / 右增」展开为统一视图行；超出上限时截断避免 O(n*m) 卡顿。 */
internal fun buildCompareRows(
    leftName: String,
    rightName: String,
    leftText: String,
    rightText: String,
    ignoreWhitespace: Boolean = false,
    maxLines: Int = 1200,
): CompareContent {
    fun normalize(line: String) = if (ignoreWhitespace) line.filter { it != ' ' && it != '\t' && it != '\r' } else line.trimEnd('\r')
    val a = leftText.split('\n').take(maxLines)
    val b = rightText.split('\n').take(maxLines)
    val n = a.size
    val m = b.size
    // 滚动数组 LCS，避免 n*m 的二维整表内存
    val dp = Array(n + 1) { IntArray(m + 1) }
    for (i in n - 1 downTo 0) {
        for (j in m - 1 downTo 0) {
            dp[i][j] = if (normalize(a[i]) == normalize(b[j])) dp[i + 1][j + 1] + 1
            else maxOf(dp[i + 1][j], dp[i][j + 1])
        }
    }
    val rows = mutableListOf<DiffRow>()
    var i = 0
    var j = 0
    while (i < n && j < m) {
        when {
            normalize(a[i]) == normalize(b[j]) -> {
                rows.add(DiffRow(DiffKind.Same, i + 1, j + 1, a[i]))
                i++; j++
            }
            dp[i + 1][j] >= dp[i][j + 1] -> {
                rows.add(DiffRow(DiffKind.Removed, i + 1, 0, a[i]))
                i++
            }
            else -> {
                rows.add(DiffRow(DiffKind.Added, 0, j + 1, b[j]))
                j++
            }
        }
    }
    while (i < n) { rows.add(DiffRow(DiffKind.Removed, ++i, 0, a[i - 1])) }
    while (j < m) { rows.add(DiffRow(DiffKind.Added, 0, ++j, b[j - 1])) }
    return CompareContent(
        leftName, rightName, rows,
        truncated = leftText.split('\n').size > maxLines || rightText.split('\n').size > maxLines,
    )
}

@Composable
internal fun TextCompareDialog(
    content: CompareContent?,
    loading: Boolean,
    status: String,
    onIgnoreWhitespace: (Boolean) -> Unit,
    ignoreWhitespace: Boolean,
    onDismiss: () -> Unit,
) {
    val palette = filePalette
    val state = rememberLazyListState()
    var cursor by remember(content) { mutableStateOf(-1) }
    val changedIndexes = content?.rows?.indices?.filter { content.rows[it].kind != DiffKind.Same } ?: emptyList()
    LaunchedEffect(cursor) {
        if (cursor in changedIndexes.indices) state.scrollToItem(changedIndexes[cursor].coerceAtLeast(0))
    }
    Box(
        Modifier.fillMaxSize().background(Color(0x66000000)).clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(16.dp).fillMaxWidth()
                .background(palette.card, RoundedCornerShape(14.dp)).padding(16.dp)
                .clickable(enabled = false) {},
        ) {
            Text("文本对比", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            val title = content?.let { "${it.leftName} ↔ ${it.rightName}" } ?: status
            Text(title, color = palette.text3, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CompareButton(if (ignoreWhitespace) "✓ 忽略空白" else "忽略空白", palette.well, palette.text) {
                    onIgnoreWhitespace(!ignoreWhitespace)
                }
                Spacer(Modifier.width(8.dp))
                CompareButton("上一处", palette.accentSoft, palette.accentText) {
                    if (changedIndexes.isNotEmpty()) cursor = (cursor - 1 + changedIndexes.size) % changedIndexes.size
                }
                Spacer(Modifier.width(8.dp))
                CompareButton("下一处", palette.accentSoft, palette.accentText) {
                    if (changedIndexes.isNotEmpty()) cursor = (cursor + 1) % changedIndexes.size
                }
                Spacer(Modifier.weight(1f))
                if (changedIndexes.isNotEmpty()) {
                    Text("${if (cursor < 0) 0 else cursor + 1}/${changedIndexes.size}", color = palette.text3, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            if (loading || content == null) {
                Text(status, color = palette.text2, fontSize = 12.sp, modifier = Modifier.padding(vertical = 24.dp))
            } else {
                if (content.truncated) {
                    Text("文件较长，仅对比前 1200 行", color = palette.dangerText, fontSize = 10.sp)
                    Spacer(Modifier.height(4.dp))
                }
                LazyColumn(Modifier.height(320.dp).fillMaxWidth(), state = state) {
                    itemsIndexed(content.rows) { index, row ->
                        val bg = when (row.kind) {
                            DiffKind.Added -> Color(0x1F34C759)
                            DiffKind.Removed -> Color(0x1FFFF3B30)
                            DiffKind.Same -> palette.card
                        }
                        val marker = when (row.kind) {
                            DiffKind.Added -> "+"
                            DiffKind.Removed -> "-"
                            DiffKind.Same -> " "
                        }
                        val gutter = when (row.kind) {
                            DiffKind.Added -> "  /${row.rightNumber}"
                            DiffKind.Removed -> "${row.leftNumber}/  "
                            DiffKind.Same -> "${row.leftNumber}/${row.rightNumber}"
                        }
                        Row(
                            Modifier.fillMaxWidth().background(bg).padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(gutter, color = palette.text3, fontSize = 10.sp, modifier = Modifier.width(58.dp), maxLines = 1)
                            Text(marker, color = if (row.kind == DiffKind.Added) Color(0xFF248A3D)
                            else if (row.kind == DiffKind.Removed) Color(0xFFFF3B30) else palette.text3,
                                fontSize = 11.sp, modifier = Modifier.width(14.dp))
                            Text(row.text, color = palette.text, fontSize = 11.sp, maxLines = 1,
                                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            CompareButton("关闭", palette.well, palette.text) { onDismiss() }
        }
    }
}

@Composable
private fun CompareButton(label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Box(Modifier.background(bg, RoundedCornerShape(8.dp)).clickable(onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 7.dp)) {
        Text(label, color = fg, fontSize = 12.sp)
    }
}
