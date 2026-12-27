package app.homelibrary.ui

import app.homelibrary.data.db.AuthorEntity
import app.homelibrary.data.db.AuthorRole
import app.homelibrary.data.db.BookEntity
import app.homelibrary.data.db.BookWorkEntity
import app.homelibrary.data.db.GenreEntity
import app.homelibrary.data.db.LoanEntity
import app.homelibrary.data.db.PersonEntity
import app.homelibrary.data.db.PublisherEntity
import app.homelibrary.data.db.ReadingRecordEntity
import app.homelibrary.data.db.ReadingStatus
import app.homelibrary.data.db.PriceQuoteEntity
import app.homelibrary.data.db.SeriesEntity
import app.homelibrary.data.db.SeriesEntryEntity
import app.homelibrary.data.db.WishlistAuthorEntity
import app.homelibrary.data.db.WishlistItemEntity
import app.homelibrary.data.db.WorkAuthorEntity
import app.homelibrary.data.db.WorkEntity
import app.homelibrary.data.db.WorkGenreEntity
import app.homelibrary.data.db.WorkType
import app.homelibrary.domain.RatingRules
import app.homelibrary.data.repo.LibraryRepository
import app.homelibrary.domain.ReadingRules

/** Снимок данных полки: книги, авторы, связи и открытые выдачи. */
internal data class ShelfBits(
    val books: List<BookEntity>,
    val authors: List<AuthorEntity>,
    val links: List<BookWorkEntity>,
    val loans: List<LoanEntity>,
    val people: List<PersonEntity>,
)

/** Снимок чтения, серий, поиска и фильтров полки. */
internal data class ShelfBits2(
    val records: List<ReadingRecordEntity>,
    val series: List<SeriesEntity>,
    val entries: List<SeriesEntryEntity>,
    val query: String,
    val filter: ShelfFilter,
)

/** Снимок произведений, жанров и издательств для полки. */
internal data class ShelfBits3(
    val works: List<WorkEntity>,
    val workAuthors: List<WorkAuthorEntity>,
    val workGenres: List<WorkGenreEntity>,
    val genres: List<GenreEntity>,
    val publishers: List<PublisherEntity>,
)

/** Собирает список карточек полки с учётом поиска, фильтров и настроек. */
internal fun buildShelf(
    first: ShelfBits,
    second: ShelfBits2,
    third: ShelfBits3,
    prefs: AppPrefs,
): List<ShelfItem> {
    val authorById = first.authors.associateBy { it.id }
    val peopleById = first.people.associateBy { it.id }
    val seriesById = second.series.associateBy { it.id }
    val workById = third.works.associateBy { it.id }
    val genreById = third.genres.associateBy { it.id }
    val publisherById = third.publishers.associateBy { it.id }
    return first.books.mapNotNull { book ->
        val item = shelfItemForBook(
            book = book,
            first = first,
            second = second,
            third = third,
            authorById = authorById,
            peopleById = peopleById,
            seriesById = seriesById,
            workById = workById,
            genreById = genreById,
            publisherById = publisherById,
        )
        item.takeIf { matchesShelfQuery(it, second.query) && matchesShelfFilter(it, second.filter, prefs) }
    }
}

