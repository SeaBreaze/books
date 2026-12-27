package app.homelibrary.data.isbn

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import app.homelibrary.data.db.AgeRating
import app.homelibrary.data.db.LibraryDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

class IsbnLookupRepository(
    private val context: Context,
    private val database: LibraryDatabase,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .cookieJar(SimpleCookieJar())
        .build(),
    private val htmlClient: OkHttpClient = client.newBuilder()
        .cookieJar(okhttp3.CookieJar.NO_COOKIES)
        .build(),
    private val publisherLookup: PublisherLookupRepository = PublisherLookupRepository(htmlClient),
    private val catalog: CatalogClient = CatalogClient(),
) {
    /** Ищет сведения во внешнем источнике. */
    suspend fun lookup(raw: String): Result<BookDraft> = withContext(Dispatchers.IO) {
        if (ChitaiGorodLinkParser.isChitaiUrl(raw)) {
            return@withContext lookupByChitaiUrl(raw)
        }
        val isbn = IsbnNormalizer.normalizeToIsbn13(raw)
            ?: return@withContext Result.failure(IllegalArgumentException("Некорректный ISBN"))

        val existingBook = database.bookDao().findByIsbn(isbn)
        val existingWish = database.wishlistDao().findOpenByIsbn(isbn)

        if (!isOnline()) {
            return@withContext Result.success(
                BookDraft(
                    isbn = isbn,
                    title = existingBook?.title.orEmpty(),
                    source = "pending",
                    existingBookId = existingBook?.id,
                    existingWishlistId = existingWish?.id,
                    catalogPending = existingBook == null,
                ),
            )
        }

        val remote = lookupRemote(isbn)

        if (remote == null && existingBook == null && existingWish == null) {
            return@withContext Result.success(
                BookDraft(
                    isbn = isbn,
                    title = "",
                    source = "manual",
                ),
            )
        }

        val draft = (remote ?: BookDraft(isbn = isbn, title = existingBook?.title.orEmpty(), source = "local"))
            .copy(
                existingBookId = existingBook?.id,
                existingWishlistId = existingWish?.id,
                title = remote?.title?.ifBlank { existingBook?.title.orEmpty() }
                    ?: existingBook?.title.orEmpty(),
            )
        Result.success(draft)
    }

    /** Ищет книгу по ссылке на товар Читай-города. */
    private suspend fun lookupByChitaiUrl(raw: String): Result<BookDraft> {
        val url = ChitaiGorodLinkParser.normalizeProductUrl(raw)
            ?: return Result.failure(IllegalArgumentException("Нужна ссылка на книгу из Читай-города"))
        val html = fetchProductHtml(url)
            ?: return Result.failure(IllegalStateException("Не удалось открыть страницу Читай-города. Попробуйте ещё раз или введите ISBN"))
        val parsed = ChitaiGorodLinkParser.parseProductHtml(html)
            ?: return Result.failure(IllegalStateException("Не удалось прочитать карточку книги"))
        val isbn = parsed.isbn.takeIf { it.isNotBlank() }?.let { IsbnNormalizer.normalizeToIsbn13(it) ?: it }
        val existingBook = isbn?.let { database.bookDao().findByIsbn(it) }
        val existingWish = isbn?.let { database.wishlistDao().findOpenByIsbn(it) }
        val remote = if (isbn != null) {
            lookupRemote(isbn)
        } else {
            enrichFromPublisher(parsed.takeIf { it.title.isNotBlank() } ?: parsed)
        } ?: enrichFromPublisher(parsed) ?: parsed
        if (isbn != null && remote.title.isNotBlank() && remote.source != "server") {
            catalog.save(remote.copy(isbn = isbn), database.catalogDao().setting("accessToken").orEmpty())
        }
        return Result.success(
            remote.copy(
                isbn = isbn ?: remote.isbn,
                existingBookId = existingBook?.id,
                existingWishlistId = existingWish?.id,
                title = remote.title.ifBlank { parsed.title },
                coverUrl = remote.coverUrl ?: parsed.coverUrl,
            ),
        )
    }

    /** Ищет карточку сначала на сервере, затем во внешних источниках. */
    suspend fun lookupRemote(isbn: String): BookDraft? {
        catalog.find(isbn)?.let { found ->
            return enrichFromPublisher(found) ?: found
        }
        val remote = enrichFromPublisher(
            lookupChitaiGorod(isbn)
                ?: lookupGoogleBooks(isbn)
                ?: lookupOpenLibrary(isbn),
        )
        if (remote != null && remote.title.isNotBlank()) {
            catalog.save(remote, database.catalogDao().setting("accessToken").orEmpty())
        }
        return remote
    }

    /** Проверяет, есть ли сеть для загрузки карточки. */
    fun isOnline(): Boolean {
        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivity.activeNetwork ?: return false
        val capabilities = connectivity.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /** Дополняет черновик данными с сайта издательства. */
    private suspend fun enrichFromPublisher(base: BookDraft?): BookDraft? {
        if (base == null) return null
        val publisherCard = publisherLookup.lookup(
            isbn = base.isbn.takeIf { it.isNotBlank() },
            title = base.title,
            publisherName = base.publisher,
            catalog = database.catalogDao().allPublishers(),
        )
        return BookDraftMerger.merge(base, publisherCard)
    }

    /** Скачивает обложку и сохраняет файл на устройстве. */
    suspend fun saveCoverLocally(isbn: String, coverUrl: String?): String? = withContext(Dispatchers.IO) {
        if (coverUrl.isNullOrBlank()) return@withContext null
        runCatching {
            val request = Request.Builder().url(coverUrl).header("User-Agent", USER_AGENT).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val bytes = response.body?.bytes() ?: return@runCatching null
                val dir = File(context.filesDir, "covers").apply { mkdirs() }
                val file = File(dir, "$isbn.jpg")
                file.writeBytes(bytes)
                file.absolutePath
            }
        }.getOrNull()
    }

    /** Ищет книгу в каталоге Читай-города по ISBN. */
    private fun lookupChitaiGorod(isbn: String): BookDraft? {
        return runCatching {
            ensureChitaiSession()
            val dashed = isbn.chunked(3).joinToString("-").let {
                // keep digits only search; API accepts compact ISBN too
                isbn
            }
            val url =
                "https://web-agr.chitai-gorod.ru/web/api/v2/search/product?query=$dashed&limit=5&page=1"
            val json = getJson(url, chitai = true) ?: return null
            val items = json.optJSONArray("data")
                ?: json.optJSONObject("data")?.optJSONArray("items")
                ?: json.optJSONArray("items")
                ?: return null
            val product = findMatchingProduct(items, isbn) ?: return null
            val id = product.optString("id").ifBlank { product.optInt("id").takeIf { it != 0 }?.toString() }
            val slug = product.optString("slug").ifBlank { product.optString("code") }
            val card = if (!id.isNullOrBlank()) {
                getJson("https://web-agr.chitai-gorod.ru/web/api/v1/products/slug/${slug.ifBlank { id }}", chitai = true)
                    ?: getJson("https://web-agr.chitai-gorod.ru/web/api/v1/products/info/$id", chitai = true)
            } else {
                null
            }
            parseChitai(isbn, product, card)
        }.getOrNull()
    }

    /** Собирает черновик книги из ответа Читай-города. */
    private fun parseChitai(isbn: String, product: JSONObject, card: JSONObject?): BookDraft {
        val source = card?.optJSONObject("data") ?: card ?: product
        val title = firstString(source, "title", "name")
            ?: firstString(product, "title", "name")
            ?: ""
        val authors = stringList(source, "authors")
            .ifEmpty { stringList(product, "authors") }
            .ifEmpty { listOfNotNull(firstString(source, "author", "authorName")) }
        val publisher = firstString(source, "publisher", "publisherName", "publisher_brand")
            ?: firstString(product, "publisher")
        val year = firstInt(source, "yearPublishing", "year", "publishedYear")
            ?: firstInt(product, "yearPublishing", "year")
        val pages = firstInt(source, "pages", "pageCount", "pagesCount")
        val cover = firstString(source, "image", "picture", "cover", "img")
            ?: firstString(product, "image", "picture")
        val series = firstString(source, "series", "seriesName")
            ?: source.optJSONObject("series")?.optString("title")
        val annotation = firstString(source, "description", "annotation")
        val ageRating = normalizeAge(
            firstString(source, "ageRating", "age", "ageLimit", "restriction")
                ?: firstString(product, "ageRating", "age"),
        )
        return BookDraft(
            isbn = isbn,
            title = title,
            authors = authors,
            publisher = publisher,
            year = year?.takeIf { it > 0 },
            languageCode = "ru",
            pageCount = pages,
            coverUrl = cover,
            seriesName = series,
            annotation = annotation,
            ageRating = ageRating,
            restrictionFlags = RestrictionParser.parse(listOfNotNull(annotation, source.toString()).joinToString("\n")),
            source = "chitai-gorod",
        )
    }

    /** Ищет книгу в Google Books по ISBN. */
    private fun lookupGoogleBooks(isbn: String): BookDraft? {
        return runCatching {
            val json = getJson("https://www.googleapis.com/books/v1/volumes?q=isbn:$isbn") ?: return null
            val items = json.optJSONArray("items") ?: return null
            if (items.length() == 0) return null
            val info = items.getJSONObject(0).optJSONObject("volumeInfo") ?: return null
            val authors = jsonStringList(info.optJSONArray("authors"))
            val publisher = info.optString("publisher").ifBlank { null }
            val year = info.optString("publishedDate").take(4).toIntOrNull()
            val language = info.optString("language").ifBlank { null }
            val pages = info.optInt("pageCount").takeIf { it > 0 }
            val image = info.optJSONObject("imageLinks")
            val cover = image?.optString("thumbnail")?.ifBlank { null }
                ?: image?.optString("smallThumbnail")?.ifBlank { null }
            BookDraft(
                isbn = isbn,
                title = info.optString("title"),
                authors = authors,
                publisher = publisher,
                year = year,
                languageCode = language,
                pageCount = pages,
                coverUrl = cover?.replace("http://", "https://"),
                annotation = info.optString("description").ifBlank { null },
                ageRating = if (info.optString("maturityRating") == "MATURE") "18+" else null,
                source = "google-books",
            )
        }.getOrNull()
    }

    /** Ищет книгу в Open Library по ISBN. */
    private fun lookupOpenLibrary(isbn: String): BookDraft? {
        lookupOpenLibraryBooksApi(isbn)?.let { return it }
        lookupOpenLibrarySearch(isbn)?.let { return it }
        return runCatching {
            val json = getJson("https://openlibrary.org/isbn/$isbn.json") ?: return null
            parseOpenLibraryEdition(isbn, json)
        }.getOrNull()
    }

    /** Ищет книгу в Open Library Books API. */
    private fun lookupOpenLibraryBooksApi(isbn: String): BookDraft? {
        return runCatching {
            val json = getJson(
                "https://openlibrary.org/api/books?bibkeys=ISBN:$isbn&format=json&jscmd=data",
            ) ?: return null
            val book = json.optJSONObject("ISBN:$isbn") ?: return null
            val title = book.optString("title")
            if (title.isBlank()) return null
            val authors = jsonStringList(book.optJSONArray("authors"))
            val publisher = book.optJSONArray("publishers")?.optJSONObject(0)?.optString("name")
            val year = book.optString("publish_date").filter { it.isDigit() }.takeLast(4).toIntOrNull()
            val pages = book.optInt("number_of_pages").takeIf { it > 0 }
            val cover = book.optJSONObject("cover")?.optString("large")
                ?: book.optJSONObject("cover")?.optString("medium")
            BookDraft(
                isbn = isbn,
                title = title,
                authors = authors,
                publisher = publisher,
                year = year,
                pageCount = pages,
                coverUrl = cover ?: "https://covers.openlibrary.org/b/isbn/$isbn-L.jpg?default=false",
                source = "open-library",
            )
        }.getOrNull()
    }

    /** Ищет книгу в поиске Open Library. */
    private fun lookupOpenLibrarySearch(isbn: String): BookDraft? {
        return runCatching {
            val json = getJson("https://openlibrary.org/search.json?isbn=$isbn") ?: return null
            val docs = json.optJSONArray("docs") ?: return null
            if (docs.length() == 0) return null
            val doc = docs.getJSONObject(0)
            val title = doc.optString("title")
            if (title.isBlank()) return null
            BookDraft(
                isbn = isbn,
                title = title,
                authors = jsonStringList(doc.optJSONArray("author_name")),
                publisher = doc.optJSONArray("publisher")?.optString(0),
                year = doc.optInt("first_publish_year").takeIf { it > 0 },
                languageCode = doc.optJSONArray("language")?.optString(0)?.let { iso6392To1(it) },
                pageCount = doc.optInt("number_of_pages_median").takeIf { it > 0 },
                coverUrl = "https://covers.openlibrary.org/b/isbn/$isbn-L.jpg?default=false",
                source = "open-library",
            )
        }.getOrNull()
    }

    /** Собирает черновик из издания Open Library. */
    private fun parseOpenLibraryEdition(isbn: String, json: JSONObject): BookDraft? {
        val title = json.optString("title")
        if (title.isBlank()) return null
        val authors = mutableListOf<String>()
        val authorRefs = json.optJSONArray("authors")
        if (authorRefs != null) {
            for (i in 0 until authorRefs.length()) {
                val key = authorRefs.getJSONObject(i).optString("key")
                if (key.isNotBlank()) {
                    val authorJson = getJson("https://openlibrary.org$key.json")
                    val name = authorJson?.optString("name").orEmpty()
                    if (name.isNotBlank()) authors += name
                }
            }
        }
        val publishers = json.optJSONArray("publishers")
        val publisher = publishers?.optString(0)?.ifBlank { null }
        val year = json.optString("publish_date").filter { it.isDigit() }.takeLast(4).toIntOrNull()
        val pages = json.optInt("number_of_pages").takeIf { it > 0 }
        val languages = json.optJSONArray("languages")
        val languageKey = languages?.optJSONObject(0)?.optString("key")
        val language = languageKey?.substringAfterLast("/")?.let { iso6392To1(it) }
        return BookDraft(
            isbn = isbn,
            title = title,
            authors = authors,
            publisher = publisher,
            year = year,
            languageCode = language,
            pageCount = pages,
            coverUrl = "https://covers.openlibrary.org/b/isbn/$isbn-L.jpg?default=false",
            source = "open-library",
        )
    }

    /** Открывает главную Читай-города, чтобы получить cookie сессии. */
    private fun ensureChitaiSession() {
        val request = Request.Builder()
            .url("https://www.chitai-gorod.ru/")
            .head()
            .header("User-Agent", USER_AGENT)
            .header("Accept-Language", "ru-RU,ru;q=0.9")
            .build()
        client.newCall(request).execute().close()
    }

    /** Скачивает HTML карточки Читай-города с повторными попытками. */
    private suspend fun fetchProductHtml(url: String): String? {
        repeat(3) { attempt ->
            val html = getHtml(url)
            if (html != null && isProductHtml(html)) return html
            if (attempt < 2) delay(1200)
        }
        return null
    }

    /** Проверяет, что страница является карточкой товара, а не защитой сайта. */
    private fun isProductHtml(html: String): Boolean {
        if (html.contains("DDoS-Guard", ignoreCase = true) || html.contains("ddos-guard", ignoreCase = true)) {
            return false
        }
        return html.contains("application/ld+json") || html.contains("isbn", ignoreCase = true)
    }

    /** Скачивает HTML страницы. */
    private fun getHtml(url: String): String? = runCatching {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", HTML_USER_AGENT)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "ru-RU,ru;q=0.9,en;q=0.8")
            .build()
        htmlClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@runCatching null
            response.body?.string()
        }
    }.getOrNull()

    /** Скачивает JSON по адресу. */
    private fun getJson(url: String, chitai: Boolean = false): JSONObject? {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
        if (chitai) {
            builder.header("Accept-Language", "ru-RU,ru;q=0.9")
            builder.header("shop-brand", "chitaiGorod")
            builder.header("platform", "desktop")
        }
        client.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return null
            return JSONObject(body)
        }
    }

    /** Выбирает товар Читай-города с нужным ISBN. */
    private fun findMatchingProduct(items: JSONArray, isbn: String): JSONObject? {
        var fallback: JSONObject? = null
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            if (fallback == null) fallback = item
            val candidate = sequenceOf(
                item.optString("isbn"),
                item.optString("isbn13"),
                item.optJSONObject("attributes")?.optString("isbn"),
            ).mapNotNull { value -> value?.let(IsbnNormalizer::normalizeToIsbn13) }
            if (candidate.any { it == isbn }) return item
        }
        return fallback
    }

    /** Читает первое непустое строковое поле JSON. */
    private fun firstString(json: JSONObject, vararg keys: String): String? {
        keys.forEach { key ->
            val value = json.optString(key)
            if (value.isNotBlank() && value != "null") return value
        }
        return null
    }

    /** Читает первое целое поле JSON. */
    private fun firstInt(json: JSONObject, vararg keys: String): Int? {
        keys.forEach { key ->
            if (json.has(key) && !json.isNull(key)) {
                val asInt = json.optInt(key, Int.MIN_VALUE)
                if (asInt != Int.MIN_VALUE) return asInt
                json.optString(key).toIntOrNull()?.let { return it }
            }
        }
        return null
    }

    /** Читает список строк или имён из JSON. */
    private fun stringList(json: JSONObject, key: String): List<String> {
        val array = json.optJSONArray(key) ?: return emptyList()
        return jsonStringList(array)
    }

    /** Читает список строк из JSON-массива. */
    private fun jsonStringList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val value = array.opt(i)
                when (value) {
                    is String -> if (value.isNotBlank()) add(value)
                    is JSONObject -> {
                        val name = value.optString("name").ifBlank { value.optString("title") }
                        if (name.isNotBlank()) add(name)
                    }
                }
            }
        }
    }

    /** Приводит возрастную маркировку к виду 0+, 6+, 12+, 16+ или 18+. */
    private fun normalizeAge(raw: String?): String? {
        val value = raw?.trim().orEmpty()
        if (value.isBlank()) return null
        AgeRating.ALL.firstOrNull { value.contains(it) }?.let { return it }
        val digits = Regex("""(\d{1,2})""").find(value)?.groupValues?.get(1)?.toIntOrNull() ?: return null
        return when {
            digits <= 0 -> AgeRating.ZERO
            digits <= 6 -> AgeRating.SIX
            digits <= 12 -> AgeRating.TWELVE
            digits <= 16 -> AgeRating.SIXTEEN
            else -> AgeRating.EIGHTEEN
        }
    }

    /** Переводит трёхбуквенный код языка в двухбуквенный. */
    private fun iso6392To1(code: String): String? = when (code.lowercase()) {
        "rus" -> "ru"
        "eng" -> "en"
        "fre", "fra" -> "fr"
        "ger", "deu" -> "de"
        "jpn" -> "ja"
        "ita" -> "it"
        "spa" -> "es"
        else -> code.takeIf { it.length == 2 }
    }

    companion object {
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 HomeLibrary/1.0"
        private const val HTML_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    }
}

private class SimpleCookieJar : okhttp3.CookieJar {
    private val store = mutableListOf<okhttp3.Cookie>()

    /** Сохраняет cookie из ответа. */
    override fun saveFromResponse(url: okhttp3.HttpUrl, cookies: List<okhttp3.Cookie>) {
        store.removeAll { existing -> cookies.any { it.name == existing.name && it.domain == existing.domain } }
        store.addAll(cookies)
    }

    /** Отдаёт cookie для запроса. */
    override fun loadForRequest(url: okhttp3.HttpUrl): List<okhttp3.Cookie> {
        return store.filter { it.matches(url) }
    }
}
