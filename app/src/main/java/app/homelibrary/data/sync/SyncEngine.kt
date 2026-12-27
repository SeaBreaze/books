package app.homelibrary.data.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.room.InvalidationTracker
import androidx.room.withTransaction
import app.homelibrary.data.auth.AppServer
import app.homelibrary.data.db.AppSettingEntity
import app.homelibrary.data.db.LibraryDatabase
import app.homelibrary.data.db.SyncShadowEntity
import app.homelibrary.data.db.SyncTombstoneEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

class SyncEngine(
    context: Context,
    private val db: LibraryDatabase,
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val mutableStatus = MutableStateFlow(SyncStatus())
    val status: StateFlow<SyncStatus> = mutableStatus
    var onNetworkAvailable: (suspend () -> Unit)? = null
    var onSynced: (suspend () -> Unit)? = null

    @Volatile
    private var applyingRemote = false

    @Volatile
    private var reconciling = false

    @Volatile
    private var started = false

    /** Запускает слежение за изменениями базы и сетью. */
    fun start() {
        if (started) return
        started = true
        db.invalidationTracker.addObserver(
            object : InvalidationTracker.Observer(SYNCED_TABLES) {
                /** Помечает библиотеку изменённой после правки отслеживаемых таблиц. */
                override fun onInvalidated(tables: Set<String>) {
                    if (applyingRemote || reconciling) return
                    scope.launch { markDirtyAndMaybeSync() }
                }
            },
        )
        val connectivity = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        connectivity.registerNetworkCallback(
            NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build(),
            object : ConnectivityManager.NetworkCallback() {
                /** Обновляет состояние сети и запускает синхронизацию. */
                override fun onAvailable(network: Network) {
                    scope.launch {
                        refreshStatus()
                        onNetworkAvailable?.invoke()
                        syncNow()
                    }
                }

                /** Обновляет состояние синхронизации после пропажи сети. */
                override fun onLost(network: Network) {
                    scope.launch { refreshStatus() }
                }
            },
        )
        scope.launch {
            ensureIdentity()
            withReconcile { reconcileLocalIndex() }
            refreshStatus()
            onNetworkAvailable?.invoke()
            syncNow()
        }
    }

    /** Сбрасывает служебные ключи синхронизации после очистки устройства. */
    suspend fun resetAfterLocalWipe() {
        mutex.withLock {
            withReconcile {
                ensureIdentityUnlocked()
                setSetting(KEY_TOKEN, "")
                setSetting(KEY_GUEST, "0")
                setSetting(KEY_DIRTY, "0")
            }
            refreshStatus()
        }
    }

    /** Включает или выключает гостевой режим синхронизации. */
    suspend fun setGuestMode(guest: Boolean) {
        withReconcile { setSetting(KEY_GUEST, if (guest) "1" else "0") }
        refreshStatus()
    }

    /** Сохраняет токен и ключ библиотеки для синхронизации. */
    suspend fun setAccessToken(token: String, userId: String) {
        withReconcile {
            setSetting(KEY_TOKEN, token)
            if (userId.isNotBlank()) setSetting(KEY_LIBRARY, userId)
        }
        refreshStatus()
    }

    /** Сохраняет адрес сервера и запускает синхронизацию. */
    suspend fun setServerUrl(url: String) {
        withReconcile {
            db.catalogDao().upsertSetting(AppSettingEntity(KEY_SERVER, url.trim(), syncId = KEY_SERVER, updatedAt = now()))
        }
        refreshStatus()
        syncNow()
    }

    /** Отправляет локальные изменения и принимает данные сервера. */
    suspend fun syncNow() {
        mutex.withLock {
            refreshStatus()
            if (setting(KEY_GUEST) == "1") {
                mutableStatus.value = mutableStatus.value.copy(
                    message = "Вход без регистрации: данные остаются только на этом устройстве",
                    syncing = false,
                )
                return
            }
            val server = setting(KEY_SERVER).orEmpty().trim().trimEnd('/')
            if (server.isBlank()) {
                mutableStatus.value = mutableStatus.value.copy(message = "Сервер не указан", syncing = false)
                return
            }
            if (setting(KEY_TOKEN).isNullOrBlank()) {
                mutableStatus.value = mutableStatus.value.copy(message = "Нужен вход в аккаунт", syncing = false)
                return
            }
            if (!isOnline()) {
                mutableStatus.value = mutableStatus.value.copy(
                    online = false,
                    message = if (isDirty()) "Нет сети, изменения сохранены на устройстве" else "Нет сети, работаем с локальной копией",
                    syncing = false,
                )
                return
            }
            mutableStatus.value = mutableStatus.value.copy(syncing = true, message = "Отправляем изменения…")
            val result = runCatching { pushAndPull(server) }
            if (result.isSuccess) {
                onSynced?.invoke()
                withReconcile {
                    setSetting(KEY_DIRTY, "0")
                    setSetting(KEY_LAST_SYNC, now().toString())
                }
                mutableStatus.value = mutableStatus.value.copy(
                    dirty = false,
                    syncing = false,
                    lastSyncAt = now(),
                    online = true,
                    message = "Синхронизировано",
                )
            } else {
                mutableStatus.value = mutableStatus.value.copy(
                    syncing = false,
                    dirty = isDirty(),
                    message = "Не удалось связаться с сервером, данные остаются на устройстве",
                )
            }
        }
    }

    /** Помечает локальные изменения и пытается синхронизироваться. */
    private suspend fun markDirtyAndMaybeSync() {
        mutex.withLock {
            withReconcile {
                reconcileLocalIndex()
                setSetting(KEY_DIRTY, "1")
            }
        }
        refreshStatus()
        syncNow()
    }

    /** Отправляет снимок библиотеки и применяет ответ сервера. */
    private suspend fun pushAndPull(server: String) = withContext(Dispatchers.IO) {
        withReconcile { reconcileLocalIndex() }
        val payload = JSONObject()
            .put("deviceId", setting(KEY_DEVICE).orEmpty())
            .put("records", exportRecords())
        val request = Request.Builder()
            .url("$server/v1/sync")
            .header("Authorization", "Bearer " + setting(KEY_TOKEN).orEmpty())
            .header("X-Library-Key", setting(KEY_LIBRARY).orEmpty())
            .post(payload.toString().toRequestBody(jsonType))
            .build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("sync failed ${response.code}")
            val body = JSONObject(response.body?.string().orEmpty())
            val records = body.optJSONArray("records") ?: JSONArray()
            applyRemote(records)
        }
        withReconcile { reconcileShadowOnly() }
    }

    /** Собирает локальные записи и удаления для отправки. */
    private suspend fun exportRecords(): JSONArray {
        val array = JSONArray()
        val snapshot = localSnapshot()
        snapshot.forEach { array.put(it.toJson()) }
        db.syncDao().tombstones().forEach { tombstone ->
            array.put(
                SyncRecord(tombstone.entity, tombstone.syncId, tombstone.deletedAt, true, emptyMap()).toJson(),
            )
        }
        return array
    }

    /** Собирает текущие записи библиотеки для синхронизации. */
    private suspend fun localSnapshot(): List<SyncRecord> {
        val sync = db.syncDao()
        val genres = sync.genres()
        val publishers = sync.publishers()
        val authors = sync.authors()
        val works = sync.works()
        val books = sync.books()
        val series = sync.series()
        val people = sync.people()
        val criteria = sync.criteria()
        val shops = sync.shops()
        val wishlist = sync.wishlist()
        val genreSync = genres.associate { it.id to it.syncId }
        val publisherSync = publishers.associate { it.id to it.syncId }
        val authorSync = authors.associate { it.id to it.syncId }
        val workSync = works.associate { it.id to it.syncId }
        val bookSync = books.associate { it.id to it.syncId }
        val seriesSync = series.associate { it.id to it.syncId }
        val personSync = people.associate { it.id to it.syncId }
        val criterionSync = criteria.associate { it.id to it.syncId }
        val wishlistSync = wishlist.associate { it.id to it.syncId }
        val records = mutableListOf<SyncRecord>()
        genres.forEach {
            records += SyncRecord("genres", it.syncId, stamp(it.updatedAt), false, mapOf("name" to it.name))
        }
        publishers.forEach {
            records += SyncRecord(
                "publishers",
                it.syncId,
                stamp(it.updatedAt),
                false,
                mapOf(
                    "name" to it.name,
                    "note" to it.note,
                    "websiteUrl" to it.websiteUrl,
                    "searchUrlTemplate" to it.searchUrlTemplate,
                ),
            )
        }
        authors.forEach {
            records += SyncRecord(
                "authors",
                it.syncId,
                stamp(it.updatedAt),
                false,
                mapOf(
                    "lastName" to it.lastName,
                    "firstName" to it.firstName,
                    "middleName" to it.middleName,
                    "originalName" to it.originalName,
                    "countryCode" to it.countryCode,
                    "languageCode" to it.languageCode,
                    "birthYear" to it.birthYear,
                    "deathYear" to it.deathYear,
                    "note" to it.note,
                    "photoUri" to it.photoUri,
                    "bio" to it.bio,
                    "sourceUrl" to it.sourceUrl,
                ),
            )
        }
        works.forEach {
            records += SyncRecord(
                "works",
                it.syncId,
                stamp(it.updatedAt),
                false,
                mapOf(
                    "title" to it.title,
                    "originalTitle" to it.originalTitle,
                    "workType" to it.workType,
                    "languageCode" to it.languageCode,
                    "isTranslation" to it.isTranslation,
                    "firstPublishedYear" to it.firstPublishedYear,
                    "annotation" to it.annotation,
                    "rating" to it.rating,
                    "note" to it.note,
                    "pageCount" to it.pageCount,
                ),
            )
        }
        books.forEach {
            records += SyncRecord(
                "books",
                it.syncId,
                stamp(it.updatedAt),
                false,
                mapOf(
                    "title" to it.title,
                    "publisherSyncId" to it.publisherId?.let { id -> publisherSync[id] },
                    "year" to it.year,
                    "isbn" to it.isbn,
                    "languageCode" to it.languageCode,
                    "pageCount" to it.pageCount,
                    "format" to it.format,
                    "location" to it.location,
                    "acquiredAt" to it.acquiredAt,
                    "condition" to it.condition,
                    "coverUri" to it.coverUri,
                    "note" to it.note,
                    "ageRating" to it.ageRating,
                    "restrictionFlags" to it.restrictionFlags,
                    "restrictionNote" to it.restrictionNote,
                    "catalogPending" to it.catalogPending,
                ),
            )
        }
        series.forEach {
            records += SyncRecord(
                "series",
                it.syncId,
                stamp(it.updatedAt),
                false,
                mapOf("name" to it.name, "note" to it.note, "isComplete" to it.isComplete),
            )
        }
        people.forEach {
            records += SyncRecord(
                "people",
                it.syncId,
                stamp(it.updatedAt),
                false,
                mapOf(
                    "name" to it.name,
                    "contact" to it.contact,
                    "note" to it.note,
                    "bio" to it.bio,
                    "isOwner" to it.isOwner,
                    "profileOpen" to it.profileOpen,
                ),
            )
        }
        criteria.forEach {
            records += SyncRecord(
                "rating_criteria",
                it.syncId,
                stamp(it.updatedAt),
                false,
                mapOf(
                    "name" to it.name,
                    "position" to it.position,
                    "icon" to it.icon,
                    "hideForNew" to it.hideForNew,
                    "hidden" to it.hidden,
                    "builtIn" to it.builtIn,
                ),
            )
        }
        shops.forEach {
            records += SyncRecord(
                "shops",
                it.syncId,
                stamp(it.updatedAt),
                false,
                mapOf(
                    "name" to it.name,
                    "searchUrlTemplate" to it.searchUrlTemplate,
                    "enabled" to it.enabled,
                    "position" to it.position,
                ),
            )
        }
        wishlist.forEach {
            records += SyncRecord(
                "wishlist_items",
                it.syncId,
                stamp(it.updatedAt),
                false,
                mapOf(
                    "title" to it.title,
                    "isbn" to it.isbn,
                    "workSyncId" to it.workId?.let { id -> workSync[id] },
                    "publisherSyncId" to it.publisherId?.let { id -> publisherSync[id] },
                    "priority" to it.priority,
                    "note" to it.note,
                    "addedAt" to it.addedAt,
                    "isPurchased" to it.isPurchased,
                    "coverUri" to it.coverUri,
                    "ageRating" to it.ageRating,
                ),
            )
        }
        sync.workAuthors().forEach {
            records += SyncRecord(
                "work_authors",
                it.syncId,
                stamp(it.updatedAt),
                false,
                mapOf(
                    "workSyncId" to workSync[it.workId],
                    "authorSyncId" to authorSync[it.authorId],
                    "role" to it.role,
                ),
            )
        }
        sync.workGenres().forEach {
            records += SyncRecord(
                "work_genres",
                it.syncId,
                stamp(it.updatedAt),
                false,
                mapOf("workSyncId" to workSync[it.workId], "genreSyncId" to genreSync[it.genreId]),
            )
        }
        sync.bookWorks().forEach {
            records += SyncRecord(
                "book_works",
                it.syncId,
                stamp(it.updatedAt),
                false,
                mapOf(
                    "bookSyncId" to bookSync[it.bookId],
                    "workSyncId" to workSync[it.workId],
                    "position" to it.position,
                    "volumeNumber" to it.volumeNumber,
                    "pageFrom" to it.pageFrom,
                    "pageTo" to it.pageTo,
                ),
            )
        }
        sync.seriesEntries().forEach {
            records += SyncRecord(
                "series_entries",
                it.syncId,
                stamp(it.updatedAt),
                false,
                mapOf(
                    "seriesSyncId" to seriesSync[it.seriesId],
                    "workSyncId" to it.workId?.let { id -> workSync[id] },
                    "bookSyncId" to it.bookId?.let { id -> bookSync[id] },
                    "sequenceNumber" to it.sequenceNumber,
                    "label" to it.label,
                ),
            )
        }
        sync.reading().forEach {
            records += SyncRecord(
                "reading_records",
                it.syncId,
                stamp(it.updatedAt),
                false,
                mapOf(
                    "workSyncId" to it.workId?.let { id -> workSync[id] },
                    "bookSyncId" to it.bookId?.let { id -> bookSync[id] },
                    "status" to it.status,
                    "startedAt" to it.startedAt,
                    "finishedAt" to it.finishedAt,
                    "currentPage" to it.currentPage,
                ),
            )
        }
        sync.wishlistAuthors().forEach {
            records += SyncRecord(
                "wishlist_authors",
                it.syncId,
                stamp(it.updatedAt),
                false,
                mapOf(
                    "wishlistSyncId" to wishlistSync[it.wishlistItemId],
                    "authorSyncId" to authorSync[it.authorId],
                ),
            )
        }
        sync.loans().forEach {
            records += SyncRecord(
                "loans",
                it.syncId,
                stamp(it.updatedAt),
                false,
                mapOf(
                    "bookSyncId" to bookSync[it.bookId],
                    "personSyncId" to personSync[it.personId],
                    "lentAt" to it.lentAt,
                    "dueAt" to it.dueAt,
                    "returnedAt" to it.returnedAt,
                    "note" to it.note,
                ),
            )
        }
        sync.ratings().forEach {
            records += SyncRecord(
                "work_ratings",
                it.syncId,
                stamp(it.updatedAt),
                false,
                mapOf(
                    "workSyncId" to workSync[it.workId],
                    "criterionSyncId" to criterionSync[it.criterionId],
                    "score" to it.score,
                ),
            )
        }
        sync.impressions().forEach {
            records += SyncRecord(
                "impressions",
                it.syncId,
                stamp(it.updatedAt),
                false,
                mapOf("workSyncId" to workSync[it.workId], "text" to it.text, "createdAt" to it.createdAt),
            )
        }
        sync.quotes().forEach {
            records += SyncRecord(
                "quotes",
                it.syncId,
                stamp(it.updatedAt),
                false,
                mapOf("workSyncId" to workSync[it.workId], "text" to it.text, "page" to it.page),
            )
        }
        sync.settings().filter { it.key !in LOCAL_SETTING_KEYS }.forEach {
            records += SyncRecord(
                "app_settings",
                it.syncId.ifBlank { it.key },
                stamp(it.updatedAt),
                false,
                mapOf("key" to it.key, "value" to it.value),
            )
        }
        return records.filter { it.syncId.isNotBlank() }
    }

    /** Применяет записи сервера к локальной базе. */
    private suspend fun applyRemote(array: JSONArray) {
        val incoming = (0 until array.length()).map { array.getJSONObject(it).toRecord() }
        applyingRemote = true
        reconciling = true
        try {
            db.withTransaction {
                APPLY_ORDER.forEach { entity ->
                    incoming.filter { it.entity == entity && !it.deleted }.forEach { applyUpsert(it) }
                }
                DELETE_ORDER.forEach { entity ->
                    incoming.filter { it.entity == entity && it.deleted }.forEach { applyDelete(it) }
                }
            }
        } finally {
            applyingRemote = false
            reconciling = false
        }
    }

    /** Записывает одну удалённую запись в локальную базу. */
    private suspend fun applyUpsert(record: SyncRecord) {
        val sync = db.syncDao()
        val data = record.data
        when (record.entity) {
            "genres" -> {
                val current = sync.genreBySyncId(record.syncId)
                    ?: db.catalogDao().findGenreByName(data.str("name").orEmpty())
                if (!SyncMerge.shouldApplyRemote(current?.updatedAt, record)) return
                if (current == null) {
                    db.catalogDao().insertGenre(
                        app.homelibrary.data.db.GenreEntity(
                            name = data.str("name").orEmpty(),
                            syncId = record.syncId,
                            updatedAt = record.updatedAt,
                        ),
                    )
                } else {
                    sync.updateGenre(current.copy(name = data.str("name") ?: current.name, syncId = record.syncId, updatedAt = record.updatedAt))
                }
            }
            "publishers" -> {
                val current = sync.publisherBySyncId(record.syncId)
                    ?: db.catalogDao().findPublisherByName(data.str("name").orEmpty())
                if (!SyncMerge.shouldApplyRemote(current?.updatedAt, record)) return
                val item = (current ?: app.homelibrary.data.db.PublisherEntity(name = data.str("name").orEmpty())).copy(
                    name = data.str("name") ?: current?.name.orEmpty(),
                    note = data.str("note"),
                    websiteUrl = data.str("websiteUrl"),
                    searchUrlTemplate = data.str("searchUrlTemplate"),
                    syncId = record.syncId,
                    updatedAt = record.updatedAt,
                )
                if (current == null) db.catalogDao().insertPublisher(item) else db.catalogDao().updatePublisher(item)
            }
            "authors" -> {
                val current = sync.authorBySyncId(record.syncId)
                if (!SyncMerge.shouldApplyRemote(current?.updatedAt, record)) return
                val item = (current ?: app.homelibrary.data.db.AuthorEntity(lastName = "", firstName = "")).copy(
                    lastName = data.str("lastName").orEmpty(),
                    firstName = data.str("firstName").orEmpty(),
                    middleName = data.str("middleName"),
                    originalName = data.str("originalName"),
                    countryCode = data.str("countryCode"),
                    languageCode = data.str("languageCode"),
                    birthYear = data.int("birthYear"),
                    deathYear = data.int("deathYear"),
                    note = data.str("note"),
                    photoUri = data.str("photoUri") ?: current?.photoUri,
                    bio = data.str("bio"),
                    sourceUrl = data.str("sourceUrl"),
                    syncId = record.syncId,
                    updatedAt = record.updatedAt,
                )
                if (current == null) sync.insertAuthor(item.copy(id = 0)) else sync.updateAuthor(item)
            }
            "works" -> {
                val current = sync.workBySyncId(record.syncId)
                if (!SyncMerge.shouldApplyRemote(current?.updatedAt, record)) return
                val item = (current ?: app.homelibrary.data.db.WorkEntity(title = "")).copy(
                    title = data.str("title").orEmpty(),
                    originalTitle = data.str("originalTitle"),
                    workType = data.str("workType") ?: "novel",
                    languageCode = data.str("languageCode"),
                    isTranslation = data.bool("isTranslation"),
                    firstPublishedYear = data.int("firstPublishedYear"),
                    annotation = data.str("annotation"),
                    rating = data.int("rating"),
                    note = data.str("note"),
                    pageCount = data.int("pageCount"),
                    syncId = record.syncId,
                    updatedAt = record.updatedAt,
                )
                if (current == null) sync.insertWork(item.copy(id = 0)) else sync.updateWork(item)
            }
            "books" -> {
                val current = sync.bookBySyncId(record.syncId)
                    ?: data.str("isbn")?.let { db.bookDao().findByIsbn(it) }
                if (!SyncMerge.shouldApplyRemote(current?.updatedAt, record)) return
                val publisherId = data.str("publisherSyncId")?.let { sync.publisherBySyncId(it)?.id }
                val item = (current ?: app.homelibrary.data.db.BookEntity(title = "")).copy(
                    title = data.str("title").orEmpty(),
                    publisherId = publisherId,
                    year = data.int("year"),
                    isbn = data.str("isbn"),
                    languageCode = data.str("languageCode"),
                    pageCount = data.int("pageCount"),
                    format = data.str("format") ?: "hardcover",
                    location = data.str("location"),
                    acquiredAt = data.long("acquiredAt"),
                    condition = data.str("condition"),
                    coverUri = data.str("coverUri") ?: current?.coverUri,
                    note = data.str("note"),
                    ageRating = data.str("ageRating"),
                    restrictionFlags = data.str("restrictionFlags"),
                    restrictionNote = data.str("restrictionNote"),
                    catalogPending = data.bool("catalogPending", current?.catalogPending ?: false),
                    syncId = record.syncId,
                    updatedAt = record.updatedAt,
                )
                if (current == null) sync.insertBook(item.copy(id = 0)) else sync.updateBook(item)
            }
            "series" -> {
                val current = sync.seriesBySyncId(record.syncId)
                    ?: db.seriesDao().findByName(data.str("name").orEmpty())
                if (!SyncMerge.shouldApplyRemote(current?.updatedAt, record)) return
                val item = (current ?: app.homelibrary.data.db.SeriesEntity(name = "")).copy(
                    name = data.str("name").orEmpty(),
                    note = data.str("note"),
                    isComplete = data.bool("isComplete"),
                    syncId = record.syncId,
                    updatedAt = record.updatedAt,
                )
                if (current == null) sync.insertSeries(item.copy(id = 0)) else sync.updateSeries(item)
            }
            "people" -> {
                val owner = data.bool("isOwner")
                val current = sync.personBySyncId(record.syncId)
                    ?: if (owner) db.peopleDao().getOwner() else null
                if (!SyncMerge.shouldApplyRemote(current?.updatedAt, record)) return
                val item = (current ?: app.homelibrary.data.db.PersonEntity(name = "")).copy(
                    name = data.str("name").orEmpty(),
                    contact = data.str("contact"),
                    note = data.str("note"),
                    bio = data.str("bio"),
                    isOwner = owner,
                    profileOpen = data.bool("profileOpen"),
                    syncId = record.syncId,
                    updatedAt = record.updatedAt,
                )
                if (current == null) sync.insertPerson(item.copy(id = 0)) else sync.updatePerson(item)
            }
            "rating_criteria" -> {
                val current = sync.criterionBySyncId(record.syncId)
                    ?: sync.criterionByName(data.str("name").orEmpty())
                if (!SyncMerge.shouldApplyRemote(current?.updatedAt, record)) return
                val item = (current ?: app.homelibrary.data.db.RatingCriterionEntity(name = "")).copy(
                    name = data.str("name").orEmpty(),
                    position = data.int("position") ?: 0,
                    icon = data.str("icon") ?: current?.icon ?: "star",
                    hideForNew = data.bool("hideForNew", current?.hideForNew ?: false),
                    hidden = data.bool("hidden", current?.hidden ?: false),
                    builtIn = data.bool("builtIn", current?.builtIn ?: false),
                    syncId = record.syncId,
                    updatedAt = record.updatedAt,
                )
                if (current == null) sync.insertCriterion(item.copy(id = 0)) else sync.updateCriterion(item)
            }
            "shops" -> {
                val current = sync.shopBySyncId(record.syncId) ?: sync.shopByName(data.str("name").orEmpty())
                if (!SyncMerge.shouldApplyRemote(current?.updatedAt, record)) return
                val item = (current ?: app.homelibrary.data.db.ShopEntity(name = "", searchUrlTemplate = "")).copy(
                    name = data.str("name").orEmpty(),
                    searchUrlTemplate = data.str("searchUrlTemplate").orEmpty(),
                    enabled = data.bool("enabled", true),
                    position = data.int("position") ?: 0,
                    syncId = record.syncId,
                    updatedAt = record.updatedAt,
                )
                if (current == null) sync.insertShop(item.copy(id = 0)) else sync.updateShop(item)
            }
            "wishlist_items" -> {
                val current = sync.wishlistBySyncId(record.syncId)
                if (!SyncMerge.shouldApplyRemote(current?.updatedAt, record)) return
                val item = (current ?: app.homelibrary.data.db.WishlistItemEntity(title = "", addedAt = now())).copy(
                    title = data.str("title").orEmpty(),
                    isbn = data.str("isbn"),
                    workId = data.str("workSyncId")?.let { sync.workBySyncId(it)?.id },
                    publisherId = data.str("publisherSyncId")?.let { sync.publisherBySyncId(it)?.id },
                    priority = data.int("priority") ?: 0,
                    note = data.str("note"),
                    addedAt = data.long("addedAt") ?: now(),
                    isPurchased = data.bool("isPurchased"),
                    coverUri = data.str("coverUri") ?: current?.coverUri,
                    ageRating = data.str("ageRating"),
                    syncId = record.syncId,
                    updatedAt = record.updatedAt,
                )
                if (current == null) sync.insertWishlist(item.copy(id = 0)) else sync.updateWishlist(item)
            }
            "work_authors" -> {
                val workId = data.str("workSyncId")?.let { sync.workBySyncId(it)?.id } ?: return
                val authorId = data.str("authorSyncId")?.let { sync.authorBySyncId(it)?.id } ?: return
                val current = sync.workAuthorBySyncId(record.syncId)
                if (!SyncMerge.shouldApplyRemote(current?.updatedAt, record)) return
                sync.upsertWorkAuthor(
                    app.homelibrary.data.db.WorkAuthorEntity(
                        workId = workId,
                        authorId = authorId,
                        role = data.str("role") ?: "author",
                        syncId = record.syncId,
                        updatedAt = record.updatedAt,
                    ),
                )
            }
            "work_genres" -> {
                val workId = data.str("workSyncId")?.let { sync.workBySyncId(it)?.id } ?: return
                val genreId = data.str("genreSyncId")?.let { sync.genreBySyncId(it)?.id } ?: return
                val current = sync.workGenreBySyncId(record.syncId)
                if (!SyncMerge.shouldApplyRemote(current?.updatedAt, record)) return
                sync.upsertWorkGenre(
                    app.homelibrary.data.db.WorkGenreEntity(workId, genreId, record.syncId, record.updatedAt),
                )
            }
            "book_works" -> {
                val bookId = data.str("bookSyncId")?.let { sync.bookBySyncId(it)?.id } ?: return
                val workId = data.str("workSyncId")?.let { sync.workBySyncId(it)?.id } ?: return
                val current = sync.bookWorkBySyncId(record.syncId)
                if (!SyncMerge.shouldApplyRemote(current?.updatedAt, record)) return
                sync.upsertBookWork(
                    app.homelibrary.data.db.BookWorkEntity(
                        bookId = bookId,
                        workId = workId,
                        position = data.int("position") ?: 0,
                        volumeNumber = data.int("volumeNumber"),
                        pageFrom = data.int("pageFrom"),
                        pageTo = data.int("pageTo"),
                        syncId = record.syncId,
                        updatedAt = record.updatedAt,
                    ),
                )
            }
            "series_entries" -> {
                val seriesId = data.str("seriesSyncId")?.let { sync.seriesBySyncId(it)?.id } ?: return
                val current = sync.seriesEntryBySyncId(record.syncId)
                if (!SyncMerge.shouldApplyRemote(current?.updatedAt, record)) return
                val item = (current ?: app.homelibrary.data.db.SeriesEntryEntity(seriesId = seriesId)).copy(
                    seriesId = seriesId,
                    workId = data.str("workSyncId")?.let { sync.workBySyncId(it)?.id },
                    bookId = data.str("bookSyncId")?.let { sync.bookBySyncId(it)?.id },
                    sequenceNumber = data.int("sequenceNumber"),
                    label = data.str("label"),
                    syncId = record.syncId,
                    updatedAt = record.updatedAt,
                )
                if (current == null) sync.insertSeriesEntry(item.copy(id = 0)) else sync.updateSeriesEntry(item)
            }
            "reading_records" -> {
                val current = sync.readingBySyncId(record.syncId)
                if (!SyncMerge.shouldApplyRemote(current?.updatedAt, record)) return
                val item = (current ?: app.homelibrary.data.db.ReadingRecordEntity()).copy(
                    workId = data.str("workSyncId")?.let { sync.workBySyncId(it)?.id },
                    bookId = data.str("bookSyncId")?.let { sync.bookBySyncId(it)?.id },
                    status = data.str("status") ?: "not_started",
                    startedAt = data.long("startedAt"),
                    finishedAt = data.long("finishedAt"),
                    currentPage = data.int("currentPage"),
                    syncId = record.syncId,
                    updatedAt = record.updatedAt,
                )
                if (current == null) sync.insertReading(item.copy(id = 0)) else sync.updateReading(item)
            }
            "wishlist_authors" -> {
                val itemId = data.str("wishlistSyncId")?.let { sync.wishlistBySyncId(it)?.id } ?: return
                val authorId = data.str("authorSyncId")?.let { sync.authorBySyncId(it)?.id } ?: return
                val current = sync.wishlistAuthorBySyncId(record.syncId)
                if (!SyncMerge.shouldApplyRemote(current?.updatedAt, record)) return
                sync.upsertWishlistAuthor(
                    app.homelibrary.data.db.WishlistAuthorEntity(itemId, authorId, record.syncId, record.updatedAt),
                )
            }
            "loans" -> {
                val bookId = data.str("bookSyncId")?.let { sync.bookBySyncId(it)?.id } ?: return
                val personId = data.str("personSyncId")?.let { sync.personBySyncId(it)?.id } ?: return
                val current = sync.loanBySyncId(record.syncId)
                if (!SyncMerge.shouldApplyRemote(current?.updatedAt, record)) return
                val item = (current ?: app.homelibrary.data.db.LoanEntity(bookId = bookId, personId = personId, lentAt = now())).copy(
                    bookId = bookId,
                    personId = personId,
                    lentAt = data.long("lentAt") ?: now(),
                    dueAt = data.long("dueAt"),
                    returnedAt = data.long("returnedAt"),
                    note = data.str("note"),
                    syncId = record.syncId,
                    updatedAt = record.updatedAt,
                )
                if (current == null) sync.insertLoan(item.copy(id = 0)) else sync.updateLoan(item)
            }
            "work_ratings" -> {
                val workId = data.str("workSyncId")?.let { sync.workBySyncId(it)?.id } ?: return
                val criterionId = data.str("criterionSyncId")?.let { sync.criterionBySyncId(it)?.id } ?: return
                val current = sync.ratingBySyncId(record.syncId)
                if (!SyncMerge.shouldApplyRemote(current?.updatedAt, record)) return
                sync.upsertRating(
                    app.homelibrary.data.db.WorkRatingEntity(
                        workId,
                        criterionId,
                        data.int("score") ?: 1,
                        record.syncId,
                        record.updatedAt,
                    ),
                )
            }
            "impressions" -> {
                val workId = data.str("workSyncId")?.let { sync.workBySyncId(it)?.id } ?: return
                val current = sync.impressionBySyncId(record.syncId)
                if (!SyncMerge.shouldApplyRemote(current?.updatedAt, record)) return
                val item = (current ?: app.homelibrary.data.db.ImpressionEntity(workId = workId, text = "", createdAt = now())).copy(
                    workId = workId,
                    text = data.str("text").orEmpty(),
                    createdAt = data.long("createdAt") ?: now(),
                    syncId = record.syncId,
                    updatedAt = record.updatedAt,
                )
                if (current == null) sync.insertImpression(item.copy(id = 0)) else sync.updateImpression(item)
            }
            "quotes" -> {
                val workId = data.str("workSyncId")?.let { sync.workBySyncId(it)?.id } ?: return
                val current = sync.quoteBySyncId(record.syncId)
                if (!SyncMerge.shouldApplyRemote(current?.updatedAt, record)) return
                val item = (current ?: app.homelibrary.data.db.QuoteEntity(workId = workId, text = "")).copy(
                    workId = workId,
                    text = data.str("text").orEmpty(),
                    page = data.int("page"),
                    syncId = record.syncId,
                    updatedAt = record.updatedAt,
                )
                if (current == null) sync.insertQuote(item.copy(id = 0)) else sync.updateQuote(item)
            }
            "app_settings" -> {
                val key = data.str("key") ?: return
                if (key in LOCAL_SETTING_KEYS) return
                val current = db.catalogDao().setting(key)
                val currentUpdated = sync.settings().firstOrNull { it.key == key }?.updatedAt
                if (!SyncMerge.shouldApplyRemote(currentUpdated, record)) return
                db.catalogDao().upsertSetting(
                    AppSettingEntity(key, data.str("value") ?: current.orEmpty(), record.syncId, record.updatedAt),
                )
            }
        }
        sync.deleteTombstone(record.entity, record.syncId)
    }

    /** Удаляет локальную запись, если сервер прислал более новое удаление. */
    private suspend fun applyDelete(record: SyncRecord) {
        val localUpdated = localUpdatedAt(record.entity, record.syncId) ?: return
        if (!SyncMerge.shouldApplyRemote(localUpdated, record)) return
        when (record.entity) {
            "genres" -> db.syncDao().deleteGenre(record.syncId)
            "publishers" -> db.syncDao().deletePublisher(record.syncId)
            "authors" -> db.syncDao().deleteAuthor(record.syncId)
            "works" -> db.syncDao().deleteWork(record.syncId)
            "work_authors" -> db.syncDao().deleteWorkAuthor(record.syncId)
            "work_genres" -> db.syncDao().deleteWorkGenre(record.syncId)
            "books" -> db.syncDao().deleteBook(record.syncId)
            "book_works" -> db.syncDao().deleteBookWork(record.syncId)
            "series" -> db.syncDao().deleteSeries(record.syncId)
            "series_entries" -> db.syncDao().deleteSeriesEntry(record.syncId)
            "reading_records" -> db.syncDao().deleteReading(record.syncId)
            "wishlist_items" -> db.syncDao().deleteWishlist(record.syncId)
            "wishlist_authors" -> db.syncDao().deleteWishlistAuthor(record.syncId)
            "people" -> {
                val person = db.syncDao().personBySyncId(record.syncId)
                if (person?.isOwner != true) db.syncDao().deletePerson(record.syncId)
            }
            "loans" -> db.syncDao().deleteLoan(record.syncId)
            "rating_criteria" -> db.syncDao().deleteCriterion(record.syncId)
            "work_ratings" -> db.syncDao().deleteRating(record.syncId)
            "impressions" -> db.syncDao().deleteImpression(record.syncId)
            "quotes" -> db.syncDao().deleteQuote(record.syncId)
            "shops" -> db.syncDao().deleteShop(record.syncId)
        }
        db.syncDao().upsertTombstone(SyncTombstoneEntity(record.entity, record.syncId, record.updatedAt))
    }

    /** Читает время локального изменения записи. */
    private suspend fun localUpdatedAt(entity: String, syncId: String): Long? {
        val sync = db.syncDao()
        return when (entity) {
            "genres" -> sync.genreBySyncId(syncId)?.updatedAt
            "publishers" -> sync.publisherBySyncId(syncId)?.updatedAt
            "authors" -> sync.authorBySyncId(syncId)?.updatedAt
            "works" -> sync.workBySyncId(syncId)?.updatedAt
            "books" -> sync.bookBySyncId(syncId)?.updatedAt
            "series" -> sync.seriesBySyncId(syncId)?.updatedAt
            "people" -> sync.personBySyncId(syncId)?.updatedAt
            "rating_criteria" -> sync.criterionBySyncId(syncId)?.updatedAt
            "shops" -> sync.shopBySyncId(syncId)?.updatedAt
            "wishlist_items" -> sync.wishlistBySyncId(syncId)?.updatedAt
            "work_authors" -> sync.workAuthorBySyncId(syncId)?.updatedAt
            "work_genres" -> sync.workGenreBySyncId(syncId)?.updatedAt
            "book_works" -> sync.bookWorkBySyncId(syncId)?.updatedAt
            "series_entries" -> sync.seriesEntryBySyncId(syncId)?.updatedAt
            "reading_records" -> sync.readingBySyncId(syncId)?.updatedAt
            "wishlist_authors" -> sync.wishlistAuthorBySyncId(syncId)?.updatedAt
            "loans" -> sync.loanBySyncId(syncId)?.updatedAt
            "work_ratings" -> sync.ratingBySyncId(syncId)?.updatedAt
            "impressions" -> sync.impressionBySyncId(syncId)?.updatedAt
            "quotes" -> sync.quoteBySyncId(syncId)?.updatedAt
            "app_settings" -> sync.settings().firstOrNull { it.syncId == syncId || it.key == syncId }?.updatedAt
            else -> null
        }
    }

    /** Назначает syncId и отмечает удаления по сравнению с прошлым снимком. */
    private suspend fun reconcileLocalIndex() {
        assignMissingSyncIds()
        val current = currentSyncIds()
        val shadow = db.syncDao().shadow().map { it.entity to it.syncId }.toSet()
        val currentSet = current.map { it.first to it.second }.toSet()
        (shadow - currentSet).forEach { (entity, syncId) ->
            db.syncDao().upsertTombstone(SyncTombstoneEntity(entity, syncId, now()))
            db.syncDao().deleteShadow(entity, syncId)
        }
        currentSet.forEach { (entity, syncId) ->
            db.syncDao().upsertShadow(SyncShadowEntity(entity, syncId))
            db.syncDao().deleteTombstone(entity, syncId)
        }
    }

    /** Обновляет снимок идентификаторов после синхронизации. */
    private suspend fun reconcileShadowOnly() {
        db.syncDao().clearShadow()
        currentSyncIds().forEach { (entity, syncId) ->
            db.syncDao().upsertShadow(SyncShadowEntity(entity, syncId))
        }
    }

    /** Собирает текущие пары сущности и syncId. */
    private suspend fun currentSyncIds(): List<Pair<String, String>> {
        val sync = db.syncDao()
        return buildList {
            sync.genres().forEach { add("genres" to it.syncId) }
            sync.publishers().forEach { add("publishers" to it.syncId) }
            sync.authors().forEach { add("authors" to it.syncId) }
            sync.works().forEach { add("works" to it.syncId) }
            sync.books().forEach { add("books" to it.syncId) }
            sync.series().forEach { add("series" to it.syncId) }
            sync.people().forEach { add("people" to it.syncId) }
            sync.criteria().forEach { add("rating_criteria" to it.syncId) }
            sync.shops().forEach { add("shops" to it.syncId) }
            sync.wishlist().forEach { add("wishlist_items" to it.syncId) }
            sync.workAuthors().forEach { add("work_authors" to it.syncId) }
            sync.workGenres().forEach { add("work_genres" to it.syncId) }
            sync.bookWorks().forEach { add("book_works" to it.syncId) }
            sync.seriesEntries().forEach { add("series_entries" to it.syncId) }
            sync.reading().forEach { add("reading_records" to it.syncId) }
            sync.wishlistAuthors().forEach { add("wishlist_authors" to it.syncId) }
            sync.loans().forEach { add("loans" to it.syncId) }
            sync.ratings().forEach { add("work_ratings" to it.syncId) }
            sync.impressions().forEach { add("impressions" to it.syncId) }
            sync.quotes().forEach { add("quotes" to it.syncId) }
            sync.settings().filter { it.key !in LOCAL_SETTING_KEYS }.forEach { add("app_settings" to it.syncId.ifBlank { it.key }) }
        }.filter { it.second.isNotBlank() }
    }

    /** Назначает syncId записям, у которых его ещё нет. */
    private suspend fun assignMissingSyncIds() {
        val nowStamp = now()
        val sync = db.syncDao()
        sync.genres().filter { it.syncId.isBlank() }.forEach {
            sync.updateGenre(it.copy(syncId = uuid(), updatedAt = stamp(it.updatedAt, nowStamp)))
        }
        sync.publishers().filter { it.syncId.isBlank() }.forEach {
            sync.updatePublisher(it.copy(syncId = uuid(), updatedAt = stamp(it.updatedAt, nowStamp)))
        }
        sync.authors().filter { it.syncId.isBlank() }.forEach {
            sync.updateAuthor(it.copy(syncId = uuid(), updatedAt = stamp(it.updatedAt, nowStamp)))
        }
        sync.works().filter { it.syncId.isBlank() }.forEach {
            sync.updateWork(it.copy(syncId = uuid(), updatedAt = stamp(it.updatedAt, nowStamp)))
        }
        sync.books().filter { it.syncId.isBlank() }.forEach {
            sync.updateBook(it.copy(syncId = uuid(), updatedAt = stamp(it.updatedAt, nowStamp)))
        }
        sync.series().filter { it.syncId.isBlank() }.forEach {
            sync.updateSeries(it.copy(syncId = uuid(), updatedAt = stamp(it.updatedAt, nowStamp)))
        }
        sync.people().filter { it.syncId.isBlank() }.forEach {
            sync.updatePerson(it.copy(syncId = uuid(), updatedAt = stamp(it.updatedAt, nowStamp)))
        }
        sync.criteria().filter { it.syncId.isBlank() }.forEach {
            sync.updateCriterion(it.copy(syncId = uuid(), updatedAt = stamp(it.updatedAt, nowStamp)))
        }
        sync.shops().filter { it.syncId.isBlank() }.forEach {
            sync.updateShop(it.copy(syncId = uuid(), updatedAt = stamp(it.updatedAt, nowStamp)))
        }
        sync.wishlist().filter { it.syncId.isBlank() }.forEach {
            sync.updateWishlist(it.copy(syncId = uuid(), updatedAt = stamp(it.updatedAt, nowStamp)))
        }
        sync.workAuthors().filter { it.syncId.isBlank() }.forEach {
            sync.upsertWorkAuthor(it.copy(syncId = uuid(), updatedAt = stamp(it.updatedAt, nowStamp)))
        }
        sync.workGenres().filter { it.syncId.isBlank() }.forEach {
            sync.upsertWorkGenre(it.copy(syncId = uuid(), updatedAt = stamp(it.updatedAt, nowStamp)))
        }
        sync.bookWorks().filter { it.syncId.isBlank() }.forEach {
            sync.upsertBookWork(it.copy(syncId = uuid(), updatedAt = stamp(it.updatedAt, nowStamp)))
        }
        sync.seriesEntries().filter { it.syncId.isBlank() }.forEach {
            sync.updateSeriesEntry(it.copy(syncId = uuid(), updatedAt = stamp(it.updatedAt, nowStamp)))
        }
        sync.reading().filter { it.syncId.isBlank() }.forEach {
            sync.updateReading(it.copy(syncId = uuid(), updatedAt = stamp(it.updatedAt, nowStamp)))
        }
        sync.wishlistAuthors().filter { it.syncId.isBlank() }.forEach {
            sync.upsertWishlistAuthor(it.copy(syncId = uuid(), updatedAt = stamp(it.updatedAt, nowStamp)))
        }
        sync.loans().filter { it.syncId.isBlank() }.forEach {
            sync.updateLoan(it.copy(syncId = uuid(), updatedAt = stamp(it.updatedAt, nowStamp)))
        }
        sync.ratings().filter { it.syncId.isBlank() }.forEach {
            sync.upsertRating(it.copy(syncId = uuid(), updatedAt = stamp(it.updatedAt, nowStamp)))
        }
        sync.impressions().filter { it.syncId.isBlank() }.forEach {
            sync.updateImpression(it.copy(syncId = uuid(), updatedAt = stamp(it.updatedAt, nowStamp)))
        }
        sync.quotes().filter { it.syncId.isBlank() }.forEach {
            sync.updateQuote(it.copy(syncId = uuid(), updatedAt = stamp(it.updatedAt, nowStamp)))
        }
        sync.settings().forEach { item ->
            val syncId = item.syncId.ifBlank { if (item.key in LOCAL_SETTING_KEYS) item.key else uuid() }
            if (item.syncId != syncId || item.updatedAt == 0L) {
                db.catalogDao().upsertSetting(item.copy(syncId = syncId, updatedAt = stamp(item.updatedAt, nowStamp)))
            }
        }
    }

    /** Выполняет служебную правку индекса без запуска синхронизации. */
    private suspend fun withReconcile(block: suspend () -> Unit) {
        reconciling = true
        try {
            block()
        } finally {
            reconciling = false
        }
    }

    /** Создаёт ключ библиотеки и устройства, если их ещё нет. */
    private suspend fun ensureIdentity() {
        withReconcile { ensureIdentityUnlocked() }
    }

    /** Записывает ключи синхронизации без повторной блокировки. */
    private suspend fun ensureIdentityUnlocked() {
        if (setting(KEY_LIBRARY).isNullOrBlank()) setSetting(KEY_LIBRARY, uuid())
        if (setting(KEY_DEVICE).isNullOrBlank()) setSetting(KEY_DEVICE, uuid())
        if (setting(KEY_SERVER) != AppServer.URL) setSetting(KEY_SERVER, AppServer.URL)
        if (setting(KEY_DIRTY) == null) setSetting(KEY_DIRTY, "1")
        if (setting(KEY_TOKEN) == null) setSetting(KEY_TOKEN, "")
        if (setting(KEY_GUEST) == null) setSetting(KEY_GUEST, "0")
    }

    /** Обновляет текст состояния синхронизации. */
    private suspend fun refreshStatus() {
        val server = setting(KEY_SERVER).orEmpty()
        val dirty = isDirty()
        val online = isOnline()
        val last = setting(KEY_LAST_SYNC)?.toLongOrNull()
        val message = when {
            setting(KEY_GUEST) == "1" -> "Вход без регистрации: данные остаются только на этом устройстве"
            server.isBlank() -> "Сервер не указан, данные хранятся на устройстве"
            !online && dirty -> "Нет сети, изменения сохранены на устройстве"
            !online -> "Нет сети, работаем с локальной копией"
            dirty -> "Есть неотправленные изменения"
            last != null -> "Синхронизировано"
            else -> "Готово к синхронизации"
        }
        mutableStatus.value = SyncStatus(
            online = online,
            dirty = dirty,
            syncing = mutableStatus.value.syncing,
            lastSyncAt = last,
            message = message,
            serverUrl = server,
            libraryKey = setting(KEY_LIBRARY).orEmpty(),
        )
    }

    /** Проверяет, есть ли сеть. */
    private fun isOnline(): Boolean {
        val connectivity = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivity.activeNetwork ?: return false
        val caps = connectivity.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /** Проверяет, есть ли неотправленные изменения. */
    private suspend fun isDirty(): Boolean = setting(KEY_DIRTY) != "0"

    /** Читает настройку приложения. */
    private suspend fun setting(key: String): String? = db.catalogDao().setting(key)

    /** Сохраняет настройку приложения. */
    private suspend fun setSetting(key: String, value: String) {
        db.catalogDao().upsertSetting(AppSettingEntity(key, value, syncId = key, updatedAt = now()))
    }

    /** Возвращает текущее время в миллисекундах. */
    private fun now() = System.currentTimeMillis()

    private fun uuid() = UUID.randomUUID().toString()

    /** Возвращает время изменения или запасное значение. */
    private fun stamp(updatedAt: Long, fallback: Long = now()) = if (updatedAt > 0L) updatedAt else fallback

    companion object {
        const val KEY_SERVER = "serverUrl"
        const val KEY_LIBRARY = "libraryKey"
        const val KEY_DEVICE = "deviceId"
        const val KEY_DIRTY = "syncDirty"
        const val KEY_LAST_SYNC = "lastSyncAt"
        const val KEY_TOKEN = "accessToken"
        const val KEY_GUEST = "guestMode"
        val LOCAL_SETTING_KEYS = setOf(KEY_SERVER, KEY_LIBRARY, KEY_DEVICE, KEY_DIRTY, KEY_LAST_SYNC, KEY_TOKEN, KEY_GUEST)
        private val SYNCED_TABLES = arrayOf(
            "genres", "publishers", "authors", "works", "work_authors", "work_genres",
            "books", "book_works", "series", "series_entries", "reading_records",
            "wishlist_items", "wishlist_authors", "people", "loans", "rating_criteria",
            "work_ratings", "impressions", "quotes", "shops", "app_settings",
        )
        private val APPLY_ORDER = listOf(
            "genres", "publishers", "authors", "works", "series", "people", "rating_criteria", "shops",
            "books", "wishlist_items", "work_authors", "work_genres", "book_works", "series_entries",
            "reading_records", "wishlist_authors", "loans", "work_ratings", "impressions", "quotes",
            "app_settings",
        )
        private val DELETE_ORDER = APPLY_ORDER.reversed()
    }
}

