package zhiqiu.app.fileobservers.core.util

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TranslateProvidersTest {

    @Test
    fun parseMyMemory() {
        assertEquals(
            "你好",
            MyMemoryTranslateProvider.parse("""{"responseData":{"translatedText":"你好"},"quota":""}""")
        )
    }

    @Test
    fun parseGoogle() {
        val json = """[[["你好","hello",null,null,1]],null,"en"]"""
        assertEquals("你好", GoogleTranslateProvider.parse(json))
    }

    @Test
    fun blankTextReturnsEmpty() = runBlocking {
        val r = MyMemoryTranslateProvider.translate("", "en", "zh")
        assertTrue(r.isSuccess)
        assertEquals("", r.getOrNull())
    }

    @Test
    fun endpointFallbackToSecondOnFailure() = runBlocking {
        val provider = FakeHttpProvider("fake", listOf("ep1", "ep2"), failCount = 1)
        val r = provider.translate("hi", "en", "zh")
        assertTrue(r.isSuccess)
        assertEquals(listOf("ep1", "ep2"), provider.attempted)
    }

    @Test
    fun allEndpointsFailReturnsFailure() = runBlocking {
        val provider = FakeHttpProvider("fake", listOf("ep1", "ep2"), failCount = 99)
        val r = provider.translate("hi", "en", "zh")
        assertTrue(r.isFailure)
        assertEquals(listOf("ep1", "ep2"), provider.attempted)
    }

    @Test
    fun autoTranslateSkipsFailingProvider() = runBlocking {
        val failing = object : TranslateProvider {
            override val id = "failing"
            override val displayName = "Failing"
            override suspend fun translate(text: String, from: String, to: String): Result<String> =
                Result.failure(RuntimeException("nope"))
        }
        val ok = object : TranslateProvider {
            override val id = "ok"
            override val displayName = "Ok"
            override suspend fun translate(text: String, from: String, to: String): Result<String> =
                Result.success("translated")
        }
        val r = TranslateUtils.autoTranslate("hi", "en", "zh", listOf(failing, ok))
        assertTrue(r.isSuccess)
        assertEquals("translated", r.getOrNull())
    }

    @Test
    fun autoTranslateAllFailReturnsFailure() = runBlocking {
        val failing = object : TranslateProvider {
            override val id = "failing"
            override val displayName = "Failing"
            override suspend fun translate(text: String, from: String, to: String): Result<String> =
                Result.failure(RuntimeException("nope"))
        }
        val r = TranslateUtils.autoTranslate("hi", "en", "zh", listOf(failing))
        assertTrue(r.isFailure)
    }

    @Test
    fun providerListContainsExpectedProviders() {
        val ids = TranslateProviders.all.map { it.id }
        assertTrue(ids.contains("mymemory"))
        assertTrue(ids.contains("google"))
        assertTrue(ids.contains("auto"))
    }

    private class FakeHttpProvider(
        id: String,
        endpoints: List<String>,
        private val failCount: Int = 0,
        private val body: String = """{"translatedText":"ok"}"""
    ) : HttpTranslateProvider(id, "Fake", endpoints) {
        val attempted = mutableListOf<String>()
        private var calls = 0
        override suspend fun performRequest(
            endpoint: String,
            text: String,
            from: String,
            to: String
        ): Result<String> {
            attempted.add(endpoint)
            calls++
            return if (calls <= failCount) Result.failure(RuntimeException("boom")) else Result.success(body)
        }

        override fun parse(json: String): String = "parsed"
    }
}
