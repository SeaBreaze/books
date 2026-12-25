package app.homelibrary.data.repo

import android.content.Context
import androidx.room.withTransaction
import app.homelibrary.data.author.AuthorLookupRepository
import app.homelibrary.data.db.AuthorEntity
import app.homelibrary.data.db.AuthorRole
import app.homelibrary.data.db.BookEntity
import app.homelibrary.data.db.BookWorkEntity
import app.homelibrary.data.db.CountryEntity
import app.homelibrary.data.db.GenreEntity
import app.homelibrary.data.db.ImpressionEntity
import app.homelibrary.data.db.LanguageEntity
import app.homelibrary.data.db.LibraryDatabase
import app.homelibrary.data.db.LoanEntity
import app.homelibrary.data.db.PersonEntity
import app.homelibrary.data.db.PriceQuoteEntity
import app.homelibrary.data.db.PublisherEntity
import app.homelibrary.data.db.ShopEntity
import app.homelibrary.data.db.QuoteEntity
import app.homelibrary.data.db.RatingCriterionEntity
import app.homelibrary.data.db.ReadingRecordEntity
import app.homelibrary.data.db.ReadingStatus
import app.homelibrary.data.db.SeriesEntity
import app.homelibrary.data.db.SeriesEntryEntity
import app.homelibrary.data.db.WishlistAuthorEntity
import app.homelibrary.data.db.WishlistItemEntity
import app.homelibrary.data.db.WorkAuthorEntity
import app.homelibrary.data.db.WorkEntity
import app.homelibrary.data.db.WorkGenreEntity
import app.homelibrary.data.db.WorkRatingEntity
import app.homelibrary.data.isbn.BookDraft
import app.homelibrary.data.isbn.IsbnLookupRepository
import app.homelibrary.data.isbn.IsbnNormalizer
import app.homelibrary.data.link.LinkPreview
import app.homelibrary.data.link.LinkPreviewRepository
import app.homelibrary.data.price.PriceLookupRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

