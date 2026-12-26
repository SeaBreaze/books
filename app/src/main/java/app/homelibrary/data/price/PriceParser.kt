package app.homelibrary.data.price

object PriceParser {
    private val jsonPrice = Regex(""""(?:price|finalPrice|salePrice|currentPrice)"\s*:\s*"?(\d+(?:[.,]\d+)?)"?""")
    private val metaPrice = Regex("""(?:itemprop|property)=["'](?:price|product:price:amount)["'][^>]*content=["'](\d+(?:[.,]\d+)?)["']""", RegexOption.IGNORE_CASE)
    private val rubPrice = Regex("""(\d{1,3}(?:[\s\u00A0]\d{3})+|\d{2,6})(?:[.,]\d{1,2})?\s*(?:₽|руб\.?|RUB)""", RegexOption.IGNORE_CASE)

    /** Собирает цены в рублях из HTML. */
    fun extractPrices(html: String): List<Int> {
        val found = linkedSetOf<Int>()
        jsonPrice.findAll(html).forEach { parseRub(it.groupValues[1])?.let(found::add) }
        metaPrice.findAll(html).forEach { parseRub(it.groupValues[1])?.let(found::add) }
        rubPrice.findAll(html).forEach { parseRub(it.groupValues[1])?.let(found::add) }
        return found.filter { it in 50..80_000 }.sorted()
    }

    /** Возвращает наименьшую найденную цену на странице. */
    fun lowestPrice(html: String): Int? = extractPrices(html).minOrNull()

    private fun parseRub(raw: String): Int? {
        val normalized = raw.replace("\u00A0", "").replace(" ", "").replace(',', '.')
        val value = normalized.toDoubleOrNull() ?: return null
        return value.toInt().takeIf { it > 0 }
    }
}
