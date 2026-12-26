package app.homelibrary

import app.homelibrary.ui.matchesFilterQuery
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FilterQueryTest {
    @Test
    fun emptyQueryKeepsEveryOption() {
        assertTrue(matchesFilterQuery("Толстой", ""))
        assertTrue(matchesFilterQuery("Толстой", "   "))
    }

    @Test
    fun queryMatchesNameWithoutCase() {
        assertTrue(matchesFilterQuery("Лев Толстой", "толст"))
        assertFalse(matchesFilterQuery("Лев Толстой", "чехов"))
    }
}
