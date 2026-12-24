package zhiqiu.dbviewer

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import org.jetbrains.skia.Image
import java.io.File
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import zhiqiu.applewidgets.kmp.oink.theme.OinkAccent
import kotlin.test.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.input.key.Key
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.runBlocking

private open class Fixture : Catalog {
    val schema = Schema(Table("inventory", "devices"), listOf(
        Field("id", "int", key = true, nullable = false, auto = true),
        Field("name", "varchar(128)", nullable = false),
        Field("status", "varchar(20)"),
        Field("city", "varchar(50)"),
    ), "InnoDB")
    val changes = mutableListOf<Change>()
    override suspend fun databases() = listOf("inventory", "archive", "information_schema")
    override suspend fun tables(database: String) = listOf("devices", "device_events", "warehouse")
        .map { TableInfo(it, "InnoDB", 2, "") }
    override suspend fun page(table: Table, query: Browse) = Page(schema,
        listOf(listOf("101", "Gateway", "online", "Shanghai"), listOf("102", "Monitor", "offline", null)))
    override suspend fun commit(change: Change) { change.validate(); changes += change }
    val queries = mutableListOf<Pair<String, String>>()
    override suspend fun query(database: String, sql: String): Page {
        queries += database to sql
        return page(schema.table, Browse())
    }
}

@OptIn(ExperimentalTestApi::class)
class WorkbenchTest {
    private fun ComposeUiTest.snapshot(name: String) {
        val image = onRoot().captureToImage()
        val folder = File("build/screenshots").apply { mkdirs() }
        Image.makeFromBitmap(image.asSkiaBitmap()).use { shot ->
            shot.encodeToData()!!.use { File(folder, "$name.png").writeBytes(it.bytes) }
        }
    }
    @Test fun gridRangeCopyAndPinnedKey() = runComposeUiTest {
        val fieldNames = listOf("id", "device_name", "region", "status", "last_seen", "notes", "serial",
            "model", "vendor", "firmware", "enabled", "priority", "owner", "created_at")
        fun sample(columnCount: Int, rowCount: Int): Page {
            val fields = List(columnCount) { index ->
                Field(fieldNames.getOrElse(index) { "attribute_${index + 1}" },
                    if (index == 0) "bigint" else "text", key = index == 0)
            }
            val rows = List(rowCount) { row ->
                List(columnCount) { col ->
                    when (col) {
                        0 -> (101 + row).toString()
                        1 -> "Device ${row + 1}"
                        2 -> if (row == 0) "North\tLab" else "South"
                        3 -> if (row % 4 == 0) "offline" else "online"
                        4 -> "2026-12-24 09:30"
                        5 -> "设备 ${101 + row} 的巡检记录 · 这是一段用于验证截断和列宽的长内容"
                        else -> "R${row + 1} / C${col + 1}"
                    }
                }
            }
            return Page(Schema(Table("inventory", "devices", "public"), fields, "PostgreSQL"), rows)
        }
        val samplePage = mutableStateOf(sample(2, 0))
        val dark = mutableStateOf(false)
        val clipboard = object : ClipboardManager {
            var copied: AnnotatedString? = null
            override fun getText() = copied
            override fun setText(annotatedString: AnnotatedString) { copied = annotatedString }
        }
        setContent {
            CompositionLocalProvider(LocalClipboardManager provides clipboard) {
                OinkTheme(darkTheme = dark.value, accent = OinkAccent.Blue) {
                    Column { Grid(samplePage.value, false) }
                }
            }
        }
        onNodeWithText("没有记录").assertIsDisplayed()
        snapshot("grid-01-empty")
        runOnIdle { samplePage.value = sample(14, 22) }
        onNodeWithText("Device 1").performMouseInput { click() }
        mainClock.advanceTimeBy(500)
        onNodeWithText("Device 1").assertIsSelected().performKeyInput {
            keyDown(Key.ShiftLeft)
            pressKey(Key.DirectionRight)
            pressKey(Key.DirectionDown)
            keyUp(Key.ShiftLeft)
            keyDown(Key.CtrlLeft)
            pressKey(Key.C)
            keyUp(Key.CtrlLeft)
        }
        runOnIdle { assertEquals("Device 1\t\"North\tLab\"\nDevice 2\tSouth", clipboard.copied?.text) }
        onAllNodesWithText("South").onFirst().assertIsSelected()
        snapshot("grid-01-records")
        onRoot().performKeyInput { keyDown(Key.ShiftLeft) }
        onNodeWithText("Device 3").performMouseInput { click() }
        onRoot().performKeyInput { keyUp(Key.ShiftLeft) }
        mainClock.advanceTimeBy(500)
        onNodeWithText("Device 1").assertIsSelected()
        onNodeWithText("Device 3").assertIsSelected()
        onRoot().performKeyInput { pressKey(Key.Escape) }
        onNodeWithText("Device 3").assertIsNotSelected()
        runOnIdle { dark.value = true; samplePage.value = sample(100, 50) }
        val number = onNodeWithText("101")
        val start = number.fetchSemanticsNode().boundsInRoot.left
        number.performMouseInput { click() }
        mainClock.advanceTimeBy(500)
        number.performKeyInput { repeat(99) { pressKey(Key.DirectionRight) } }
        onNodeWithText("attribute_100").assertIsDisplayed()
        onNodeWithText("R1 / C100").assertIsSelected()
        assertEquals(start, number.fetchSemanticsNode().boundsInRoot.left)
        snapshot("grid-01-wide")
    }

