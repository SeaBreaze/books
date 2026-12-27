package app.homelibrary.data.isbn

import app.homelibrary.data.db.PublisherEntity
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class PublisherLookupRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .cookieJar(okhttp3.CookieJar.NO_COOKIES)
        .build(),
) {
    /** Ищет карточку книги на сайте издательства по ISBN или названию. */
    fun lookup(
        isbn: String?,
        title: String,
        publisherName: String?,
        catalog: List<PublisherEntity>,
    ): BookDraft? {
        val site = resolve(publisherName, catalog) ?: return null
        if (site.websiteUrl.contains("mann-ivanov-ferber.ru")) {
            lookupMif(isbn, title, site)?.let { return it }
        }
        val queries = buildList {
            isbn?.let { addAll(isbnQueries(it)) }
            title.takeIf { it.isNotBlank() }?.let(::add)
        }.distinct()
        queries.forEach { query ->
            val searchUrl = site.searchUrlTemplate.replace("{query}", URLEncoder.encode(query, "UTF-8"))
            val html = getHtml(searchUrl) ?: return@forEach
            parseIfBook(html, isbn, site.name)?.let { return it }
            PublisherBookParser.bookLinks(html, searchUrl).take(4).forEach { link ->
                val page = getHtml(link) ?: return@forEach
                parseIfBook(page, isbn, site.name)?.let { return it }
            }
        }
        return null
    }

    /** Ищет автора или книгу на сайте МИФ. */
    private fun lookupMif(isbn: String?, title: String, site: ResolvedSite): BookDraft? {
        val queries = listOfNotNull(title.takeIf { it.isNotBlank() }, isbn, isbn?.let(::dashedGuess))
        queries.forEach { query ->
            val url = "https://www.mann-ivanov-ferber.ru/product/search/?apimode=1&query=" +
                URLEncoder.encode(query, "UTF-8")
            val json = getHtml(url) ?: return@forEach
            val products = runCatching { JSONObject(json).optJSONArray("products") }.getOrNull() ?: return@forEach
            for (i in 0 until products.length()) {
                val item = products.optJSONObject(i) ?: continue
                val productUrl = item.optString("url").replace("http://", "https://")
                if (productUrl.isBlank()) continue
                val page = getHtml(productUrl) ?: continue
                parseIfBook(page, isbn, site.name)?.let { found ->
                    val authors = mutableListOf<String>()
                    val array = item.optJSONArray("authors")
                    if (array != null) {
                        for (j in 0 until array.length()) {
                            array.optJSONObject(j)?.optString("name")?.takeIf { it.isNotBlank() }?.let(authors::add)
                        }
                    }
                    return found.copy(
                        title = found.title.ifBlank { item.optString("title") },
                        authors = found.authors.ifEmpty { authors },
                        coverUrl = found.coverUrl
                            ?: item.optJSONObject("cover")?.optString("large")?.let { cover ->
                                if (cover.startsWith("http")) cover else "https://www.mann-ivanov-ferber.ru$cover"
                            },
                    )
                }
            }
        }
        return null
    }

    /** Разбирает HTML, если это карточка нужной книги. */
    private fun parseIfBook(html: String, isbn: String?, publisherName: String): BookDraft? {
        if (!PublisherBookParser.looksLikeBookPage(html, isbn)) return null
        val parsed = PublisherBookParser.parse(html, isbn, publisherName) ?: return null
        if (!isbn.isNullOrBlank() && parsed.isbn.isNotBlank() && parsed.isbn != isbn) return null
        return parsed.takeIf { it.title.isNotBlank() }
    }

    /** Находит сайт издательства по имени и каталогу. */
    private fun resolve(publisherName: String?, catalog: List<PublisherEntity>): ResolvedSite? {
        val matched = PublisherSites.match(publisherName)
        val fromDb = catalog.firstOrNull { entity ->
            PublisherSites.normalize(entity.name) == PublisherSites.normalize(publisherName) ||
                PublisherSites.match(entity.name)?.name == matched?.name
        }
        val website = fromDb?.websiteUrl?.ifBlank { null } ?: matched?.websiteUrl ?: return null
        val search = fromDb?.searchUrlTemplate?.ifBlank { null } ?: matched?.searchUrlTemplate ?: return null
        return ResolvedSite(fromDb?.name ?: matched?.name ?: publisherName.orEmpty(), website, search)
    }

    /** Собирает варианты ISBN для поиска на сайте издательства. */
    private fun isbnQueries(isbn: String): List<String> {
        val dashed = dashedGuess(isbn)
        return listOfNotNull(dashed, isbn, isbn.dropLast(1) + "-" + isbn.last()).distinct()
    }

    /** Собирает ISBN с дефисами для поиска. */
    private fun dashedGuess(isbn: String): String? {
        if (isbn.length != 13) return null
        return if (isbn.startsWith("9785") || isbn.startsWith("9795")) {
            "${isbn.substring(0, 3)}-${isbn[3]}-${isbn.substring(4, 6)}-${isbn.substring(6, 12)}-${isbn.last()}"
        } else {
            isbn.dropLast(1) + "-" + isbn.last()
        }
    }

    /** Скачивает HTML страницы. */
    private fun getHtml(url: String): String? = runCatching {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", HTML_USER_AGENT)
            .header("Accept", "text/html,application/json;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "ru-RU,ru;q=0.9")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@runCatching null
            response.body?.string()
        }
    }.getOrNull()

    private data class ResolvedSite(
        val name: String,
        val websiteUrl: String,
        val searchUrlTemplate: String,
    )

    companion object {
        private const val HTML_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    }
}
