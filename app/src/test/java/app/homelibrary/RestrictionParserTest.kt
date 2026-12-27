package app.homelibrary

import app.homelibrary.data.db.RestrictionFlag
import app.homelibrary.data.isbn.RestrictionParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RestrictionParserTest {
    @Test
    fun findsPublisherRestrictionPhrases() {
        val flags = RestrictionParser.parse(
            "Книга содержит нецензурную брань. Материал произведён иностранным агентом.",
        )
        assertEquals(
            listOf(RestrictionFlag.FOREIGN_AGENT, RestrictionFlag.PROFANITY).sorted().joinToString(","),
            flags,
        )
    }

    @Test
    fun ignoresTextWithoutRestrictions() {
        assertNull(RestrictionParser.parse("Обычная аннотация без предупреждений."))
    }

    @Test
    fun ignoresGenericDrugWarningAndCollectedWorks() {
        assertNull(
            RestrictionParser.parse(
                "НЕЗАКОННОЕ ПОТРЕБЛЕНИЕ НАРКОТИЧЕСКИХ СРЕДСТВ ПРИЧИНЯЕТ ВРЕД ЗДОРОВЬЮ. Книга из собрания сочинений.",
            ),
        )
    }

    @Test
    fun findsDrugInformationMark() {
        assertEquals(
            RestrictionFlag.DRUGS,
            RestrictionParser.parse("Книга содержит информацию о наркотических средствах."),
        )
    }

    @Test
    fun unionsFlagsFromPublisherAndStore() {
        assertEquals(
            listOf(RestrictionFlag.FOREIGN_AGENT, RestrictionFlag.PROFANITY).sorted().joinToString(","),
            RestrictionParser.union("profanity", "foreign_agent"),
        )
    }
}
