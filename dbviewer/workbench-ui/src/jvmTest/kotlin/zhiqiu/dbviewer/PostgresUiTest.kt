package zhiqiu.dbviewer

import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextRange
import zhiqiu.applewidgets.kmp.oink.theme.OinkAccent
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import kotlin.test.*

@OptIn(ExperimentalTestApi::class)
class PostgresUiTest {
    @Test fun embeddedSelectionAndReturn() {
        val password = System.getenv("DBVIEWER_PG_TEST_PASSWORD") ?: return
        val port = System.getenv("DBVIEWER_PG_TEST_PORT")?.toInt() ?: 5432
        val user = System.getenv("DBVIEWER_PG_TEST_USER") ?: "postgres"
        runComposeUiTest {
            var exited = false
            val vault = object : Credentials {
                override suspend fun load(account: String): String {
                    check(account == credentialAccount(true, 5432, "postgres"))
                    return password
                }
                override suspend fun save(account: String, password: String) = error("Unexpected credential change")
                override suspend fun forget(account: String) = error("Unexpected credential removal")
            }
            setContent {
                OinkTheme(accent = OinkAccent.Blue) {
                    DatabaseWorkbench(
                        connect = { _, _, _ -> error("Unexpected MySQL login") },
                        credentials = vault,
                        postgres = { defaultPort, defaultUser, stored ->
                            assertEquals(5432, defaultPort)
                            assertEquals("postgres", defaultUser)
                            check(stored == password)
                            LocalPostgres(port, user, stored)
                        },
                        onExit = { exited = true }
                    )
                }
            }
            onNodeWithText("连接本机 PostgreSQL").assertIsDisplayed()
            waitUntil(timeoutMillis = 5000) { onAllNodesWithText("已保存。", substring = true).fetchSemanticsNodes().isNotEmpty() }
            onNodeWithText("连接").performScrollTo().performClick()
            waitUntil(timeoutMillis = 10000) { onAllNodesWithText("postgres").fetchSemanticsNodes().size == 1 &&
                onAllNodesWithText("数据库").fetchSemanticsNodes().isNotEmpty() }
            onNodeWithText("postgres").performClick()
            onNodeWithContentDescription("新建 SQL Ctrl+Shift+Q").performClick()
            val selected = "SELECT current_database() || ';ok' AS db"
            onNode(hasSetTextAction() and hasText("SELECT ")).performTextReplacement("$selected; SELECT missing")
            onNode(hasSetTextAction() and hasText(selected, substring = true)).performTextInputSelection(TextRange(0, selected.length))
            onNodeWithText("运行选区").performClick()
            waitUntil(timeoutMillis = 10000) { onAllNodesWithText("postgres;ok").fetchSemanticsNodes().isNotEmpty() }
            onNodeWithText("postgres;ok").assertIsDisplayed()
            onNodeWithContentDescription("返回文件").performClick()
            onNodeWithText("放弃并关闭").performClick()
            runOnIdle { assertTrue(exited) }
        }
    }
}
