package app.homelibrary

import app.homelibrary.data.isbn.ChitaiGorodLinkParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChitaiGorodLinkParserTest {
    @Test
    fun acceptsProductLinks() {
        assertEquals(
            "https://www.chitai-gorod.ru/product/pod-dubom-kniga-1-novella-3179603",
            ChitaiGorodLinkParser.normalizeProductUrl(
                "https://www.chitai-gorod.ru/product/pod-dubom-kniga-1-novella-3179603?from=share",
            ),
        )
        assertTrue(ChitaiGorodLinkParser.isChitaiUrl("chitai-gorod.ru/product/vasa-vina-3181871"))
    }

    @Test
    fun rejectsOtherSites() {
        assertFalse(ChitaiGorodLinkParser.isChitaiUrl("https://www.labirint.ru/books/1/"))
        assertNull(ChitaiGorodLinkParser.normalizeProductUrl("9785171183660"))
    }

    @Test
    fun readsJsonLdCard() {
        val html = """
            <html><head>
            <script type="application/ld+json">
            {"@graph":[{"@type":"WebSite","name":"Читай-город"},{"isbn":"978-5-17-181069-6","name":"Под дубом. Книга 1 (новелла)",
            "numberOfPages":512,"typicalAgeRange":"18+","@type":["Product","Book"],
            "author":{"@type":"Person","name":"Ким Суджи"},
            "image":"https://example.com/cover.jpg",
            "publisher":{"@type":"Organization","name":"АСТ"},
            "description":"Короткое описание"}]}
            </script>
            </head></html>
        """.trimIndent()
        val draft = ChitaiGorodLinkParser.parseProductHtml(html)!!
        assertEquals("9785171810696", draft.isbn)
        assertEquals("Под дубом. Книга 1 (новелла)", draft.title)
        assertEquals(listOf("Ким Суджи"), draft.authors)
        assertEquals("АСТ", draft.publisher)
        assertEquals(512, draft.pageCount)
        assertEquals("18+", draft.ageRating)
        assertEquals("chitai-gorod", draft.source)
    }

    @Test
    fun readsLiveProductJsonLd() {
        val json = checkNotNull(javaClass.classLoader?.getResource("chitai-product.jsonld")).readText()
        val html = """<html><head><script type="application/ld+json">$json</script></head></html>"""
        val draft = ChitaiGorodLinkParser.parseProductHtml(html)!!
        assertEquals("9785171810696", draft.isbn)
        assertEquals("Под дубом. Книга 1 (новелла)", draft.title)
        assertEquals(listOf("Ким Суджи"), draft.authors)
        assertEquals("АСТ", draft.publisher)
        assertEquals(512, draft.pageCount)
        assertEquals("18+", draft.ageRating)
        assertTrue(draft.coverUrl!!.contains("img-gorod.ru"))
        assertTrue(draft.annotation!!.isNotBlank())
    }

    @Test
    fun readsProductsFromNewSearchResponse() {
        val json = org.json.JSONObject(
            """
            {
              "data": {"type": "searchProductResult", "relationships": {"products": {"data": [{"id": "2756002", "type": "product"}]}}},
              "included": [
                {"type": "product", "id": "2756002", "attributes": {"title": "Будущее", "picture": "/pim/products/cover.jpg"}}
              ]
            }
            """.trimIndent(),
        )
        val products = ChitaiGorodLinkParser.productsFromSearch(json)
        assertEquals(1, products.size)
        assertEquals("Будущее", ChitaiGorodLinkParser.productFields(products.first()).optString("title"))
        assertEquals(
            "https://content.img-gorod.ru/pim/products/cover.jpg",
            ChitaiGorodLinkParser.coverUrl("/pim/products/cover.jpg"),
        )
    }

    @Test
    fun readsGenresFromCategoryChain() {
        val json = org.json.JSONObject(
            """
            {"categoryChain":["Книги","Художественная литература","Фантастика","Научная фантастика"]}
            """.trimIndent(),
        )
        assertEquals(
            listOf("Художественная литература", "Фантастика", "Научная фантастика"),
            ChitaiGorodLinkParser.genresFromProduct(json),
        )
    }
}
