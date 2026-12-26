package app.homelibrary.data.price

import app.homelibrary.data.db.PublisherEntity
import app.homelibrary.data.db.ShopEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class RemotePrice(
    val shopName: String,
    val priceRub: Int?,
    val url: String,
    val note: String? = null,
)

class PriceLookupRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build(),
) {
    /** Ищет сведения во внешнем источнике. */
    suspend fun lookup(
        isbn: String?,
        title: String,
        shops: List<ShopEntity>,
        publisher: PublisherEntity?,
    ): List<RemotePrice> = withContext(Dispatchers.IO) {
        val query = isbn?.takeIf { it.isNotBlank() } ?: title
        val encoded = URLEncoder.encode(query, "UTF-8")
        val results = mutableListOf<RemotePrice>()
        publisher?.searchUrlTemplate?.takeIf { it.isNotBlank() }?.let { template ->
            results += fetch("Сайт ${publisher.name}", template.replace("{query}", encoded))
        } ?: publisher?.websiteUrl?.takeIf { it.isNotBlank() }?.let { site ->
            results += fetch("Сайт ${publisher.name}", site)
        }
        shops.filter { it.enabled }.forEach { shop ->
            results += fetch(shop.name, shop.searchUrlTemplate.replace("{query}", encoded))
        }
        results
    }

    /** Скачивает текст документа по адресу. */
    private fun fetch(shopName: String, url: String): RemotePrice {
        val html = getText(url)
        val price = html?.let(PriceParser::lowestPrice)
        return RemotePrice(
            shopName = shopName,
            priceRub = price,
            url = url,
            note = when {
                html == null -> "страница не открылась"
                price == null -> "цена не найдена, откройте поиск"
                else -> null
            },
        )
    }

    /** Скачивает текст страницы по адресу. */
    private fun getText(url: String): String? {
        return runCatching {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 HomeLibrary/1.0")
                .header("Accept-Language", "ru-RU,ru;q=0.9")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                response.body?.string()
            }
        }.getOrNull()
    }
}
