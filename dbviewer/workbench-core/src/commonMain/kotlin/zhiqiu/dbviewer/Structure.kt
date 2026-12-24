package zhiqiu.dbviewer

/** Structural edits are typed. The preview string is never accepted as an execution request. */
interface StructureEditor {
    suspend fun dependencies(schema: Schema, field: Field?): List<String>
    fun preview(edit: StructureEdit): List<String>
    suspend fun applyStructure(edit: StructureEdit, confirmation: String)
}

data class ColumnDefinition(
    val name: String,
    val type: String,
    val nullable: Boolean = true,
    val key: Boolean = false,
    val identity: Boolean = false,
    val defaultValue: String? = null,
)

sealed class StructureEdit(val table: Table, val original: Schema? = null, val confirmName: String? = null) {
    class Create(target: Table, val columns: List<ColumnDefinition>) : StructureEdit(target)
    class Rename(schema: Schema, val name: String) : StructureEdit(schema.table, schema)
    class Drop(schema: Schema) : StructureEdit(schema.table, schema, schema.table.name)
    class Add(schema: Schema, val column: ColumnDefinition) : StructureEdit(schema.table, schema)
    class Alter(schema: Schema, val field: Field, val name: String, val type: String, val nullable: Boolean,
                val changeDefault: Boolean, val defaultValue: String?) : StructureEdit(schema.table, schema)
    class Comment(schema: Schema, val field: Field?, val text: String) : StructureEdit(schema.table, schema)
    class Remove(schema: Schema, val field: Field) : StructureEdit(schema.table, schema, field.name)
}
