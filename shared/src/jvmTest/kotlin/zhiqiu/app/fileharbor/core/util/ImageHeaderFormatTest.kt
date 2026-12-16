package zhiqiu.app.fileharbor.core.util

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import zhiqiu.app.fileharbor.readImageFormat

class ImageHeaderFormatTest {
    @Test
    fun identifiesRenamedWebPFromItsSignature() {
        val file = Files.createTempFile("renamed-webp-", ".jpg").toFile()
        try {
            file.writeBytes("RIFF\u0004\u0000\u0000\u0000WEBP".encodeToByteArray())
            assertEquals("WebP", readImageFormat(file.path))
            file.writeText("Not an image")
            assertNull(readImageFormat(file.path))
        } finally {
            file.delete()
        }
    }

    @Test
    fun readsAvifCompatibilityBrandsWithoutGuessingForOtherContainers() {
        assertEquals(
            "AVIF",
            detectImageHeaderFormat("\u0000\u0000\u0000\u0014ftypmif1\u0000\u0000\u0000\u0000avif".byteInputStream()),
        )
        assertNull(detectImageHeaderFormat("\u0000\u0000\u0000\u0010ftypmp42\u0000\u0000\u0000\u0000".byteInputStream()))
    }
}
