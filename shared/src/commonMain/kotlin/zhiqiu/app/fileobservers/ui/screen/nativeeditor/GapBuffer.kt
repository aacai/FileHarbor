package zhiqiu.app.fileobservers.ui.screen.nativeeditor

/**
 * GapBuffer 数据结构，用于高效存储文本行
 * 核心原理：维护一个 gap（空白区域），插入删除在 gap 附近时性能最优
 */
class GapBuffer(initialCapacity: Int = 16) {

    private var buffer: Array<String?> = arrayOfNulls(initialCapacity)
    private var gapStart = 0
    private var gapEnd = initialCapacity
    private var _size = 0

    /** 当前行数 */
    val size: Int
        get() = _size

    /** 当前行数（别名） */
    val lineCount: Int
        get() = _size

    /** gap 的大小 */
    private val gapSize: Int
        get() = gapEnd - gapStart

    /** 确保 gap 有足够空间 */
    private fun ensureCapacity(required: Int) {
        if (gapSize >= required) return

        val newCapacity = maxOf(buffer.size * 2, _size + required)
        val newBuffer = arrayOfNulls<String>(newCapacity)
        val newGapSize = newCapacity - _size

        // 复制 gap 之前的数据
        for (i in 0 until gapStart) {
            newBuffer[i] = buffer[i]
        }
        // 复制 gap 之后的数据到新位置
        for (i in gapEnd until buffer.size) {
            newBuffer[i - buffer.size + newCapacity] = buffer[i]
        }

        buffer = newBuffer
        gapEnd = gapStart + newGapSize
    }

    /** 将 gap 移动到指定逻辑索引位置 */
    private fun moveGapTo(index: Int) {
        if (index == gapStart) return

        if (index < gapStart) {
            // 向左移动 gap：将 [index, gapStart) 移到 gap 右边
            val moveCount = gapStart - index
            for (i in 0 until moveCount) {
                buffer[gapEnd - moveCount + i] = buffer[index + i]
                buffer[index + i] = null
            }
            gapEnd -= moveCount
            gapStart = index
        } else {
            // 向右移动 gap：将 [gapEnd, gapEnd + (index - gapStart)) 移到 gap 左边
            val moveCount = index - gapStart
            for (i in 0 until moveCount) {
                buffer[gapStart + i] = buffer[gapEnd + i]
                buffer[gapEnd + i] = null
            }
            gapStart = index
            gapEnd += moveCount
        }
    }

    /** 将逻辑索引转换为实际索引 */
    private fun logicalToPhysical(index: Int): Int {
        return if (index < gapStart) index else gapEnd + (index - gapStart)
    }

    /** 获取指定索引的行 */
    fun getLine(index: Int): String {
        if (index < 0 || index >= _size) {
            throw IndexOutOfBoundsException("Index: $index, Size: $_size")
        }
        val physical = logicalToPhysical(index)
        return buffer[physical]!!
    }

    /** 设置指定索引的行内容 */
    fun setLine(index: Int, text: String) {
        if (index < 0 || index >= _size) {
            throw IndexOutOfBoundsException("Index: $index, Size: $_size")
        }
        buffer[logicalToPhysical(index)] = text
    }

    /** 在指定索引插入一行 */
    fun insertLine(index: Int, line: String) {
        if (index < 0 || index > _size) {
            throw IndexOutOfBoundsException("Index: $index, Size: $_size")
        }

        ensureCapacity(1)
        moveGapTo(index)

        buffer[gapStart] = line
        gapStart++
        _size++
    }

    /** 删除指定索引的行 */
    fun deleteLine(index: Int) {
        if (index < 0 || index >= _size) {
            throw IndexOutOfBoundsException("Index: $index, Size: $_size")
        }

        moveGapTo(index)
        // moveGapTo 会把被删行挤到 gapEnd；清掉并右扩 gap，使后续行仍从 gapEnd 起连续可读
        if (gapEnd < buffer.size) {
            buffer[gapEnd] = null
        }
        gapEnd++
        _size--
    }

    /** 获取所有行的列表 */
    fun getLines(): List<String> {
        val result = ArrayList<String>(_size)
        for (i in 0 until gapStart) {
            buffer[i]?.let { result.add(it) }
        }
        var i = gapEnd
        while (result.size < _size && i < buffer.size) {
            buffer[i]?.let { result.add(it) }
            i++
        }
        return result
    }

    /** 获取完整文本（用换行符连接） */
    fun getText(): String {
        val sb = StringBuilder()
        var first = true
        for (i in 0 until gapStart) {
            if (!first) sb.append('\n')
            sb.append(buffer[i])
            first = false
        }
        for (i in gapEnd until buffer.size) {
            if (buffer[i] != null) {
                if (!first) sb.append('\n')
                sb.append(buffer[i])
                first = false
            }
        }
        return sb.toString()
    }

    /** 清空所有内容 */
    fun clear() {
        gapStart = 0
        gapEnd = buffer.size
        _size = 0
        for (i in buffer.indices) {
            buffer[i] = null
        }
    }
}