/** Собирает одну карточку полки по книге и связанным справочникам. */
private fun shelfItemForBook(
    book: BookEntity,
    first: ShelfBits,
    second: ShelfBits2,
    third: ShelfBits3,
    authorById: Map<Long, AuthorEntity>,
    peopleById: Map<Long, PersonEntity>,
    seriesById: Map<Long, SeriesEntity>,
    workById: Map<Long, WorkEntity>,
    genreById: Map<Long, GenreEntity>,
    publisherById: Map<Long, PublisherEntity>,
): ShelfItem {
    val bookLinks = first.links.filter { it.bookId == book.id }
    val authors = authorsForBookLinks(bookLinks, third.workAuthors, authorById)
    val genreNames = genresForBookLinks(bookLinks, third.workGenres, genreById)
    val lent = first.loans.firstOrNull { it.bookId == book.id }?.let { peopleById[it.personId]?.name }
    val status = ReadingRules.bookStatus(book.id, bookLinks, first.links, second.records)
    val seriesEntry = second.entries.firstOrNull { it.bookId == book.id }
    val seriesLabel = seriesEntry?.let { entry ->
        val name = seriesById[entry.seriesId]?.name
        listOfNotNull(name, entry.sequenceNumber?.let { "том $it" }).joinToString(", ")
    }
    val publisher = book.publisherId?.let { publisherById[it]?.name }
    val language = book.languageCode ?: bookLinks.firstOrNull()?.let { workById[it.workId]?.languageCode }
    return ShelfItem(
        book = book,
        authors = authors.names.distinct().joinToString(", "),
        authorIds = authors.ids.distinct(),
        series = seriesLabel,
        seriesId = seriesEntry?.seriesId,
        lentTo = lent,
        readingLabel = ReadingRules.label(status),
        readingStatus = status,
        genres = genreNames.distinct(),
        countryCodes = authors.countryCodes.distinct(),
        languageCode = language,
        publisher = publisher,
        ageRating = book.ageRating,
    )
}

/** Авторы, идентификаторы и страны по связям книги с произведениями. */
private data class BookAuthors(
    val ids: List<Long>,
    val names: List<String>,
    val countryCodes: List<String>,
)

/** Собирает авторов книги из связей произведений. */
private fun authorsForBookLinks(
    bookLinks: List<BookWorkEntity>,
    workAuthors: List<WorkAuthorEntity>,
    authorById: Map<Long, AuthorEntity>,
): BookAuthors {
    val ids = mutableListOf<Long>()
    val names = mutableListOf<String>()
    val countryCodes = mutableListOf<String>()
    bookLinks.forEach { link ->
        workAuthors.filter { it.workId == link.workId && it.role == AuthorRole.AUTHOR }
            .mapNotNull { authorById[it.authorId] }
            .forEach { author ->
                ids += author.id
                names += displayName(author)
                author.countryCode?.let { countryCodes += it }
            }
    }
    return BookAuthors(ids, names, countryCodes)
}

/** Собирает названия жанров книги из связей произведений. */
private fun genresForBookLinks(
    bookLinks: List<BookWorkEntity>,
    workGenres: List<WorkGenreEntity>,
    genreById: Map<Long, GenreEntity>,
): List<String> {
    return bookLinks.flatMap { link ->
        workGenres.filter { it.workId == link.workId }.mapNotNull { genreById[it.genreId]?.name }
    }
}

/** Проверяет, подходит ли карточка под строку поиска. */
private fun matchesShelfQuery(item: ShelfItem, query: String): Boolean {
    val q = query.trim().lowercase()
    if (q.isBlank()) return true
    val haystack = listOf(
        item.book.title,
        item.book.isbn.orEmpty(),
        item.authors,
        item.series.orEmpty(),
        item.lentTo.orEmpty(),
    ).joinToString(" ").lowercase()
    return haystack.contains(q)
}

