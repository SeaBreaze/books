package app.homelibrary.data.isbn

import app.homelibrary.data.db.AgeRating
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI

object ChitaiGorodLinkParser {
    private val PRODUCT_PATH = Regex("""/product/([^/?#]+)""", RegexOption.IGNORE_CASE)
    private val JSON_LD = Regex(
        """<script[^>]*type=["']application/ld\+json["'][^>]*>(.*?)</script>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    /** Проверяет, что строка является ссылкой на товар Читай-города. */
    fun isChitaiUrl(raw: String): Boolean = normalizeProductUrl(raw) != null

    /** Приводит ссылку Читай-города к каноническому адресу товара. */
    fun normalizeProductUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val withScheme = when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.startsWith("www.") || trimmed.contains("chitai-gorod.ru") -> "https://$trimmed"
            else -> return null
        }
        val uri = runCatching { URI(withScheme) }.getOrNull() ?: return null
        val host = uri.host?.lowercase().orEmpty()
        if (host != "chitai-gorod.ru" && host != "www.chitai-gorod.ru" && host != "m.chitai-gorod.ru") {
            return null
        }
        val slug = PRODUCT_PATH.find(uri.path.orEmpty())?.groupValues?.get(1) ?: return null
        return "https://www.chitai-gorod.ru/product/$slug"
    }

    /** Достаёт товары из ответа поиска Читай-города. */
    fun productsFromSearch(json: JSONObject): List<JSONObject> {
        json.optJSONArray("data")?.let { return objects(it) }
        json.optJSONObject("data")?.optJSONArray("items")?.let { return objects(it) }
        json.optJSONArray("items")?.let { return objects(it) }
        val included = json.optJSONArray("included") ?: return emptyList()
        return objects(included).filter { it.optString("type") == "product" }
    }

    /** Возвращает поля товара, даже если они лежат внутри attributes. */
    fun productFields(product: JSONObject): JSONObject {
        return product.optJSONObject("attributes") ?: product
    }

    /** Достаёт жанры из карточки или ответа поиска Читай-города. */
    fun genresFromProduct(json: JSONObject): List<String> {
        val chain = titles(json.optJSONArray("categoryChain"))
        if (chain.isNotEmpty()) return chain
        val crumbs = buildList {
            val rows = json.optJSONArray("breadcrumbs") ?: return@buildList
            for (i in 0 until rows.length()) {
                rows.optJSONObject(i)?.optString("title")?.let(::add)
            }
        }
        if (crumbs.isNotEmpty()) return usefulGenres(crumbs)
        val category = json.optJSONObject("category")?.optString("title").orEmpty()
        return usefulGenres(listOf(category))
    }

    /** Собирает адрес обложки Читай-города. */
    fun coverUrl(raw: String?): String? {
        val value = raw?.trim().orEmpty()
        if (value.isBlank() || value == "null") return null
        if (value.startsWith("http://") || value.startsWith("https://")) return value
        return "https://content.img-gorod.ru/" + value.trimStart('/')
    }

    /** Читает карточку книги из HTML страницы Читай-города. */
    fun parseProductHtml(html: String): BookDraft? {
        val blocks = JSON_LD.findAll(html).map { it.groupValues[1] }.toList()
        for (block in blocks) {
            parseJsonLd(block)?.let { parsed ->
                return parsed.copy(
                    restrictionFlags = RestrictionParser.union(parsed.restrictionFlags, RestrictionParser.parse(html)),
                )
            }
        }
        return parseFallback(html)
    }

    /** Читает карточку книги из JSON-LD. */
    private fun parseJsonLd(raw: String): BookDraft? {
        val json = bookObject(raw.trim()) ?: return null
        val isbnRaw = topLevelString(json, "isbn")
        val isbn = isbnRaw?.let(IsbnNormalizer::normalizeToIsbn13).orEmpty()
        val title = topLevelString(json, "name")
            ?.substringBefore(" купить")
            ?.trim()
            .orEmpty()
        if (title.isBlank() && isbn.isBlank()) return null
        val authors = jsonNames(json, "author")
        val publisher = nestedName(json, "publisher") ?: nestedName(json, "brand")
        val pages = topLevelNumber(json, "numberOfPages")
        val cover = topLevelString(json, "image") ?: firstJsonString(json, "image")
        val annotation = topLevelString(json, "description")
        val age = AgeRating.normalize(topLevelString(json, "typicalAgeRange"))
        return BookDraft(
            isbn = isbn,
            title = title,
            authors = authors,
            publisher = publisher,
            languageCode = "ru",
            pageCount = pages,
            coverUrl = cover,
            annotation = annotation,
            ageRating = age,
            genres = genresFromHtml(raw),
            restrictionFlags = RestrictionParser.parse(annotation),
            source = "chitai-gorod",
        )
    }

    /** Достаёт ограничения по законодательству РФ из карточки Читай-города. */
    fun restrictionsFromProduct(json: JSONObject): String? {
        val parts = mutableListOf<String>()
        json.optString("attendedForeignAgentsText").takeIf { it.isNotBlank() && it != "null" }?.let(parts::add)
        json.optString("description").takeIf { it.isNotBlank() && it != "null" }?.let(parts::add)
        json.optString("reasonsToBuy").takeIf { it.isNotBlank() && it != "null" }?.let(parts::add)
        val reasons = json.optJSONArray("reasonsToBuyList")
        if (reasons != null) {
            for (index in 0 until reasons.length()) {
                reasons.optString(index).takeIf { it.isNotBlank() }?.let(parts::add)
            }
        }
        return RestrictionParser.parse(parts.joinToString("\n"))
    }

    /** Читает карточку книги из HTML, если JSON-LD нет. */
    private fun parseFallback(html: String): BookDraft? {
        val isbn = Regex("""ISBN[^0-9]{0,40}([0-9\-Xx]{10,20})""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)
            ?.let(IsbnNormalizer::normalizeToIsbn13)
            ?: Regex("""97[89][\d\-]{10,16}""").find(html)?.value?.let(IsbnNormalizer::normalizeToIsbn13)
            ?: return null
        val title = meta(html, "og:title")
            ?.substringBefore(" купить")
            ?.substringBefore(" (")
            ?.trim()
            .orEmpty()
        return BookDraft(
            isbn = isbn,
            title = title,
            coverUrl = meta(html, "og:image"),
            annotation = meta(html, "og:description"),
            restrictionFlags = RestrictionParser.parse(html),
            languageCode = "ru",
            source = "chitai-gorod",
        )
    }

    /** Находит JSON-объект книги на странице. */
    private fun bookObject(json: String): String? {
        if (!json.contains("\"isbn\"") && !json.contains("Book")) return null
        val markers = listOf(
            "\"@type\":[\"Product\",\"Book\"]",
            "\"@type\": [\"Product\", \"Book\"]",
            "\"@type\":[\"Book\",\"Product\"]",
            "\"@type\":\"Book\"",
            "\"@type\": \"Book\"",
        )
        val markerAt = markers.map { json.indexOf(it) }.filter { it >= 0 }.minOrNull()
        if (markerAt != null) {
            extractEnclosingObject(json, markerAt)?.let { return it }
        }
        val isbnAt = json.indexOf("\"isbn\"")
        if (isbnAt >= 0) {
            extractEnclosingObject(json, isbnAt)?.let { return it }
        }
        return json.takeIf { it.contains("\"isbn\"") }
    }

    /** Вырезает JSON-объект вокруг найденного фрагмента. */
    private fun extractEnclosingObject(json: String, innerIndex: Int): String? {
        var depth = 0
        var start = -1
        var i = innerIndex
        if (i in json.indices && json[i] == '"') i--
        var inString = false
        while (i >= 0) {
            val c = json[i]
            if (inString) {
                if (c == '"' && !isEscaped(json, i)) inString = false
            } else {
                when (c) {
                    '"' -> inString = true
                    '}' -> depth++
                    '{' -> {
                        if (depth == 0) {
                            start = i
                            break
                        }
                        depth--
                    }
                }
            }
            i--
        }
        if (start < 0) return null
        depth = 0
        inString = false
        var escape = false
        for (j in start until json.length) {
            val c = json[j]
            if (inString) {
                if (escape) escape = false
                else if (c == '\\') escape = true
                else if (c == '"') inString = false
                continue
            }
            when (c) {
                '"' -> inString = true
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return json.substring(start, j + 1)
                }
            }
        }
        return null
    }

    /** Проверяет, экранирован ли символ в JSON. */
    private fun isEscaped(json: String, quoteIndex: Int): Boolean {
        var slashes = 0
        var i = quoteIndex - 1
        while (i >= 0 && json[i] == '\\') {
            slashes++
            i--
        }
        return slashes % 2 == 1
    }

    /** Читает строковое поле верхнего уровня JSON. */
    private fun topLevelString(obj: String, key: String): String? {
        val raw = topLevelRaw(obj, key) ?: return null
        if (raw.length >= 2 && raw.first() == '"' && raw.last() == '"') {
            return unescape(raw.substring(1, raw.lastIndex)).ifBlank { null }
        }
        return raw.ifBlank { null }
    }

    /** Читает числовое поле верхнего уровня JSON. */
    private fun topLevelNumber(obj: String, key: String): Int? {
        val raw = topLevelRaw(obj, key) ?: return null
        val digits = raw.trim().trim('"')
        return digits.toIntOrNull()?.takeIf { it > 0 }
    }

    /** Читает сырое значение поля верхнего уровня JSON. */
    private fun topLevelRaw(obj: String, key: String): String? {
        var i = 0
        var depth = 0
        var inString = false
        var escape = false
        var expectingKey = false
        while (i < obj.length) {
            val c = obj[i]
            if (inString) {
                if (escape) escape = false
                else if (c == '\\') escape = true
                else if (c == '"') inString = false
                i++
                continue
            }
            when (c) {
                '{' -> {
                    depth++
                    if (depth == 1) expectingKey = true
                }
                '[' -> depth++
                '}', ']' -> {
                    depth--
                    expectingKey = false
                }
                ',' -> if (depth == 1) expectingKey = true
                ':' -> if (depth == 1) expectingKey = false
                '"' -> {
                    if (depth == 1 && expectingKey && obj.startsWith("\"$key\"", i)) {
                        var j = i + key.length + 2
                        while (j < obj.length && obj[j].isWhitespace()) j++
                        if (j < obj.length && obj[j] == ':') {
                            j++
                            while (j < obj.length && obj[j].isWhitespace()) j++
                            return readJsonValue(obj, j)
                        }
                    }
                    inString = true
                    expectingKey = false
                }
            }
            i++
        }
        return null
    }

    /** Читает значение JSON с текущей позиции. */
    private fun readJsonValue(obj: String, start: Int): String? {
        if (start >= obj.length) return null
        val first = obj[start]
        if (first == '"') {
            var i = start + 1
            var escape = false
            while (i < obj.length) {
                val c = obj[i]
                if (escape) escape = false
                else if (c == '\\') escape = true
                else if (c == '"') return obj.substring(start, i + 1)
                i++
            }
            return null
        }
        if (first == '{' || first == '[') {
            val open = first
            val close = if (first == '{') '}' else ']'
            var depth = 0
            var inString = false
            var escape = false
            for (i in start until obj.length) {
                val c = obj[i]
                if (inString) {
                    if (escape) escape = false
                    else if (c == '\\') escape = true
                    else if (c == '"') inString = false
                    continue
                }
                when (c) {
                    '"' -> inString = true
                    open -> depth++
                    close -> {
                        depth--
                        if (depth == 0) return obj.substring(start, i + 1)
                    }
                }
            }
            return null
        }
        var i = start
        while (i < obj.length && obj[i] != ',' && obj[i] != '}' && obj[i] != ']') i++
        return obj.substring(start, i).trim().ifBlank { null }
    }

    /** Читает первое строковое поле JSON. */
    private fun firstJsonString(json: String, key: String): String? {
        val match = Regex(""""$key"\s*:\s*"((?:\\.|[^"\\])*)"""").find(json) ?: return null
        return unescape(match.groupValues[1]).ifBlank { null }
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
        return listOfNotNull(nestedName(json, key))
    }

    /** Читает meta-тег страницы. */
    private fun meta(html: String, property: String): String? {
        val patterns = listOf(
            """<meta[^>]+(?:property|name)=["']$property["'][^>]+content=["']([^"']+)["']""",
            """<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["']$property["']""",
        )
        patterns.forEach { pattern ->
            Regex(pattern, RegexOption.IGNORE_CASE).find(html)?.groupValues?.get(1)?.let { return unescape(it) }
        }
        return null
    }

    /** Читает жанр из JSON-LD, если он там указан. */
    private fun genresFromHtml(raw: String): List<String> {
        val genre = topLevelString(raw, "genre") ?: return emptyList()
        return usefulGenres(genre.split(",", ";"))
    }

    /** Оставляет названия жанров без служебного раздела «Книги». */
    private fun usefulGenres(values: List<String>): List<String> {
        return values.map { it.trim() }.filter { it.isNotBlank() && !it.equals("Книги", ignoreCase = true) }.distinct()
    }

    /** Читает строки или названия из JSON-массива. */
    private fun titles(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return usefulGenres(
            buildList {
                for (i in 0 until array.length()) {
                    when (val value = array.opt(i)) {
                        is String -> add(value)
                        is JSONObject -> add(value.optString("title"))
                    }
                }
            },
        )
    }

    /** Собирает JSON-объекты из массива. */
    private fun objects(array: JSONArray): List<JSONObject> {
        return buildList {
            for (i in 0 until array.length()) {
                array.optJSONObject(i)?.let(::add)
            }
        }
    }

    /** Раскодирует HTML-сущности в тексте. */
    private fun unescape(value: String): String {
        return value
            .replace("\\n", "\n")
            .replace("\\\"", "\"")
            .replace("\\/", "/")
            .replace("&quot;", "\"")
            .replace("&amp;", "&")
            .replace("&#39;", "'")
            .trim()
    }

}