class LibraryRepository(
    private val context: Context,
    private val db: LibraryDatabase,
    private val isbnLookup: IsbnLookupRepository,
    private val authorLookup: AuthorLookupRepository,
    private val linkPreview: LinkPreviewRepository,
    private val priceLookup: PriceLookupRepository,
) {
    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
    fun observeBooks(): Flow<List<BookEntity>> = db.bookDao().observeAll()
    fun observeAuthors(): Flow<List<AuthorEntity>> = db.authorDao().observeAll()
    fun observeBookWorks(): Flow<List<BookWorkEntity>> = db.bookDao().observeBookWorks()
    fun observeOpenLoans(): Flow<List<LoanEntity>> = db.loanDao().observeOpen()
    fun observeAllLoans(): Flow<List<LoanEntity>> = db.loanDao().observeAll()
    fun observePeople(): Flow<List<PersonEntity>> = db.peopleDao().observeAll()
    fun observeOwner(): Flow<PersonEntity?> = db.peopleDao().observeOwner()
    fun observeReading(): Flow<List<ReadingRecordEntity>> = db.readingDao().observeAll()
    fun observeWishlist(): Flow<List<WishlistItemEntity>> = db.wishlistDao().observeOpen()
    fun observeWishlistAuthors(): Flow<List<WishlistAuthorEntity>> = db.wishlistDao().observeAuthors()
    fun observePublishers(): Flow<List<PublisherEntity>> = db.catalogDao().observePublishers()
    fun observeLanguages(): Flow<List<LanguageEntity>> = db.catalogDao().observeLanguages()
    fun observeCountries(): Flow<List<CountryEntity>> = db.catalogDao().observeCountries()
    fun observeGenres(): Flow<List<GenreEntity>> = db.catalogDao().observeGenres()
    fun observeWorks(): Flow<List<WorkEntity>> = db.workDao().observeAll()
    fun observeWorkAuthors(): Flow<List<WorkAuthorEntity>> = db.workDao().observeAuthors()
    fun observeWorkGenres(): Flow<List<WorkGenreEntity>> = db.workDao().observeGenres()
    fun observeCriteria(): Flow<List<RatingCriterionEntity>> = db.reviewDao().observeCriteria()
    fun observeSeries(): Flow<List<SeriesEntity>> = db.seriesDao().observeAll()
    fun observeSeriesEntries(): Flow<List<SeriesEntryEntity>> = db.seriesDao().observeEntries()
    fun observeShops(): Flow<List<ShopEntity>> = db.catalogDao().observeShops()
    fun observeSettings(): Flow<List<app.homelibrary.data.db.AppSettingEntity>> = db.catalogDao().observeSettings()
    fun observePriceQuotes(): Flow<List<PriceQuoteEntity>> = db.wishlistDao().observeAllQuotes()
    fun observeQuotesForItem(itemId: Long): Flow<List<PriceQuoteEntity>> = db.wishlistDao().observeQuotes(itemId)
    fun observeBook(id: Long) = db.bookDao().observeById(id)
    fun observePerson(id: Long) = db.peopleDao().observeById(id)
    fun observeLoansForBook(bookId: Long) = db.loanDao().observeForBook(bookId)
    fun observeLoansForPerson(personId: Long) = db.loanDao().observeForPerson(personId)

    suspend fun lookupIsbn(raw: String): Result<app.homelibrary.data.isbn.BookDraft> {
        ensurePublisherCatalog()
        return isbnLookup.lookup(raw)
    }

    suspend fun ensurePublisherCatalog() {
        app.homelibrary.data.isbn.PublisherSites.ALL.forEach { site ->
            val existing = db.catalogDao().findPublisherByName(site.name)
            if (existing == null) {
                db.catalogDao().insertPublisher(
                    PublisherEntity(
                        name = site.name,
                        websiteUrl = site.websiteUrl,
                        searchUrlTemplate = site.searchUrlTemplate,
                    ),
                )
            } else if (existing.websiteUrl.isNullOrBlank() || existing.searchUrlTemplate.isNullOrBlank() ||
                existing.searchUrlTemplate == "https://www.mann-ivanov-ferber.ru/search/?q={query}" ||
                existing.searchUrlTemplate == "https://azbooka.ru/search/?q={query}"
            ) {
                db.catalogDao().updatePublisher(
                    existing.copy(
                        websiteUrl = existing.websiteUrl?.ifBlank { null } ?: site.websiteUrl,
                        searchUrlTemplate = site.searchUrlTemplate,
                    ),
                )
            }
        }
    }

    suspend fun wipeLocalData() = withContext(Dispatchers.IO) {
        db.clearAllTables()
        LibraryDatabase.seed(db.openHelper.writableDatabase)
        File(context.filesDir, "covers").deleteRecursively()
    }

    suspend fun worksForBook(bookId: Long) = db.bookDao().worksForBook(bookId)
    suspend fun booksForWork(workId: Long) = db.bookDao().booksForWork(workId)
    suspend fun getWork(id: Long) = db.workDao().getById(id)
    suspend fun authorsForWork(workId: Long) = db.workDao().authorsForWork(workId)
    suspend fun genresForWork(workId: Long) = db.workDao().genresForWork(workId)
    suspend fun getAuthor(id: Long) = db.authorDao().getById(id)
    suspend fun getBook(id: Long) = db.bookDao().getById(id)
    suspend fun latestWorkReading(workId: Long) = db.readingDao().latestForWork(workId)
    suspend fun latestBookReading(bookId: Long) = db.readingDao().latestForBook(bookId)
    suspend fun seriesEntriesForBook(bookId: Long, workIds: List<Long>) =
        db.seriesDao().entriesForBook(bookId, workIds.ifEmpty { listOf(-1L) })

    suspend fun getSeries(id: Long) = db.seriesDao().getById(id)
    suspend fun seriesEntries(seriesId: Long) = db.seriesDao().entriesForSeries(seriesId)
    suspend fun getGenre(id: Long) = db.catalogDao().getGenre(id)
    suspend fun getPublisher(id: Long) = db.catalogDao().getPublisher(id)
    suspend fun ratingsForWork(workId: Long) = db.reviewDao().ratingsForWork(workId)
    suspend fun impressionsForWork(workId: Long) = db.reviewDao().impressionsForWork(workId)
    suspend fun quotesForWork(workId: Long) = db.reviewDao().quotesForWork(workId)
    suspend fun criteria() = db.reviewDao().criteria()

    suspend fun setRating(workId: Long, criterionId: Long, score: Int) {
        db.reviewDao().upsertRating(
            WorkRatingEntity(workId, criterionId, score.coerceIn(1, 5), updatedAt = System.currentTimeMillis()),
        )
    }

    suspend fun addImpression(workId: Long, text: String) {
        db.reviewDao().insertImpression(
            ImpressionEntity(workId = workId, text = text.trim(), createdAt = System.currentTimeMillis()),
        )
    }

    suspend fun updateImpression(id: Long, text: String) {
        val current = db.reviewDao().impressionById(id) ?: return
        db.reviewDao().updateImpression(current.copy(text = text.trim(), updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteImpression(id: Long) {
        db.reviewDao().deleteImpression(id)
    }

    suspend fun addQuote(workId: Long, text: String, page: Int?) {
        db.reviewDao().insertQuote(QuoteEntity(workId = workId, text = text.trim(), page = page))
    }

    suspend fun updateQuote(id: Long, text: String, page: Int?) {
        val current = db.reviewDao().quoteById(id) ?: return
        db.reviewDao().updateQuote(current.copy(text = text.trim(), page = page, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteQuote(id: Long) {
        db.reviewDao().deleteQuote(id)
    }

    suspend fun addCriterion(name: String) {
        val position = db.reviewDao().criterionCount()
        db.reviewDao().insertCriterion(RatingCriterionEntity(name = name.trim(), position = position))
    }

    suspend fun renameCriterion(item: RatingCriterionEntity, name: String) {
        db.reviewDao().updateCriterion(item.copy(name = name.trim(), updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteCriterion(id: Long) {
        db.reviewDao().deleteCriterion(id)
    }

    suspend fun previewLinks(text: String): List<LinkPreview> {
        return linkPreview.extractUrls(text).mapNotNull { linkPreview.preview(it) }
    }

    suspend fun enrichAuthor(authorId: Long): AuthorEntity? {
        val author = db.authorDao().getById(authorId) ?: return null
        if (!author.bio.isNullOrBlank() && !author.photoUri.isNullOrBlank()) return author
        val name = listOf(author.firstName, author.middleName, author.lastName)
            .filter { !it.isNullOrBlank() }
            .joinToString(" ")
            .ifBlank { author.lastName }
        val remote = authorLookup.lookup(name) ?: return author
        val photo = author.photoUri ?: remote.photoUrl?.let { saveAuthorPhoto(author.id, it) } ?: remote.photoUrl
        val updated = author.copy(
            bio = author.bio ?: remote.bio,
            sourceUrl = author.sourceUrl ?: remote.sourceUrl,
            note = author.note ?: remote.sourceName,
            photoUri = photo,
        )
        db.authorDao().update(updated.copy(updatedAt = System.currentTimeMillis()))
        return updated
    }

    suspend fun updateBookLegal(bookId: Long, ageRating: String?, flags: Set<String>, note: String?) {
        val book = db.bookDao().getById(bookId) ?: return
        db.bookDao().update(
            book.copy(
                ageRating = ageRating,
                restrictionFlags = app.homelibrary.data.db.RestrictionFlag.join(flags),
                restrictionNote = note?.ifBlank { null },
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun updatePublisherSite(id: Long, websiteUrl: String?, searchUrlTemplate: String?) {
        val publisher = db.catalogDao().getPublisher(id) ?: return
        db.catalogDao().updatePublisher(
            publisher.copy(
                websiteUrl = websiteUrl?.ifBlank { null },
                searchUrlTemplate = searchUrlTemplate?.ifBlank { null },
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun addShop(name: String, template: String) {
        val position = db.catalogDao().shopCount()
        db.catalogDao().insertShop(
            ShopEntity(name = name.trim(), searchUrlTemplate = template.trim(), position = position),
        )
    }

    suspend fun setShopEnabled(shop: ShopEntity, enabled: Boolean) {
        db.catalogDao().updateShop(shop.copy(enabled = enabled, updatedAt = System.currentTimeMillis()))
    }

    suspend fun updateShop(shop: ShopEntity, name: String, template: String) {
        db.catalogDao().updateShop(
            shop.copy(name = name.trim(), searchUrlTemplate = template.trim(), updatedAt = System.currentTimeMillis()),
        )
    }

    suspend fun deleteShop(id: Long) {
        db.catalogDao().deleteShop(id)
    }

    suspend fun setSetting(key: String, value: String) {
        db.catalogDao().upsertSetting(
            app.homelibrary.data.db.AppSettingEntity(key, value, updatedAt = System.currentTimeMillis()),
        )
    }

    suspend fun setting(key: String): String? = db.catalogDao().setting(key)

    suspend fun refreshWishlistPrices(itemId: Long) {
        val item = db.wishlistDao().getById(itemId) ?: return
        val publisher = item.publisherId?.let { db.catalogDao().getPublisher(it) }
        val shops = db.catalogDao().enabledShops()
        val remote = priceLookup.lookup(item.isbn, item.title, shops, publisher)
        db.wishlistDao().clearQuotes(itemId)
        val now = System.currentTimeMillis()
        remote.forEach { quote ->
            db.wishlistDao().insertQuote(
                PriceQuoteEntity(
                    wishlistItemId = itemId,
                    shopName = quote.shopName,
                    priceRub = quote.priceRub,
                    url = quote.url,
                    fetchedAt = now,
                    note = quote.note,
                ),
            )
        }
    }

    private suspend fun saveAuthorPhoto(authorId: Long, url: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0 HomeLibrary/1.0").build()
            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val bytes = response.body?.bytes() ?: return@runCatching null
                val dir = File(context.filesDir, "authors").apply { mkdirs() }
                val file = File(dir, "$authorId.jpg")
                file.writeBytes(bytes)
                file.absolutePath
            }
        }.getOrNull()
    }

    suspend fun updateWorkPageCount(workId: Long, pageCount: Int?) {
        val work = db.workDao().getById(workId) ?: return
        db.workDao().update(work.copy(pageCount = pageCount, updatedAt = System.currentTimeMillis()))
    }

    suspend fun saveDraftToShelf(
        draft: BookDraft,
        title: String,
        authorsText: String,
        translatorsText: String,
        publisherName: String,
        year: Int?,
        pageCount: Int?,
        languageCode: String?,
        seriesName: String?,
        location: String?,
        extraWorks: List<String>,
        genreName: String?,
        ageRating: String? = null,
        restrictionFlags: String? = null,
        restrictionNote: String? = null,
    ): Long {
        val isbn = IsbnNormalizer.normalizeToIsbn13(draft.isbn) ?: draft.isbn.takeIf { it.isNotBlank() }
        if (isbn != null) {
            db.bookDao().findByIsbn(isbn)?.let { return it.id }
        }
        val coverKey = isbn ?: draft.title.ifBlank { "cover" }.hashCode().toUInt().toString()
        val coverPath = isbnLookup.saveCoverLocally(coverKey, draft.coverUrl)
        return db.withTransaction {
            val publisherId = publisherName.takeIf { it.isNotBlank() }?.let { findOrCreatePublisher(it) }
            val bookId = db.bookDao().insert(
                BookEntity(
                    title = title.ifBlank { draft.title }.ifBlank { "Без названия" },
                    publisherId = publisherId,
                    year = year,
                    isbn = isbn,
                    languageCode = languageCode,
                    pageCount = pageCount,
                    location = location,
                    acquiredAt = System.currentTimeMillis(),
                    coverUri = coverPath ?: draft.coverUrl,
                    ageRating = ageRating ?: draft.ageRating,
                    restrictionFlags = restrictionFlags ?: draft.restrictionFlags,
                    restrictionNote = restrictionNote,
                ),
            )
            val authorIds = parsePeople(authorsText.ifBlank { draft.authors.joinToString(", ") })
                .map { findOrCreateAuthor(it) }
            val translatorIds = parsePeople(translatorsText.ifBlank { draft.translators.joinToString(", ") })
                .map { findOrCreateAuthor(it) }
            val workTitles = extraWorks.map { it.trim() }.filter { it.isNotBlank() }.ifEmpty {
                listOf(title.ifBlank { draft.title }.ifBlank { "Без названия" })
            }
            val genreId = genreName?.takeIf { it.isNotBlank() }?.let { findOrCreateGenre(it) }
            val workIds = workTitles.mapIndexed { index, workTitle ->
                val workId = db.workDao().insert(
                    WorkEntity(
                        title = workTitle,
                        languageCode = languageCode,
                        isTranslation = translatorIds.isNotEmpty(),
                        annotation = if (index == 0) draft.annotation else null,
                        pageCount = if (workTitles.size == 1) pageCount else null,
                    ),
                )
                db.workDao().insertAuthors(
                    authorIds.map { WorkAuthorEntity(workId, it, AuthorRole.AUTHOR) } +
                        translatorIds.map { WorkAuthorEntity(workId, it, AuthorRole.TRANSLATOR) },
                )
                if (genreId != null) {
                    db.workDao().insertGenres(listOf(app.homelibrary.data.db.WorkGenreEntity(workId, genreId)))
                }
                db.readingDao().insert(
                    ReadingRecordEntity(workId = workId, status = ReadingStatus.NOT_STARTED),
                )
                workId
            }
            val multiVolume = workIds.size == 1 && extraWorks.isEmpty() && title.contains("том", ignoreCase = true)
            db.bookDao().insertBookWorks(
                workIds.mapIndexed { index, workId ->
                    BookWorkEntity(
                        bookId = bookId,
                        workId = workId,
                        position = index,
                        volumeNumber = if (multiVolume) 1 else null,
                    )
                },
            )
            val series = seriesName?.ifBlank { null } ?: draft.seriesName
            if (!series.isNullOrBlank()) {
                val seriesId = db.seriesDao().findByName(series)?.id
                    ?: db.seriesDao().insert(SeriesEntity(name = series))
                db.seriesDao().insertEntry(
                    SeriesEntryEntity(seriesId = seriesId, bookId = bookId, workId = workIds.firstOrNull()),
                )
            }
            bookId
        }
    }

    suspend fun saveDraftToWishlist(
        draft: BookDraft,
        title: String,
        authorsText: String,
        publisherName: String,
        priority: Int,
        note: String?,
    ): Long {
        val isbn = IsbnNormalizer.normalizeToIsbn13(draft.isbn)
        val coverKey = isbn ?: draft.title.ifBlank { "wish" }.hashCode().toUInt().toString()
        val coverPath = isbnLookup.saveCoverLocally(coverKey, draft.coverUrl)
        return db.withTransaction {
            val publisherId = publisherName.takeIf { it.isNotBlank() }?.let { findOrCreatePublisher(it) }
            val itemId = db.wishlistDao().insert(
                WishlistItemEntity(
                    title = title.ifBlank { draft.title }.ifBlank { "Без названия" },
                    isbn = isbn,
                    publisherId = publisherId,
                    priority = priority,
                    note = note,
                    addedAt = System.currentTimeMillis(),
                    coverUri = coverPath ?: draft.coverUrl,
                    ageRating = draft.ageRating,
                ),
            )
            val authorIds = parsePeople(authorsText.ifBlank { draft.authors.joinToString(", ") })
                .map { findOrCreateAuthor(it) }
            db.wishlistDao().insertAuthors(authorIds.map { WishlistAuthorEntity(itemId, it) })
            itemId
        }.also { id ->
            runCatching { refreshWishlistPrices(id) }
        }
    }

    suspend fun purchaseWishlistItem(item: WishlistItemEntity, authors: List<AuthorEntity>): Long {
        db.wishlistDao().update(item.copy(isPurchased = true, updatedAt = System.currentTimeMillis()))
        val authorText = authors.joinToString(", ") { author ->
            listOf(author.firstName, author.middleName, author.lastName)
                .filter { !it.isNullOrBlank() }
                .joinToString(" ")
        }
        return saveDraftToShelf(
            draft = BookDraft(
                isbn = item.isbn.orEmpty(),
                title = item.title,
                authors = authors.map { "${it.firstName} ${it.lastName}".trim() },
                coverUrl = item.coverUri,
                source = "wishlist",
            ),
            title = item.title,
            authorsText = authorText,
            translatorsText = "",
            publisherName = "",
            year = null,
            pageCount = null,
            languageCode = null,
            seriesName = null,
            location = null,
            extraWorks = emptyList(),
            genreName = null,
        )
    }

    suspend fun setWorkReading(workId: Long, status: String) {
        upsertReading(workId = workId, bookId = null, status = status, existing = db.readingDao().latestForWork(workId))
    }

    suspend fun setBookReading(bookId: Long, status: String) {
        upsertReading(workId = null, bookId = bookId, status = status, existing = db.readingDao().latestForBook(bookId))
    }

    suspend fun addWorkToBook(bookId: Long, title: String, authorsText: String) {
        db.withTransaction {
            val workId = db.workDao().insert(WorkEntity(title = title.trim()))
            val authorIds = parsePeople(authorsText).map { findOrCreateAuthor(it) }
            db.workDao().insertAuthors(authorIds.map { WorkAuthorEntity(workId, it, AuthorRole.AUTHOR) })
            val existing = db.bookDao().worksForBook(bookId)
            db.bookDao().insertBookWorks(
                listOf(BookWorkEntity(bookId = bookId, workId = workId, position = existing.size)),
            )
            db.readingDao().insert(ReadingRecordEntity(workId = workId, status = ReadingStatus.NOT_STARTED))
        }
    }

    suspend fun addPerson(name: String, contact: String?, note: String?, profileOpen: Boolean = false): Long {
        return db.peopleDao().insert(
            PersonEntity(
                name = name.trim(),
                contact = contact,
                note = note,
                isOwner = false,
                profileOpen = profileOpen,
            ),
        )
    }

    suspend fun ensureOwner(): PersonEntity {
        db.peopleDao().getOwner()?.let { return it }
        val id = db.peopleDao().insert(
            PersonEntity(name = "Я", bio = "Владелец домашней библиотеки", isOwner = true),
        )
        return db.peopleDao().getById(id) ?: PersonEntity(id = id, name = "Я", isOwner = true)
    }

    suspend fun updatePerson(person: PersonEntity) {
        db.peopleDao().update(person.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun lendBook(bookId: Long, personId: Long, dueAt: Long?, note: String?) {
        val open = db.loanDao().openForBook(bookId)
        require(open == null) { "Книга уже отдана" }
        db.loanDao().insert(
            LoanEntity(
                bookId = bookId,
                personId = personId,
                lentAt = System.currentTimeMillis(),
                dueAt = dueAt,
                note = note,
            ),
        )
    }

    suspend fun returnBook(bookId: Long) {
        val open = db.loanDao().openForBook(bookId) ?: return
        db.loanDao().update(open.copy(returnedAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis()))
    }

    private suspend fun upsertReading(
        workId: Long?,
        bookId: Long?,
        status: String,
        existing: ReadingRecordEntity?,
    ) {
        val now = System.currentTimeMillis()
        if (existing == null) {
            db.readingDao().insert(
                ReadingRecordEntity(
                    workId = workId,
                    bookId = bookId,
                    status = status,
                    startedAt = if (status != ReadingStatus.NOT_STARTED) now else null,
                    finishedAt = if (status == ReadingStatus.READ) now else null,
                ),
            )
        } else {
            db.readingDao().update(
                existing.copy(
                    status = status,
                    startedAt = existing.startedAt ?: if (status != ReadingStatus.NOT_STARTED) now else null,
                    finishedAt = if (status == ReadingStatus.READ) now else existing.finishedAt,
                    updatedAt = now,
                ),
            )
        }
    }

    private suspend fun findOrCreatePublisher(name: String): Long {
        val trimmed = name.trim()
        db.catalogDao().findPublisherByName(trimmed)?.id?.let { return it }
        val known = app.homelibrary.data.isbn.PublisherSites.match(trimmed)?.let { it.websiteUrl to it.searchUrlTemplate }
            ?: knownPublisher(trimmed)
        return db.catalogDao().insertPublisher(
            PublisherEntity(
                name = trimmed,
                websiteUrl = known?.first,
                searchUrlTemplate = known?.second,
            ),
        )
    }

    private fun knownPublisher(name: String): Pair<String, String>? {
        val key = name.lowercase()
        return when {
            "аст" == key || key.contains("ast") -> "https://ast.ru" to "https://ast.ru/search/?q={query}"
            key.contains("эксмо") || key.contains("eksmo") -> "https://eksmo.ru" to "https://eksmo.ru/search/?q={query}"
            key.contains("миф") || key.contains("mann") ->
                "https://www.mann-ivanov-ferber.ru" to "https://www.mann-ivanov-ferber.ru/search/?q={query}"
            key.contains("азбука") -> "https://azbooka.ru" to "https://azbooka.ru/search/?q={query}"
            key.contains("росмэн") || key.contains("rosman") -> "https://rosman.ru" to "https://rosman.ru/search/?q={query}"
            else -> null
        }
    }

    private suspend fun findOrCreateGenre(name: String): Long {
        val trimmed = name.trim()
        return db.catalogDao().findGenreByName(trimmed)?.id
            ?: db.catalogDao().insertGenre(GenreEntity(name = trimmed))
    }

    private suspend fun findOrCreateAuthor(parsed: ParsedPerson): Long {
        db.authorDao().findByName(parsed.lastName, parsed.firstName)?.let { return it.id }
        return db.authorDao().insert(
            AuthorEntity(
                lastName = parsed.lastName,
                firstName = parsed.firstName,
                middleName = parsed.middleName,
            ),
        )
    }

    private fun parsePeople(text: String): List<ParsedPerson> {
        return text.split(",", ";")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .map { parsePerson(it) }
    }

    private fun parsePerson(full: String): ParsedPerson {
        val parts = full.split(Regex("\\s+")).filter { it.isNotBlank() }
        return when (parts.size) {
            0 -> ParsedPerson(full, "", null)
            1 -> ParsedPerson(parts[0], "", null)
            2 -> ParsedPerson(parts[1], parts[0], null)
            else -> ParsedPerson(parts.last(), parts.first(), parts.drop(1).dropLast(1).joinToString(" "))
        }
    }
}

private data class ParsedPerson(
    val lastName: String,
    val firstName: String,
    val middleName: String?,
)
