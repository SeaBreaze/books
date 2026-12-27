package app.homelibrary.domain

import app.homelibrary.data.db.BookWorkEntity
import app.homelibrary.data.db.ReadingRecordEntity
import app.homelibrary.data.db.ReadingStatus
import java.time.LocalDate
import java.time.ZoneOffset

object ReadingRules {
    /** Проверяет, что произведение состоит из нескольких томов. */
    fun isMultiVolumeWork(links: List<BookWorkEntity>, workId: Long): Boolean {
        return links.count { it.workId == workId && it.volumeNumber != null } > 1 ||
            links.filter { it.workId == workId }.mapNotNull { it.volumeNumber }.distinct().size > 1
    }

    /** Проверяет, что книга является сборником. */
    fun isAnthology(linksForBook: List<BookWorkEntity>): Boolean = linksForBook.size > 1

    /** Проверяет, что произведение книги выходило несколькими томами. */
    fun bookIsMultiVolume(
        linksForBook: List<BookWorkEntity>,
        allLinks: List<BookWorkEntity>,
    ): Boolean {
        return linksForBook.any { link ->
            allLinks.filter { it.workId == link.workId }.mapNotNull { it.volumeNumber }.distinct().size > 1
        }
    }

    /** Считает статус чтения произведения. */
    fun workStatus(
        workId: Long,
        allLinks: List<BookWorkEntity>,
        records: List<ReadingRecordEntity>,
    ): String {
        val workLinks = allLinks.filter { it.workId == workId }
        val multiVolume = workLinks.mapNotNull { it.volumeNumber }.distinct().size > 1
        return if (multiVolume) {
            val bookIds = workLinks.map { it.bookId }
            val statuses = bookIds.map { bookId ->
                records.filter { it.bookId == bookId }.maxByOrNull { it.id }?.status
                    ?: ReadingStatus.NOT_STARTED
            }
            when {
                statuses.isNotEmpty() && statuses.all { it == ReadingStatus.READ } -> ReadingStatus.READ
                statuses.any { it == ReadingStatus.READING || it == ReadingStatus.READ } -> ReadingStatus.READING
                else -> ReadingStatus.NOT_STARTED
            }
        } else {
            records.filter { it.workId == workId }.maxByOrNull { it.id }?.status
                ?: ReadingStatus.NOT_STARTED
        }
    }

    /** Считает статус чтения книги. */
    fun bookStatus(
        bookId: Long,
        linksForBook: List<BookWorkEntity>,
        allLinks: List<BookWorkEntity>,
        records: List<ReadingRecordEntity>,
    ): String {
        if (linksForBook.isEmpty()) {
            return records.filter { it.bookId == bookId }.maxByOrNull { it.id }?.status
                ?: ReadingStatus.NOT_STARTED
        }
        val anthology = isAnthology(linksForBook)
        val multiVolume = bookIsMultiVolume(linksForBook, allLinks)
        return when {
            anthology -> {
                val statuses = linksForBook.map { workStatus(it.workId, allLinks, records) }
                when {
                    statuses.all { it == ReadingStatus.READ } -> ReadingStatus.READ
                    statuses.any { it == ReadingStatus.READ || it == ReadingStatus.READING } -> ReadingStatus.READING
                    else -> ReadingStatus.NOT_STARTED
                }
            }
            multiVolume -> {
                records.filter { it.bookId == bookId }.maxByOrNull { it.id }?.status
                    ?: ReadingStatus.NOT_STARTED
            }
            else -> workStatus(linksForBook.first().workId, allLinks, records)
        }
    }

    /** Возвращает текущую дату как полночь UTC, в том же виде, что и календарь чтения. */
    fun todayReadingDate(today: LocalDate = LocalDate.now()): Long {
        return today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }

    /** Возвращает дату начала после смены статуса чтения. */
    fun startedAtAfterStatus(status: String, existingStartedAt: Long?, today: Long): Long? {
        if (status == ReadingStatus.NOT_STARTED) return null
        if (status == ReadingStatus.READING && existingStartedAt == null) return today
        return existingStartedAt
    }

    /** Возвращает подпись статуса или ограничения. */
    fun label(status: String): String = when (status) {
        ReadingStatus.READ -> "Прочитано"
        ReadingStatus.READING -> "Читаю"
        ReadingStatus.ABANDONED -> "Брошено"
        else -> "Не начато"
    }
}
