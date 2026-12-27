package app.homelibrary

import android.app.Application
import app.homelibrary.data.author.AuthorLookupRepository
import app.homelibrary.data.db.LibraryDatabase
import app.homelibrary.data.isbn.IsbnLookupRepository
import app.homelibrary.data.link.LinkPreviewRepository
import app.homelibrary.data.price.PriceLookupRepository
import app.homelibrary.data.repo.LibraryRepository
import app.homelibrary.data.sync.SyncEngine

class HomeLibraryApp : Application() {
    lateinit var database: LibraryDatabase
        private set
    lateinit var repository: LibraryRepository
        private set
    lateinit var isbnLookup: IsbnLookupRepository
        private set
    lateinit var syncEngine: SyncEngine
        private set

    /** Создаёт базу, репозиторий и запускает синхронизацию. */
    override fun onCreate() {
        super.onCreate()
        database = LibraryDatabase.create(this)
        isbnLookup = IsbnLookupRepository(this, database)
        repository = LibraryRepository(
            this,
            database,
            isbnLookup,
            AuthorLookupRepository(),
            LinkPreviewRepository(),
            PriceLookupRepository(),
        )
        syncEngine = SyncEngine(this, database)
        syncEngine.onNetworkAvailable = {
            repository.fillPendingCatalog()
        }
        syncEngine.onSynced = {
            repository.ensurePublisherCatalog()
        }
        syncEngine.start()
    }
}
