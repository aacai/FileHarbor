package java.io

import java.nio.channels.FileChannel

/** 鸿蒙侧 java.io 流兼容层：基于 File 的字节读写，真读写沙箱文件系统。 */

open class IOException(message: String? = null, cause: Throwable? = null) : Exception(message, cause)

abstract class InputStream {
    abstract fun read(): Int
    open fun read(b: ByteArray): Int = read(b, 0, b.size)
    open fun read(b: ByteArray, off: Int, len: Int): Int {
        if (len == 0) return 0
        val first = read()
        if (first == -1) return -1
        b[off] = first.toByte()
        var n = 1
        while (n < len) {
            val c = read()
            if (c == -1) break
            b[off + n] = c.toByte()
            n++
        }
        return n
    }
    open fun readBytes(): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        while (true) {
            val n = read(buf)
            if (n < 0) break
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }
    open fun skip(n: Long): Long {
        var left = n
        while (left > 0 && read() != -1) left--
        return n - left
    }
    open fun available(): Int = 0
    open fun close() {}
    open fun mark(readlimit: Int) {}
    open fun reset() { throw IOException("mark/reset not supported") }
    open fun markSupported(): Boolean = false
}

abstract class OutputStream {
    abstract fun write(b: Int)
    open fun write(b: ByteArray) = write(b, 0, b.size)
    open fun write(b: ByteArray, off: Int, len: Int) {
        for (i in off until off + len) write(b[i].toInt())
    }
    open fun flush() {}
    open fun close() {}
}

class ByteArrayInputStream(private val buf: ByteArray) : InputStream() {
    private var pos = 0
    private var mark = 0
    override fun read(): Int = if (pos < buf.size) buf[pos++].toInt() and 0xFF else -1
    override fun read(b: ByteArray, off: Int, len: Int): Int {
        if (pos >= buf.size) return -1
        val n = minOf(len, buf.size - pos)
        buf.copyInto(b, off, pos, pos + n)
        pos += n
        return n
    }
    override fun skip(n: Long): Long { pos = minOf(buf.size, pos + n.toInt()); return n }
    override fun available(): Int = buf.size - pos
    override fun mark(readlimit: Int) { mark = pos }
    override fun reset() { pos = mark }
    override fun markSupported(): Boolean = true
}

class ByteArrayOutputStream : OutputStream() {
    private var buf = ByteArray(64)
    private var count = 0
    override fun write(b: Int) {
        if (count == buf.size) buf = buf.copyOf(buf.size * 2)
        buf[count++] = b.toByte()
    }
    override fun write(b: ByteArray, off: Int, len: Int) {
        if (count + len > buf.size) buf = buf.copyOf(maxOf(count + len, buf.size * 2))
        b.copyInto(buf, count, off, off + len)
        count += len
    }
    fun toByteArray(): ByteArray = buf.copyOf(count)
    fun size(): Int = count
    fun reset() { count = 0 }
    override fun toString(): String = buf.decodeToString(0, count)
}

class FileInputStream(private val file: File) : InputStream() {
    private val data = file.readBytes()
    private var pos = 0
    override fun read(): Int = if (pos < data.size) data[pos++].toInt() and 0xFF else -1
    override fun read(b: ByteArray, off: Int, len: Int): Int {
        if (pos >= data.size) return -1
        val n = minOf(len, data.size - pos)
        data.copyInto(b, off, pos, pos + n)
        pos += n
        return n
    }
    override fun skip(n: Long): Long { pos = minOf(data.size, pos + n.toInt()); return n }
    override fun available(): Int = data.size - pos
    val channel: FileChannel get() = FileChannel(file)
}

class FileOutputStream(private val file: File, private val append: Boolean = false) : OutputStream() {
    private val buf = ByteArrayOutputStream()
    private var closed = false
    override fun write(b: Int) { buf.write(b) }
    override fun write(b: ByteArray, off: Int, len: Int) { buf.write(b, off, len) }
    override fun flush() { commit() }
    override fun close() { if (!closed) { commit(); closed = true } }
    private fun commit() {
        val existing = if (append && file.exists()) file.readBytes() else ByteArray(0)
        file.writeBytes(existing + buf.toByteArray())
    }
    val channel: FileChannel get() = FileChannel(file)
}

class BufferedInputStream(private val src: InputStream) : InputStream() {
    private val buf = ByteArray(8192)
    private var pos = 0
    private var limit = 0
    override fun read(): Int {
        if (pos >= limit) {
            limit = src.read(buf)
            pos = 0
            if (limit <= 0) return -1
        }
        return buf[pos++].toInt() and 0xFF
    }
    override fun read(b: ByteArray, off: Int, len: Int): Int {
        var n = 0
        while (n < len) {
            val c = read()
            if (c == -1) { if (n == 0) return -1; break }
            b[off + n] = c.toByte()
            n++
        }
        return n
    }
    override fun close() = src.close()
}

class BufferedOutputStream(private val dst: OutputStream) : OutputStream() {
    private val buf = ByteArrayOutputStream()
    override fun write(b: Int) { buf.write(b) }
    override fun write(b: ByteArray, off: Int, len: Int) { buf.write(b, off, len) }
    override fun flush() { dst.write(buf.toByteArray()); buf.reset(); dst.flush() }
    override fun close() { flush(); dst.close() }
}

class SequenceInputStream(private val streams: List<InputStream>) : InputStream() {
    private var idx = 0
    override fun read(): Int {
        while (idx < streams.size) {
            val c = streams[idx].read()
            if (c != -1) return c
            streams[idx].close()
            idx++
        }
        return -1
    }
    override fun close() { while (idx < streams.size) streams[idx++].close() }
}

class StringReader(private val s: String) : InputStream() {
    private val bytes = s.encodeToByteArray()
    private var pos = 0
    override fun read(): Int = if (pos < bytes.size) bytes[pos++].toInt() and 0xFF else -1
}

class StringWriter : OutputStream() {
    private val buf = ByteArrayOutputStream()
    override fun write(b: Int) { buf.write(b) }
    override fun toString(): String = buf.toString()
}

class RandomAccessFile(private val file: File, mode: String) : Closeable {
    private var data = if (file.exists()) file.readBytes() else ByteArray(0)
    private var pos = 0
    private val writable = mode != "r"
    fun length(): Long = data.size.toLong()
    fun seek(p: Long) { pos = p.toInt().coerceIn(0, data.size) }
    fun getFilePointer(): Long = pos.toLong()
    fun read(): Int = if (pos < data.size) data[pos++].toInt() and 0xFF else -1
    fun read(b: ByteArray): Int = read(b, 0, b.size)
    fun read(b: ByteArray, off: Int, len: Int): Int {
        if (pos >= data.size) return -1
        val n = minOf(len, data.size - pos)
        data.copyInto(b, off, pos, pos + n)
        pos += n
        return n
    }
    fun readFully(b: ByteArray) { if (read(b) != b.size) throw IOException("EOF") }
    fun write(b: ByteArray) { write(b, 0, b.size) }
    fun write(b: ByteArray, off: Int, len: Int) {
        if (!writable) throw IOException("read only")
        if (pos + len > data.size) data = data.copyOf(pos + len)
        b.copyInto(data, pos, off, off + len)
        pos += len
    }
    fun write(b: Int) { write(byteArrayOf(b.toByte())) }
    fun setLength(newLen: Long) { data = data.copyOf(newLen.toInt()) }
    override fun close() { if (writable) file.writeBytes(data) }
}

interface Closeable { fun close() }
