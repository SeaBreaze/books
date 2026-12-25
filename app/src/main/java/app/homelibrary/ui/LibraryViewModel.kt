package app.homelibrary.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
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
import app.homelibrary.data.db.SeriesEntity
import app.homelibrary.data.db.SeriesEntryEntity
import app.homelibrary.data.db.WishlistAuthorEntity
import app.homelibrary.data.db.WishlistItemEntity
import app.homelibrary.data.db.WorkAuthorEntity
import app.homelibrary.data.db.WorkEntity
import app.homelibrary.data.db.WorkGenreEntity
import app.homelibrary.data.isbn.BookDraft
import app.homelibrary.data.repo.LibraryRepository
import app.homelibrary.data.sync.SyncEngine
import app.homelibrary.data.sync.SyncStatus
import app.homelibrary.domain.ReadingRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ShelfItem(
    val book: BookEntity,
    val authors: String,
    val authorIds: List<Long>,
    val series: String?,
    val seriesId: Long?,
    val lentTo: String?,
    val readingLabel: String,
    val readingStatus: String,
    val genres: List<String>,
    val countryCodes: List<String>,
    val languageCode: String?,
    val publisher: String?,
    val ageRating: String?,
)

data class ShelfFilter(
    val reading: String? = null,
    val authorIds: Set<Long> = emptySet(),
    val genres: Set<String> = emptySet(),
    val countryCodes: Set<String> = emptySet(),
    val languageCodes: Set<String> = emptySet(),
    val seriesIds: Set<Long> = emptySet(),
    val publishers: Set<String> = emptySet(),
    val lentOnly: Boolean? = null,
    val formats: Set<String> = emptySet(),
    val ageRatings: Set<String> = emptySet(),
)

data class AuthorRef(
    val id: Long,
    val name: String,
)

data class RatingUi(
    val criterionId: Long,
    val name: String,
    val score: Int?,
)

data class ImpressionUi(
    val id: Long,
    val text: String,
    val previews: List<app.homelibrary.data.link.LinkPreview> = emptyList(),
)

data class WorkUi(
    val workId: Long,
    val title: String,
    val authors: List<AuthorRef>,
    val translators: String,
    val volumeNumber: Int?,
    val status: String,
    val statusLabel: String,
    val pageCount: Int?,
    val languageCode: String?,
    val annotation: String?,
    val genres: List<String>,
    val ratings: List<RatingUi>,
    val impressions: List<ImpressionUi>,
    val quotes: List<app.homelibrary.data.db.QuoteEntity>,
)

data class BookUi(
    val book: BookEntity,
    val publisher: String?,
    val publisherUrl: String?,
    val authors: List<AuthorRef>,
    val translators: String,
    val series: String?,
    val seriesId: Long?,
    val seriesBooks: List<BookEntity> = emptyList(),
    val works: List<WorkUi>,
    val anthology: Boolean,
    val multiVolume: Boolean,
    val readingLabel: String,
    val readingStatus: String,
    val holder: PersonEntity?,
    val history: List<Pair<LoanEntity, PersonEntity?>>,
)

data class SeriesUi(
    val series: SeriesEntity,
    val books: List<BookEntity>,
)

data class AuthorUi(
    val author: AuthorEntity,
    val books: List<BookEntity>,
    val loadingBio: Boolean = false,
)

data class WishlistUi(
    val item: WishlistItemEntity,
    val authors: String,
    val publisher: String?,
    val minPrice: Int?,
    val quotes: List<app.homelibrary.data.db.PriceQuoteEntity> = emptyList(),
)

data class AppPrefs(
    val showAgeOnShelf: Boolean = true,
    val hideAdultBooks: Boolean = false,
    val autoRefreshPrices: Boolean = true,
    val defaultGrid: Boolean = true,
)

data class LentUi(
    val loan: LoanEntity,
    val book: BookEntity,
    val person: PersonEntity,
)

data class PersonUi(
    val person: PersonEntity,
    val current: List<BookEntity>,
    val history: List<Pair<LoanEntity, BookEntity?>>,
)

