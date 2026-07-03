package zhiqiu.app.fileobservers.data

data class ApkSignSchemeConfig(
    val v1Enabled: Boolean = true,
    val v2Enabled: Boolean = true,
    val v3Enabled: Boolean = true
) {
    val hasAnyEnabled: Boolean get() = v1Enabled || v2Enabled || v3Enabled

    fun summaryLabel(): String = buildList {
        if (v1Enabled) add("V1")
        if (v2Enabled) add("V2")
        if (v3Enabled) add("V3")
    }.joinToString(" + ").ifBlank { "—" }
}
