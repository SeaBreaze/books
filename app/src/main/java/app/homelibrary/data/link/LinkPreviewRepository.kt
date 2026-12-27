package app.homelibrary.data.link

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class LinkPreview(
    val url: String,
    val title: String,
    val description: String,
)

class LinkPreviewRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build(),
) {
    /** Находит ссылки в тексте. */
    fun extractUrls(text: String): List<String> {
        return Regex("""https?://[^\s]+""")
            .findAll(text)
            .map { it.value.trimEnd('.', ',', ';', ')', ']') }
            .distinct()
            .toList()
    }

    /** Загружает заголовок и описание страницы по ссылке. */
    suspend fun preview(url: String): LinkPreview? = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) HomeLibrary/1.0")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val html = response.body?.string().orEmpty()
                    .replace(Regex("<img[\\s\\S]*?>", RegexOption.IGNORE_CASE), " ")
                val title = meta(html, "og:title")
                    ?: Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                        .find(html)?.groupValues?.get(1)
                val description = meta(html, "og:description")
                    ?: meta(html, "description")
                if (title.isNullOrBlank() && description.isNullOrBlank()) return@runCatching null
                LinkPreview(
                    url = url,
                    title = strip(title.orEmpty()).ifBlank { url },
                    description = strip(description.orEmpty()),
                )
            }
        }.getOrNull()
    }

    /** Читает meta-тег страницы. */
    private fun meta(html: String, property: String): String? {
        val patterns = listOf(
            """<meta[^>]+(?:property|name)=["']$property["'][^>]+content=["']([^"']+)["']""",
            """<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["']$property["']""",
        )
        patterns.forEach { pattern ->
            Regex(pattern, RegexOption.IGNORE_CASE).find(html)?.groupValues?.get(1)?.let { return it }
        }
        return null
    }

    /** Убирает HTML-теги из текста превью. */
    private fun strip(value: String): String {
        return value
            .replace(Regex("<[^>]+>"), " ")
            .replace("&nbsp;", " ")
            .replace("&quot;", "\"")
            .replace("&amp;", "&")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
