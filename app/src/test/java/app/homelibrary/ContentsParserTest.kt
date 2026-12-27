package app.homelibrary

import app.homelibrary.data.contents.ContentsParser
import org.junit.Assert.assertEquals
import org.junit.Test

class ContentsParserTest {
    @Test
    fun readsTitlesWithoutPagesAndHeadings() {
        val text = """
            Содержание
            1. Белые ночи ........ 5
            Бедная Лиза 12
            III. Шинель
            18
        """.trimIndent()
        assertEquals(
            listOf("Белые ночи", "Бедная Лиза", "Шинель"),
            ContentsParser.titles(text),
        )
    }
}
