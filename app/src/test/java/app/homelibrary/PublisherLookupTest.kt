package app.homelibrary

import app.homelibrary.data.isbn.BookDraft
import app.homelibrary.data.isbn.BookDraftMerger
import app.homelibrary.data.isbn.PublisherBookParser
import app.homelibrary.data.isbn.PublisherSites
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PublisherLookupTest {
    @Test
    fun matchesPublisherAliases() {
        assertEquals("АСТ", PublisherSites.match("Издательство АСТ")?.name)
        assertEquals("Эксмо", PublisherSites.match("Эксмо")?.name)
        assertEquals("МИФ", PublisherSites.match("Манн, Иванов и Фербер")?.name)
        assertEquals("МИФ", PublisherSites.canonical("Манн, Иванов и Фербер")?.name)
        assertEquals("МИФ", PublisherSites.canonical("МИФ")?.name)
        assertEquals("МИФ.Детям", PublisherSites.canonical("МИФ.Детям")?.name)
        assertTrue(PublisherSites.ALL.size >= 40)
        assertTrue(PublisherSites.ALL.any { it.name == "Попурри" })
        assertTrue(PublisherSites.ALL.any { it.name == "Атамұра" })
    }

    @Test
    fun prefersPublisherFieldsWhenPresent() {
        val chitai = BookDraft(
            isbn = "9785171810696",
            title = "Под дубом",
            authors = listOf("Ким Суджи"),
            publisher = "АСТ",
            pageCount = 500,
            annotation = "Коротко",
            source = "chitai-gorod",
        )
        val publisher = BookDraft(
            isbn = "9785171810696",
            title = "Под дубом. Книга 1 (новелла)",
            authors = listOf("Ким Суджи"),
            publisher = "Издательство АСТ",
            pageCount = 512,
            annotation = "Полная аннотация издательства с подробным описанием сюжета и героев.",
            ageRating = "18+",
            restrictionFlags = "profanity",
            source = "publisher",
        )
        val merged = BookDraftMerger.merge(chitai, publisher)!!
        assertEquals("Под дубом. Книга 1 (новелла)", merged.title)
        assertEquals(512, merged.pageCount)
        assertEquals("18+", merged.ageRating)
        assertEquals("profanity", merged.restrictionFlags)
        assertEquals("chitai-gorod+publisher", merged.source)
        assertTrue(merged.annotation!!.contains("Полная аннотация"))
    }

    @Test
    fun parsesPublisherBookPage() {
        val html = """
            <html><head>
            <meta property="og:title" content="Под дубом. Книга 1 (новелла)">
            <script type="application/ld+json">
            {"@type":"Product","name":"Под дубом. Книга 1 (новелла)","gtin13":"9785171810696",
            "image":"https://cdn.ast.ru/cover.jpg","brand":{"@type":"Brand","name":"Издательство АСТ"}}
            </script>
            </head><body>
            ISBN 978-5-17-181069-6
            Страниц:&nbsp;<b>512</b>
            Возрастное ограничение 16+
            Для детей 6+
            Книга содержит нецензурную брань
            </body></html>
        """.trimIndent()
        val draft = PublisherBookParser.parse(html, "9785171810696", "АСТ")!!
        assertEquals("9785171810696", draft.isbn)
        assertEquals("Под дубом. Книга 1 (новелла)", draft.title)
        assertEquals(512, draft.pageCount)
        assertEquals("16+", draft.ageRating)
        assertEquals("profanity", draft.restrictionFlags)
        assertEquals("publisher", draft.source)
    }
}
