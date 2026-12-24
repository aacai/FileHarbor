package zhiqiu.dbviewer

/** A document ID never changes when its label changes. */
data class TableIdentity(val table: Table, val view: Boolean) {
    fun label(others: List<TableIdentity>): String {
        val matches = others.filter { it.table.name == table.name && it != this }
        val database = matches.any { it.table.database != table.database }
        val namespace = matches.any { it.table.database == table.database && it.table.namespace != table.namespace }
        val name = if (namespace && table.namespace != null) "${table.namespace}.${table.name}" else table.name
        return if (database) "${table.database} · $name" else name
    }
}

enum class LeaveDecision { WAIT, CONFIRM, LEAVE }
fun leaveDecision(busy: Boolean, dirty: Boolean) = when {
    busy -> LeaveDecision.WAIT
    dirty -> LeaveDecision.CONFIRM
    else -> LeaveDecision.LEAVE
}
