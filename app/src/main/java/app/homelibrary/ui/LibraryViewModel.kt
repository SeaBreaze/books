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
    val scanAddsToWishlist = MutableStateFlow(false)
    val lookupMessage = MutableStateFlow<String?>(null)
    val lookupInProgress = MutableStateFlow(false)
    val selectedBook = MutableStateFlow<BookUi?>(null)
    val selectedPerson = MutableStateFlow<PersonUi?>(null)
    val selectedAuthor = MutableStateFlow<AuthorUi?>(null)
    val selectedSeries = MutableStateFlow<SeriesUi?>(null)
    val selectedPublisher = MutableStateFlow<PublisherUi?>(null)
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
    val locations = repository.observeLocations().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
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
        buildWishlist(bits)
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

    val shelfBookCount: StateFlow<Int> = books
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    init {
        viewModelScope.launch {
            repository.setting("defaultGrid")?.let { gridMode.value = it != "0" }
            repository.ensureOwner()
            repository.ensurePublisherCatalog()
        }
    }

    /** Сохраняет строку поиска по полке. */
    fun setQuery(value: String) {
        query.value = value
    }

    /** Сохраняет выбранные фильтры полки. */
    fun setFilter(value: ShelfFilter) {
        filter.value = value
    }

    /** Переключает полку между сеткой и списком. */
    fun toggleGridMode() {
        gridMode.value = !gridMode.value
    }

    /** Запоминает, с какой вкладки открыли добавление книги. */
    fun prepareScan(toWishlist: Boolean) {
        scanAddsToWishlist.value = toWishlist
        lookupMessage.value = null
    }

    /** Ищет книгу по ISBN или ссылке и кладёт результат в черновик. */
    fun lookupIsbn(raw: String, onDone: (BookDraft?) -> Unit) {
        viewModelScope.launch {
            lookupInProgress.value = true
            lookupMessage.value = "Ищем книгу…"
            try {
                val result = repository.lookupIsbn(raw)
                result.onSuccess { found ->
                    draft.value = found
                    lookupMessage.value = lookupMessageFor(found)
                    onDone(found)
                }.onFailure {
                    lookupMessage.value = it.message ?: "Не удалось найти книгу"
                    onDone(null)
                }
            } catch (error: Exception) {
                lookupMessage.value = error.message ?: "Не удалось найти книгу"
                onDone(null)
            } finally {
                lookupInProgress.value = false
            }
        }
    }

    /** Возвращает сообщение после успешного поиска книги. */
    private fun lookupMessageFor(found: BookDraft): String {
        return when {
            found.existingBookId != null -> "Эта книга уже есть на полке"
            found.existingWishlistId != null -> "Эта книга уже есть в списке желаний"
            found.catalogPending -> "Нет сети. Карточка загрузится позже"
            found.title.isBlank() -> "Карточка не найдена. Можно сохранить книгу по ISBN"
            else -> "Проверьте карточку перед сохранением"
        }
    }

    /** Сохраняет черновик на полку или в список желаний. */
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
                    ageRating = current.ageRating,
                    restrictionFlags = current.restrictionFlags,
                    restrictionNote = restrictionNote.ifBlank { null },
                )
            }
            draft.value = null
            onSaved(id)
        }
    }

    /** Загружает карточку выбранной книги. */
    fun openBook(bookId: Long) {
        viewModelScope.launch {
            selectedBook.value = loadBook(bookId)
        }
    }

    /** Загружает карточку выбранного человека. */
    fun openPerson(personId: Long) {
        viewModelScope.launch {
            selectedPerson.value = peopleItems.value.firstOrNull { it.person.id == personId }
                ?: peopleItems.value.find { it.person.id == personId }
            val person = repository.observePerson(personId)
            // refresh from current snapshot
            selectedPerson.value = peopleItems.value.firstOrNull { it.person.id == personId }
        }
    }

    /** Обновляет открытую карточку человека из текущего списка. */
    fun refreshPerson(personId: Long) {
        selectedPerson.value = peopleItems.value.firstOrNull { it.person.id == personId }
    }

    /** Меняет статус чтения произведения и обновляет карточку книги. */
    fun setWorkStatus(bookId: Long, workId: Long, status: String) {
        viewModelScope.launch {
            repository.setWorkReading(workId, status)
            selectedBook.value = loadBook(bookId)
        }
    }

    /** Меняет статус чтения тома и обновляет карточку книги. */
    fun setVolumeStatus(bookId: Long, status: String) {
        viewModelScope.launch {
            repository.setBookReading(bookId, status)
            selectedBook.value = loadBook(bookId)
        }
    }

    /** Сохраняет даты чтения произведения и обновляет карточку книги. */
    fun setWorkReadingDates(bookId: Long, workId: Long, startedAt: Long?, finishedAt: Long?) {
        viewModelScope.launch {
            repository.setWorkReadingDates(workId, startedAt, finishedAt)
            selectedBook.value = loadBook(bookId)
        }
    }

    /** Обновляет карточку книги данными издательства и Читай-города. */
    fun refreshBookCatalog(bookId: Long, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val updated = runCatching { repository.refreshBookCatalog(bookId) }.getOrDefault(false)
            selectedBook.value = loadBook(bookId)
            onDone(updated)
        }
    }

    /** Сохраняет тип произведения и обновляет карточку книги. */
    fun updateWorkType(bookId: Long, workId: Long, workType: String) {
        viewModelScope.launch {
            repository.updateWorkType(workId, workType)
            selectedBook.value = loadBook(bookId)
        }
    }

    /** Сохраняет название, место, типы и список произведений книги. */
    fun saveBookEdits(
        bookId: Long,
        title: String,
        location: String,
        worksText: String,
        authorsText: String,
        workTypes: Map<Long, String>,
    ) {
        viewModelScope.launch {
            repository.updateShelfFields(bookId, title, location)
            val titles = worksText.lines().map { it.trim() }.filter { it.isNotBlank() }
            repository.replaceBookWorks(bookId, titles, authorsText)
            workTypes.forEach { (workId, workType) -> repository.updateWorkType(workId, workType) }
            selectedBook.value = loadBook(bookId)
        }
    }

    /** Удаляет книгу и закрывает её карточку. */
    fun deleteBook(bookId: Long, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteBook(bookId)
            selectedBook.value = null
            onDeleted()
        }
    }

    /** Сохраняет даты чтения тома и обновляет карточку книги. */
    fun setBookReadingDates(bookId: Long, startedAt: Long?, finishedAt: Long?) {
        viewModelScope.launch {
            repository.setBookReadingDates(bookId, startedAt, finishedAt)
            selectedBook.value = loadBook(bookId)
        }
    }

    /** Добавляет произведение в книгу и обновляет карточку. */
    fun addWork(bookId: Long, title: String, authorsText: String) {
        viewModelScope.launch {
            repository.addWorkToBook(bookId, title, authorsText)
            selectedBook.value = loadBook(bookId)
        }
    }

    /** Добавляет человека в библиотеку. */
    fun addPerson(name: String, contact: String, note: String, profileOpen: Boolean, onSaved: (Long) -> Unit) {
        viewModelScope.launch {
            onSaved(repository.addPerson(name, contact.ifBlank { null }, note.ifBlank { null }, profileOpen))
        }
    }

    /** Сохраняет имя, контакт, описание и открытость профиля владельца. */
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

    /** Сохраняет строку поиска по людям. */
    fun setPeopleQuery(value: String) {
        peopleQuery.value = value
    }

    /** Сохраняет карточку человека. */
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

    /** Переименовывает параметр оценки. */
    fun renameCriterion(item: app.homelibrary.data.db.RatingCriterionEntity, name: String) {
        viewModelScope.launch { repository.renameCriterion(item, name) }
    }

    /** Сохраняет пиктограмму параметра оценки. */
    fun updateCriterionIcon(item: app.homelibrary.data.db.RatingCriterionEntity, icon: String) {
        viewModelScope.launch { repository.updateCriterionIcon(item, icon) }
    }

    /** Скрывает параметр у книг без поставленной оценки. */
    fun setCriterionHideForNew(item: app.homelibrary.data.db.RatingCriterionEntity, hideForNew: Boolean) {
        viewModelScope.launch { repository.setCriterionHideForNew(item, hideForNew) }
    }

    /** Скрывает параметр у всех книг. */
    fun setCriterionHidden(item: app.homelibrary.data.db.RatingCriterionEntity, hidden: Boolean) {
        viewModelScope.launch { repository.setCriterionHidden(item, hidden) }
    }

    /** Проверяет, есть ли у параметра уже поставленные оценки. */
    suspend fun criterionHasRatings(id: Long): Boolean = repository.criterionHasRatings(id)

    /** Сохраняет магазин. */
    fun updateShop(shop: app.homelibrary.data.db.ShopEntity, name: String, template: String) {
        viewModelScope.launch { repository.updateShop(shop, name, template) }
    }

    /** Открывает полку с фильтром по выбранной серии. */
    fun openShelfForSeries(seriesId: Long) {
        filter.value = ShelfFilter(seriesIds = setOf(seriesId))
    }

    /** Отдаёт книгу человеку и обновляет карточку. */
    fun lend(bookId: Long, personId: Long, note: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.lendBook(bookId, personId, null, note.ifBlank { null })
            selectedBook.value = loadBook(bookId)
            onDone()
        }
    }

    /** Отмечает возврат книги и обновляет карточку. */
    fun giveBack(bookId: Long) {
        viewModelScope.launch {
            repository.returnBook(bookId)
            selectedBook.value = loadBook(bookId)
        }
    }

    /** Загружает автора, его книги и при необходимости биографию. */
    fun openAuthor(authorId: Long) {
        viewModelScope.launch {
            selectedAuthor.value = AuthorUi(
                author = repository.getAuthor(authorId) ?: return@launch,
                books = booksForAuthor(shelf.value, authorId),
                loadingBio = true,
            )
            val enriched = repository.enrichAuthor(authorId) ?: return@launch
            selectedAuthor.value = AuthorUi(
                author = enriched,
                books = booksForAuthor(shelf.value, authorId),
                loadingBio = false,
            )
        }
    }

    /** Загружает серию и книги, которые к ней относятся. */
    fun openSeries(seriesId: Long) {
        viewModelScope.launch {
            val seriesEntity = repository.getSeries(seriesId) ?: return@launch
            val entries = repository.seriesEntries(seriesId)
            val bookIds = entries.mapNotNull { it.bookId }.distinct()
            val seriesBooks = bookIds.mapNotNull { repository.getBook(it) }
            selectedSeries.value = SeriesUi(seriesEntity, seriesBooks)
        }
    }

    /** Загружает издательство, его адрес и книги на полке. */
    fun openPublisher(publisherId: Long) {
        viewModelScope.launch {
            val publisher = repository.getPublisher(publisherId) ?: return@launch
            selectedPublisher.value = PublisherUi(publisher, repository.booksOfPublisher(publisherId))
        }
    }

    /** Сохраняет оценку произведения по параметру. */
    fun setRating(bookId: Long, workId: Long, criterionId: Long, score: Int) {
        viewModelScope.launch {
            repository.setRating(workId, criterionId, score)
            selectedBook.value = loadBook(bookId)
        }
    }

    /** Добавляет впечатление к произведению. */
    fun addImpression(bookId: Long, workId: Long, text: String) {
        viewModelScope.launch {
            repository.addImpression(workId, text)
            selectedBook.value = loadBook(bookId)
        }
    }

    /** Изменяет текст впечатления. */
    fun updateImpression(bookId: Long, id: Long, text: String) {
        viewModelScope.launch {
            repository.updateImpression(id, text)
            selectedBook.value = loadBook(bookId)
        }
    }

    /** Удаляет впечатление. */
    fun deleteImpression(bookId: Long, id: Long) {
        viewModelScope.launch {
            repository.deleteImpression(id)
            selectedBook.value = loadBook(bookId)
        }
    }

    /** Добавляет цитату к произведению. */
    fun addQuote(bookId: Long, workId: Long, text: String, page: String) {
        viewModelScope.launch {
            repository.addQuote(workId, text, page.toIntOrNull())
            selectedBook.value = loadBook(bookId)
        }
    }

    /** Изменяет цитату. */
    fun updateQuote(bookId: Long, id: Long, text: String, page: String) {
        viewModelScope.launch {
            repository.updateQuote(id, text, page.toIntOrNull())
            selectedBook.value = loadBook(bookId)
        }
    }

    /** Удаляет цитату. */
    fun deleteQuote(bookId: Long, id: Long) {
        viewModelScope.launch {
            repository.deleteQuote(id)
            selectedBook.value = loadBook(bookId)
        }
    }

    /** Сохраняет название на полке и место хранения. */
    fun updateShelfFields(bookId: Long, title: String, location: String) {
        viewModelScope.launch {
            repository.updateShelfFields(bookId, title, location)
            selectedBook.value = loadBook(bookId)
        }
    }

    /** Сохраняет возраст и ограничения книги. */
    fun updateBookLegal(bookId: Long, ageRating: String?, flags: Set<String>, note: String) {
        viewModelScope.launch {
            repository.updateBookLegal(bookId, ageRating, flags, note)
            selectedBook.value = loadBook(bookId)
        }
    }

    /** Открывает желаемую книгу и при необходимости обновляет цены. */
    fun openWish(itemId: Long) {
        viewModelScope.launch {
            val current = wishlistItems.value.firstOrNull { it.item.id == itemId }
            selectedWish.value = current
            if (prefs.value.autoRefreshPrices && current?.quotes.isNullOrEmpty()) {
                refreshWishPrices(itemId)
            }
        }
    }

    /** Ищет цены желаемой книги и обновляет карточку. */
    fun refreshWishPrices(itemId: Long) {
        viewModelScope.launch {
            priceBusy.value = true
            repository.refreshWishlistPrices(itemId)
            priceBusy.value = false
            selectedWish.value = wishlistItems.value.firstOrNull { it.item.id == itemId }
        }
    }

    /** Добавляет магазин. */
    fun addShop(name: String, template: String) {
        viewModelScope.launch { repository.addShop(name, template) }
    }

    /** Включает или выключает магазин. */
    fun setShopEnabled(shop: app.homelibrary.data.db.ShopEntity, enabled: Boolean) {
        viewModelScope.launch { repository.setShopEnabled(shop, enabled) }
    }

    /** Удаляет магазин. */
    fun deleteShop(id: Long) {
        viewModelScope.launch { repository.deleteShop(id) }
    }

    /** Отправляет локальные изменения и принимает данные сервера. */
    fun syncNow() {
        viewModelScope.launch { syncEngine.syncNow() }
    }

    /** Сбрасывает токен синхронизации и гостевой режим. */
    fun logout() {
        viewModelScope.launch {
            syncEngine.setAccessToken("", "")
            syncEngine.setGuestMode(false)
        }
    }

    /** Загружает актуальные данные библиотеки с сервера. */
    suspend fun pullFromServer() {
        syncEngine.syncNow()
    }

    /** Удаляет аккаунт на сервере и оставляет локальную библиотеку. */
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

    /** Удаляет данные на сервере и на устройстве после проверки пароля. */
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

    /** Сохраняет логическую настройку приложения. */
    fun setPref(key: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.setSetting(key, if (enabled) "1" else "0")
            if (key == "defaultGrid") gridMode.value = enabled
        }
    }

    /** Добавляет параметр оценки. */
    fun addCriterion(name: String) {
        viewModelScope.launch { repository.addCriterion(name) }
    }

    /** Удаляет пользовательский параметр оценки вместе с его значениями. */
    fun deleteCriterion(id: Long) {
        viewModelScope.launch { repository.deleteCriterion(id) }
    }

    /** Отмечает желание купленным и ставит книгу на полку. */
    fun purchase(item: WishlistUi, onDone: () -> Unit = {}) {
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
            onDone()
        }
    }

    /** Загружает карточку книги для экрана издания. */
    private suspend fun loadBook(bookId: Long): BookUi? = loadBookUi(repository, bookId)

    companion object {
        /** Создаёт ViewModel библиотеки с репозиторием и синхронизацией. */
        fun factory(repository: LibraryRepository, syncEngine: SyncEngine) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return LibraryViewModel(repository, syncEngine) as T
            }
        }
    }
}
