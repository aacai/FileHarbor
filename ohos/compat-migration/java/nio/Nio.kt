package java.nio

import java.io.File
import java.io.IOException

/** 鸿蒙侧 java.nio 兼容层：ByteBuffer/ByteOrder/Charset 为纯内存实现，Files/Path 桥接 File。 */

enum class ByteOrder(val littleEndian: Boolean) {
    BIG_ENDIAN(false), LITTLE_ENDIAN(true);
    companion object {
        val nativeOrder: ByteOrder = LITTLE_ENDIAN
    }
}

open class Charset(val name: String) {
    companion object {
        val UTF_8 = Charset("UTF-8")
        fun forName(name: String): Charset = Charset(name)
        fun defaultCharset(): Charset = UTF_8
    }
    fun encode(s: String): ByteBuffer = ByteBuffer.wrap(s.encodeToByteArray())
    fun decode(b: ByteBuffer): String = b.array().decodeToString()
}

class ByteBuffer private constructor(private var buf: ByteArray, private var _pos: Int, private var _limit: Int) {
    var order: ByteOrder = ByteOrder.nativeOrder
    val capacity: Int get() = buf.size
    var position: Int
        get() = _pos
        set(value) { _pos = value.coerceIn(0, _limit) }
    var limit: Int
        get() = _limit
        set(value) { _limit = value.coerceIn(0, buf.size); if (_pos > _limit) _pos = _limit }
    val remaining: Int get() = _limit - _pos
    val hasRemaining: Boolean get() = remaining > 0
    fun clear() { _limit = buf.size; _pos = 0 }
    fun flip() { _limit = _pos; _pos = 0 }
    fun rewind() { _pos = 0 }
    fun array(): ByteArray = buf
    fun arrayOffset(): Int = 0
    fun isDirect(): Boolean = false
    fun get(): Byte = buf[_pos++]
    fun get(b: ByteArray): ByteBuffer = get(b, 0, b.size)
    fun get(b: ByteArray, off: Int, len: Int): ByteBuffer {
        buf.copyInto(b, off, _pos, _pos + len)
        _pos += len
        return this
    }
    fun get(index: Int): Byte = buf[index]
    fun put(b: Byte): ByteBuffer { buf[_pos++] = b; return this }
    fun put(b: ByteArray): ByteBuffer = put(b, 0, b.size)
    fun put(b: ByteArray, off: Int, len: Int): ByteBuffer {
        b.copyInto(buf, _pos, off, off + len)
        _pos += len
        return this
    }
    fun put(index: Int, b: Byte): ByteBuffer { buf[index] = b; return this }
    fun getShort(): Short {
        val b0 = get().toInt() and 0xFF
        val b1 = get().toInt() and 0xFF
        return (if (order == ByteOrder.LITTLE_ENDIAN) (b1 shl 8) or b0 else (b0 shl 8) or b1).toShort()
    }
    fun putShort(v: Short): ByteBuffer {
        val x = v.toInt() and 0xFFFF
        if (order == ByteOrder.LITTLE_ENDIAN) { put((x and 0xFF).toByte()); put((x shr 8).toByte()) }
        else { put((x shr 8).toByte()); put((x and 0xFF).toByte()) }
        return this
    }
    fun getInt(): Int {
        val b0 = get().toInt() and 0xFF
        val b1 = get().toInt() and 0xFF
        val b2 = get().toInt() and 0xFF
        val b3 = get().toInt() and 0xFF
        return if (order == ByteOrder.LITTLE_ENDIAN) (b3 shl 24) or (b2 shl 16) or (b1 shl 8) or b0
        else (b0 shl 24) or (b1 shl 16) or (b2 shl 8) or b3
    }
    fun putInt(v: Int): ByteBuffer {
        if (order == ByteOrder.LITTLE_ENDIAN) {
            put((v and 0xFF).toByte()); put((v shr 8 and 0xFF).toByte())
            put((v shr 16 and 0xFF).toByte()); put((v shr 24 and 0xFF).toByte())
        } else {
            put((v shr 24 and 0xFF).toByte()); put((v shr 16 and 0xFF).toByte())
            put((v shr 8 and 0xFF).toByte()); put((v and 0xFF).toByte())
        }
        return this
    }
    fun getLong(): Long = (getInt().toLong() and 0xFFFFFFFFL) shl 32 or (getInt().toLong() and 0xFFFFFFFFL)
    fun putLong(v: Long): ByteBuffer { putInt((v shr 32).toInt()); putInt(v.toInt()); return this }
    fun getFloat(): Float = Float.fromBits(getInt())
    fun putFloat(v: Float): ByteBuffer = putInt(v.toBits())
    fun getDouble(): Double = Double.fromBits(getLong())
    fun putDouble(v: Double): ByteBuffer = putLong(v.toBits())
    fun duplicate(): ByteBuffer = ByteBuffer(buf.copyOf(), _pos, _limit).also { it.order = order }
    fun slice(): ByteBuffer = ByteBuffer(buf.copyOfRange(_pos, _limit), 0, _limit - _pos).also { it.order = order }
    fun asReadOnlyBuffer(): ByteBuffer = duplicate()

