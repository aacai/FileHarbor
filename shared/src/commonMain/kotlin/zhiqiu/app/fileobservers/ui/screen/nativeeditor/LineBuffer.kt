package zhiqiu.app.fileobservers.ui.screen.nativeeditor

class LineBuffer(text: String = "") {
    private val lines = ArrayList<String>()

    init {
        if (text.isEmpty()) {
            lines.add("")
        } else {
            lines.addAll(text.split("\n"))
        }
    }

    val lineCount: Int
        get() = lines.size

    fun getLine(index: Int): String = lines[index]

    fun getLines(): List<String> = lines.toList()

    fun insertLine(index: Int, line: String) {
        lines.add(index, line)
    }

    fun deleteLine(index: Int) {
        if (lines.size > 1) {
            lines.removeAt(index)
        } else {
            lines[0] = ""
        }
    }

    fun setLine(index: Int, text: String) {
        if (index in lines.indices) {
            lines[index] = text
        }
    }

    fun replaceAll(text: String) {
        lines.clear()
        if (text.isEmpty()) {
            lines.add("")
        } else {
            lines.addAll(text.split("\n"))
        }
    }

    fun getText(): String = lines.joinToString("\n")
}
