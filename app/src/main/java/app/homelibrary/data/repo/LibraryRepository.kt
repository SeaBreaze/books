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
import app.homelibrary.data.db.WorkType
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
    /** Подписывает на список книг полки. */
    fun observeBooks(): Flow<List<BookEntity>> = db.bookDao().observeAll()
    /** Подписывает на места хранения книг. */
    fun observeLocations(): Flow<List<String>> = db.bookDao().observeLocations()
    /** Подписывает на список авторов. */
    fun observeAuthors(): Flow<List<AuthorEntity>> = db.authorDao().observeAll()
    /** Подписывает на связи книг и произведений. */
    fun observeBookWorks(): Flow<List<BookWorkEntity>> = db.bookDao().observeBookWorks()
    /** Подписывает на открытые выдачи. */
    fun observeOpenLoans(): Flow<List<LoanEntity>> = db.loanDao().observeOpen()
    /** Подписывает на все выдачи. */
    fun observeAllLoans(): Flow<List<LoanEntity>> = db.loanDao().observeAll()
    /** Подписывает на список людей. */
    fun observePeople(): Flow<List<PersonEntity>> = db.peopleDao().observeAll()
    /** Подписывает на профиль владельца. */
    fun observeOwner(): Flow<PersonEntity?> = db.peopleDao().observeOwner()
    /** Подписывает на записи чтения. */
    fun observeReading(): Flow<List<ReadingRecordEntity>> = db.readingDao().observeAll()
    /** Подписывает на открытый список желаний. */
    fun observeWishlist(): Flow<List<WishlistItemEntity>> = db.wishlistDao().observeOpen()
    /** Подписывает на авторов желаемых книг. */
    fun observeWishlistAuthors(): Flow<List<WishlistAuthorEntity>> = db.wishlistDao().observeAuthors()
    /** Подписывает на издательства. */
    fun observePublishers(): Flow<List<PublisherEntity>> = db.catalogDao().observePublishers()
    /** Подписывает на языки. */
    fun observeLanguages(): Flow<List<LanguageEntity>> = db.catalogDao().observeLanguages()
    /** Подписывает на страны. */
    fun observeCountries(): Flow<List<CountryEntity>> = db.catalogDao().observeCountries()
    /** Подписывает на жанры. */
    fun observeGenres(): Flow<List<GenreEntity>> = db.catalogDao().observeGenres()
    /** Подписывает на произведения. */
    fun observeWorks(): Flow<List<WorkEntity>> = db.workDao().observeAll()
    /** Подписывает на связи произведений и авторов. */
    fun observeWorkAuthors(): Flow<List<WorkAuthorEntity>> = db.workDao().observeAuthors()
    /** Подписывает на связи произведений и жанров. */
    fun observeWorkGenres(): Flow<List<WorkGenreEntity>> = db.workDao().observeGenres()
    /** Подписывает на параметры оценки. */
    fun observeCriteria(): Flow<List<RatingCriterionEntity>> = db.reviewDao().observeCriteria()
    /** Подписывает на серии. */
    fun observeSeries(): Flow<List<SeriesEntity>> = db.seriesDao().observeAll()
    /** Подписывает на вхождения в серии. */
    fun observeSeriesEntries(): Flow<List<SeriesEntryEntity>> = db.seriesDao().observeEntries()
    /** Подписывает на магазины. */
    fun observeShops(): Flow<List<ShopEntity>> = db.catalogDao().observeShops()
    /** Подписывает на настройки приложения. */
    fun observeSettings(): Flow<List<app.homelibrary.data.db.AppSettingEntity>> = db.catalogDao().observeSettings()
    /** Подписывает на найденные цены. */
    fun observePriceQuotes(): Flow<List<PriceQuoteEntity>> = db.wishlistDao().observeAllQuotes()
    /** Подписывает на цены одной желаемой книги. */
    fun observeQuotesForItem(itemId: Long): Flow<List<PriceQuoteEntity>> = db.wishlistDao().observeQuotes(itemId)
    /** Подписывает на одну книгу. */
    fun observeBook(id: Long) = db.bookDao().observeById(id)
    /** Подписывает на одного человека. */
    fun observePerson(id: Long) = db.peopleDao().observeById(id)
    /** Подписывает на выдачи одной книги. */
    fun observeLoansForBook(bookId: Long) = db.loanDao().observeForBook(bookId)
    /** Подписывает на выдачи одного человека. */
    fun observeLoansForPerson(personId: Long) = db.loanDao().observeForPerson(personId)

    /** Ищет книгу по ISBN или ссылке и кладёт результат в черновик. */
    suspend fun lookupIsbn(raw: String): Result<app.homelibrary.data.isbn.BookDraft> {
        ensurePublisherCatalog()
        return isbnLookup.lookup(raw)
    }

    /** Добавляет в базу известные сайты издательств. */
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
        mergeDuplicatePublishers()
    }

    /** Сводит издательства с разными названиями одного и того же издателя в одну запись. */
    private suspend fun mergeDuplicatePublishers() {
        val groups = db.catalogDao().allPublishers().groupBy { publisher ->
            app.homelibrary.data.isbn.PublisherSites.canonical(publisher.name)?.name ?: publisher.name
        }
        val now = System.currentTimeMillis()
        groups.forEach { (canonicalName, rows) ->
            if (rows.size < 2) return@forEach
            val keep = rows.firstOrNull { it.name == canonicalName } ?: rows.minBy { it.id }
            if (keep.name != canonicalName) {
                db.catalogDao().updatePublisher(keep.copy(name = canonicalName, updatedAt = now))
            }
            rows.filter { it.id != keep.id }.forEach { extra ->
                db.bookDao().reassignPublisher(extra.id, keep.id, now)
                db.wishlistDao().reassignPublisher(extra.id, keep.id, now)
                db.catalogDao().deletePublisher(extra.id)
            }
        }
    }

    /** Стирает локальную базу и сохранённые обложки, затем заполняет справочники. */
    suspend fun wipeLocalData() = withContext(Dispatchers.IO) {
        db.clearAllTables()
        LibraryDatabase.seed(db.openHelper.writableDatabase)
        File(context.filesDir, "covers").deleteRecursively()
    }

    /** Возвращает произведения книги. */
    suspend fun worksForBook(bookId: Long) = db.bookDao().worksForBook(bookId)
    /** Возвращает связи произведения с книгами. */
    suspend fun booksForWork(workId: Long) = db.bookDao().booksForWork(workId)
    /** Читает произведение по идентификатору. */
    suspend fun getWork(id: Long) = db.workDao().getById(id)
    /** Возвращает авторов произведения. */
    suspend fun authorsForWork(workId: Long) = db.workDao().authorsForWork(workId)
    /** Возвращает жанры произведения. */
    suspend fun genresForWork(workId: Long) = db.workDao().genresForWork(workId)
    /** Читает автора по идентификатору. */
    suspend fun getAuthor(id: Long) = db.authorDao().getById(id)
    /** Читает книгу по идентификатору. */
    suspend fun getBook(id: Long) = db.bookDao().getById(id)

    /** Возвращает книги выбранного издательства. */
    suspend fun booksOfPublisher(publisherId: Long) = db.bookDao().byPublisher(publisherId)
    /** Читает последнюю запись чтения произведения. */
    suspend fun latestWorkReading(workId: Long) = db.readingDao().latestForWork(workId)
    /** Читает последнюю запись чтения книги. */
    suspend fun latestBookReading(bookId: Long) = db.readingDao().latestForBook(bookId)
    /** Возвращает вхождения книги в серии. */
    suspend fun seriesEntriesForBook(bookId: Long, workIds: List<Long>) =
        db.seriesDao().entriesForBook(bookId, workIds.ifEmpty { listOf(-1L) })

    /** Читает серию по идентификатору. */
    suspend fun getSeries(id: Long) = db.seriesDao().getById(id)
    /** Возвращает книги серии. */
    suspend fun seriesEntries(seriesId: Long) = db.seriesDao().entriesForSeries(seriesId)
    /** Читает жанр по идентификатору. */
    suspend fun getGenre(id: Long) = db.catalogDao().getGenre(id)
    /** Читает издательство по идентификатору. */
    suspend fun getPublisher(id: Long) = db.catalogDao().getPublisher(id)
    /** Возвращает оценки произведения. */
    suspend fun ratingsForWork(workId: Long) = db.reviewDao().ratingsForWork(workId)
    /** Возвращает впечатления о произведении. */
    suspend fun impressionsForWork(workId: Long) = db.reviewDao().impressionsForWork(workId)
    /** Возвращает цитаты произведения. */
    suspend fun quotesForWork(workId: Long) = db.reviewDao().quotesForWork(workId)
    /** Возвращает параметры оценки. */
    suspend fun criteria() = db.reviewDao().criteria()

    /** Сохраняет оценку произведения по параметру. */
    suspend fun setRating(workId: Long, criterionId: Long, score: Int) {
        db.reviewDao().upsertRating(
            WorkRatingEntity(workId, criterionId, score.coerceIn(1, 5), updatedAt = System.currentTimeMillis()),
        )
    }

    /** Добавляет впечатление к произведению. */
    suspend fun addImpression(workId: Long, text: String) {
        db.reviewDao().insertImpression(
            ImpressionEntity(workId = workId, text = text.trim(), createdAt = System.currentTimeMillis()),
        )
    }

    /** Изменяет текст впечатления. */
    suspend fun updateImpression(id: Long, text: String) {
        val current = db.reviewDao().impressionById(id) ?: return
        db.reviewDao().updateImpression(current.copy(text = text.trim(), updatedAt = System.currentTimeMillis()))
    }

    /** Удаляет впечатление. */
    suspend fun deleteImpression(id: Long) {
        db.reviewDao().deleteImpression(id)
    }

    /** Добавляет цитату к произведению. */
    suspend fun addQuote(workId: Long, text: String, page: Int?) {
        db.reviewDao().insertQuote(QuoteEntity(workId = workId, text = text.trim(), page = page))
    }

    /** Изменяет цитату. */
    suspend fun updateQuote(id: Long, text: String, page: Int?) {
        val current = db.reviewDao().quoteById(id) ?: return
        db.reviewDao().updateQuote(current.copy(text = text.trim(), page = page, updatedAt = System.currentTimeMillis()))
    }

    /** Удаляет цитату. */
    suspend fun deleteQuote(id: Long) {
        db.reviewDao().deleteQuote(id)
    }

    /** Добавляет параметр оценки со звездой по умолчанию. */
    suspend fun addCriterion(name: String) {
        val position = db.reviewDao().criterionCount()
        db.reviewDao().insertCriterion(RatingCriterionEntity(name = name.trim(), position = position, icon = "star"))
    }

    /** Переименовывает параметр оценки. */
    suspend fun renameCriterion(item: RatingCriterionEntity, name: String) {
        db.reviewDao().updateCriterion(item.copy(name = name.trim(), updatedAt = System.currentTimeMillis()))
    }

    /** Сохраняет пиктограмму параметра оценки. */
    suspend fun updateCriterionIcon(item: RatingCriterionEntity, icon: String) {
        db.reviewDao().updateCriterion(item.copy(icon = icon.ifBlank { "star" }, updatedAt = System.currentTimeMillis()))
    }

    /** Скрывает параметр у книг, где оценка ещё не поставлена. */
    suspend fun setCriterionHideForNew(item: RatingCriterionEntity, hideForNew: Boolean) {
        db.reviewDao().updateCriterion(item.copy(hideForNew = hideForNew, updatedAt = System.currentTimeMillis()))
    }

    /** Скрывает параметр у всех книг. */
    suspend fun setCriterionHidden(item: RatingCriterionEntity, hidden: Boolean) {
        db.reviewDao().updateCriterion(item.copy(hidden = hidden, updatedAt = System.currentTimeMillis()))
    }

    /** Проверяет, есть ли у параметра уже поставленные оценки. */
    suspend fun criterionHasRatings(id: Long): Boolean = db.reviewDao().ratingCount(id) > 0

    /** Удаляет пользовательский параметр оценки вместе с его значениями. */
    suspend fun deleteCriterion(id: Long): Boolean {
        val item = db.reviewDao().criterion(id) ?: return false
        if (item.builtIn) return false
        db.reviewDao().deleteCriterion(id)
        return true
    }

    /** Собирает превью ссылок из текста. */
    suspend fun previewLinks(text: String): List<LinkPreview> {
        return linkPreview.extractUrls(text).mapNotNull { linkPreview.preview(it) }
    }

    /** Дополняет автора биографией и фото из внешних источников. */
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

    /** Сохраняет название на полке и место хранения. */
    suspend fun updateShelfFields(bookId: Long, title: String, location: String?) {
        val book = db.bookDao().getById(bookId) ?: return
        db.bookDao().update(
            book.copy(
                title = title.trim().ifBlank { book.title },
                location = location?.ifBlank { null },
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    /** Сохраняет возраст и ограничения книги. */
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

    /** Сохраняет сайт и шаблон поиска издательства. */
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

    /** Добавляет магазин. */
    suspend fun addShop(name: String, template: String) {
        val position = db.catalogDao().shopCount()
        db.catalogDao().insertShop(
            ShopEntity(name = name.trim(), searchUrlTemplate = template.trim(), position = position),
        )
    }

    /** Включает или выключает магазин. */
    suspend fun setShopEnabled(shop: ShopEntity, enabled: Boolean) {
        db.catalogDao().updateShop(shop.copy(enabled = enabled, updatedAt = System.currentTimeMillis()))
    }

    /** Сохраняет магазин. */
    suspend fun updateShop(shop: ShopEntity, name: String, template: String) {
        db.catalogDao().updateShop(
            shop.copy(name = name.trim(), searchUrlTemplate = template.trim(), updatedAt = System.currentTimeMillis()),
        )
    }

    /** Удаляет магазин. */
    suspend fun deleteShop(id: Long) {
        db.catalogDao().deleteShop(id)
    }

    /** Сохраняет настройку приложения. */
    suspend fun setSetting(key: String, value: String) {
        db.catalogDao().upsertSetting(
            app.homelibrary.data.db.AppSettingEntity(key, value, updatedAt = System.currentTimeMillis()),
        )
    }

    /** Читает настройку приложения. */
    suspend fun setting(key: String): String? = db.catalogDao().setting(key)

    /** Ищет цены желаемой книги и сохраняет их. */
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

    /** Скачивает фото автора и сохраняет файл на устройстве. */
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

    /** Сохраняет число страниц произведения. */
    suspend fun updateWorkPageCount(workId: Long, pageCount: Int?) {
        val work = db.workDao().getById(workId) ?: return
        db.workDao().update(work.copy(pageCount = pageCount, updatedAt = System.currentTimeMillis()))
    }

    /** Создаёт книгу, произведения и связи на полке из черновика. */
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
        extraWorks: List<app.homelibrary.domain.WorkInput>,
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
                    title = title.ifBlank { draft.title }.ifBlank { isbn?.let { "ISBN $it" } ?: "Без названия" },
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
                    catalogPending = draft.catalogPending,
                ),
            )
            val translatorIds = parsePeople(translatorsText.ifBlank { draft.translators.joinToString(", ") })
                .map { findOrCreateAuthor(it) }
            val workRows = extraWorks.filter { it.title.isNotBlank() }.ifEmpty {
                listOf(
                    app.homelibrary.domain.WorkInput(
                        title = title.ifBlank { draft.title }.ifBlank { "Без названия" },
                        authors = parsePeople(authorsText.ifBlank { draft.authors.joinToString(", ") }).map { person ->
                            listOf(person.firstName, person.middleName, person.lastName).filter { !it.isNullOrBlank() }.joinToString(" ")
                        },
                        workType = WorkType.detect(title.ifBlank { draft.title }, draft.genres) ?: WorkType.NOVEL,
                    ),
                )
            }
            val genreIds = (listOfNotNull(genreName?.takeIf { it.isNotBlank() }) + draft.genres)
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .map { findOrCreateGenre(it) }
            val workIds = workRows.mapIndexed { index, workRow ->
                val workTitle = workRow.title.trim()
                val workId = db.workDao().insert(
                    WorkEntity(
                        title = workTitle,
                        languageCode = languageCode,
                        workType = workRow.workType.ifBlank { WorkType.detect(workTitle, draft.genres) ?: WorkType.NOVEL },
                        isTranslation = translatorIds.isNotEmpty(),
                        annotation = if (index == 0) draft.annotation else null,
                        pageCount = if (workRows.size == 1) pageCount else null,
                    ),
                )
                val workAuthorIds = workRow.authors.map { it.trim() }.filter { it.isNotBlank() }.ifEmpty {
                    parsePeople(authorsText.ifBlank { draft.authors.joinToString(", ") }).map { person ->
                        listOf(person.firstName, person.middleName, person.lastName).filter { !it.isNullOrBlank() }.joinToString(" ")
                    }
                }.map { findOrCreateAuthor(parsePerson(it)) }
                db.workDao().insertAuthors(
                    workAuthorIds.map { WorkAuthorEntity(workId, it, AuthorRole.AUTHOR) } +
                        translatorIds.map { WorkAuthorEntity(workId, it, AuthorRole.TRANSLATOR) },
                )
                if (genreIds.isNotEmpty()) {
                    db.workDao().insertGenres(genreIds.map { genreId ->
                        app.homelibrary.data.db.WorkGenreEntity(workId, genreId)
                    })
                }
                db.readingDao().insert(
                    ReadingRecordEntity(workId = workId, status = ReadingStatus.NOT_STARTED),
                )
                workId
            }
            val multiVolume = workIds.size == 1 && title.contains("том", ignoreCase = true)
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

    /** Создаёт желаемую книгу из черновика. */
    suspend fun saveDraftToWishlist(
        draft: BookDraft,
        title: String,
        authorsText: String,
        publisherName: String,
        priority: Int,
        note: String?,
    ): Long {
        val isbn = IsbnNormalizer.normalizeToIsbn13(draft.isbn)
        if (isbn != null) {
            db.bookDao().findByIsbn(isbn)?.let { return it.id }
            db.wishlistDao().findOpenByIsbn(isbn)?.let { return it.id }
        }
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

    /** Отмечает желание купленным и ставит книгу на полку с теми же данными карточки. */
    suspend fun purchaseWishlistItem(item: WishlistItemEntity, authors: List<AuthorEntity>): Long {
        db.wishlistDao().update(item.copy(isPurchased = true, updatedAt = System.currentTimeMillis()))
        val authorText = authors.joinToString(", ") { author ->
            listOf(author.firstName, author.middleName, author.lastName)
                .filter { !it.isNullOrBlank() }
                .joinToString(" ")
        }
        val publisherName = item.publisherId?.let { db.catalogDao().getPublisher(it)?.name }.orEmpty()
        return saveDraftToShelf(
            draft = BookDraft(
                isbn = item.isbn.orEmpty(),
                title = item.title,
                authors = authors.map { "${it.firstName} ${it.lastName}".trim() },
                coverUrl = item.coverUri,
                ageRating = item.ageRating,
                source = "wishlist",
            ),
            title = item.title,
            authorsText = authorText,
            translatorsText = "",
            publisherName = publisherName,
            year = null,
            pageCount = null,
            languageCode = null,
            seriesName = null,
            location = null,
            extraWorks = emptyList(),
            genreName = null,
            ageRating = item.ageRating,
        )
    }

    /** Удаляет книгу и записи, которые относятся только к ней. */
    suspend fun deleteBook(bookId: Long) {
        val workIds = db.bookDao().worksForBook(bookId).map { it.workId }
        db.withTransaction {
            db.loanDao().deleteForBook(bookId)
            db.seriesDao().deleteForBook(bookId)
            db.readingDao().deleteForBook(bookId)
            db.bookDao().clearBookWorks(bookId)
            db.bookDao().delete(bookId)
            workIds.forEach { workId ->
                if (db.bookDao().booksForWork(workId).isEmpty()) {
                    db.reviewDao().deleteRatingsForWork(workId)
                    db.reviewDao().deleteImpressionsForWork(workId)
                    db.reviewDao().deleteQuotesForWork(workId)
                    db.readingDao().deleteForWork(workId)
                    db.workDao().clearAuthors(workId)
                    db.workDao().clearGenres(workId)
                    db.workDao().delete(workId)
                }
            }
        }
    }

    /** Догружает карточки книг, которые ждали сеть. */
    suspend fun fillPendingCatalog() {
        if (!isbnLookup.isOnline()) return
        db.bookDao().pendingCatalog().forEach { book ->
            val isbn = book.isbn ?: return@forEach
            val remote = isbnLookup.lookupRemote(isbn) ?: return@forEach
            applyCatalog(book, remote, overwrite = false)
        }
    }

    /** Обновляет карточку книги данными издательства и Читай-города. */
    suspend fun refreshBookCatalog(bookId: Long): Boolean {
        val book = db.bookDao().getById(bookId) ?: return false
        val isbn = book.isbn?.let { IsbnNormalizer.normalizeToIsbn13(it) ?: it } ?: return false
        if (!isbnLookup.isOnline()) return false
        val remote = isbnLookup.lookupRemote(isbn) ?: return false
        applyCatalog(book, remote, overwrite = true)
        return true
    }

    /** Сохраняет тип произведения. */
    suspend fun updateWorkType(workId: Long, workType: String) {
        val work = db.workDao().getById(workId) ?: return
        db.workDao().update(work.copy(workType = workType, updatedAt = System.currentTimeMillis()))
    }

    /** Сохраняет список произведений книги: название, авторов, тип и порядок. */
    suspend fun replaceBookWorks(bookId: Long, works: List<app.homelibrary.domain.WorkInput>) {
        val clean = works.filter { it.title.isNotBlank() }
        if (clean.isEmpty()) return
        val links = db.bookDao().worksForBook(bookId)
        db.withTransaction {
            val kept = mutableSetOf<Long>()
            clean.forEachIndexed { index, input ->
                val existingId = input.workId?.takeIf { id -> links.any { it.workId == id } }
                val workId = if (existingId == null) {
                    insertWorkForBook(bookId, input, index)
                } else {
                    val work = db.workDao().getById(existingId)
                    if (work != null) {
                        db.workDao().update(
                            work.copy(
                                title = input.title.trim(),
                                workType = input.workType,
                                updatedAt = System.currentTimeMillis(),
                            ),
                        )
                    }
                    val link = links.first { it.workId == existingId }
                    if (link.position != index) {
                        db.bookDao().insertBookWorks(listOf(link.copy(position = index, updatedAt = System.currentTimeMillis())))
                    }
                    replaceWorkAuthors(existingId, input.authors)
                    existingId
                }
                kept += workId
            }
            links.filter { it.workId !in kept }.forEach { link ->
                db.bookDao().deleteBookWork(bookId, link.workId)
                if (db.bookDao().booksForWork(link.workId).isEmpty()) {
                    db.workDao().delete(link.workId)
                }
            }
        }
    }

    /** Добавляет одно произведение в книгу на указанную позицию. */
    private suspend fun insertWorkForBook(bookId: Long, input: app.homelibrary.domain.WorkInput, position: Int): Long {
        val workId = db.workDao().insert(
            WorkEntity(
                title = input.title.trim(),
                workType = input.workType.ifBlank { WorkType.detect(input.title, emptyList()) ?: WorkType.NOVEL },
            ),
        )
        replaceWorkAuthors(workId, input.authors)
        db.bookDao().insertBookWorks(listOf(BookWorkEntity(bookId = bookId, workId = workId, position = position)))
        db.readingDao().insert(ReadingRecordEntity(workId = workId, status = ReadingStatus.NOT_STARTED))
        return workId
    }

    /** Сохраняет авторов произведения и оставляет переводчиков. */
    private suspend fun replaceWorkAuthors(workId: Long, authorNames: List<String>) {
        val translators = db.workDao().authorsForWork(workId).filter { it.role == AuthorRole.TRANSLATOR }
        db.workDao().clearAuthors(workId)
        val authorIds = authorNames.map { it.trim() }.filter { it.isNotBlank() }.distinct().map { findOrCreateAuthor(parsePerson(it)) }
        db.workDao().insertAuthors(
            authorIds.map { WorkAuthorEntity(workId, it, AuthorRole.AUTHOR) } + translators,
        )
    }

    /** Записывает в книгу поля карточки товара и снимает ожидание. */
    private suspend fun applyCatalog(book: BookEntity, draft: BookDraft, overwrite: Boolean) {
        val publisherId = draft.publisher?.takeIf { it.isNotBlank() }?.let { findOrCreatePublisher(it) } ?: book.publisherId
        val cover = book.coverUri ?: isbnLookup.saveCoverLocally(draft.isbn, draft.coverUrl) ?: draft.coverUrl
        val placeholder = book.title.isBlank() || book.title == "ISBN ${book.isbn}" || book.title == book.isbn
        val now = System.currentTimeMillis()
        db.withTransaction {
            db.bookDao().update(
                book.copy(
                    title = if (placeholder && draft.title.isNotBlank()) draft.title else book.title,
                    publisherId = publisherId,
                    year = draft.year ?: book.year,
                    languageCode = draft.languageCode ?: book.languageCode,
                    pageCount = draft.pageCount ?: book.pageCount,
                    coverUri = cover,
                    ageRating = draft.ageRating ?: book.ageRating,
                    restrictionFlags = draft.restrictionFlags ?: book.restrictionFlags,
                    catalogPending = false,
                    updatedAt = now,
                ),
            )
            val links = db.bookDao().worksForBook(book.id)
            val first = links.minByOrNull { it.position } ?: return@withTransaction
            val work = db.workDao().getById(first.workId) ?: return@withTransaction
            val workPlaceholder = work.title.isBlank() || work.title == "Без названия" || work.title == "ISBN ${book.isbn}"
            db.workDao().update(
                work.copy(
                    title = if (workPlaceholder && draft.title.isNotBlank()) draft.title else work.title,
                    languageCode = draft.languageCode ?: work.languageCode,
                    annotation = if (overwrite) draft.annotation ?: work.annotation else work.annotation ?: draft.annotation,
                    pageCount = work.pageCount ?: draft.pageCount,
                    isTranslation = work.isTranslation || draft.translators.isNotEmpty(),
                    updatedAt = now,
                ),
            )
            if (overwrite || db.workDao().genresForWork(work.id).isEmpty()) {
                draft.genres.map { it.trim() }.filter { it.isNotBlank() }.distinct().forEach { name ->
                    db.workDao().insertGenres(
                        listOf(app.homelibrary.data.db.WorkGenreEntity(work.id, findOrCreateGenre(name))),
                    )
                }
            }
            if (overwrite) {
                val saved = db.workDao().getById(work.id)
                val detected = saved?.let { app.homelibrary.data.db.WorkType.detect(it.title, draft.genres) }
                if (saved != null && saved.workType == app.homelibrary.data.db.WorkType.NOVEL && detected != null) {
                    db.workDao().update(saved.copy(workType = detected, updatedAt = now))
                }
            }
            if (db.workDao().authorsForWork(work.id).isEmpty()) {
                val authorIds = parsePeople(draft.authors.joinToString(", ")).map { findOrCreateAuthor(it) }
                val translatorIds = parsePeople(draft.translators.joinToString(", ")).map { findOrCreateAuthor(it) }
                db.workDao().insertAuthors(
                    authorIds.map { WorkAuthorEntity(work.id, it, AuthorRole.AUTHOR) } +
                        translatorIds.map { WorkAuthorEntity(work.id, it, AuthorRole.TRANSLATOR) },
                )
            }
            val series = draft.seriesName?.ifBlank { null }
            if (!series.isNullOrBlank() && db.seriesDao().entriesForBook(book.id, links.map { it.workId }).isEmpty()) {
                val seriesId = db.seriesDao().findByName(series)?.id
                    ?: db.seriesDao().insert(SeriesEntity(name = series))
                db.seriesDao().insertEntry(
                    SeriesEntryEntity(seriesId = seriesId, bookId = book.id, workId = work.id),
                )
            }
        }
    }

    /** Сохраняет статус чтения произведения. */
    suspend fun setWorkReading(workId: Long, status: String) {
        upsertReading(workId = workId, bookId = null, status = status, existing = db.readingDao().latestForWork(workId))
    }

    /** Сохраняет статус чтения книги. */
    suspend fun setBookReading(bookId: Long, status: String) {
        upsertReading(workId = null, bookId = bookId, status = status, existing = db.readingDao().latestForBook(bookId))
    }

    /** Сохраняет необязательные даты чтения произведения. */
    suspend fun setWorkReadingDates(workId: Long, startedAt: Long?, finishedAt: Long?) {
        saveReadingDates(db.readingDao().latestForWork(workId), workId, null, startedAt, finishedAt)
    }

    /** Сохраняет необязательные даты чтения книги. */
    suspend fun setBookReadingDates(bookId: Long, startedAt: Long?, finishedAt: Long?) {
        saveReadingDates(db.readingDao().latestForBook(bookId), null, bookId, startedAt, finishedAt)
    }

    /** Записывает даты чтения в существующую или новую запись. */
    private suspend fun saveReadingDates(
        existing: ReadingRecordEntity?,
        workId: Long?,
        bookId: Long?,
        startedAt: Long?,
        finishedAt: Long?,
    ) {
        val now = System.currentTimeMillis()
        if (existing == null) {
            db.readingDao().insert(
                ReadingRecordEntity(
                    workId = workId,
                    bookId = bookId,
                    status = ReadingStatus.READ,
                    startedAt = startedAt,
                    finishedAt = finishedAt,
                    updatedAt = now,
                ),
            )
        } else {
            db.readingDao().update(
                existing.copy(startedAt = startedAt, finishedAt = finishedAt, updatedAt = now),
            )
        }
    }

    /** Добавляет произведение в существующую книгу. */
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

    /** Добавляет человека в библиотеку. */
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

    /** Возвращает профиль владельца и создаёт его, если записи ещё нет. */
    suspend fun ensureOwner(): PersonEntity {
        db.peopleDao().getOwner()?.let { return it }
        val id = db.peopleDao().insert(
            PersonEntity(name = "Я", bio = "Владелец домашней библиотеки", isOwner = true),
        )
        return db.peopleDao().getById(id) ?: PersonEntity(id = id, name = "Я", isOwner = true)
    }

    /** Сохраняет карточку человека. */
    suspend fun updatePerson(person: PersonEntity) {
        db.peopleDao().update(person.copy(updatedAt = System.currentTimeMillis()))
    }

    /** Создаёт выдачу книги человеку. */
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

    /** Отмечает возврат книги. */
    suspend fun returnBook(bookId: Long) {
        val open = db.loanDao().openForBook(bookId) ?: return
        db.loanDao().update(open.copy(returnedAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis()))
    }

    /** Создаёт или обновляет запись чтения. */
    private suspend fun upsertReading(
        workId: Long?,
        bookId: Long?,
        status: String,
        existing: ReadingRecordEntity?,
    ) {
        val now = System.currentTimeMillis()
        val startedAt = app.homelibrary.domain.ReadingRules.startedAtAfterStatus(
            status = status,
            existingStartedAt = existing?.startedAt,
            today = app.homelibrary.domain.ReadingRules.todayReadingDate(),
        )
        if (existing == null) {
            db.readingDao().insert(
                ReadingRecordEntity(
                    workId = workId,
                    bookId = bookId,
                    status = status,
                    startedAt = startedAt,
                    finishedAt = null,
                ),
            )
        } else {
            db.readingDao().update(
                existing.copy(
                    status = status,
                    startedAt = startedAt,
                    finishedAt = if (status == ReadingStatus.READ) existing.finishedAt else null,
                    updatedAt = now,
                ),
            )
        }
    }

    /** Находит издательство по имени или создаёт новое. */
    private suspend fun findOrCreatePublisher(name: String): Long {
        val trimmed = name.trim()
        val storedName = app.homelibrary.data.isbn.PublisherSites.canonical(trimmed)?.name ?: trimmed
        db.catalogDao().findPublisherByName(storedName)?.id?.let { return it }
        db.catalogDao().allPublishers()
            .firstOrNull { app.homelibrary.data.isbn.PublisherSites.canonical(it.name)?.name == storedName }
            ?.id
            ?.let { return it }
        val site = app.homelibrary.data.isbn.PublisherSites.canonical(storedName)
        val known = site?.let { it.websiteUrl to it.searchUrlTemplate } ?: knownPublisher(trimmed)
        return db.catalogDao().insertPublisher(
            PublisherEntity(
                name = storedName,
                websiteUrl = known?.first,
                searchUrlTemplate = known?.second,
            ),
        )
    }

    /** Возвращает сайт известного издательства по названию. */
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

    /** Находит жанр по имени или создаёт новый. */
    private suspend fun findOrCreateGenre(name: String): Long {
        val trimmed = name.trim()
        return db.catalogDao().findGenreByName(trimmed)?.id
            ?: db.catalogDao().insertGenre(GenreEntity(name = trimmed))
    }

    /** Находит автора по имени или создаёт нового. */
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

    /** Разбирает строку имён на отдельных людей. */
    private fun parsePeople(text: String): List<ParsedPerson> {
        return text.split(",", ";")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .map { parsePerson(it) }
    }

    /** Разбирает одно имя на фамилию, имя и отчество. */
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
