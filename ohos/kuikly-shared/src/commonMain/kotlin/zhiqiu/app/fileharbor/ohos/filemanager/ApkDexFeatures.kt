package zhiqiu.app.fileharbor.ohos.filemanager

import androidx.compose.runtime.Composable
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
import com.tencent.kuikly.compose.foundation.layout.heightIn
import com.tencent.kuikly.compose.foundation.layout.padding
import com.tencent.kuikly.compose.foundation.layout.size
import com.tencent.kuikly.compose.foundation.layout.width
import com.tencent.kuikly.compose.foundation.lazy.LazyColumn
import com.tencent.kuikly.compose.foundation.lazy.items
import com.tencent.kuikly.compose.foundation.shape.RoundedCornerShape
import com.tencent.kuikly.compose.ui.Alignment
import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.compose.ui.graphics.Color
import com.tencent.kuikly.compose.ui.text.font.FontWeight
import com.tencent.kuikly.compose.ui.text.style.TextOverflow
import com.tencent.kuikly.compose.ui.unit.dp
import com.tencent.kuikly.compose.ui.unit.sp
import zhiqiu.app.fileharbor.ohos.Text
import zhiqiu.app.fileharbor.ohos.icons.VectorGlyph
import zhiqiu.app.fileharbor.ohos.icons.VectorGlyphs
import zhiqiu.app.fileharbor.ohos.icons.VectorIcon

internal data class FeatureAction(
    val label: String,
    val description: String = "",
    val glyph: VectorGlyph = VectorGlyphs.File,
    val onClick: () -> Unit,
)

/** APK 特性四项（DEX 合并 / 控制流混淆 / 软件签名 / 反编译）与 DEX 动作四项（查看 / 转 JAR / 合并 / 混淆）。 */
@Composable
internal fun FeatureActionSheet(
    title: String,
    actions: List<FeatureAction>,
    onDismiss: () -> Unit,
) {
    val palette = filePalette
    Box(
        Modifier.fillMaxSize().background(Color(0x66000000)).clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(20.dp).fillMaxWidth()
                .background(palette.card, RoundedCornerShape(14.dp)).padding(18.dp)
                .clickable(enabled = false) {},
        ) {
            Text(title, color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(10.dp))
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 320.dp)) {
                items(actions, key = { it.label }) { action ->
                    Row(
                        Modifier.fillMaxWidth().background(palette.well, RoundedCornerShape(8.dp))
                            .clickable { onDismiss(); action.onClick() }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        VectorIcon(action.glyph, palette.accentText, Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(action.label, color = palette.text, fontSize = 13.sp, maxLines = 1,
                                overflow = TextOverflow.Ellipsis)
                            if (action.description.isNotEmpty()) {
                                Text(action.description, color = palette.text3, fontSize = 10.sp, maxLines = 2,
                                    overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
            Spacer(Modifier.height(4.dp))
            FeatureButton("关闭", palette.well, palette.text) { onDismiss() }
        }
    }
}

/** DEX 文件多选（autoLoadAllDex 关闭时弹出，与桌面 DexSelectionDialog 逻辑一致）。 */
@Composable
internal fun DexSelectionSheet(
    files: List<FileEntry>,
    onConfirm: (List<FileEntry>) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = filePalette
    var selected by remember(files) { mutableStateOf(files.map { it.path }.toSet()) }
    Box(
        Modifier.fillMaxSize().background(Color(0x66000000)).clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(20.dp).fillMaxWidth()
                .background(palette.card, RoundedCornerShape(14.dp)).padding(18.dp)
                .clickable(enabled = false) {},
        ) {
            Text("选择要查看的 DEX（${selected.size}/${files.size}）", color = palette.text,
                fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 260.dp)) {
                items(files, key = { it.path }) { file ->
                    val checked = file.path in selected
                    Row(
                        Modifier.fillMaxWidth().background(if (checked) palette.accentSoft else palette.well,
                            RoundedCornerShape(8.dp))
                            .clickable {
                                selected = if (checked) selected - file.path else selected + file.path
                            }.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(if (checked) "☑" else "☐", color = palette.accentText, fontSize = 14.sp)
                        Spacer(Modifier.width(8.dp))
                        Text(file.name, color = palette.text, fontSize = 12.sp, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(formatSize(file.size), color = palette.text3, fontSize = 10.sp)
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Row {
                FeatureButton("查看所选", palette.accent, palette.onAccent) {
                    onConfirm(files.filter { it.path in selected })
                }
                Spacer(Modifier.width(8.dp))
                FeatureButton("取消", palette.well, palette.text) { onDismiss() }
            }
        }
    }
}

@Composable
private fun FeatureButton(label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Box(Modifier.background(bg, RoundedCornerShape(8.dp)).clickable(onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 9.dp)) {
        Text(label, color = fg, fontSize = 13.sp)
    }
}
