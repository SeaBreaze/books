package app.homelibrary

import app.homelibrary.ui.shortAuthors
import org.junit.Assert.assertEquals
import org.junit.Test

class ShortAuthorsTest {
    @Test
    fun keepsTwoAuthors() {
        assertEquals("Анна, Борис", shortAuthors("Анна, Борис"))
    }

    @Test
    fun replacesAuthorsAfterTwoWithEllipsis() {
        assertEquals("Анна, Борис…", shortAuthors("Анна, Борис, Вера, Глеб"))
    }
}
