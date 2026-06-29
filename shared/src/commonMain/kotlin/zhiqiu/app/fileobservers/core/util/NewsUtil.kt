package zhiqiu.app.fileobservers.core.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.ui.screen.ai.model.WebSearchResultItem
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object NewsUtil {

    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

    private const val TIMEOUT = 8000
    private const val PREVIEW_TIMEOUT = 10000

    suspend fun search(query: String): String {
        return formatResults(searchItems(query))
    }

    suspend fun searchItems(query: String): List<WebSearchResultItem> {
        return try {
            AppLogger.logger.d(tag = "NewsUtil") { "search start: query=$query" }
            val results = mutableListOf<WebSearchResultItem>()
            val preferNews = query.contains("新闻") || query.contains("大事") ||
                query.contains("最新") || query.contains("时事") || query.contains("热点")
            coroutineScope {
                val bing = async {
                    if (preferNews) fetchBingNews(query) else fetchBingCn(query)
                }
                val sogou = async { fetchSogou(query) }
                try { results.addAll(bing.await()) } catch (e: Exception) {
                    AppLogger.logger.w(tag = "NewsUtil") { "bing failed: ${e.message}" }
                }
                try { results.addAll(sogou.await()) } catch (e: Exception) {
                    AppLogger.logger.w(tag = "NewsUtil") { "sogou failed: ${e.message}" }
                }
                if (preferNews && results.isEmpty()) {
                    try { results.addAll(fetchBingCn(query)) } catch (e: Exception) {
                        AppLogger.logger.w(tag = "NewsUtil") { "bing web fallback failed: ${e.message}" }
                    }
                }
            }
            val final = results
                .distinctBy { it.title }
                .filter { it.title.length > 2 }
                .take(8)
            AppLogger.logger.d(tag = "NewsUtil") {
                "search done: raw=${results.size}, final=${final.size}"
            }
            final
        } catch (e: Exception) {
            AppLogger.logger.e(tag = "NewsUtil") { "search error: ${e.message}" }
            emptyList()
        }
    }

    fun formatResults(items: List<WebSearchResultItem>): String {
        return items.joinToString("\n\n") { item ->
            buildString {
                append("【${item.title}】")
                if (item.url.isNotBlank()) append("\n链接: ${item.url}")
                if (item.snippet.isNotBlank()) append("\n${item.snippet}")
            }
        }
    }

    suspend fun fetchPagePreview(url: String): String = withContext(Dispatchers.IO) {
        val html = httpGet(url, PREVIEW_TIMEOUT) ?: return@withContext ""
        val metaDesc = Regex(
            """<meta[^>]+name=["']description["'][^>]+content=["']([^"']*)["']""",
            RegexOption.IGNORE_CASE
        ).find(html)?.groupValues?.get(1)?.let { cleanText(it) }
            ?: Regex(
                """<meta[^>]+content=["']([^"']*)["'][^>]+name=["']description["']""",
                RegexOption.IGNORE_CASE
            ).find(html)?.groupValues?.get(1)?.let { cleanText(it) }

        val stripped = html
            .replace(Regex("<script[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<style[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<nav[\\s\\S]*?</nav>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<header[\\s\\S]*?</header>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<footer[\\s\\S]*?</footer>", RegexOption.IGNORE_CASE), " ")

        val paragraphs = Regex("<p[^>]*>([\\s\\S]*?)</p>", RegexOption.IGNORE_CASE)
            .findAll(stripped)
            .map { cleanText(it.groupValues[1]) }
            .filter { it.length > 20 }
            .take(6)
            .joinToString("\n\n")

        buildString {
            if (!metaDesc.isNullOrBlank()) {
                append(metaDesc)
            }
            if (paragraphs.isNotBlank()) {
                if (isNotEmpty()) append("\n\n")
                append(paragraphs)
            }
        }.take(2000).trim()
    }

    private data class SearchItem(val title: String, val snippet: String, val url: String)

    private suspend fun fetchBingCn(query: String): List<WebSearchResultItem> = withContext(Dispatchers.IO) {
        val html = httpGet("https://cn.bing.com/search?q=${URLEncoder.encode(query, "UTF-8")}&count=15")
        if (html == null) {
            AppLogger.logger.w(tag = "NewsUtil") { "BingCn: html null" }
            return@withContext emptyList()
        }
        val parsed = parseBing(html).map { it.toWebItem("Bing") }
        AppLogger.logger.d(tag = "NewsUtil") { "BingCn: html=${html.length}, parsed=${parsed.size}" }
        parsed
    }

    private suspend fun fetchBingNews(query: String): List<WebSearchResultItem> = withContext(Dispatchers.IO) {
        val html = httpGet("https://cn.bing.com/news/search?q=${URLEncoder.encode(query, "UTF-8")}&count=15")
        if (html == null) {
            AppLogger.logger.w(tag = "NewsUtil") { "BingNews: html null" }
            return@withContext emptyList()
        }
        val parsed = parseBingNews(html).map { it.toWebItem("Bing新闻") }
        AppLogger.logger.d(tag = "NewsUtil") { "BingNews: html=${html.length}, parsed=${parsed.size}" }
        parsed
    }

    private suspend fun fetchSogou(query: String): List<WebSearchResultItem> = withContext(Dispatchers.IO) {
        val html = httpGet("https://www.sogou.com/web?query=${URLEncoder.encode(query, "UTF-8")}")
        if (html == null) {
            AppLogger.logger.w(tag = "NewsUtil") { "Sogou: html null" }
            return@withContext emptyList()
        }
        val parsed = parseSogou(html).map { it.toWebItem("搜狗") }
        AppLogger.logger.d(tag = "NewsUtil") { "Sogou: html=${html.length}, parsed=${parsed.size}" }
        parsed
    }

    private fun SearchItem.toWebItem(source: String) = WebSearchResultItem(
        title = title,
        snippet = snippet,
        url = url,
        source = source
    )

    private fun httpGet(urlStr: String, timeout: Int = TIMEOUT): String? {
        return try {
            val url = URL(urlStr)
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = timeout
            conn.readTimeout = timeout
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("User-Agent", USER_AGENT)
            conn.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            conn.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9")
            val code = conn.responseCode
            AppLogger.logger.d(tag = "NewsUtil") { "httpGet $urlStr -> code=$code" }
            if (code == 200) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
            } else null
        } catch (e: Exception) {
            AppLogger.logger.w(tag = "NewsUtil") { "httpGet error: ${e.message}" }
            null
        }
    }

    private fun cleanText(s: String): String {
        return s
            .replace(Regex("<[^>]+>"), "")
            .replace("&nbsp;", " ")
            .replace("&ensp;", " ")
            .replace("&emsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&#0183;", "·")
            .replace(Regex("&#\\d+;"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun normalizeUrl(href: String, base: String = ""): String {
        val trimmed = href.trim()
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed
        if (trimmed.startsWith("//")) return "https:$trimmed"
        if (trimmed.startsWith("/") && base.isNotBlank()) {
            return base.trimEnd('/') + trimmed
        }
        return trimmed
    }

    private fun parseBing(html: String): List<SearchItem> {
        val results = mutableListOf<SearchItem>()
        val blockRegex = Regex("""<li class="b_algo[^"]*"[^>]*>(.*?)</li>""", RegexOption.DOT_MATCHES_ALL)
        val linkRegex = Regex("""<h2[^>]*>\s*<a[^>]*href="([^"]*)"[^>]*>(.*?)</a>""", RegexOption.DOT_MATCHES_ALL)
        val snippetRegex = Regex("""<p[^>]*>(.*?)</p>""", RegexOption.DOT_MATCHES_ALL)
        blockRegex.findAll(html).forEach { m ->
            val block = m.groupValues[1]
            val link = linkRegex.find(block)
            val title = cleanText(link?.groupValues?.get(2) ?: "")
            val url = normalizeUrl(link?.groupValues?.get(1) ?: "")
            val snippet = cleanText(snippetRegex.find(block)?.groupValues?.get(1) ?: "")
            if (title.isNotEmpty()) results.add(SearchItem(title, snippet, url))
        }
        if (results.isEmpty()) {
            linkRegex.findAll(html).forEach { m ->
                val title = cleanText(m.groupValues[2])
                val url = normalizeUrl(m.groupValues[1])
                if (title.length > 2) results.add(SearchItem(title, "", url))
            }
        }
        return results
    }

    private fun parseBingNews(html: String): List<SearchItem> {
        val results = mutableListOf<SearchItem>()
        val cardRegex = Regex("""<div class="news-card[^"]*"[^>]*>(.*?)</div>\s*</div>""", RegexOption.DOT_MATCHES_ALL)
        val linkRegex = Regex("""<a[^>]*class="title[^"]*"[^>]*href="([^"]*)"[^>]*>(.*?)</a>""", RegexOption.DOT_MATCHES_ALL)
        val snippetRegex = Regex("""<div class="snippet[^"]*"[^>]*>(.*?)</div>""", RegexOption.DOT_MATCHES_ALL)
        cardRegex.findAll(html).forEach { m ->
            val block = m.groupValues[1]
            val link = linkRegex.find(block)
            val title = cleanText(link?.groupValues?.get(2) ?: "")
            val url = normalizeUrl(link?.groupValues?.get(1) ?: "")
            val snippet = cleanText(snippetRegex.find(block)?.groupValues?.get(1) ?: "")
            if (title.isNotEmpty()) results.add(SearchItem(title, snippet, url))
        }
        if (results.isEmpty()) {
            return parseBing(html)
        }
        return results
    }

    private fun parseSogou(html: String): List<SearchItem> {
        val results = mutableListOf<SearchItem>()
        val linkRegex = Regex("""<h3[^>]*>\s*<a[^>]*href="([^"]*)"[^>]*>(.*?)</a>""", RegexOption.DOT_MATCHES_ALL)
        linkRegex.findAll(html).forEach { m ->
            val title = cleanText(m.groupValues[2])
            val url = normalizeUrl(m.groupValues[1], "https://www.sogou.com")
            if (title.length > 2) results.add(SearchItem(title, "", url))
        }
        return results
    }
}
