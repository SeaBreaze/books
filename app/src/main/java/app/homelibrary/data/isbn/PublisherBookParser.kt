package app.homelibrary.data.isbn

import app.homelibrary.data.db.AgeRating

object PublisherBookParser {
    private val JSON_LD = Regex(
        """<script[^>]*type=["']application/ld\+json["'][^>]*>(.*?)</script>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    /** Разбирает сохранённую строку ограничений или карточку книги. */
    fun parse(html: String, isbnHint: String?, publisherName: String?): BookDraft? {
        val fromLd = parseJsonLd(html, isbnHint, publisherName)
        val isbn = fromLd?.isbn?.ifBlank { null }
            ?: isbnFromHtml(html)
            ?: isbnHint.orEmpty()
        val title = fromLd?.title?.ifBlank { null }
            ?: meta(html, "og:title")?.substringBefore(" — ")?.substringBefore(" - ")?.trim().orEmpty()
        if (title.isBlank() && isbn.isBlank()) return null
        val authors = fromLd?.authors.orEmpty().ifEmpty { authorsFromHtml(html) }
        val pages = fromLd?.pageCount ?: pagesFromHtml(html)
        val year = fromLd?.year ?: yearFromHtml(html)
        val cover = fromLd?.coverUrl ?: meta(html, "og:image")
        val annotation = usefulAnnotation(fromLd?.annotation) ?: descriptionFromHtml(html)
        val age = fromLd?.ageRating ?: ageFromHtml(html)
        val series = fromLd?.seriesName ?: seriesFromHtml(html)
        return BookDraft(
            isbn = isbn,
            title = title,
            authors = authors,
            publisher = fromLd?.publisher ?: publisherName,
            year = year,
            languageCode = fromLd?.languageCode ?: "ru",
            pageCount = pages,
            coverUrl = absolutize(cover, html),
            seriesName = series,
            annotation = annotation,
            ageRating = age,
            restrictionFlags = RestrictionParser.parse(listOfNotNull(annotation, html).joinToString("\n")),
            source = "publisher",
        )
    }

    /** Достаёт ISBN из HTML страницы. */
    fun isbnFromHtml(html: String): String? {
        val labeled = Regex("""ISBN[^0-9]{0,40}([0-9\-Xx]{10,20})""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)
        return labeled?.let(IsbnNormalizer::normalizeToIsbn13)
            ?: Regex("""97[89][\d\-]{10,16}""").find(html)?.value?.let(IsbnNormalizer::normalizeToIsbn13)
    }

    /** Проверяет, что HTML похож на карточку нужной книги. */
    fun looksLikeBookPage(html: String, isbn: String?): Boolean {
        if (html.contains("search-results--not-found")) return false
        val pageIsbn = isbnFromHtml(html)
        if (!isbn.isNullOrBlank() && pageIsbn != null) return pageIsbn == isbn
        return html.contains("\"@type\": \"Product\"") ||
            html.contains("\"@type\":\"Product\"") ||
            html.contains("\"Book\"") ||
            html.contains("Страниц")
    }

    /** Собирает ссылки на карточки книг со страницы поиска. */
    fun bookLinks(html: String, baseUrl: String): List<String> {
        val hrefs = Regex("""href=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .findAll(html)
            .map { it.groupValues[1] }
            .toList()
        return hrefs.mapNotNull { href ->
            val absolute = when {
                href.startsWith("http") -> href
                href.startsWith("/") -> origin(baseUrl) + href
                else -> null
            } ?: return@mapNotNull null
            val path = absolute.substringAfter("://").substringAfter("/", "")
            if (path.contains("/book/") || path.contains("/books/") || path.contains("/catalog/product/") || path.contains("/product/")) {
                absolute.substringBefore("?")
            } else {
                null
            }
        }.distinct()
    }

    /** Читает карточку книги из JSON-LD. */
    private fun parseJsonLd(html: String, isbnHint: String?, publisherName: String?): BookDraft? {
        JSON_LD.findAll(html).forEach { match ->
            parseJsonBlock(match.groupValues[1], isbnHint, publisherName)?.let { return it }
        }
        return null
    }

    /** Читает поля книги из одного блока JSON-LD. */
    private fun parseJsonBlock(raw: String, isbnHint: String?, publisherName: String?): BookDraft? {
        val json = raw.trim()
        if (!json.contains("Product") && !json.contains("Book")) return null
        val isbnRaw = firstJsonString(json, "isbn")
            ?: firstJsonString(json, "gtin13")
            ?: firstJsonString(json, "productID")?.substringAfter("isbn:", "")
        val isbn = isbnRaw?.let(IsbnNormalizer::normalizeToIsbn13) ?: isbnHint.orEmpty()
        val title = firstJsonString(json, "name")?.trim().orEmpty()
        if (title.isBlank() && isbn.isBlank()) return null
        val authors = jsonNames(json, "author")
        val publisher = nestedName(json, "publisher") ?: nestedName(json, "brand") ?: publisherName
        return BookDraft(
            isbn = isbn,
            title = title,
            authors = authors,
            publisher = publisher,
            pageCount = firstJsonNumber(json, "numberOfPages"),
            coverUrl = firstJsonString(json, "image") ?: firstJsonArrayString(json, "image"),
            annotation = firstJsonString(json, "description"),
            ageRating = normalizeAge(firstJsonString(json, "typicalAgeRange")),
            languageCode = firstJsonString(json, "inLanguage") ?: "ru",
            source = "publisher",
        )
    }

    /** Достаёт авторов из HTML. */
    private fun authorsFromHtml(html: String): List<String> {
        val labeled = Regex("""Автор(?:ы)?:?\s*</[^>]+>\s*<[^>]+>([^<]+)""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)
        return labeled?.split(",", ";")?.map { it.trim() }?.filter { it.isNotBlank() }.orEmpty()
    }

    /** Достаёт число страниц из HTML. */
    private fun pagesFromHtml(html: String): Int? {
        val patterns = listOf(
            """Страниц(?:ы)?\s*:?\s*(?:<[^>]+>|&nbsp;|\s)*(\d{2,4})""",
            """Объем\s+(\d{2,4})\s*стр""",
            """(\d{2,4})\s*стр""",
        )
        patterns.forEach { pattern ->
            Regex(pattern, RegexOption.IGNORE_CASE).find(html)?.groupValues?.get(1)?.toIntOrNull()
                ?.takeIf { it in 8..5000 }
                ?.let { return it }
        }
        return null
    }

    /** Достаёт год издания из HTML. */
    private fun yearFromHtml(html: String): Int? {
        return Regex("""(?:Год(?: издания)?|Дата выхода)[^0-9]{0,40}((?:19|20)\d{2})""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)?.toIntOrNull()
    }

    /** Достаёт возрастную маркировку из HTML. */
    private fun ageFromHtml(html: String): String? {
        AgeRating.ALL.firstOrNull { html.contains(it) }?.let { return it }
        return normalizeAge(
            Regex("""Возрастн[а-я]* ограничени[ея][^0-9]{0,20}(\d{1,2}\+)""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.get(1),
        )
    }

    /** Достаёт серию из HTML. */
    private fun seriesFromHtml(html: String): String? {
        return Regex("""Серия:?\s*</[^>]+>\s*<[^>]+>([^<]+)""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)?.trim()?.ifBlank { null }
    }

    /** Достаёт аннотацию из HTML. */
    private fun descriptionFromHtml(html: String): String? {
        return usefulAnnotation(meta(html, "og:description") ?: meta(html, "description"))
    }

    /** Проверяет, что аннотация достаточно содержательная. */
    private fun usefulAnnotation(raw: String?): String? {
        val value = raw?.trim().orEmpty()
        if (value.length < 40) return null
        if (value.contains("Аннотация, характеристики", ignoreCase = true)) return null
        return value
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

    /** Читает первое строковое поле JSON. */
    private fun firstJsonString(json: String, key: String): String? {
        val match = Regex(""""$key"\s*:\s*"((?:\\.|[^"\\])*)"""").find(json) ?: return null
        return unescape(match.groupValues[1]).ifBlank { null }
    }

    /** Читает первую строку из JSON-массива. */
    private fun firstJsonArrayString(json: String, key: String): String? {
        val block = Regex(""""$key"\s*:\s*\[(.*?)]""", setOf(RegexOption.DOT_MATCHES_ALL)).find(json) ?: return null
        return Regex(""""((?:\\.|[^"\\])*)"""").find(block.groupValues[1])?.groupValues?.get(1)?.let(::unescape)
    }

    /** Читает первое числовое поле JSON. */
    private fun firstJsonNumber(json: String, key: String): Int? {
        val match = Regex(""""$key"\s*:\s*"?(\d+)""").find(json) ?: return null
        return match.groupValues[1].toIntOrNull()?.takeIf { it > 0 }
    }

    /** Читает имя из вложенного JSON-объекта. */
    private fun nestedName(json: String, key: String): String? {
        val block = Regex(""""$key"\s*:\s*\{(.*?)\}""", setOf(RegexOption.DOT_MATCHES_ALL)).find(json)
            ?: return firstJsonString(json, key)
        return firstJsonString(block.groupValues[1], "name")
    }

    /** Читает список имён из JSON. */
    private fun jsonNames(json: String, key: String): List<String> {
        val array = Regex(""""$key"\s*:\s*\[(.*?)]""", setOf(RegexOption.DOT_MATCHES_ALL)).find(json)
        if (array != null) {
            return Regex(""""name"\s*:\s*"((?:\\.|[^"\\])*)"""")
                .findAll(array.groupValues[1])
                .map { unescape(it.groupValues[1]) }
                .filter { it.isNotBlank() }
                .toList()
        }
        return listOfNotNull(nestedName(json, key) ?: firstJsonString(json, key))
    }

    /** Раскодирует HTML-сущности в тексте. */
    private fun unescape(value: String): String {
        return value
            .replace("\\n", "\n")
            .replace("\\\"", "\"")
            .replace("\\/", "/")
            .replace("&quot;", "\"")
            .replace("&amp;", "&")
            .trim()
    }

    /** Превращает относительную ссылку в полный адрес. */
    private fun absolutize(url: String?, html: String): String? {
        if (url.isNullOrBlank()) return null
        if (url.startsWith("http")) return url.replace("http://", "https://")
        val origin = Regex("""https://[^/"']+""").find(html)?.value ?: return url
        return if (url.startsWith("/")) origin + url else "$origin/$url"
    }

    /** Возвращает схему и хост адреса. */
    private fun origin(url: String): String {
        val match = Regex("""https?://[^/]+""").find(url) ?: return url.trimEnd('/')
        return match.value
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
}
