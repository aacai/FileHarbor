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

    /**
     * 自动模式：按优先级遍历所有供应商（每个供应商内部已有多端点回退），
     * 任意一个成功即返回，全部失败才报错。
     */
    suspend fun autoTranslate(
        text: String,
        from: String,
        to: String,
        providers: List<TranslateProvider> = TranslateProviders.all.filter { it.id != "auto" }
    ): Result<String> {
        if (text.isBlank()) return Result.success("")
        var lastError: Throwable? = null
        for (provider in providers) {
            provider.translate(text, from, to)
                .onSuccess { return Result.success(it) }
                .onFailure { lastError = it }
        }
        return Result.failure(lastError ?: IllegalStateException("All providers failed"))
    }
}