/** Проверяет, проходит ли карточка выбранные фильтры и скрытие 18+. */
private fun matchesShelfFilter(item: ShelfItem, filter: ShelfFilter, prefs: AppPrefs): Boolean {
    if (filter.reading == "read" && item.readingStatus != ReadingStatus.READ) return false
    if (filter.reading == "unread" && item.readingStatus == ReadingStatus.READ) return false
    if (filter.authorIds.isNotEmpty() && item.authorIds.none { it in filter.authorIds }) return false
    if (filter.genres.isNotEmpty() && item.genres.none { it in filter.genres }) return false
    if (filter.countryCodes.isNotEmpty() && item.countryCodes.none { it in filter.countryCodes }) return false
    if (filter.languageCodes.isNotEmpty() && item.languageCode !in filter.languageCodes) return false
    if (filter.seriesIds.isNotEmpty() && item.seriesId !in filter.seriesIds) return false
    if (filter.publishers.isNotEmpty() && item.publisher !in filter.publishers) return false
    if (filter.lentOnly == true && item.lentTo == null) return false
    if (filter.lentOnly == false && item.lentTo != null) return false
    if (filter.formats.isNotEmpty() && item.book.format !in filter.formats) return false
    if (filter.ageRatings.isNotEmpty() && item.book.ageRating !in filter.ageRatings) return false
    if (prefs.hideAdultBooks && item.book.ageRating == "18+") return false
    return true
}

/** Загружает полную карточку книги: произведения, серию и статус чтения. */
internal suspend fun loadBookUi(repository: LibraryRepository, bookId: Long): BookUi? {
    val book = repository.getBook(bookId) ?: return null
    val bookLinks = repository.worksForBook(bookId)
    val allLinks = relatedLinks(repository, bookLinks)
    val records = readingRecordsForBook(repository, bookId, bookLinks)
    val works = bookLinks.mapNotNull { link -> loadWorkUi(repository, book, link, allLinks, records, bookLinks) }
    val seriesEntries = repository.seriesEntriesForBook(bookId, bookLinks.map { it.workId })
    val seriesId = seriesEntries.firstOrNull()?.seriesId
    val seriesLabel = seriesId?.let { repository.getSeries(it)?.name }
    val seriesBooks = seriesId?.let { id ->
        repository.seriesEntries(id).mapNotNull { it.bookId }.distinct().mapNotNull { repository.getBook(it) }
    }.orEmpty()
    val status = ReadingRules.bookStatus(bookId, bookLinks, allLinks.ifEmpty { bookLinks }, records)
    val bookReading = records.filter { it.bookId == bookId }.maxByOrNull { it.id }
    val anthology = bookLinks.size > 1
    val multiVolume = ReadingRules.bookIsMultiVolume(bookLinks, allLinks)
    val publisherEntity = book.publisherId?.let { repository.getPublisher(it) }
    return BookUi(
        book = book,
        publisher = publisherEntity?.name,
        publisherId = publisherEntity?.id,
        publisherUrl = publisherEntity?.websiteUrl,
        authors = works.flatMap { it.authors }.distinctBy { it.id },
        translators = works.map { it.translators }.filter { it.isNotBlank() }.distinct().joinToString(", "),
        series = seriesLabel,
        seriesId = seriesId,
        seriesBooks = seriesBooks,
        works = works,
        anthology = anthology,
        multiVolume = multiVolume && !anthology,
        readingLabel = ReadingRules.label(status),
        readingStatus = status,
        startedAt = bookReading?.startedAt,
        finishedAt = bookReading?.finishedAt,
        holder = null,
        history = emptyList(),
    )
}

/** Собирает связи всех томов произведений этой книги. */
private suspend fun relatedLinks(
    repository: LibraryRepository,
    bookLinks: List<BookWorkEntity>,
): List<BookWorkEntity> {
    val allLinks = mutableListOf<BookWorkEntity>()
    bookLinks.forEach { link ->
        allLinks += repository.booksForWork(link.workId)
    }
    return allLinks
}

/** Собирает последние записи чтения по книге и её произведениям. */
private suspend fun readingRecordsForBook(
    repository: LibraryRepository,
    bookId: Long,
    bookLinks: List<BookWorkEntity>,
): List<ReadingRecordEntity> {
    val records = mutableListOf<ReadingRecordEntity>()
    bookLinks.forEach { link ->
        repository.latestWorkReading(link.workId)?.let { records += it }
    }
    repository.latestBookReading(bookId)?.let { records += it }
    return records
}

