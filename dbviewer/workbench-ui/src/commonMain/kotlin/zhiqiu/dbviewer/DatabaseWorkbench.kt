package zhiqiu.dbviewer

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import zhiqiu.applewidgets.kmp.oink.basic.*
import zhiqiu.applewidgets.kmp.oink.form.OinkTextField
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics as M
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

internal object DbSizes {
    val compact = 600.dp
    val expanded = 840.dp
    val rail = 246.dp
    val form = 412.dp
    val inspectorMin = 292.dp
    val railMin = 180.dp
    val railMax = 360.dp
    val maxCell = 600.dp
    val editor = 720.dp
    val tabMin = 144.dp
    val tabMax = 208.dp
    val tabIconSlot = M.HeightSm
    val segment = 138.dp
    val identity = 72.dp
    val cell = 170.dp
    val key = 106.dp
    val sqlHeight = 146.dp
}

internal val colors @Composable get() = OinkTheme.colors
internal val styles @Composable get() = OinkTheme.textStyles
internal val icons = Icons.Outlined

@Composable
internal fun Action(label: String, icon: ImageVector, enabled: Boolean = true, click: () -> Unit) {
    OinkToolbarAction(click, label, icon, enabled = enabled, showTooltip = true, minSize = M.HeightMd)
}