class LibraryViewModel(
    private val repository: LibraryRepository,
    private val syncEngine: SyncEngine,
) : ViewModel() {
    val syncStatus: StateFlow<SyncStatus> = syncEngine.status
    val query = MutableStateFlow("")
    val peopleQuery = MutableStateFlow("")
    val filter = MutableStateFlow(ShelfFilter())
    val gridMode = MutableStateFlow(true)
    val draft = MutableStateFlow<BookDraft?>(null)
    val lookupMessage = MutableStateFlow<String?>(null)
    val lookupInProgress = MutableStateFlow(false)
    val selectedBook = MutableStateFlow<BookUi?>(null)
    val selectedPerson = MutableStateFlow<PersonUi?>(null)
    val selectedAuthor = MutableStateFlow<AuthorUi?>(null)
    val selectedSeries = MutableStateFlow<SeriesUi?>(null)
    val selectedWish = MutableStateFlow<WishlistUi?>(null)
    val priceBusy = MutableStateFlow(false)

    private val books = repository.observeBooks()
    private val authors = repository.observeAuthors()
    private val links = repository.observeBookWorks()
    private val openLoans = repository.observeOpenLoans()
    private val allLoans = repository.observeAllLoans()
    private val people = repository.observePeople()
    private val reading = repository.observeReading()
    private val series = repository.observeSeries()
    private val seriesEntries = repository.observeSeriesEntries()
    private val publishers = repository.observePublishers()
    private val wishlist = repository.observeWishlist()
    private val wishlistAuthors = repository.observeWishlistAuthors()
    private val works = repository.observeWorks()
    private val workAuthors = repository.observeWorkAuthors()
    private val workGenres = repository.observeWorkGenres()
    private val genres = repository.observeGenres()
    private val countries = repository.observeCountries()
    private val languages = repository.observeLanguages()

    val criteria = repository.observeCriteria().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val authorCatalog = authors.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val genreCatalog = genres.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val countryCatalog = countries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val languageCatalog = languages.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val seriesCatalog = series.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val publisherCatalog = publishers.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val shops = repository.observeShops().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val prefs = repository.observeSettings().combine(MutableStateFlow(Unit)) { settings, _ ->
        val map = settings.associate { it.key to it.value }
        AppPrefs(
            showAgeOnShelf = map["showAgeOnShelf"] != "0",
            hideAdultBooks = map["hideAdultBooks"] == "1",
            autoRefreshPrices = map["autoRefreshPrices"] != "0",
            defaultGrid = map["defaultGrid"] != "0",
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppPrefs())

    val shelf: StateFlow<List<ShelfItem>> = combine(
        combine(books, authors, links, openLoans, people) { b, a, l, loans, p ->
            ShelfBits(b, a, l, loans, p)
        },
        combine(reading, series, seriesEntries, query, filter) { r, s, e, q, f ->
            ShelfBits2(r, s, e, q, f)
        },
        combine(works, workAuthors, workGenres, genres, publishers) { w, wa, wg, g, p ->
            ShelfBits3(w, wa, wg, g, p)
        },
        prefs,
    ) { first, second, third, appPrefs ->
        buildShelf(first, second, third, appPrefs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val wishlistItems: StateFlow<List<WishlistUi>> = combine(
        combine(wishlist, wishlistAuthors, authors, publishers, repository.observePriceQuotes()) { items, linksWish, authorList, pubs, quotes ->
            WishlistBits(items, linksWish, authorList, pubs, quotes)
        },
        MutableStateFlow(Unit),
    ) { bits, _ ->
        val authorById = bits.authors.associateBy { it.id }
        val pubById = bits.publishers.associateBy { it.id }
        bits.items.map { item ->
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
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val lentItems: StateFlow<List<LentUi>> = combine(openLoans, books, people) { loans, bookList, personList ->
        val bookById = bookList.associateBy { it.id }
        val personById = personList.associateBy { it.id }
        loans.mapNotNull { loan ->
            val book = bookById[loan.bookId] ?: return@mapNotNull null
            val person = personById[loan.personId] ?: return@mapNotNull null
            LentUi(loan, book, person)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val peopleItems: StateFlow<List<PersonUi>> = combine(people, allLoans, books) { personList, loans, bookList ->
        val bookById = bookList.associateBy { it.id }
        personList.filter { !it.isOwner }.map { person ->
            val personLoans = loans.filter { it.personId == person.id }
            PersonUi(
                person = person,
                current = personLoans.filter { it.returnedAt == null }.mapNotNull { bookById[it.bookId] },
                history = personLoans.map { it to bookById[it.bookId] },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val peopleList: StateFlow<List<PersonEntity>> = people
        .map { list -> list.filter { !it.isOwner } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val owner: StateFlow<PersonEntity?> = repository.observeOwner()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val booksAtHome: StateFlow<List<BookEntity>> = combine(books, openLoans) { bookList, loans ->
        val lentIds = loans.map { it.bookId }.toSet()
        bookList.filter { it.id !in lentIds }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            repository.setting("defaultGrid")?.let { gridMode.value = it != "0" }
            repository.ensureOwner()
            repository.ensurePublisherCatalog()
        }
    }

    fun setQuery(value: String) {
        query.value = value
    }

    fun setFilter(value: ShelfFilter) {
        filter.value = value
    }

    fun toggleGridMode() {
        gridMode.value = !gridMode.value
    }

    fun lookupIsbn(raw: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            lookupInProgress.value = true
            lookupMessage.value = "Ищем книгу…"
            val result = repository.lookupIsbn(raw)
            lookupInProgress.value = false
            result.onSuccess { found ->
                draft.value = found
                lookupMessage.value = when {
                    found.existingBookId != null -> "Эта книга уже есть на полке"
                    found.existingWishlistId != null -> "Эта книга уже есть в списке желаний"
                    found.title.isBlank() -> "Данные приняты. Заполните карточку вручную"
                    else -> "Проверьте карточку перед сохранением"
                }
                onDone(true)
            }.onFailure {
                lookupMessage.value = it.message ?: "Не удалось найти книгу"
                onDone(false)
            }
        }
    }

    fun saveDraft(
        toWishlist: Boolean,
        title: String,
        authorsText: String,
        translatorsText: String,
        publisher: String,
        year: String,
        pages: String,
        language: String,
        seriesName: String,
        location: String,
        extraWorks: String,
        genre: String,
        ageRating: String,
        restrictionFlags: Set<String>,
        restrictionNote: String,
        onSaved: (Long?) -> Unit,
    ) {
        val current = draft.value ?: return
        viewModelScope.launch {
            val extra = extraWorks.lines().map { it.trim() }.filter { it.isNotBlank() }
            val id = if (toWishlist) {
                repository.saveDraftToWishlist(
                    draft = current,
                    title = title,
                    authorsText = authorsText,
                    publisherName = publisher,
                    priority = 1,
                    note = null,
                )
            } else {
                repository.saveDraftToShelf(
                    draft = current,
                    title = title,
                    authorsText = authorsText,
                    translatorsText = translatorsText,
                    publisherName = publisher,
                    year = year.toIntOrNull(),
                    pageCount = pages.toIntOrNull(),
                    languageCode = language.ifBlank { current.languageCode },
                    seriesName = seriesName,
                    location = location.ifBlank { null },
                    extraWorks = extra,
                    genreName = genre.ifBlank { null },
                    ageRating = ageRating.ifBlank { current.ageRating },
                    restrictionFlags = app.homelibrary.data.db.RestrictionFlag.join(restrictionFlags),
                    restrictionNote = restrictionNote.ifBlank { null },
                )
            }
            draft.value = null
            onSaved(id)
        }
    }

    fun openBook(bookId: Long) {
        viewModelScope.launch {
            selectedBook.value = loadBook(bookId)
        }
    }

    fun openPerson(personId: Long) {
        viewModelScope.launch {
            selectedPerson.value = peopleItems.value.firstOrNull { it.person.id == personId }
                ?: peopleItems.value.find { it.person.id == personId }
            val person = repository.observePerson(personId)
            // refresh from current snapshot
            selectedPerson.value = peopleItems.value.firstOrNull { it.person.id == personId }
        }
    }

    fun refreshPerson(personId: Long) {
        selectedPerson.value = peopleItems.value.firstOrNull { it.person.id == personId }
    }

    fun setWorkStatus(bookId: Long, workId: Long, status: String) {
        viewModelScope.launch {
            repository.setWorkReading(workId, status)
            selectedBook.value = loadBook(bookId)
        }
    }

    fun setVolumeStatus(bookId: Long, status: String) {
        viewModelScope.launch {
            repository.setBookReading(bookId, status)
            selectedBook.value = loadBook(bookId)
        }
    }

    fun addWork(bookId: Long, title: String, authorsText: String) {
        viewModelScope.launch {
            repository.addWorkToBook(bookId, title, authorsText)
            selectedBook.value = loadBook(bookId)
        }
    }

    fun addPerson(name: String, contact: String, note: String, profileOpen: Boolean, onSaved: (Long) -> Unit) {
        viewModelScope.launch {
            onSaved(repository.addPerson(name, contact.ifBlank { null }, note.ifBlank { null }, profileOpen))
        }
    }

    fun updateOwner(name: String, contact: String, bio: String, profileOpen: Boolean) {
        viewModelScope.launch {
            val current = repository.ensureOwner()
            repository.updatePerson(
                current.copy(
                    name = name.trim().ifBlank { current.name },
                    contact = contact.ifBlank { null },
                    bio = bio.ifBlank { null },
                    profileOpen = profileOpen,
                ),
            )
        }
    }

    fun setPeopleQuery(value: String) {
        peopleQuery.value = value
    }

    fun updatePersonProfile(person: PersonEntity, name: String, contact: String, bio: String, profileOpen: Boolean) {
        viewModelScope.launch {
            repository.updatePerson(
                person.copy(
                    name = name.trim().ifBlank { person.name },
                    contact = contact.ifBlank { null },
                    bio = bio.ifBlank { null },
                    profileOpen = profileOpen,
                ),
            )
        }
    }

    fun renameCriterion(item: app.homelibrary.data.db.RatingCriterionEntity, name: String) {
        viewModelScope.launch { repository.renameCriterion(item, name) }
    }

    fun updateShop(shop: app.homelibrary.data.db.ShopEntity, name: String, template: String) {
        viewModelScope.launch { repository.updateShop(shop, name, template) }
    }

    fun openShelfForSeries(seriesId: Long) {
        filter.value = ShelfFilter(seriesIds = setOf(seriesId))
    }

    fun lend(bookId: Long, personId: Long, note: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.lendBook(bookId, personId, null, note.ifBlank { null })
            selectedBook.value = loadBook(bookId)
            onDone()
        }
    }

    fun giveBack(bookId: Long) {
        viewModelScope.launch {
            repository.returnBook(bookId)
            selectedBook.value = loadBook(bookId)
        }
    }

    fun openAuthor(authorId: Long) {
        viewModelScope.launch {
            selectedAuthor.value = AuthorUi(
                author = repository.getAuthor(authorId) ?: return@launch,
                books = booksForAuthor(authorId),
                loadingBio = true,
            )
            val enriched = repository.enrichAuthor(authorId) ?: return@launch
            selectedAuthor.value = AuthorUi(
                author = enriched,
                books = booksForAuthor(authorId),
                loadingBio = false,
            )
        }
    }

    fun openSeries(seriesId: Long) {
        viewModelScope.launch {
            val seriesEntity = repository.getSeries(seriesId) ?: return@launch
            val entries = repository.seriesEntries(seriesId)
            val bookIds = entries.mapNotNull { it.bookId }.distinct()
            val seriesBooks = bookIds.mapNotNull { repository.getBook(it) }
            selectedSeries.value = SeriesUi(seriesEntity, seriesBooks)
        }
    }

    fun setRating(bookId: Long, workId: Long, criterionId: Long, score: Int) {
        viewModelScope.launch {
            repository.setRating(workId, criterionId, score)
            selectedBook.value = loadBook(bookId)
        }
    }

    fun addImpression(bookId: Long, workId: Long, text: String) {
        viewModelScope.launch {
            repository.addImpression(workId, text)
            selectedBook.value = loadBook(bookId)
        }
    }

    fun updateImpression(bookId: Long, id: Long, text: String) {
        viewModelScope.launch {
            repository.updateImpression(id, text)
            selectedBook.value = loadBook(bookId)
        }
    }

    fun deleteImpression(bookId: Long, id: Long) {
        viewModelScope.launch {
            repository.deleteImpression(id)
            selectedBook.value = loadBook(bookId)
        }
    }

    fun addQuote(bookId: Long, workId: Long, text: String, page: String) {
        viewModelScope.launch {
            repository.addQuote(workId, text, page.toIntOrNull())
            selectedBook.value = loadBook(bookId)
        }
    }

    fun updateQuote(bookId: Long, id: Long, text: String, page: String) {
        viewModelScope.launch {
            repository.updateQuote(id, text, page.toIntOrNull())
            selectedBook.value = loadBook(bookId)
        }
    }

    fun deleteQuote(bookId: Long, id: Long) {
        viewModelScope.launch {
            repository.deleteQuote(id)
            selectedBook.value = loadBook(bookId)
        }
    }

    fun updateBookLegal(bookId: Long, ageRating: String?, flags: Set<String>, note: String) {
        viewModelScope.launch {
            repository.updateBookLegal(bookId, ageRating, flags, note)
            selectedBook.value = loadBook(bookId)
        }
    }

    fun openWish(itemId: Long) {
        viewModelScope.launch {
            val current = wishlistItems.value.firstOrNull { it.item.id == itemId }
            selectedWish.value = current
            if (prefs.value.autoRefreshPrices && current?.quotes.isNullOrEmpty()) {
                refreshWishPrices(itemId)
            }
        }
    }

    fun refreshWishPrices(itemId: Long) {
        viewModelScope.launch {
            priceBusy.value = true
            repository.refreshWishlistPrices(itemId)
            priceBusy.value = false
            selectedWish.value = wishlistItems.value.firstOrNull { it.item.id == itemId }
        }
    }

    fun addShop(name: String, template: String) {
        viewModelScope.launch { repository.addShop(name, template) }
    }

    fun setShopEnabled(shop: app.homelibrary.data.db.ShopEntity, enabled: Boolean) {
        viewModelScope.launch { repository.setShopEnabled(shop, enabled) }
    }

    fun deleteShop(id: Long) {
        viewModelScope.launch { repository.deleteShop(id) }
    }

    fun updatePublisherSite(id: Long, website: String, search: String) {
        viewModelScope.launch { repository.updatePublisherSite(id, website, search) }
    }

    fun setServerUrl(url: String) {
        viewModelScope.launch { syncEngine.setServerUrl(url) }
    }

    fun syncNow() {
        viewModelScope.launch { syncEngine.syncNow() }
    }

    fun logout() {
        viewModelScope.launch {
            syncEngine.setAccessToken("", "")
            syncEngine.setGuestMode(false)
        }
    }

    suspend fun pullFromServer() {
        syncEngine.syncNow()
    }

    fun deleteAccountKeepLocal(
        session: app.homelibrary.data.auth.AuthSession,
        onDone: () -> Unit,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val result = runCatching {
                app.homelibrary.data.auth.AuthApi().deleteAccount(session.serverUrl, session.token)
                syncEngine.setAccessToken("", "")
                syncEngine.setGuestMode(true)
            }
            result.onSuccess { onDone() }
                .onFailure { onError(it.message ?: "Не удалось удалить аккаунт") }
        }
    }

    fun wipeAllData(
        session: app.homelibrary.data.auth.AuthSession,
        password: String,
        onDone: () -> Unit,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val result = runCatching {
                if (session.mode == app.homelibrary.data.auth.AuthMode.ACCOUNT) {
                    if (password.isBlank()) error("Введите пароль")
                    app.homelibrary.data.auth.AuthApi().wipeAccount(session.serverUrl, session.token, password)
                }
                syncEngine.setAccessToken("", "")
                repository.wipeLocalData()
                syncEngine.resetAfterLocalWipe()
            }
            result.onSuccess { onDone() }
                .onFailure { onError(it.message ?: "Не удалось удалить данные") }
        }
    }

    fun setPref(key: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.setSetting(key, if (enabled) "1" else "0")
            if (key == "defaultGrid") gridMode.value = enabled
        }
    }

    fun addCriterion(name: String) {
        viewModelScope.launch { repository.addCriterion(name) }
    }

    fun deleteCriterion(id: Long) {
        viewModelScope.launch { repository.deleteCriterion(id) }
    }

    fun purchase(item: WishlistUi) {
        viewModelScope.launch {
            val names = item.authors.split(",").map { it.trim() }.filter { it.isNotBlank() }
            val authorEntities = names.map { name ->
                val parts = name.split(Regex("\\s+"))
                AuthorEntity(
                    lastName = parts.lastOrNull().orEmpty(),
                    firstName = parts.dropLast(1).joinToString(" "),
                )
            }
            repository.purchaseWishlistItem(item.item, authorEntities)
        }
    }

    private suspend fun loadBook(bookId: Long): BookUi? {
        val book = repository.getBook(bookId) ?: return null
        val bookLinks = repository.worksForBook(bookId)
        val allLinks = mutableListOf<BookWorkEntity>()
        bookLinks.forEach { link ->
            allLinks += repository.booksForWork(link.workId)
        }
        val records = mutableListOf<ReadingRecordEntity>()
        bookLinks.forEach { link ->
            repository.latestWorkReading(link.workId)?.let { records += it }
        }
        repository.latestBookReading(bookId)?.let { records += it }
        val criteria = repository.criteria()
        val works = bookLinks.mapNotNull { link ->
            val work = repository.getWork(link.workId) ?: return@mapNotNull null
            val relations = repository.authorsForWork(work.id)
            val authorRefs = relations.filter { it.role == AuthorRole.AUTHOR }
                .mapNotNull { repository.getAuthor(it.authorId) }
                .map { AuthorRef(it.id, displayName(it)) }
            val translatorNames = relations.filter { it.role == AuthorRole.TRANSLATOR }
                .mapNotNull { repository.getAuthor(it.authorId) }
                .joinToString(", ") { displayName(it) }
            val status = ReadingRules.workStatus(work.id, allLinks.ifEmpty { bookLinks }, records)
            val genreNames = repository.genresForWork(work.id).mapNotNull { repository.getGenre(it.genreId)?.name }
            val ratings = repository.ratingsForWork(work.id)
            val impressions = repository.impressionsForWork(work.id).map { impression ->
                ImpressionUi(
                    id = impression.id,
                    text = impression.text,
                    previews = repository.previewLinks(impression.text),
                )
            }
            WorkUi(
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
                ratings = criteria.map { criterion ->
                    RatingUi(
                        criterionId = criterion.id,
                        name = criterion.name,
                        score = ratings.firstOrNull { it.criterionId == criterion.id }?.score,
                    )
                },
                impressions = impressions,
                quotes = repository.quotesForWork(work.id),
            )
        }
        val seriesEntries = repository.seriesEntriesForBook(bookId, bookLinks.map { it.workId })
        val seriesId = seriesEntries.firstOrNull()?.seriesId
        val seriesLabel = seriesId?.let { repository.getSeries(it)?.name }
        val seriesBooks = seriesId?.let { id ->
            repository.seriesEntries(id).mapNotNull { it.bookId }.distinct().mapNotNull { repository.getBook(it) }
        }.orEmpty()
        val status = ReadingRules.bookStatus(bookId, bookLinks, allLinks.ifEmpty { bookLinks }, records)
        val anthology = bookLinks.size > 1
        val multiVolume = bookLinks.any { link ->
            allLinks.filter { it.workId == link.workId }.mapNotNull { it.volumeNumber }.distinct().size > 1
        } || bookLinks.any { it.volumeNumber != null }
        val publisherEntity = book.publisherId?.let { repository.getPublisher(it) }
        return BookUi(
            book = book,
            publisher = publisherEntity?.name,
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
            holder = null,
            history = emptyList(),
        )
    }

    private suspend fun booksForAuthor(authorId: Long): List<BookEntity> {
        val workIds = repository.observeWorkAuthors()
        // fallback: scan books
        val result = mutableListOf<BookEntity>()
        repository.observeBooks()
        val allBooks = mutableListOf<BookEntity>()
        // loaded below via getBook after scanning links is heavy; use current shelf snapshot if available
        shelf.value.filter { authorId in it.authorIds }.forEach { result += it.book }
        if (result.isNotEmpty()) return result
        return result
    }

    private suspend fun buildShelf(first: ShelfBits, second: ShelfBits2, third: ShelfBits3, prefs: AppPrefs): List<ShelfItem> {
        val authorById = first.authors.associateBy { it.id }
        val peopleById = first.people.associateBy { it.id }
        val seriesById = second.series.associateBy { it.id }
        val workById = third.works.associateBy { it.id }
        val genreById = third.genres.associateBy { it.id }
        val publisherById = third.publishers.associateBy { it.id }
        val q = second.query.trim().lowercase()
        val f = second.filter
        return first.books.mapNotNull { book ->
            val bookLinks = first.links.filter { it.bookId == book.id }
            val authorIds = mutableListOf<Long>()
            val names = mutableListOf<String>()
            val countryCodes = mutableListOf<String>()
            val genreNames = mutableListOf<String>()
            bookLinks.forEach { link ->
                third.workAuthors.filter { it.workId == link.workId && it.role == AuthorRole.AUTHOR }
                    .mapNotNull { authorById[it.authorId] }
                    .forEach { author ->
                        authorIds += author.id
                        names += displayName(author)
                        author.countryCode?.let { countryCodes += it }
                    }
                third.workGenres.filter { it.workId == link.workId }
                    .mapNotNull { genreById[it.genreId]?.name }
                    .forEach { genreNames += it }
            }
            val lent = first.loans.firstOrNull { it.bookId == book.id }?.let { peopleById[it.personId]?.name }
            val status = ReadingRules.bookStatus(book.id, bookLinks, first.links, second.records)
            val seriesEntry = second.entries.firstOrNull { it.bookId == book.id }
            val seriesLabel = seriesEntry?.let { entry ->
                val name = seriesById[entry.seriesId]?.name
                listOfNotNull(name, entry.sequenceNumber?.let { "том $it" }).joinToString(", ")
            }
            val publisher = book.publisherId?.let { publisherById[it]?.name }
            val language = book.languageCode ?: bookLinks.firstOrNull()?.let { workById[it.workId]?.languageCode }
            val haystack = listOf(
                book.title,
                book.isbn.orEmpty(),
                names.joinToString(" "),
                seriesLabel.orEmpty(),
                lent.orEmpty(),
            ).joinToString(" ").lowercase()
            if (q.isNotBlank() && !haystack.contains(q)) return@mapNotNull null
            if (f.reading == "read" && status != ReadingStatus.READ) return@mapNotNull null
            if (f.reading == "unread" && status == ReadingStatus.READ) return@mapNotNull null
            if (f.authorIds.isNotEmpty() && authorIds.none { it in f.authorIds }) return@mapNotNull null
            if (f.genres.isNotEmpty() && genreNames.none { it in f.genres }) return@mapNotNull null
            if (f.countryCodes.isNotEmpty() && countryCodes.none { it in f.countryCodes }) return@mapNotNull null
            if (f.languageCodes.isNotEmpty() && language !in f.languageCodes) return@mapNotNull null
            if (f.seriesIds.isNotEmpty() && seriesEntry?.seriesId !in f.seriesIds) return@mapNotNull null
            if (f.publishers.isNotEmpty() && publisher !in f.publishers) return@mapNotNull null
            if (f.lentOnly == true && lent == null) return@mapNotNull null
            if (f.lentOnly == false && lent != null) return@mapNotNull null
            if (f.formats.isNotEmpty() && book.format !in f.formats) return@mapNotNull null
            if (f.ageRatings.isNotEmpty() && book.ageRating !in f.ageRatings) return@mapNotNull null
            if (prefs.hideAdultBooks && book.ageRating == "18+") return@mapNotNull null
            ShelfItem(
                book = book,
                authors = names.distinct().joinToString(", "),
                authorIds = authorIds.distinct(),
                series = seriesLabel,
                seriesId = seriesEntry?.seriesId,
                lentTo = lent,
                readingLabel = ReadingRules.label(status),
                readingStatus = status,
                genres = genreNames.distinct(),
                countryCodes = countryCodes.distinct(),
                languageCode = language,
                publisher = publisher,
                ageRating = book.ageRating,
            )
        }
    }

    companion object {
        fun factory(repository: LibraryRepository, syncEngine: SyncEngine) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return LibraryViewModel(repository, syncEngine) as T
            }
        }
    }
}

private data class ShelfBits(
    val books: List<BookEntity>,
    val authors: List<AuthorEntity>,
    val links: List<BookWorkEntity>,
    val loans: List<LoanEntity>,
    val people: List<PersonEntity>,
)

private data class ShelfBits2(
    val records: List<ReadingRecordEntity>,
    val series: List<SeriesEntity>,
    val entries: List<SeriesEntryEntity>,
    val query: String,
    val filter: ShelfFilter,
)

private data class ShelfBits3(
    val works: List<WorkEntity>,
    val workAuthors: List<WorkAuthorEntity>,
    val workGenres: List<WorkGenreEntity>,
    val genres: List<GenreEntity>,
    val publishers: List<PublisherEntity>,
)

private data class WishlistBits(
    val items: List<WishlistItemEntity>,
    val links: List<WishlistAuthorEntity>,
    val authors: List<AuthorEntity>,
    val publishers: List<PublisherEntity>,
    val quotes: List<app.homelibrary.data.db.PriceQuoteEntity>,
)

fun displayName(author: AuthorEntity): String {
    return listOf(author.firstName, author.middleName, author.lastName)
        .filter { !it.isNullOrBlank() }
        .joinToString(" ")
        .ifBlank { author.lastName }
}

fun formatDate(millis: Long): String {
    val formatter = java.text.SimpleDateFormat("d MMMM yyyy", java.util.Locale("ru"))
    return formatter.format(java.util.Date(millis))
}
