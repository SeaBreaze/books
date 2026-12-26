package app.homelibrary.data.auth

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

object LegalDocs {
    const val PRIVACY_URL = "https://raw.githubusercontent.com/SeaBreaze/books/main/docs/privacy.md"
    const val CONSENT_URL = "https://raw.githubusercontent.com/SeaBreaze/books/main/docs/consent.md"

    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    /** Загружает юридический документ с GitHub или из локальной копии. */
    suspend fun load(context: Context, kind: String): String = withContext(Dispatchers.IO) {
        val githubUrl = if (kind == "privacy") PRIVACY_URL else CONSENT_URL
        val remote = runCatching { fetch(githubUrl) }.getOrNull()
        if (!remote.isNullOrBlank()) return@withContext remote
        context.assets.open("docs/$kind.md").bufferedReader().use { it.readText() }
    }

    /** Скачивает текст документа по адресу. */
    private fun fetch(url: String): String {
        val request = Request.Builder().url(url).get().build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("github")
            return response.body?.string().orEmpty()
        }
    }
}
