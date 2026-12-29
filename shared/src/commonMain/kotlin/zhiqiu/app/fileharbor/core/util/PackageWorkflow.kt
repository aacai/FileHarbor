package zhiqiu.app.fileharbor.core.util

import org.jf.smali.Smali
import org.jf.smali.SmaliOptions
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import java.util.zip.ZipEntry

internal object PackageWorkflow {
    fun javaPreview(source: File, temp: File): File {
        val work = Files.createTempDirectory(temp.toPath(), "java-preview-").toFile()
        val dex = File(work, "classes.dex")
        try {
            val options = SmaliOptions().apply { outputDexFile = dex.path }
            check(Smali.assemble(options, source.path) && dex.isFile) { "Invalid Smali" }
            val descriptor = org.jf.dexlib2.DexFileFactory.loadDexFile(dex, null).classes.single().type
            val text = DecompilerUtils.decompileWithJadx(dex, descriptor, DecompilerUtils.JadxMode.AUTO)
            return File(work, source.nameWithoutExtension + ".java").apply { writeText(text) }
        } catch (e: Exception) {
            work.deleteRecursively()
            throw e
        } finally {
            dex.delete()
        }
    }

    // Recreate the ZIP directory so that the unsigned copy cannot retain a stale signing block.
    fun replaceHapEntry(input: File, member: String, replacement: File): File {
        require(input.extension.lowercase() in setOf("hap", "hsp") && replacement.isFile)
        val output = File(input.absoluteFile.parentFile, input.nameWithoutExtension + "_unsigned." + input.extension)
        val temp = File.createTempFile(".hap-", ".tmp", output.parentFile)
        try {
            ZipFile(input).use { archive ->
                require(archive.getEntry(member)?.isDirectory == false)
                ZipOutputStream(temp.outputStream().buffered()).use { writer ->
                    for (entry in archive.entries()) {
                        val name = entry.name
                        require(!name.startsWith('/') && !name.contains('\\') && ".." !in name.split('/'))
                        val next = ZipEntry(name).apply {
                            time = entry.time
                            if (entry.method == ZipEntry.STORED) {
                                method = ZipEntry.STORED
                                if (name == member) {
                                    size = replacement.length()
                                    val checksum = java.util.zip.CRC32()
                                    replacement.inputStream().use { data ->
                                        val bytes = ByteArray(DEFAULT_BUFFER_SIZE)
                                        while (true) {
                                            val n = data.read(bytes)
                                            if (n < 0) break
                                            checksum.update(bytes, 0, n)
                                        }
                                    }
                                    crc = checksum.value
                                } else {
                                    size = entry.size
                                    crc = entry.crc
                                }
                            }
                        }
                        writer.putNextEntry(next)
                        if (!entry.isDirectory) {
                            val stream = if (name == member) replacement.inputStream() else archive.getInputStream(entry)
                            stream.use { it.copyTo(writer) }
                        }
                        writer.closeEntry()
                    }
                }
            }
            Files.move(temp.toPath(), output.toPath())
            return output
        } finally {
            temp.delete()
        }
    }
}
