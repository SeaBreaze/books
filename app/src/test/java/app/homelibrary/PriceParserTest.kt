package app.homelibrary

import app.homelibrary.data.price.PriceParser
import org.junit.Assert.assertEquals
import org.junit.Test

class PriceParserTest {
    @Test
    fun readsJsonAndRubleMarks() {
        val html = """
            {"price": 1290}
            <span>1 490 ₽</span>
            <meta itemprop="price" content="990">
        """.trimIndent()
        assertEquals(listOf(990, 1290, 1490), PriceParser.extractPrices(html))
        assertEquals(990, PriceParser.lowestPrice(html))
    }

    @Test
    fun ignoresIsbnLikeNumbersWithoutCurrency() {
        val html = "ISBN 9785171183660 страница 312"
        assertEquals(emptyList<Int>(), PriceParser.extractPrices(html))
    }
}
