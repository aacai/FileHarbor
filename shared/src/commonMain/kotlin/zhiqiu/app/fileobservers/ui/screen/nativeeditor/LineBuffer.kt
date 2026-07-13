package zhiqiu.app.fileobservers.ui.screen.nativeeditor

class LineBuffer(text: String = "") {
    private val lines = GapBuffer()
    private var cachedList: List<String>? = null

    init {
        replaceAll(text)
    }

    val lineCount: Int
        get() = lines.size

    fun getLine(index: Int): String = lines.getLine(index)

    fun getLines(): List<String> {
        if (cachedList == null) cachedList = lines.getLines()
        return cachedList!!
    }

    fun insertLine(index: Int, line: String) {
        lines.insertLine(index, line)
        cachedList = null
    }

    fun deleteLine(index: Int) {
        if (lines.size > 1) {
            lines.deleteLine(index)
        } else {
            lines.setLine(0, "")
        }
        cachedList = null
    }

    fun setLine(index: Int, text: String) {
        if (index in 0 until lines.size) {
            lines.setLine(index, text)
            cachedList = null
        }
    }

    fun replaceAll(text: String) {
        lines.clear()
        if (text.isEmpty()) {
            lines.insertLine(0, "")
        } else {
            text.split("\n").forEachIndexed { index, line ->
                lines.insertLine(index, line)
            }
        }
        cachedList = null
    }

    fun getText(): String = lines.getText()
}
