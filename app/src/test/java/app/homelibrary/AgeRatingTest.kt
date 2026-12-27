package app.homelibrary

import app.homelibrary.data.db.AgeRating
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AgeRatingTest {
    @Test
    fun keepsSixteenPlusSeparateFromSixPlus() {
        assertEquals("16+", AgeRating.normalize("16+"))
        assertEquals("6+", AgeRating.normalize("6+"))
        assertEquals("18+", AgeRating.normalize("18+"))
        assertEquals("12+", AgeRating.normalize("Возрастное ограничение 12+"))
    }

    @Test
    fun ignoresBlankAge() {
        assertNull(AgeRating.normalize(" "))
    }
}
