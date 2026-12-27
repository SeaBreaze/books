package app.homelibrary

import app.homelibrary.data.db.BookWorkEntity
import app.homelibrary.data.db.ReadingRecordEntity
import app.homelibrary.data.db.ReadingStatus
import app.homelibrary.domain.ReadingRules
import org.junit.Assert.assertEquals
import org.junit.Test

class ReadingRulesTest {
    @Test
    fun anthologyUsesWorkStatus() {
        val links = listOf(
            BookWorkEntity(bookId = 1, workId = 10, position = 0),
            BookWorkEntity(bookId = 1, workId = 11, position = 1),
        )
        val records = listOf(
            ReadingRecordEntity(id = 1, workId = 10, status = ReadingStatus.READ),
            ReadingRecordEntity(id = 2, workId = 11, status = ReadingStatus.NOT_STARTED),
        )
        assertEquals(ReadingStatus.READING, ReadingRules.bookStatus(1, links, links, records))
    }

    @Test
    fun multiVolumeUsesBookStatus() {
        val links = listOf(
            BookWorkEntity(bookId = 1, workId = 20, volumeNumber = 1),
            BookWorkEntity(bookId = 2, workId = 20, volumeNumber = 2),
        )
        val records = listOf(
            ReadingRecordEntity(id = 1, bookId = 1, status = ReadingStatus.READ),
            ReadingRecordEntity(id = 2, bookId = 2, status = ReadingStatus.NOT_STARTED),
        )
        assertEquals(ReadingStatus.READING, ReadingRules.workStatus(20, links, records))
        assertEquals(ReadingStatus.READ, ReadingRules.bookStatus(1, links.filter { it.bookId == 1L }, links, records))
    }

    @Test
    fun singleVolumeNumberUsesWorkStatus() {
        val links = listOf(BookWorkEntity(bookId = 1, workId = 30, volumeNumber = 1))
        val records = listOf(ReadingRecordEntity(id = 1, workId = 30, status = ReadingStatus.READ))
        assertEquals(false, ReadingRules.bookIsMultiVolume(links, links))
        assertEquals(ReadingStatus.READ, ReadingRules.bookStatus(1, links, links, records))
    }

    @Test
    fun readingSetsTodayAsStartDate() {
        val today = 1_704_067_200_000L
        assertEquals(today, ReadingRules.startedAtAfterStatus(ReadingStatus.READING, null, today))
        assertEquals(50L, ReadingRules.startedAtAfterStatus(ReadingStatus.READING, 50L, today))
        assertEquals(null, ReadingRules.startedAtAfterStatus(ReadingStatus.NOT_STARTED, 50L, today))
        assertEquals(50L, ReadingRules.startedAtAfterStatus(ReadingStatus.READ, 50L, today))
    }
}