    @Test fun lightWorkbenchAndFind() = runComposeUiTest {
        val source = Fixture()
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(.8f, 1f)) {
                OinkTheme(darkTheme = false, accent = OinkAccent.Blue) {
                    DatabaseWorkbench(connect = { _, _, _ -> source })
                }
            }
        }
        onNodeWithText("连接").performClick()
        onNodeWithText("inventory").performClick()
        onNodeWithText("devices").performClick()
        onNodeWithText("Gateway").performClick()
        snapshot("light")
        onNodeWithText("结构").performClick().assertIsSelected()
        snapshot("structure-light")
        onNodeWithText("数据").performClick().assertIsSelected()
        onNodeWithContentDescription("新建 SQL Ctrl+Shift+Q").performClick()
        val script = "SELECT id, name, status, city\nFROM devices\nWHERE id > 100\nORDER BY id;"
        onNode(hasSetTextAction() and hasText("SELECT ")).performTextReplacement(script)
        onNodeWithText("运行当前").performClick()
        onNodeWithText("Gateway").assertIsDisplayed()
        snapshot("editor")
        onNodeWithContentDescription("查找 SQL").performClick()
        onNode(hasSetTextAction() and hasText("查找 SQL")).performTextReplacement("ID")
        onNodeWithContentDescription("下一处").performClick()
        onNodeWithText("运行选区").assertIsDisplayed()
        onNodeWithContentDescription("关闭查找").performClick()
        onNode(hasSetTextAction() and hasText(script)).assertTextEquals(script)
    }

    @Test fun filterFailureAndColumnResize() = runComposeUiTest {
        val source = object : Fixture() {
            override suspend fun page(table: Table, query: Browse): Page {
                val data = super.page(table, query)
                val condition = query.condition ?: return data
                if (condition.value == "error") throw DatabaseError("筛选失败")
                val index = data.schema.fields.indexOf(condition.field(data.schema))
                return data.copy(rows = data.rows.filter { it[index] == condition.value })
            }
        }
        setContent { OinkTheme { DatabaseWorkbench(connect = { _, _, _ -> source }) } }
        onNodeWithText("连接").performClick()
        onNodeWithText("inventory").performClick()
        onNodeWithText("devices").performClick()
        val header = onNodeWithContentDescription("调整列宽 name")
        val previousX = header.fetchSemanticsNode().boundsInRoot.left
        header.performMouseInput { moveTo(center); press(); moveBy(androidx.compose.ui.geometry.Offset(64f, 0f)); release() }
        assertTrue(header.fetchSemanticsNode().boundsInRoot.left > previousX)
        onNodeWithText("所有列").performClick()
        onAllNodesWithText("status").onLast().performClick()
        onNodeWithText("包含").performClick()
        onNodeWithText("等于").performClick()
        onNode(hasSetTextAction() and hasText("筛选值")).performTextReplacement("offline")
        onNodeWithText("筛选").performClick()
        onNodeWithText("Monitor").assertIsDisplayed()
        onNodeWithText("Gateway").assertDoesNotExist()
        onNodeWithText("已筛选 · status 等于 offline").assertIsDisplayed()
        onNode(hasSetTextAction() and hasText("offline")).performTextReplacement("error")
        onNodeWithText("筛选").performClick()
        onNodeWithText("筛选失败").assertIsDisplayed()
        onNodeWithText("已筛选 · status 等于 offline").assertIsDisplayed()
        onNodeWithText("Monitor").assertIsDisplayed()
        onNode(hasSetTextAction() and hasText("error")).performTextReplacement("unknown")
        onNodeWithText("筛选").performClick()
        onNodeWithText("没有符合条件的记录").assertIsDisplayed()
        snapshot("grid-empty")
        onNodeWithContentDescription("清除筛选").performClick()
        onNodeWithText("Gateway").assertIsDisplayed()
    }

    @Test fun editAcrossWidths() = runComposeUiTest {
        val source = Fixture()
        val width = mutableStateOf(320.dp)
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 1.5f)) {
                OinkTheme(accent = OinkAccent.Blue) {
                    Box(Modifier.width(width.value)) {
                        DatabaseWorkbench(connect = { port, user, _ ->
                            assertEquals(3306, port)
                            assertEquals("root", user)
                            source
                        })
                    }
                }
            }
        }
        onNodeWithText("连接").performScrollTo().assertIsDisplayed().performClick()
        onNodeWithText("inventory").performClick()
        onNodeWithText("devices").performClick()
        onNodeWithText("结构").assertIsDisplayed().performClick().assertIsSelected()
        onNodeWithText("数据").assertIsDisplayed().performClick().assertIsSelected()
        snapshot("table-compact")
        onNodeWithText("Gateway", substring = true).performClick()
        snapshot("compact")
        onNodeWithText("Gateway").performTextReplacement("New")
        onNodeWithText("取消").assertIsDisplayed().performClick()
        onNodeWithText("放弃修改").performClick()
        for (dp in listOf(320, 599, 600, 839, 840, 1000)) {
            runOnIdle { width.value = dp.dp }
            onNodeWithText("Gateway", substring = true).assertIsDisplayed()
        }
        onNodeWithText("Gateway").performClick()
        onNodeWithContentDescription("记录检查器").performClick()
        onNodeWithText("Gateway").performTextReplacement("Changed")
        onNodeWithText("查看更改").performClick()
        onNodeWithText("新值   Changed").assertIsDisplayed()
        runOnIdle { assertTrue(source.changes.isEmpty()) }
        onNodeWithText("提交更改").performClick()
        onNodeWithText("已修改 1 行").assertIsDisplayed()
        runOnIdle { assertEquals(mapOf<Int, String?>(1 to "Changed"), source.changes.single().values) }
    }

    @Test fun insertAndDeleteRequireConfirmation() = runComposeUiTest {
        val source = Fixture()
        setContent { OinkTheme(accent = OinkAccent.Blue) { DatabaseWorkbench(connect = { _, _, _ -> source }) } }
        snapshot("login")
        onNodeWithText("连接").performClick()
        onNodeWithText("inventory").performClick()
        onNodeWithText("估算行数").assertIsDisplayed()
        snapshot("overview")
        onNodeWithText("devices").performClick()
        snapshot("table")
        onNodeWithText("新增").performClick()
        onAllNodes(hasSetTextAction())[0].performTextInput("New")
        onNodeWithText("查看更改").performClick()
        onNodeWithText("提交更改").performClick()
        onNodeWithText("Gateway").performClick()
        onNodeWithContentDescription("记录检查器").performClick()
        onNodeWithText("删除").performClick()
        runOnIdle { assertEquals(Operation.INSERT, source.changes.single().op) }
        onNodeWithText("确认删除").performClick()
        onNodeWithText("已删除 1 行").assertIsDisplayed()
        runOnIdle { assertEquals(Operation.DELETE, source.changes.last().op) }
    }

    @Test fun independentDocumentsAndLateQuery() = runTest {
        val pending = CompletableDeferred<Page>()
        val source = object : Fixture() {
            override suspend fun query(database: String, sql: String) = pending.await()
        }
        val docs = Documents(Session(source, "local", 3306, source.databases()), this)
        val item = source.tables("inventory").first()
        docs.open("inventory", item)
        val first = docs.active as TableTab
        first.filter = "abc"
        first.request = Browse(2, "abc", "id", true)
        first.editor = Editor(source.schema, null).apply { draft[1] = "draft" }
        docs.open("archive", item)
        val second = docs.active as TableTab
        assertEquals("", second.filter)
        second.filter = "xyz"
        docs.query("inventory")
        val sql = docs.active as SqlTab
        sql.value = TextFieldValue("SELECT 1; SELECT 2", TextRange(0, 8))
        sql.run(source, this)
        docs.query("archive")
        val other = docs.active as SqlTab
        other.value = TextFieldValue("SELECT 3", TextRange(5))
        pending.complete(source.page(source.schema.table, Browse()))
        testScheduler.runCurrent()
        assertSame(other, docs.active)
        assertNull(other.result)
        assertNotNull(sql.result)
        assertEquals(TextRange(0, 8), sql.value.selection)
        assertEquals("inventory", sql.db)
        assertEquals("archive", other.db)
        docs.open("inventory", item)
        assertSame(first, docs.active)
        assertEquals(4, docs.tabs.size)
        assertEquals("draft", first.editor?.draft?.get(1))
        assertEquals("abc", first.request.search)
        assertEquals("xyz", second.filter)
        docs.previous()
        assertSame(other, docs.active)
        assertEquals(TextRange(5), other.value.selection)
    }

    @Test fun savingOnlyWritesScript() = runBlocking {
        val file = File.createTempFile("dbviewer", ".sql")
        try {
            val tab = SqlTab(1, "inventory", 1, Script(file.path, file.name, ""))
            tab.value = TextFieldValue("DELETE FROM never_execute;")
            assertTrue(tab.dirty)
            kotlinx.coroutines.coroutineScope { tab.save(this) }
            assertFalse(tab.dirty)
            assertEquals(tab.value.text, file.readText())
        } finally { file.delete() }
    }

    @Test fun selectionAndNarrowReturn() = runComposeUiTest {
        val source = Fixture()
        val width = mutableStateOf(320.dp)
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                OinkTheme(accent = OinkAccent.Blue) {
                    Box(Modifier.width(width.value)) { DatabaseWorkbench(connect = { _, _, _ -> source }) }
                }
            }
        }
        onNodeWithText("连接").performScrollTo().performClick()
        onNodeWithText("inventory").performClick()
        onNodeWithText("devices").performClick()
        onNodeWithContentDescription("查找当前页").performClick()
        onNode(hasSetTextAction()).performTextReplacement("local filter")
        onNodeWithContentDescription("新建 SQL Ctrl+Shift+Q").performClick()
        val script = "SELECT 1; SELECT 'a;b'; DELETE FROM t"
        onNode(hasSetTextAction()).performTextReplacement(script)
        onNode(hasSetTextAction()).performTextInputSelection(TextRange(10, 22))
        onNodeWithContentDescription("新建 SQL Ctrl+Shift+Q").performClick()
        onNode(hasSetTextAction()).performTextReplacement("SELECT 99")
        onNodeWithContentDescription("全部标签 · 4").performClick()
        onNodeWithText("inventory / 查询 1 · 未保存").performClick()
        onNodeWithText("运行选区").assertIsDisplayed().performClick()
        onNodeWithText("Gateway").assertIsDisplayed()
        runOnIdle { assertEquals(listOf("inventory" to "SELECT 'a;b'"), source.queries) }
        snapshot("sql-compact")
        onNodeWithText("编辑").performClick()
        onNode(hasSetTextAction()).performClick().performTextInputSelection(TextRange(script.length))
        onNodeWithText("运行当前").performClick()
        onNodeWithText("仅支持单条", substring = true).assertIsDisplayed()
        onNodeWithText("编辑").performClick()
        for (dp in listOf(320, 360, 599, 600, 839, 840, 1280)) {
            runOnIdle { width.value = dp.dp }
            onNodeWithText("运行当前").assertIsDisplayed()
        }
        onNode(hasSetTextAction() and hasText(script)).performTextInputSelection(TextRange(2))
        onNode(hasSetTextAction() and hasText(script)).performKeyInput { keyDown(Key.CtrlLeft); pressKey(Key.Enter); keyUp(Key.CtrlLeft) }
        runOnIdle { assertEquals("inventory" to "SELECT 1", source.queries.last()) }
        snapshot("sql-wide")
        runOnIdle { width.value = 320.dp }
        onNodeWithContentDescription("全部标签 · 4").performClick()
        onNodeWithText("inventory / devices").performClick()
        onNodeWithText("local filter").assertIsDisplayed()
    }

    @Test fun stopWaitsForOutcome() = runTest {
        val ending = CompletableDeferred<Page>()
        var requested = false
        val source = object : Fixture() {
            override fun prepareQuery(database: String, sql: String) = object : QueryTask {
                override suspend fun execute() = ending.await()
                override suspend fun stop() { requested = true }
            }
        }
        val tab = SqlTab(1, "db", 1, null)
        tab.value = TextFieldValue("SELECT 1")
        tab.run(source, this)
        tab.stop(this)
        testScheduler.runCurrent()
        assertTrue(requested && tab.stopping && tab.busy)
        ending.completeExceptionally(DatabaseError("服务器已中断查询。", interruption = QueryInterruption.SERVER_INTERRUPTED))
        testScheduler.runCurrent()
        assertFalse(tab.busy)
        assertTrue(tab.message.contains("服务器已中断"))
    }

    @Test fun previewPinCycleAndClose() = runTest {
        val source = Fixture()
        val released = mutableListOf<Int>()
        val docs = Documents(Session(source, "local", 3306, source.databases()), this) { released += it }
        docs.directory("archive")
        docs.directory("inventory")
        val items = source.tables("inventory")
        items.forEach { docs.open("inventory", it, preview = true) }
        assertEquals(2, docs.tabs.size)
        assertEquals(3, released.size)
        val pinned = docs.active!!
        pinned.togglePin()
        docs.open("inventory", items.first(), preview = true)
        val first = docs.active!!
        docs.open("inventory", items.first(), preview = true)
        assertSame(first, docs.active)
        assertFalse(first.preview)
        docs.open("archive", items.first(), preview = true)
        val second = docs.active!!
        assertEquals("inventory · devices", docs.label(first))
        assertEquals("archive · devices", docs.label(second))
        docs.cycleNext(false)
        assertSame(first, docs.active)
        docs.cycleNext(false)
        assertSame(pinned, docs.active)
        docs.close(second)
        assertEquals("devices", docs.label(first))
    }

    @Test fun inlineEditAndWindowGuard() = runComposeUiTest {
        val source = Fixture()
        val lifecycle = WorkbenchWindow()
        var closed = false
        setContent { OinkTheme(accent = OinkAccent.Blue) {
            DatabaseWorkbench(connect = { _, _, _ -> source }, window = lifecycle)
        } }
        onNodeWithText("连接").performClick()
        onNodeWithText("inventory").performClick()
        onNodeWithText("devices").performClick()
        onNodeWithText("Gateway").performMouseInput { doubleClick() }
        onNode(hasSetTextAction() and hasText("Gateway")).performTextReplacement("Router")
        onNodeWithText("Router").performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("• Router").assertIsDisplayed()
        onNodeWithText("1 行 · 1 处未提交").assertIsDisplayed()
        snapshot("pending-change")
        runOnIdle { lifecycle.close { closed = true } }
        onNodeWithText("取消").performClick()
        runOnIdle { assertFalse(closed) }
        onNodeWithText("Monitor").performClick()
        mainClock.advanceTimeBy(500)
        onNodeWithText("当前记录有未提交的修改").assertIsDisplayed()
        onNodeWithText("继续编辑").performClick()
        onNodeWithText("查看更改").performClick()
        onNodeWithText("原值   Gateway").assertIsDisplayed()
        onNodeWithText("新值   Router").assertIsDisplayed()
        onNodeWithText("提交更改").performClick()
        runOnIdle { assertEquals("Router", source.changes.single().values[1]) }
    }
}
