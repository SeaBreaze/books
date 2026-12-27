package app.homelibrary

import app.homelibrary.data.db.WorkType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WorkTypeTest {
    @Test
    fun detectsTypeFromTitleAndGenres() {
        assertEquals(WorkType.NOVELLA, WorkType.detect("Под дубом (новелла)", emptyList()))
        assertEquals(WorkType.STORY, WorkType.detect("Сборник", listOf("Рассказы")))
        assertEquals(WorkType.TALE, WorkType.detect("Повести Белкина", emptyList()))
        assertEquals(WorkType.FAIRY, WorkType.detect("Сказка о царе Салтане", emptyList()))
        assertEquals(WorkType.POEM, WorkType.detect("Поэма", emptyList()))
        assertEquals(WorkType.NOVEL, WorkType.detect("Роман", emptyList()))
    }

    @Test
    fun ignoresRomanceAsNovel() {
        assertNull(WorkType.detect("Романтика", emptyList()))
    }
}
