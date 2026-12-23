package zhiqiu.dbviewer

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import org.jetbrains.skia.Image
import java.io.File
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import zhiqiu.applewidgets.kmp.oink.theme.OinkAccent
import kotlin.test.*

private class Fixture : Catalog {
    val schema = Schema(Table("inventory", "devices"), listOf(
        Field("id", "int", key = true, nullable = false, auto = true),
        Field("name", "varchar(128)", nullable = false),
        Field("status", "varchar(20)"),
        Field("city", "varchar(50)"),
    ), "InnoDB")
    val changes = mutableListOf<Change>()
    override suspend fun databases() = listOf("inventory", "information_schema")
    override suspend fun tables(database: String) = listOf("devices", "device_events", "warehouse")
        .map { TableInfo(it, "InnoDB", 2, "") }
    override suspend fun page(table: Table, query: Browse) = Page(schema,
        listOf(listOf("101", "Gateway", "online", "Shanghai"), listOf("102", "Monitor", "offline", null)))
    override suspend fun commit(change: Change) { change.validate(); changes += change }
    override suspend fun query(database: String, sql: String) = page(schema.table, Browse())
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
        onNodeWithText("删除").performClick()
        runOnIdle { assertEquals(Operation.INSERT, source.changes.single().op) }
        onNodeWithText("确认删除").performClick()
        onNodeWithText("已删除 1 行").assertIsDisplayed()
        runOnIdle { assertEquals(Operation.DELETE, source.changes.last().op) }
    }
}
