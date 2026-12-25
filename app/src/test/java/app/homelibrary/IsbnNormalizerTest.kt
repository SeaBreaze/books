package app.homelibrary

import app.homelibrary.data.isbn.IsbnNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IsbnNormalizerTest {
    @Test
    fun keepsValidIsbn13() {
        assertEquals("9785171183660", IsbnNormalizer.normalizeToIsbn13("978-5-17-118366-0"))
    }

    @Test
    fun convertsIsbn10() {
        assertEquals("9780306406157", IsbnNormalizer.normalizeToIsbn13("0-306-40615-2"))
    }

    @Test
    fun rejectsBrokenNumber() {
        assertNull(IsbnNormalizer.normalizeToIsbn13("123"))
    }
}
