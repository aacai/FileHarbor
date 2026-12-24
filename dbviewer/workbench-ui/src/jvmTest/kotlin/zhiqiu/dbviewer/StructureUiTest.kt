package zhiqiu.dbviewer

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.sql.DriverManager
import java.util.UUID
import kotlin.test.*
import zhiqiu.applewidgets.kmp.oink.theme.OinkAccent
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

@OptIn(ExperimentalTestApi::class)
class StructureUiTest {
    @Test fun designInIsolatedDatabase() {
        val password = System.getenv("DBVIEWER_PG_TEST_PASSWORD") ?: return
        val port = System.getenv("DBVIEWER_PG_TEST_PORT")?.toInt() ?: 5432
        val user = System.getenv("DBVIEWER_PG_TEST_USER") ?: "postgres"
        val db = "dbviewer_ui_" + UUID.randomUUID().toString().replace("-", "")
        val url = "jdbc:postgresql://127.0.0.1:$port/"
        DriverManager.getConnection(url + "postgres", user, password).use { admin ->
            admin.createStatement().use { s ->
                s.execute("CREATE DATABASE $db")
                try {
                    val pg = LocalPostgres(port, user, password)
                    val source = object : Catalog by pg, StructureEditor by pg {
                        override suspend fun databases() = listOf(db)
                        override suspend fun applyStructure(edit: StructureEdit, confirmation: String) {
                            check(edit.table.database == db)
                            pg.applyStructure(edit, confirmation)
                        }
                    }
                    exercise(db, source)
                } finally {
                    s.execute("DROP DATABASE $db")
                    s.executeQuery("SELECT 1 FROM pg_database WHERE datname='$db'").use { assertFalse(it.next()) }
                }
            }
        }
    }

    private fun exercise(db: String, source: Catalog) = runComposeUiTest {
        val width = mutableStateOf(320.dp)
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 1.5f)) {
                OinkTheme(accent = OinkAccent.Blue) {
                    Box(Modifier.width(width.value)) {
                        DatabaseWorkbench(connect = { _, _, _ -> error("Unexpected MySQL") },
                            postgres = { _, _, _ -> source })
                    }
                }
            }
        }
        fun click(text: String) {
            val node = onNodeWithText(text)
            if (!node.isDisplayed()) node.performScrollTo()
            node.assertIsDisplayed().performClick()
        }
        fun waitFor(text: String) = waitUntil(timeoutMillis = 8000) {
            onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
        fun field(index: Int) = onAllNodes(hasSetTextAction() and hasAnyAncestor(isDialog()))[index]
        fun apply() {
            click("预览 SQL")
            click("执行变更")
            waitUntil(timeoutMillis = 8000) { onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty() }
        }
        click("连接")
        click(db)
        click("新建表")
        field(1).performTextReplacement("devices")
        click("预览 SQL")
        onNodeWithText("CREATE TABLE", substring = true).assertExists()
        click("返回修改")
        apply()
        waitFor("结构")
        click("结构")
        waitFor("添加列")
        click("添加列")
        field(0).performTextReplacement("description")
        onNodeWithContentDescription("选择列类型").performClick()
        click("varchar(80)")
        apply()
        waitFor("description")
        runOnIdle { width.value = 1000.dp }
        onNode(hasSetTextAction() and hasText("查找列名、类型或注释")).performTextReplacement("description")
        click("修改列")
        field(0).performTextReplacement("label")
        field(1).performTextReplacement("varchar(100)")
        apply()
        waitFor("label")
        onNodeWithContentDescription("表和列操作").performClick()
        click("重命名表")
        field(0).performTextReplacement("renamed")
        apply()
        waitFor("$db / public.renamed")
        waitFor("label")
        onNode(hasSetTextAction() and hasText("查找列名、类型或注释")).performTextReplacement("label")
        onNodeWithContentDescription("表和列操作").performClick()
        click("删除列")
        onNodeWithText("确认删除列").assertIsNotEnabled()
        field(0).performTextReplacement("label")
        click("确认删除列")
        waitUntil(timeoutMillis = 8000) { onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty() }
        waitFor("添加列")
        onNodeWithContentDescription("表和列操作").performClick()
        click("删除表")
        field(0).performTextReplacement("wrong")
        onNodeWithText("确认删除表").assertIsNotEnabled()
        field(0).performTextReplacement("renamed")
        click("确认删除表")
        waitFor("没有可见的表")
        onNodeWithText("$db / public.renamed").assertDoesNotExist()
    }
}
