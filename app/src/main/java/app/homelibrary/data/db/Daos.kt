package app.homelibrary.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogDao {
    @Query("SELECT * FROM countries ORDER BY name")
    fun observeCountries(): Flow<List<CountryEntity>>

    @Query("SELECT * FROM languages ORDER BY name")
    fun observeLanguages(): Flow<List<LanguageEntity>>

    @Query("SELECT * FROM genres ORDER BY name")
    fun observeGenres(): Flow<List<GenreEntity>>

    @Query("SELECT * FROM publishers ORDER BY name")
    fun observePublishers(): Flow<List<PublisherEntity>>

    @Query("SELECT * FROM publishers ORDER BY name")
    suspend fun allPublishers(): List<PublisherEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCountries(items: List<CountryEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLanguages(items: List<LanguageEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGenres(items: List<GenreEntity>)

    @Insert
    suspend fun insertPublisher(item: PublisherEntity): Long

    @Query("SELECT * FROM publishers WHERE name = :name LIMIT 1")
    suspend fun findPublisherByName(name: String): PublisherEntity?

    @Query("SELECT * FROM genres WHERE name = :name LIMIT 1")
    suspend fun findGenreByName(name: String): GenreEntity?

    @Insert
    suspend fun insertGenre(item: GenreEntity): Long

    @Query("SELECT COUNT(*) FROM countries")
    suspend fun countryCount(): Int

    @Query("SELECT * FROM genres WHERE id = :id")
    suspend fun getGenre(id: Long): GenreEntity?

    @Query("SELECT * FROM publishers WHERE id = :id")
    suspend fun getPublisher(id: Long): PublisherEntity?

    @Update
    suspend fun updatePublisher(item: PublisherEntity)

    @Query("SELECT * FROM shops ORDER BY position, name")
    fun observeShops(): Flow<List<ShopEntity>>

    @Query("SELECT * FROM shops WHERE enabled = 1 ORDER BY position, name")
    suspend fun enabledShops(): List<ShopEntity>

    @Insert
    suspend fun insertShop(item: ShopEntity): Long

    @Update
    suspend fun updateShop(item: ShopEntity)

    @Query("DELETE FROM shops WHERE id = :id")
    suspend fun deleteShop(id: Long)

    @Query("SELECT COUNT(*) FROM shops")
    suspend fun shopCount(): Int

    @Query("SELECT * FROM app_settings")
    fun observeSettings(): Flow<List<AppSettingEntity>>

    @Query("SELECT value FROM app_settings WHERE key = :key")
    suspend fun setting(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetting(item: AppSettingEntity)
}

@Dao
interface AuthorDao {
    @Query("SELECT * FROM authors ORDER BY lastName, firstName")
    fun observeAll(): Flow<List<AuthorEntity>>

    @Query("SELECT * FROM authors WHERE id = :id")
    suspend fun getById(id: Long): AuthorEntity?

    @Query(
        """
        SELECT * FROM authors
        WHERE lastName = :lastName AND firstName = :firstName
        LIMIT 1
        """,
    )
    suspend fun findByName(lastName: String, firstName: String): AuthorEntity?

    @Insert
    suspend fun insert(item: AuthorEntity): Long

    @Update
    suspend fun update(item: AuthorEntity)
}

@Dao
interface WorkDao {
    @Query("SELECT * FROM works WHERE id = :id")
    suspend fun getById(id: Long): WorkEntity?

    @Query("SELECT * FROM works WHERE title = :title LIMIT 1")
    suspend fun findByTitle(title: String): WorkEntity?

    @Insert
    suspend fun insert(item: WorkEntity): Long

    @Update
    suspend fun update(item: WorkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuthors(items: List<WorkAuthorEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGenres(items: List<WorkGenreEntity>)

    @Query("DELETE FROM work_authors WHERE workId = :workId")
    suspend fun clearAuthors(workId: Long)

    @Query("DELETE FROM work_genres WHERE workId = :workId")
    suspend fun clearGenres(workId: Long)

    @Query("SELECT * FROM work_authors WHERE workId = :workId")
    suspend fun authorsForWork(workId: Long): List<WorkAuthorEntity>

    @Query("SELECT * FROM work_genres WHERE workId = :workId")
    suspend fun genresForWork(workId: Long): List<WorkGenreEntity>

    @Query("SELECT * FROM works")
    fun observeAll(): Flow<List<WorkEntity>>

    @Query("SELECT * FROM work_authors")
    fun observeAuthors(): Flow<List<WorkAuthorEntity>>

    @Query("SELECT * FROM work_genres")
    fun observeGenres(): Flow<List<WorkGenreEntity>>
}

@Dao
interface BookDao {
    @Query("SELECT * FROM books ORDER BY title")
    fun observeAll(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE id = :id")
    fun observeById(id: Long): Flow<BookEntity?>

    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun getById(id: Long): BookEntity?

    @Query("SELECT * FROM books WHERE isbn = :isbn LIMIT 1")
    suspend fun findByIsbn(isbn: String): BookEntity?

    @Insert
    suspend fun insert(item: BookEntity): Long

    @Update
    suspend fun update(item: BookEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookWorks(items: List<BookWorkEntity>)

    @Query("DELETE FROM book_works WHERE bookId = :bookId")
    suspend fun clearBookWorks(bookId: Long)

    @Query("SELECT * FROM book_works WHERE bookId = :bookId ORDER BY position")
    suspend fun worksForBook(bookId: Long): List<BookWorkEntity>

    @Query("SELECT * FROM book_works WHERE workId = :workId")
    suspend fun booksForWork(workId: Long): List<BookWorkEntity>

    @Query("SELECT * FROM book_works")
    fun observeBookWorks(): Flow<List<BookWorkEntity>>
}

@Dao
interface SeriesDao {
    @Query("SELECT * FROM series ORDER BY name")
    fun observeAll(): Flow<List<SeriesEntity>>

    @Insert
    suspend fun insert(item: SeriesEntity): Long

    @Query("SELECT * FROM series WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): SeriesEntity?

    @Query("SELECT * FROM series WHERE id = :id")
    suspend fun getById(id: Long): SeriesEntity?

    @Query("SELECT * FROM series_entries WHERE seriesId = :seriesId ORDER BY sequenceNumber, id")
    suspend fun entriesForSeries(seriesId: Long): List<SeriesEntryEntity>

    @Insert
    suspend fun insertEntry(item: SeriesEntryEntity): Long

    @Query("SELECT * FROM series_entries WHERE bookId = :bookId OR workId IN (:workIds)")
    suspend fun entriesForBook(bookId: Long, workIds: List<Long>): List<SeriesEntryEntity>

    @Query("SELECT * FROM series_entries")
    fun observeEntries(): Flow<List<SeriesEntryEntity>>
}

@Dao
interface ReadingDao {
    @Query("SELECT * FROM reading_records")
    fun observeAll(): Flow<List<ReadingRecordEntity>>

    @Query("SELECT * FROM reading_records WHERE workId = :workId ORDER BY id DESC LIMIT 1")
    suspend fun latestForWork(workId: Long): ReadingRecordEntity?

    @Query("SELECT * FROM reading_records WHERE bookId = :bookId ORDER BY id DESC LIMIT 1")
    suspend fun latestForBook(bookId: Long): ReadingRecordEntity?

    @Insert
    suspend fun insert(item: ReadingRecordEntity): Long

    @Update
    suspend fun update(item: ReadingRecordEntity)
}

@Dao
interface WishlistDao {
    @Query("SELECT * FROM wishlist_items WHERE isPurchased = 0 ORDER BY priority DESC, addedAt DESC")
    fun observeOpen(): Flow<List<WishlistItemEntity>>

    @Query("SELECT * FROM wishlist_items WHERE isbn = :isbn AND isPurchased = 0 LIMIT 1")
    suspend fun findOpenByIsbn(isbn: String): WishlistItemEntity?

    @Insert
    suspend fun insert(item: WishlistItemEntity): Long

    @Update
    suspend fun update(item: WishlistItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuthors(items: List<WishlistAuthorEntity>)

    @Query("SELECT * FROM wishlist_authors")
    fun observeAuthors(): Flow<List<WishlistAuthorEntity>>

    @Query("SELECT * FROM wishlist_items WHERE id = :id")
    suspend fun getById(id: Long): WishlistItemEntity?

    @Query("SELECT * FROM price_quotes WHERE wishlistItemId = :itemId ORDER BY priceRub IS NULL, priceRub, shopName")
    fun observeQuotes(itemId: Long): Flow<List<PriceQuoteEntity>>

    @Query("SELECT * FROM price_quotes")
    fun observeAllQuotes(): Flow<List<PriceQuoteEntity>>

    @Query("DELETE FROM price_quotes WHERE wishlistItemId = :itemId")
    suspend fun clearQuotes(itemId: Long)

    @Insert
    suspend fun insertQuote(item: PriceQuoteEntity): Long
}

@Dao
interface PeopleDao {
    @Query("SELECT * FROM people ORDER BY name")
    fun observeAll(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM people WHERE id = :id")
    fun observeById(id: Long): Flow<PersonEntity?>

    @Query("SELECT * FROM people WHERE id = :id")
    suspend fun getById(id: Long): PersonEntity?

    @Query("SELECT * FROM people WHERE isOwner = 1 LIMIT 1")
    fun observeOwner(): Flow<PersonEntity?>

    @Query("SELECT * FROM people WHERE isOwner = 1 LIMIT 1")
    suspend fun getOwner(): PersonEntity?

    @Insert
    suspend fun insert(item: PersonEntity): Long

    @Update
    suspend fun update(item: PersonEntity)
}

@Dao
interface LoanDao {
    @Query("SELECT * FROM loans ORDER BY lentAt DESC")
    fun observeAll(): Flow<List<LoanEntity>>

    @Query("SELECT * FROM loans WHERE returnedAt IS NULL ORDER BY lentAt DESC")
    fun observeOpen(): Flow<List<LoanEntity>>

    @Query("SELECT * FROM loans WHERE bookId = :bookId ORDER BY lentAt DESC")
    fun observeForBook(bookId: Long): Flow<List<LoanEntity>>

    @Query("SELECT * FROM loans WHERE personId = :personId ORDER BY lentAt DESC")
    fun observeForPerson(personId: Long): Flow<List<LoanEntity>>

    @Query("SELECT * FROM loans WHERE bookId = :bookId AND returnedAt IS NULL LIMIT 1")
    suspend fun openForBook(bookId: Long): LoanEntity?

    @Insert
    suspend fun insert(item: LoanEntity): Long

    @Update
    suspend fun update(item: LoanEntity)
}

@Dao
interface ReviewDao {
    @Query("SELECT * FROM rating_criteria ORDER BY position, id")
    fun observeCriteria(): Flow<List<RatingCriterionEntity>>

    @Query("SELECT * FROM rating_criteria ORDER BY position, id")
    suspend fun criteria(): List<RatingCriterionEntity>

    @Insert
    suspend fun insertCriterion(item: RatingCriterionEntity): Long

    @Update
    suspend fun updateCriterion(item: RatingCriterionEntity)

    @Query("DELETE FROM rating_criteria WHERE id = :id")
    suspend fun deleteCriterion(id: Long)

    @Query("SELECT COUNT(*) FROM rating_criteria")
    suspend fun criterionCount(): Int

    @Query("SELECT * FROM work_ratings WHERE workId = :workId")
    suspend fun ratingsForWork(workId: Long): List<WorkRatingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRating(item: WorkRatingEntity)

    @Query("SELECT * FROM impressions WHERE workId = :workId ORDER BY createdAt DESC")
    suspend fun impressionsForWork(workId: Long): List<ImpressionEntity>

    @Insert
    suspend fun insertImpression(item: ImpressionEntity): Long

    @Update
    suspend fun updateImpression(item: ImpressionEntity)

    @Query("SELECT * FROM impressions WHERE id = :id")
    suspend fun impressionById(id: Long): ImpressionEntity?

    @Query("DELETE FROM impressions WHERE id = :id")
    suspend fun deleteImpression(id: Long)

    @Query("SELECT * FROM quotes WHERE workId = :workId ORDER BY id DESC")
    suspend fun quotesForWork(workId: Long): List<QuoteEntity>

    @Insert
    suspend fun insertQuote(item: QuoteEntity): Long

    @Update
    suspend fun updateQuote(item: QuoteEntity)

    @Query("SELECT * FROM quotes WHERE id = :id")
    suspend fun quoteById(id: Long): QuoteEntity?

    @Query("DELETE FROM quotes WHERE id = :id")
    suspend fun deleteQuote(id: Long)
}

data class BookCard(
    val book: BookEntity,
    val publisherName: String?,
    val authorNames: String,
    val seriesLabel: String?,
    val lentTo: String?,
    val readingLabel: String,
)
