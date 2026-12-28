package java.nio.channels

import java.io.Closeable
import java.io.File
import java.nio.ByteBuffer

/** 鸿蒙侧 java.nio.channels 兼容层：基于 File 的随机读写通道。 */

interface SeekableByteChannel : Closeable {
    fun read(dst: ByteBuffer): Int
    fun write(src: ByteBuffer): Int
    fun position(): Long
    fun position(newPosition: Long): SeekableByteChannel
    fun size(): Long
    fun truncate(size: Long): SeekableByteChannel
}

class FileChannel(private val file: File) : SeekableByteChannel {
    private var data = if (file.exists()) file.readBytes() else ByteArray(0)
    private var pos = 0
    private var dirty = false
    override fun read(dst: ByteBuffer): Int {
        if (pos >= data.size || !dst.hasRemaining) return -1
        val n = minOf(dst.remaining, data.size - pos)
        dst.put(data, pos, n)
        pos += n
        return n
    }
    override fun write(src: ByteBuffer): Int {
        val n = src.remaining
        if (pos + n > data.size) data = data.copyOf(pos + n)
        src.get(data, pos, n)
        pos += n
        dirty = true
        return n
    }
    override fun position(): Long = pos.toLong()
    override fun position(newPosition: Long): SeekableByteChannel {
        pos = newPosition.toInt().coerceAtLeast(0)
        return this
    }
    override fun size(): Long = data.size.toLong()
    override fun truncate(size: Long): SeekableByteChannel {
        data = data.copyOf(size.toInt())
        dirty = true
        return this
    }
    override fun close() { if (dirty) file.writeBytes(data) }
}