/** Превращает запись синхронизации в JSON. */
private fun SyncRecord.toJson(): JSONObject {
    val dataJson = JSONObject()
    data.forEach { (key, value) -> dataJson.put(key, value ?: JSONObject.NULL) }
    return JSONObject()
        .put("entity", entity)
        .put("syncId", syncId)
        .put("updatedAt", updatedAt)
        .put("deleted", deleted)
        .put("data", dataJson)
}

/** Читает запись синхронизации из JSON. */
private fun JSONObject.toRecord(): SyncRecord {
    val dataJson = optJSONObject("data") ?: JSONObject()
    val data = mutableMapOf<String, Any?>()
    dataJson.keys().forEach { key ->
        data[key] = if (dataJson.isNull(key)) null else dataJson.get(key)
    }
    return SyncRecord(
        entity = optString("entity"),
        syncId = optString("syncId"),
        updatedAt = optLong("updatedAt"),
        deleted = optBoolean("deleted"),
        data = data,
    )
}

/** Читает строковое поле записи. */
private fun Map<String, Any?>.str(key: String): String? {
    val value = this[key] ?: return null
    val text = value.toString()
    return text.takeIf { it.isNotBlank() && it != "null" }
}

/** Читает целое поле записи. */
private fun Map<String, Any?>.int(key: String): Int? {
    val value = this[key] ?: return null
    return when (value) {
        is Number -> value.toInt()
        else -> value.toString().toIntOrNull()
    }
}

/** Читает длинное целое поле записи. */
private fun Map<String, Any?>.long(key: String): Long? {
    val value = this[key] ?: return null
    return when (value) {
        is Number -> value.toLong()
        else -> value.toString().toLongOrNull()
    }
}

/** Читает логическое поле записи. */
private fun Map<String, Any?>.bool(key: String, default: Boolean = false): Boolean {
    val value = this[key] ?: return default
    return when (value) {
        is Boolean -> value
        is Number -> value.toInt() != 0
        else -> value.toString() == "true" || value.toString() == "1"
    }
}
