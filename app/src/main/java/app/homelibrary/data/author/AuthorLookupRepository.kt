package app.homelibrary.data.author

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class AuthorRemoteInfo(
    val bio: String,
    val sourceUrl: String,
    val sourceName: String,
    val photoUrl: String? = null,
)

class AuthorLookupRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build(),
) {
    /** Ищет сведения во внешнем источнике. */
    suspend fun lookup(displayName: String): AuthorRemoteInfo? = withContext(Dispatchers.IO) {
        lookupChitai(displayName) ?: lookupMif(displayName)
    }

    /** Ищет автора на сайте Читай-города. */
    private fun lookupChitai(name: String): AuthorRemoteInfo? {
        return runCatching {
            val encoded = URLEncoder.encode(name, "UTF-8")
            val search = getJson("https://web-agr.chitai-gorod.ru/web/api/v2/search/author?query=$encoded")
                ?: getJson("https://web-agr.chitai-gorod.ru/web/api/v2/search/product?query=$encoded&limit=5")
            val slug = extractAuthorSlug(search) ?: return@runCatching null
            val pageUrl = "https://www.chitai-gorod.ru/author/$slug"
            val html = getText(pageUrl) ?: return@runCatching null
            val bio = extractBio(html) ?: return@runCatching null
            AuthorRemoteInfo(bio = bio, sourceUrl = pageUrl, sourceName = "Читай-город", photoUrl = extractPhoto(html))
        }.getOrNull()
    }

    /** Ищет автора или книгу на сайте МИФ. */
    private fun lookupMif(name: String): AuthorRemoteInfo? {
        return runCatching {
            val encoded = URLEncoder.encode(name, "UTF-8")
            val searchHtml = getText("https://www.mann-ivanov-ferber.ru/search/?q=$encoded") ?: return@runCatching null
            val href = Regex("""href="(/authors/[^"]+/)"""").find(searchHtml)?.groupValues?.get(1)
                ?: return@runCatching null
            val pageUrl = "https://www.mann-ivanov-ferber.ru$href"
            val html = getText(pageUrl) ?: return@runCatching null
            val bio = extractBio(html) ?: return@runCatching null
            AuthorRemoteInfo(bio = bio, sourceUrl = pageUrl, sourceName = "МИФ", photoUrl = extractPhoto(html))
        }.getOrNull()
    }

    /** Достаёт адрес страницы автора из ответа поиска. */
    private fun extractAuthorSlug(json: JSONObject?): String? {
        if (json == null) return null
        val data = json.optJSONArray("data") ?: json.optJSONArray("items") ?: return null
        for (i in 0 until data.length()) {
            val item = data.optJSONObject(i) ?: continue
            val slug = item.optString("slug").ifBlank { item.optString("url") }
            if (slug.contains("author") || slug.matches(Regex("""[a-z0-9\-]+-\d+"""))) {
                return slug.substringAfterLast("/").ifBlank { slug }
            }
            val authors = item.optJSONArray("authors")
            if (authors != null && authors.length() > 0) {
                val author = authors.optJSONObject(0)
                val authorSlug = author?.optString("slug").orEmpty()
                if (authorSlug.isNotBlank()) return authorSlug
            }
        }
        return null
    }

    /** Достаёт ссылку на фото автора из HTML. */
    private fun extractPhoto(html: String): String? {
        val og = Regex(
            """<meta[^>]+property=["']og:image["'][^>]+content=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE,
        ).find(html)?.groupValues?.get(1)
        val twitter = Regex(
            """<meta[^>]+name=["']twitter:image["'][^>]+content=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE,
        ).find(html)?.groupValues?.get(1)
        return (og ?: twitter)?.takeIf { it.startsWith("http") }
    }

    /** Достаёт биографию автора из HTML. */
    private fun extractBio(html: String): String? {
        val og = Regex(
            """<meta[^>]+property=["']og:description["'][^>]+content=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE,
        ).find(html)?.groupValues?.get(1)
        val paragraphs = Regex("""<p[^>]*>(.*?)</p>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .findAll(html)
            .map { stripTags(it.groupValues[1]) }
            .filter { it.length > 80 }
            .take(4)
            .toList()
        val text = paragraphs.joinToString("\n\n").ifBlank { og.orEmpty() }
        return text.takeIf { it.length > 40 }?.take(2000)
    }

    /** Убирает HTML-теги из текста. */
    private fun stripTags(value: String): String {
        return value
            .replace(Regex("<[^>]+>"), " ")
            .replace("&nbsp;", " ")
            .replace("&quot;", "\"")
            .replace("&amp;", "&")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /** Скачивает JSON по адресу. */
    private fun getJson(url: String): JSONObject? {
        val body = getText(url) ?: return null
        return runCatching { JSONObject(body) }.getOrNull()
    }

    /** Скачивает текст страницы по адресу. */
    private fun getText(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) HomeLibrary/1.0")
            .header("Accept-Language", "ru-RU,ru;q=0.9")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            return response.body?.string()
        }
    }
}
