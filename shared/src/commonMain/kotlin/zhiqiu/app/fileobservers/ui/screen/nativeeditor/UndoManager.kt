package zhiqiu.app.fileobservers.ui.screen.nativeeditor

class UndoManager(maxStackSize: Int = 100) {
    private val undoStack = ArrayDeque<String>()
    private val redoStack = ArrayDeque<String>()
    private val maxSize = maxStackSize

    fun pushState(text: String) {
        if (undoStack.lastOrNull() != text) {
            undoStack.addLast(text)
            if (undoStack.size > maxSize) {
                undoStack.removeFirst()
            }
            redoStack.clear()
        }
    }

    fun undo(currentText: String): String? {
        if (undoStack.isEmpty()) return null
        redoStack.addLast(currentText)
        return undoStack.removeLast()
    }

    fun redo(currentText: String): String? {
        if (redoStack.isEmpty()) return null
        undoStack.addLast(currentText)
        return redoStack.removeLast()
    }

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
}