    companion object {
        fun allocate(capacity: Int): ByteBuffer = ByteBuffer(ByteArray(capacity), 0, capacity)
        fun allocateDirect(capacity: Int): ByteBuffer = allocate(capacity)
        fun wrap(array: ByteArray): ByteBuffer = ByteBuffer(array, 0, array.size)
        fun wrap(array: ByteArray, offset: Int, length: Int): ByteBuffer =
            ByteBuffer(array.copyOfRange(offset, offset + length), 0, length)
    }
}

class Path(private val raw: String) {
    val fileName: Path get() = Path(raw.substringAfterLast('/'))
    fun getFileName(): Path = fileName
    fun toAbsolutePath(): Path = Path(raw)
    fun resolve(other: String): Path = Path("$raw/$other".replace("//", "/"))
    fun resolveSibling(other: String): Path = Path(raw.substringBeforeLast('/') + "/" + other)
    fun normalize(): Path = Path(raw)
    fun toFile(): File = File(raw)
    override fun toString(): String = raw
}

enum class StandardCopyOption { REPLACE_EXISTING, ATOMIC_MOVE, COPY_ATTRIBUTES }
enum class LinkOption { NOFOLLOW_LINKS }
enum class FileVisitResult { CONTINUE, TERMINATE, SKIP_SUBTREE, SKIP_SIBLINGS }
enum class PosixFilePermission { OWNER_READ, OWNER_WRITE, OWNER_EXECUTE, GROUP_READ, GROUP_WRITE, GROUP_EXECUTE, OTHERS_READ, OTHERS_WRITE, OTHERS_EXECUTE }

interface BasicFileAttributes {
    fun size(): Long
    fun isDirectory(): Boolean
    fun isRegularFile(): Boolean
    fun lastModifiedTime(): Long
}

abstract class SimpleFileVisitor<T> {
    open fun preVisitDirectory(dir: T, attrs: BasicFileAttributes): FileVisitResult = FileVisitResult.CONTINUE
    open fun visitFile(file: T, attrs: BasicFileAttributes): FileVisitResult = FileVisitResult.CONTINUE
    open fun visitFileFailed(file: T, exc: IOException): FileVisitResult = FileVisitResult.TERMINATE
    open fun postVisitDirectory(dir: T, exc: IOException?): FileVisitResult = FileVisitResult.CONTINUE
}

class AtomicMoveNotSupportedException : IOException()
class DirectoryNotEmptyException : IOException()
class FileAlreadyExistsException : IOException()

object Files {
    fun exists(path: Path, vararg options: LinkOption): Boolean = path.toFile().exists()
    fun isDirectory(path: Path, vararg options: LinkOption): Boolean = path.toFile().isDirectory()
    fun isRegularFile(path: Path, vararg options: LinkOption): Boolean = path.toFile().isFile()
    fun size(path: Path): Long = path.toFile().length()
    fun createDirectories(dir: Path, vararg attrs: PosixFilePermission): Path { dir.toFile().mkdirs(); return dir }
    fun createDirectory(dir: Path, vararg attrs: PosixFilePermission): Path { dir.toFile().mkdir(); return dir }
    fun delete(path: Path) { if (!path.toFile().delete()) throw IOException("delete failed: $path") }
    fun deleteIfExists(path: Path): Boolean = path.toFile().delete()
    fun readAllBytes(path: Path): ByteArray = path.toFile().readBytes()
    fun write(path: Path, bytes: ByteArray, vararg options: StandardCopyOption): Path {
        path.toFile().writeBytes(bytes)
        return path
    }
    fun readString(path: Path, charset: Charset = Charset.UTF_8): String = path.toFile().readText()
    fun writeString(path: Path, content: CharSequence, vararg options: StandardCopyOption): Path {
        path.toFile().writeText(content.toString())
        return path
    }
    fun copy(source: Path, target: Path, vararg options: StandardCopyOption): Path {
        target.toFile().writeBytes(source.toFile().readBytes())
        return target
    }
    fun move(source: Path, target: Path, vararg options: StandardCopyOption): Path {
        copy(source, target)
        delete(source)
        return target
    }
    fun createTempFile(prefix: String, suffix: String, vararg attrs: PosixFilePermission): Path {
        val f = java.io.File.createTempFile(prefix, suffix)
        return Path(f.path)
    }
    fun walkFileTree(start: Path, visitor: SimpleFileVisitor<Path>) {
        val f = start.toFile()
        val attrs = object : BasicFileAttributes {
            override fun size() = f.length()
            override fun isDirectory() = f.isDirectory()
            override fun isRegularFile() = f.isFile()
            override fun lastModifiedTime() = f.lastModified()
        }
        if (f.isDirectory()) {
            if (visitor.preVisitDirectory(start, attrs) == FileVisitResult.TERMINATE) return
            f.listFiles()?.forEach { child ->
                val cp = Path(child.path)
                if (child.isDirectory()) walkFileTree(cp, visitor)
                else visitor.visitFile(cp, object : BasicFileAttributes {
                    override fun size() = child.length()
                    override fun isDirectory() = false
                    override fun isRegularFile() = true
                    override fun lastModifiedTime() = child.lastModified()
                })
            }
            visitor.postVisitDirectory(start, null)
        } else {
            visitor.visitFile(start, attrs)
        }
    }
}

object Paths {
    fun get(first: String, vararg more: String): Path = Path((listOf(first) + more).joinToString("/"))
}

object StandardCharsets {
    val UTF_8 = Charset.UTF_8
    val ISO_8859_1 = Charset("ISO-8859-1")
    val US_ASCII = Charset("US-ASCII")
}
