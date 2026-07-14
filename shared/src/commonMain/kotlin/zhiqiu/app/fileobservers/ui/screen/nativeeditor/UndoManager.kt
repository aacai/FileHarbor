package zhiqiu.app.fileobservers.ui.screen.nativeeditor

/**
 * 一次编辑操作。采用行级增量，避免存储整份文件文本导致大文件 OOM。
 * - [Single]：单行替换（输入 / 编辑某行内容）。连续同向的同行输入会自动合并为一次撤销。
 * - [Enter]：回车拆行（原行内容拆成 [left]，并在其下插入 [right] 行）。
 * - [ReplaceAll]：整份文本替换（粘贴 / 全量载入），低频，仍需保存整份文本。
 */
internal sealed class EditOp {
    data class Single(
        val lineIndex: Int,
        val oldText: String,
        val newText: String,
    ) : EditOp()

    data class Enter(
        val lineIndex: Int,
        val oldText: String,
        val left: String,
        val right: String,
    ) : EditOp()

    data class ReplaceAll(
        val oldText: String,
        val newText: String,
    ) : EditOp()
}

internal class UndoManager(
    maxStackSize: Int = 300,
) {
    private val undoStack = ArrayDeque<EditOp>()
    private val redoStack = ArrayDeque<EditOp>()
    private val maxSize = maxStackSize

    fun push(op: EditOp) {
        // 连续同向的单行输入合并为一次撤销（回退一整段输入），既符合直觉又减少栈与内存压力。
        val last = undoStack.lastOrNull()
        if (last is EditOp.Single && op is EditOp.Single && last.lineIndex == op.lineIndex) {
            undoStack.removeLast()
            undoStack.addLast(EditOp.Single(op.lineIndex, last.oldText, op.newText))
        } else {
            undoStack.addLast(op)
        }
        if (undoStack.size > maxSize) undoStack.removeFirst()
        redoStack.clear()
    }

    fun undo(): EditOp? {
        if (undoStack.isEmpty()) return null
        val op = undoStack.removeLast()
        redoStack.addLast(op)
        if (redoStack.size > maxSize) redoStack.removeFirst()
        return op
    }

    /** 撤销操作无法应用时，将刚弹出的 op 放回 undo 栈并撤销 redo 栈记录。 */
    fun cancelUndo(op: EditOp) {
        if (redoStack.isEmpty() || redoStack.last() != op) return
        redoStack.removeLast()
        undoStack.addLast(op)
    }

    fun redo(): EditOp? {
        if (redoStack.isEmpty()) return null
        val op = redoStack.removeLast()
        undoStack.addLast(op)
        if (undoStack.size > maxSize) undoStack.removeFirst()
        return op
    }

    /** 重做操作无法应用时，将刚弹出的 op 放回 redo 栈并撤销 undo 栈记录。 */
    fun cancelRedo(op: EditOp) {
        if (undoStack.isEmpty() || undoStack.last() != op) return
        undoStack.removeLast()
        redoStack.addLast(op)
    }

    /** 清空撤销/重做历史（用于载入新文件，避免残留指向旧文件的编辑记录）。 */
    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }

    val canUndo: Boolean
        get() = undoStack.isNotEmpty()
    val canRedo: Boolean
        get() = redoStack.isNotEmpty()
}
