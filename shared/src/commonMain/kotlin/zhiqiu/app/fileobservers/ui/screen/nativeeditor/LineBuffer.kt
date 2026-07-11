package zhiqiu.app.fileobservers.ui.screen.nativeeditor

class LineBuffer(text: String = "") {
    private val lines = ArrayList<String>()
    private var cachedList: List<String>? = null

    init {
        replaceAll(text)
    }

    val lineCount: Int
        get() = lines.size

    fun getLine(index: Int): String = lines[index]

    fun getLines(): List<String> {
        if (cachedList == null) cachedList = lines.toList()
        return cachedList!!
    }

    fun insertLine(index: Int, line: String) {
        lines.add(index, line)
        cachedList = null
    }

    fun deleteLine(index: Int) {
        if (lines.size > 1) {
            lines.removeAt(index)
        } else {
            lines[0] = ""
        }
        cachedList = null
    }

    fun setLine(index: Int, text: String) {
        if (index in lines.indices) {
            lines[index] = text
            cachedList = null
        }
    }

    fun replaceAll(text: String) {
        lines.clear()
        if (text.isEmpty()) {
            lines.add("")
        } else {
            lines.addAll(text.split("\n"))
        }
        cachedList = null
    }

    fun getText(): String = lines.joinToString("\n")
}