@Composable
internal fun Heading(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(M.Space2)) {
        OinkIcon(icon, null, tint = colors.accentText)
        OinkText(text, style = styles.h4, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun Notice(text: String, error: Boolean = false) {
    Row(Modifier.fillMaxWidth().background(if (error) colors.dangerSoft else colors.infoSoft).padding(M.Space3),
        horizontalArrangement = Arrangement.spacedBy(M.Space2)) {
        val tint = if (error) colors.dangerText else colors.infoText
        OinkIcon(if (error) icons.ErrorOutline else icons.Info, null, tint = tint)
        OinkText(text, color = tint, style = styles.caption)
    }
}

internal fun Exception.display(): String {
    if (this is CancellationException) throw this
    return (this as? DatabaseError)?.message ?: "操作未完成，请检查连接和数据库权限。"
}

internal class Session(val source: Catalog, val user: String, val port: Int, val databases: List<String>,
                       val warning: String? = null)

@Composable
fun DatabaseWorkbench(
    connect: (Int, String, String) -> Catalog,
    onExit: (() -> Unit)? = null,
    compact: Boolean? = null,
    postgres: ((Int, String, String) -> Catalog)? = null,
    credentials: Credentials? = null,
    window: WorkbenchWindow? = null,
) {
    var session by remember { mutableStateOf<Session?>(null) }
    BoxWithConstraints(Modifier.fillMaxSize().background(colors.bg).safeDrawingPadding().imePadding()) {
        val current = session
        val narrow = compact == true || maxWidth < DbSizes.compact
        if (current == null) Login(connect, postgres, credentials, onExit, maxWidth >= DbSizes.expanded) { session = it }
        else Workspace(current, narrow, maxWidth, onExit, window) { session = null }
    }
}

@Composable
private fun Login(connect: (Int, String, String) -> Catalog, postgres: ((Int, String, String) -> Catalog)?,
                  credentials: Credentials?, exit: (() -> Unit)?, wide: Boolean, open: (Session) -> Unit) {
    var pg by remember { mutableStateOf(postgres != null) }
    var port by remember(pg) { mutableStateOf(if (pg) "5432" else "3306") }
    var user by remember(pg) { mutableStateOf(if (pg) "postgres" else "root") }
    val account = credentialAccount(pg, port.toIntOrNull() ?: 0, user)
    var password by remember(account) { mutableStateOf("") }
    var saved by remember(account) { mutableStateOf<String?>(null) }
    var store by remember(account) { mutableStateOf(credentials != null) }
    var loading by remember(account) { mutableStateOf(credentials != null) }
    var settings by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember(account) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val number = port.toIntOrNull()
    LaunchedEffect(credentials, account) {
        if (credentials != null) {
            try {
                if (number != null && number in 1..65535 && user.isNotBlank()) {
                    kotlinx.coroutines.delay(150)
                    saved = credentials.load(account)
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { error = "无法读取已保存的密码，请手动输入。" }
            finally { loading = false }
        }
    }
    Column(Modifier.fillMaxSize()) {
        if (exit != null) OinkButton("文件", exit, variant = OinkButtonVariant.Ghost, leadingIcon = icons.ArrowBack)
        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(M.Space4),
            contentAlignment = Alignment.Center) {
            Row(Modifier.widthIn(max = DbSizes.form).fillMaxWidth()
                .background(colors.surface).border(M.Hairline, colors.line).height(IntrinsicSize.Min)) {
                Column(Modifier.weight(1.1f).padding(if (wide) M.Space8 else M.Space4),
                    verticalArrangement = Arrangement.spacedBy(M.Space3)) {
                    Heading(icons.Storage, "dbviewer")
                    OinkText(if (pg) "连接本机 PostgreSQL" else "连接本机 MySQL", style = styles.h2)
                    if (saved != null || settings) {
                        OinkText("$user@127.0.0.1:$port", style = styles.mono)
                        OinkButton(if (settings) "收起设置" else "连接设置", { settings = !settings },
                            variant = OinkButtonVariant.Ghost, leadingIcon = icons.Settings)
                    }
                    if (saved == null || settings) {
                        if (postgres != null) OinkButton(if (pg) "切换到 MySQL" else "切换到 PostgreSQL",
                            { pg = !pg }, enabled = !busy, variant = OinkButtonVariant.Ghost, leadingIcon = icons.SwapHoriz)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(M.Space2)) {
                            OinkIcon(icons.Computer, null, tint = colors.text2)
                            OinkText("127.0.0.1", style = styles.mono)
                        }
                        OinkText("端口", style = styles.label)
                        OinkTextField(port, { port = it }, Modifier.fillMaxWidth(), enabled = !busy)
                        OinkText("用户名", style = styles.label)
                        OinkTextField(user, { user = it }, Modifier.fillMaxWidth(), enabled = !busy, leadingIcon = icons.Person)
                        OinkText("密码", style = styles.label)
                        OinkTextField(password, { password = it }, Modifier.fillMaxWidth(), enabled = !busy,
                            leadingIcon = icons.Lock, visualTransformation = PasswordVisualTransformation())
                        if (credentials != null) {
                            OinkCheckboxLabel(store, { store = it }, "保存到本地 App", enabled = !busy)
                            if (saved != null) {
                                OinkText("已保存。留空使用原密码，输入新密码可更新。", style = styles.caption, color = colors.text2)
                                OinkButton("忘记密码", {
                                    busy = true
                                    scope.launch {
                                        try {
                                            credentials.forget(account)
                                            saved = null
                                            password = ""
                                            store = false
                                            error = null
                                        } catch (e: CancellationException) { throw e }
                                        catch (_: Exception) { error = "未能删除本地密码。" }
                                        finally { busy = false }
                                    }
                                }, enabled = !busy, variant = OinkButtonVariant.Ghost)
                            }
                        } else OinkText("密码仅用于当前会话", color = colors.text2, style = styles.caption)
                    } else OinkText("密码已保存在本地 App，连接时自动使用。", style = styles.caption, color = colors.text2)
                    error?.let { Notice(it, true) }
                    OinkButton(if (busy) "正在连接…" else "连接", {
                        busy = true
                        error = null
                        scope.launch {
                            try {
                                val factory = if (pg) requireNotNull(postgres) else connect
                                val secret = password.ifEmpty { saved.orEmpty() }
                                val source = factory(requireNotNull(number), user.trim(), secret)
                                val databases = source.databases()
                                var warning: String? = null
                                if (store && credentials != null && secret.isNotEmpty() && secret != saved) {
                                    try { credentials.save(account, secret) }
                                    catch (e: CancellationException) { throw e }
                                    catch (_: Exception) { warning = "已连接，但密码未能保存到本地 App。" }
                                }
                                open(Session(source, user.trim(), number, databases, warning))
                                password = ""
                            } catch (e: Exception) { settings = true; error = e.display() }
                            finally { busy = false }
                        }
                    }, Modifier.fillMaxWidth(), enabled = !busy && !loading && number != null && number in 1..65535 &&
                        user.isNotBlank(), variant = OinkButtonVariant.Accent, leadingIcon = icons.Power)
                }
            }
        }
    }
}