/** Загружает карточку одного произведения внутри книги. */
private suspend fun loadWorkUi(
    repository: LibraryRepository,
    book: BookEntity,
    link: BookWorkEntity,
    allLinks: List<BookWorkEntity>,
    records: List<ReadingRecordEntity>,
    bookLinks: List<BookWorkEntity>,
): WorkUi? {
    val work = repository.getWork(link.workId) ?: return null
    val relations = repository.authorsForWork(work.id)
    val authorRefs = relations.filter { it.role == AuthorRole.AUTHOR }
        .mapNotNull { repository.getAuthor(it.authorId) }
        .map { AuthorRef(it.id, displayName(it)) }
    val translatorNames = relations.filter { it.role == AuthorRole.TRANSLATOR }
        .mapNotNull { repository.getAuthor(it.authorId) }
        .joinToString(", ") { displayName(it) }
    val status = ReadingRules.workStatus(work.id, allLinks.ifEmpty { bookLinks }, records)
    val workReading = records.filter { it.workId == work.id }.maxByOrNull { it.id }
    val genreNames = repository.genresForWork(work.id).mapNotNull { repository.getGenre(it.genreId)?.name }
    val ratings = repository.ratingsForWork(work.id)
    val criteria = repository.criteria()
    val impressions = repository.impressionsForWork(work.id).map { impression ->
        ImpressionUi(
            id = impression.id,
            text = impression.text,
            previews = repository.previewLinks(impression.text),
        )
    }
    return WorkUi(
        workId = work.id,
        title = work.title,
        authors = authorRefs,
        translators = translatorNames,
        volumeNumber = link.volumeNumber,
        status = status,
        statusLabel = ReadingRules.label(status),
        pageCount = work.pageCount ?: book.pageCount,
        languageCode = work.languageCode ?: book.languageCode,
        annotation = work.annotation,
        genres = genreNames,
        workType = WorkType.detect(work.title, genreNames) ?: work.workType,
        ratings = criteria.mapNotNull { criterion ->
            val score = ratings.firstOrNull { it.criterionId == criterion.id }?.score
            if (!RatingRules.visible(criterion.hidden, criterion.hideForNew, score)) {
                null
            } else {
                RatingUi(
                    criterionId = criterion.id,
                    name = criterion.name,
                    score = score,
                    icon = criterion.icon,
                )
            }
        },
        impressions = impressions,
        quotes = repository.quotesForWork(work.id),
        startedAt = workReading?.startedAt,
        finishedAt = workReading?.finishedAt,
    )
}

/** Возвращает книги полки, у которых указан этот автор. */
internal fun booksForAuthor(shelf: List<ShelfItem>, authorId: Long): List<BookEntity> {
    return shelf.filter { authorId in it.authorIds }.map { it.book }
}

/** Снимок списка желаний, авторов, издательств и цен. */
internal data class WishlistBits(
    val items: List<WishlistItemEntity>,
    val links: List<WishlistAuthorEntity>,
    val authors: List<AuthorEntity>,
    val publishers: List<PublisherEntity>,
    val quotes: List<PriceQuoteEntity>,
)

/** Собирает карточки списка желаний с авторами и минимальной ценой. */
internal fun buildWishlist(bits: WishlistBits): List<WishlistUi> {
    val authorById = bits.authors.associateBy { it.id }
    val pubById = bits.publishers.associateBy { it.id }
    return bits.items.map { item ->
        val names = bits.links.filter { it.wishlistItemId == item.id }
            .mapNotNull { authorById[it.authorId] }
            .joinToString(", ") { displayName(it) }
        val itemQuotes = bits.quotes.filter { it.wishlistItemId == item.id }
        WishlistUi(
            item = item,
            authors = names,
            publisher = item.publisherId?.let { pubById[it]?.name },
            minPrice = itemQuotes.mapNotNull { it.priceRub }.minOrNull(),
            quotes = itemQuotes,
        )
    }
}
