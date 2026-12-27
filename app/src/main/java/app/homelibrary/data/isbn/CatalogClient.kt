package app.homelibrary.data.isbn

import app.homelibrary.data.auth.AppServer
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** Читает и сохраняет карточки книг в общем каталоге сервера. */
class CatalogClient(
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(2, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .build(),
) {
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    /** Ищет карточку книги на сервере по ISBN. */
    fun find(isbn: String): BookDraft? {
        return runCatching {
            val request = Request.Builder()
                .url(AppServer.URL.trimEnd('/') + "/v1/catalog/" + isbn)
                .get()
                .build()
            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return null
                parse(JSONObject(body))
            }
        }.getOrNull()
    }

    /** Сохраняет найденную карточку книги на сервере. */
    fun save(draft: BookDraft, token: String) {
        if (token.isBlank() || draft.isbn.isBlank() || draft.title.isBlank()) return
        runCatching {
            val payload = JSONObject()
                .put("isbn", draft.isbn)
                .put("title", draft.title)
                .put("authors", JSONArray(draft.authors))
                .put("translators", JSONArray(draft.translators))
                .put("publisher", draft.publisher)
                .put("year", draft.year)
                .put("languageCode", draft.languageCode)
                .put("pageCount", draft.pageCount)
                .put("coverUrl", draft.coverUrl)
                .put("seriesName", draft.seriesName)
                .put("genres", JSONArray(draft.genres))
                .put("annotation", draft.annotation)
                .put("ageRating", draft.ageRating)
                .put("restrictionFlags", draft.restrictionFlags)
            val request = Request.Builder()
                .url(AppServer.URL.trimEnd('/') + "/v1/catalog/" + draft.isbn)
                .header("Authorization", "Bearer $token")
                .put(payload.toString().toRequestBody(jsonType))
                .build()
            http.newCall(request).execute().close()
        }
    }

    /** Собирает черновик из ответа каталога. */
    private fun parse(json: JSONObject): BookDraft? {
        val title = json.optString("title")
        val isbn = json.optString("isbn")
        if (title.isBlank() || isbn.isBlank()) return null
        return BookDraft(
            isbn = isbn,
            title = title,
            authors = strings(json.optJSONArray("authors")),
            translators = strings(json.optJSONArray("translators")),
            publisher = json.optString("publisher").ifBlank { null },
            year = json.optInt("year").takeIf { it > 0 },
            languageCode = json.optString("languageCode").ifBlank { null },
            pageCount = json.optInt("pageCount").takeIf { it > 0 },
            coverUrl = json.optString("coverUrl").ifBlank { null },
            seriesName = json.optString("seriesName").ifBlank { null },
            genres = strings(json.optJSONArray("genres")),
            annotation = json.optString("annotation").ifBlank { null },
            ageRating = json.optString("ageRating").ifBlank { null },
            restrictionFlags = json.optString("restrictionFlags").ifBlank { null },
            source = "server",
        )
    }

    /** Читает список строк из JSON-массива. */
    private fun strings(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val value = array.optString(i)
                if (value.isNotBlank()) add(value)
            }
        }
    }
}
