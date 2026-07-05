package zhiqiu.app.fileobservers.core.util

object TranslateUtils {

    suspend fun translate(
        text: String,
        from: String,
        to: String,
        providerId: String = TranslateProviders.DEFAULT_ID
    ): Result<String> {
        if (text.isBlank()) return Result.success("")
        return TranslateProviders.byId(providerId).translate(text, from, to)
    }
}
