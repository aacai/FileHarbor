package zhiqiu.dbviewer

import kotlin.test.*

class SqlTest {
    @Test fun delimitersAndComments() {
        val first = """SELECT 'a;''b', "x;y", `a;``b`, 'c\';d' /* ; */"""
        val script = "-- header ;\n$first; # ;\nSELECT 2;"
        assertEquals(first, selectRange(script, 14, 14).text(script))
        assertEquals("SELECT 2", selectRange(script, script.length, script.length).text(script))
        assertEquals("SELECT 2", selectRange(script, script.length, script.indexOf('#')).text(script))
    }

    @Test fun refusesAmbiguousAndNonSelect() {
        for (sql in listOf("SELECT 'oops", "SELECT 1 /*", "SELECT 1; SELECT 2", "DELETE FROM t",
            "SELECT 1 INTO OUTFILE 'f'", "SELECT /*! INTO */ 1", "-- nothing", "DELIMITER $$\nSELECT 2")) {
            assertFailsWith<DatabaseError>(sql) { selectRange(sql, 0, sql.length) }
        }
        val script = "DELETE FROM t; SELECT 'into'; SELECT 'oops"
        assertEquals("SELECT 'into'", selectRange(script, script.indexOf("SELECT"), script.lastIndexOf(';')).text(script))
    }

    @Test fun postgresQuotedBodiesAndNestedComments() {
        val tag = "$" + "body" + "$"
        val first = "SELECT ${tag}a; 'b'; --c${tag}, \$\$x;y\$\$ /* outer /* ; */ ; */"
        val script = "$first; --comment;\nSELECT 2"
        assertEquals(first, selectRange(script, 0, 0, dialect = SqlDialect.POSTGRESQL).text(script))
        assertEquals("SELECT 2", selectRange(script, script.length, script.length,
            dialect = SqlDialect.POSTGRESQL).text(script))
        assertFailsWith<DatabaseError> { selectRange("SELECT ${tag}a;b", 0, 0, dialect = SqlDialect.POSTGRESQL) }
    }
}
