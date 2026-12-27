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
    /** Подписывает на страны. */
    @Query("SELECT * FROM countries ORDER BY name")
    fun observeCountries(): Flow<List<CountryEntity>>

    /** Подписывает на языки. */
    @Query("SELECT * FROM languages ORDER BY name")
    fun observeLanguages(): Flow<List<LanguageEntity>>

    /** Подписывает на жанры. */
    @Query("SELECT * FROM genres ORDER BY name")
    fun observeGenres(): Flow<List<GenreEntity>>

    /** Подписывает на издательства. */
    @Query("SELECT * FROM publishers ORDER BY name")
    fun observePublishers(): Flow<List<PublisherEntity>>

    /** Читает все издательства. */
    @Query("SELECT * FROM publishers ORDER BY name")
    suspend fun allPublishers(): List<PublisherEntity>

    /** Добавляет страны в справочник. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCountries(items: List<CountryEntity>)

    /** Добавляет языки в справочник. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLanguages(items: List<LanguageEntity>)

    /** Добавляет связи с жанрами. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGenres(items: List<GenreEntity>)

    /** Добавляет издательство. */
    @Insert
    suspend fun insertPublisher(item: PublisherEntity): Long

    /** Ищет издательство по названию. */
    @Query("SELECT * FROM publishers WHERE name = :name LIMIT 1")
    suspend fun findPublisherByName(name: String): PublisherEntity?

    /** Ищет жанр по названию. */
    @Query("SELECT * FROM genres WHERE name = :name LIMIT 1")
    suspend fun findGenreByName(name: String): GenreEntity?

    /** Добавляет жанр. */
    @Insert
    suspend fun insertGenre(item: GenreEntity): Long

    /** Считает число стран в справочнике. */
    @Query("SELECT COUNT(*) FROM countries")
    suspend fun countryCount(): Int

    /** Читает жанр по идентификатору. */
    @Query("SELECT * FROM genres WHERE id = :id")
    suspend fun getGenre(id: Long): GenreEntity?

    /** Читает издательство по идентификатору. */
    @Query("SELECT * FROM publishers WHERE id = :id")
    suspend fun getPublisher(id: Long): PublisherEntity?

    /** Сохраняет издательство. */
    @Update
    suspend fun updatePublisher(item: PublisherEntity)

    /** Удаляет издательство. */
    @Query("DELETE FROM publishers WHERE id = :id")
    suspend fun deletePublisher(id: Long)

    /** Подписывает на магазины. */
    @Query("SELECT * FROM shops ORDER BY position, name")
    fun observeShops(): Flow<List<ShopEntity>>

    /** Читает включённые магазины. */
    @Query("SELECT * FROM shops WHERE enabled = 1 ORDER BY position, name")
    suspend fun enabledShops(): List<ShopEntity>

    /** Добавляет магазин. */
    @Insert
    suspend fun insertShop(item: ShopEntity): Long

    /** Сохраняет магазин. */
    @Update
    suspend fun updateShop(item: ShopEntity)

    /** Удаляет магазин. */
    @Query("DELETE FROM shops WHERE id = :id")
    suspend fun deleteShop(id: Long)

    /** Считает число магазинов. */
    @Query("SELECT COUNT(*) FROM shops")
    suspend fun shopCount(): Int

    /** Подписывает на настройки приложения. */
    @Query("SELECT * FROM app_settings")
    fun observeSettings(): Flow<List<AppSettingEntity>>

    /** Читает настройку приложения. */
    @Query("SELECT value FROM app_settings WHERE key = :key")
    suspend fun setting(key: String): String?

    /** Сохраняет настройку. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetting(item: AppSettingEntity)
}

@Dao
interface AuthorDao {
    /** Подписывает на все записи этой таблицы. */
    @Query("SELECT * FROM authors ORDER BY lastName, firstName")
    fun observeAll(): Flow<List<AuthorEntity>>

    /** Читает запись по идентификатору. */
    @Query("SELECT * FROM authors WHERE id = :id")
    suspend fun getById(id: Long): AuthorEntity?

    @Query(
        """
        SELECT * FROM authors
        WHERE lastName = :lastName AND firstName = :firstName
        LIMIT 1
        """,
    )
    /** Ищет запись по имени. */
    suspend fun findByName(lastName: String, firstName: String): AuthorEntity?

    @Insert
    suspend fun insert(item: AuthorEntity): Long

    /** Сохраняет запись. */
    @Update
    suspend fun update(item: AuthorEntity)
}

@Dao
interface WorkDao {
    /** Читает запись по идентификатору. */
    @Query("SELECT * FROM works WHERE id = :id")
    suspend fun getById(id: Long): WorkEntity?

    /** Ищет произведение по названию. */
    @Query("SELECT * FROM works WHERE title = :title LIMIT 1")
    suspend fun findByTitle(title: String): WorkEntity?

    /** Добавляет запись. */
    @Insert
    suspend fun insert(item: WorkEntity): Long

    /** Сохраняет запись. */
    @Update
    suspend fun update(item: WorkEntity)

    /** Удаляет произведение. */
    @Query("DELETE FROM works WHERE id = :id")
    suspend fun delete(id: Long)

    /** Добавляет связи с авторами. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuthors(items: List<WorkAuthorEntity>)

    /** Добавляет связи с жанрами. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGenres(items: List<WorkGenreEntity>)

    /** Удаляет связи произведения с авторами. */
    @Query("DELETE FROM work_authors WHERE workId = :workId")
    suspend fun clearAuthors(workId: Long)

    /** Удаляет связи произведения с жанрами. */
    @Query("DELETE FROM work_genres WHERE workId = :workId")
    suspend fun clearGenres(workId: Long)

    /** Возвращает авторов произведения. */
    @Query("SELECT * FROM work_authors WHERE workId = :workId")
    suspend fun authorsForWork(workId: Long): List<WorkAuthorEntity>

    /** Возвращает жанры произведения. */
    @Query("SELECT * FROM work_genres WHERE workId = :workId")
    suspend fun genresForWork(workId: Long): List<WorkGenreEntity>

    /** Подписывает на все записи этой таблицы. */
    @Query("SELECT * FROM works")
    fun observeAll(): Flow<List<WorkEntity>>

    /** Подписывает на список авторов. */
    @Query("SELECT * FROM work_authors")
    fun observeAuthors(): Flow<List<WorkAuthorEntity>>

    /** Подписывает на жанры. */
    @Query("SELECT * FROM work_genres")
    fun observeGenres(): Flow<List<WorkGenreEntity>>
}

@Dao
interface BookDao {
    /** Подписывает на все записи этой таблицы. */
    @Query("SELECT * FROM books ORDER BY title")
    fun observeAll(): Flow<List<BookEntity>>

    /** Подписывает на уже указанные места хранения книг. */
    @Query("SELECT DISTINCT location FROM books WHERE location IS NOT NULL AND TRIM(location) != '' ORDER BY location")
    fun observeLocations(): Flow<List<String>>

    /** Подписывает на одну запись по идентификатору. */
    @Query("SELECT * FROM books WHERE id = :id")
    fun observeById(id: Long): Flow<BookEntity?>

    /** Читает запись по идентификатору. */
    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun getById(id: Long): BookEntity?

    /** Ищет книгу или желание по ISBN. */
    @Query("SELECT * FROM books WHERE isbn = :isbn LIMIT 1")
    suspend fun findByIsbn(isbn: String): BookEntity?

    /** Возвращает книги выбранного издательства. */
    @Query("SELECT * FROM books WHERE publisherId = :publisherId ORDER BY title")
    suspend fun byPublisher(publisherId: Long): List<BookEntity>

    /** Переносит книги с одного издательства на другое. */
    @Query("UPDATE books SET publisherId = :toId, updatedAt = :updatedAt WHERE publisherId = :fromId")
    suspend fun reassignPublisher(fromId: Long, toId: Long, updatedAt: Long)

    /** Возвращает книги, карточка которых ещё не загружена. */
    @Query("SELECT * FROM books WHERE catalogPending = 1")
    suspend fun pendingCatalog(): List<BookEntity>

    /** Добавляет запись. */
    @Insert
    suspend fun insert(item: BookEntity): Long

    /** Сохраняет запись. */
    @Update
    suspend fun update(item: BookEntity)

    /** Удаляет книгу. */
    @Query("DELETE FROM books WHERE id = :id")
    suspend fun delete(id: Long)

    /** Добавляет связи книги с произведениями. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookWorks(items: List<BookWorkEntity>)

    /** Удаляет связи книги с произведениями. */
    @Query("DELETE FROM book_works WHERE bookId = :bookId")
    suspend fun clearBookWorks(bookId: Long)

    /** Удаляет одну связь книги с произведением. */
    @Query("DELETE FROM book_works WHERE bookId = :bookId AND workId = :workId")
    suspend fun deleteBookWork(bookId: Long, workId: Long)

    /** Возвращает произведения книги. */
    @Query("SELECT * FROM book_works WHERE bookId = :bookId ORDER BY position")
    suspend fun worksForBook(bookId: Long): List<BookWorkEntity>

    /** Возвращает связи произведения с книгами. */
    @Query("SELECT * FROM book_works WHERE workId = :workId")
    suspend fun booksForWork(workId: Long): List<BookWorkEntity>

    /** Подписывает на связи книг и произведений. */
    @Query("SELECT * FROM book_works")
    fun observeBookWorks(): Flow<List<BookWorkEntity>>
}

@Dao
interface SeriesDao {
    /** Подписывает на все записи этой таблицы. */
    @Query("SELECT * FROM series ORDER BY name")
    fun observeAll(): Flow<List<SeriesEntity>>

    /** Добавляет запись. */
    @Insert
    suspend fun insert(item: SeriesEntity): Long

    /** Ищет запись по имени. */
    @Query("SELECT * FROM series WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): SeriesEntity?

    /** Читает запись по идентификатору. */
    @Query("SELECT * FROM series WHERE id = :id")
    suspend fun getById(id: Long): SeriesEntity?

    /** Читает вхождения серии. */
    @Query("SELECT * FROM series_entries WHERE seriesId = :seriesId ORDER BY sequenceNumber, id")
    suspend fun entriesForSeries(seriesId: Long): List<SeriesEntryEntity>

    /** Добавляет вхождение в серию. */
    @Insert
    suspend fun insertEntry(item: SeriesEntryEntity): Long

    /** Удаляет вхождения книги в серии. */
    @Query("DELETE FROM series_entries WHERE bookId = :bookId")
    suspend fun deleteForBook(bookId: Long)

    /** Читает вхождения книги в серии. */
    @Query("SELECT * FROM series_entries WHERE bookId = :bookId OR workId IN (:workIds)")
    suspend fun entriesForBook(bookId: Long, workIds: List<Long>): List<SeriesEntryEntity>

    /** Подписывает на вхождения в серии. */
    @Query("SELECT * FROM series_entries")
    fun observeEntries(): Flow<List<SeriesEntryEntity>>
}

@Dao
interface ReadingDao {
    /** Подписывает на все записи этой таблицы. */
    @Query("SELECT * FROM reading_records")
    fun observeAll(): Flow<List<ReadingRecordEntity>>

    /** Читает последнюю запись чтения произведения. */
    @Query("SELECT * FROM reading_records WHERE workId = :workId ORDER BY id DESC LIMIT 1")
    suspend fun latestForWork(workId: Long): ReadingRecordEntity?

    /** Читает последнюю запись чтения книги. */
    @Query("SELECT * FROM reading_records WHERE bookId = :bookId ORDER BY id DESC LIMIT 1")
    suspend fun latestForBook(bookId: Long): ReadingRecordEntity?

    /** Добавляет запись. */
    @Insert
    suspend fun insert(item: ReadingRecordEntity): Long

    /** Сохраняет запись. */
    @Update
    suspend fun update(item: ReadingRecordEntity)

    /** Удаляет записи чтения книги. */
    @Query("DELETE FROM reading_records WHERE bookId = :bookId")
    suspend fun deleteForBook(bookId: Long)

    /** Удаляет записи чтения произведения. */
    @Query("DELETE FROM reading_records WHERE workId = :workId")
    suspend fun deleteForWork(workId: Long)
}

@Dao
interface WishlistDao {
    /** Подписывает на открытые записи. */
    @Query("SELECT * FROM wishlist_items WHERE isPurchased = 0 ORDER BY priority DESC, addedAt DESC")
    fun observeOpen(): Flow<List<WishlistItemEntity>>

    /** Ищет открытое желание по ISBN. */
    @Query("SELECT * FROM wishlist_items WHERE isbn = :isbn AND isPurchased = 0 LIMIT 1")
    suspend fun findOpenByIsbn(isbn: String): WishlistItemEntity?

    /** Добавляет запись. */
    @Insert
    suspend fun insert(item: WishlistItemEntity): Long

    /** Сохраняет запись. */
    @Update
    suspend fun update(item: WishlistItemEntity)

    /** Переносит желаемые книги с одного издательства на другое. */
    @Query("UPDATE wishlist_items SET publisherId = :toId, updatedAt = :updatedAt WHERE publisherId = :fromId")
    suspend fun reassignPublisher(fromId: Long, toId: Long, updatedAt: Long)

    /** Добавляет связи с авторами. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuthors(items: List<WishlistAuthorEntity>)

    /** Подписывает на список авторов. */
    @Query("SELECT * FROM wishlist_authors")
    fun observeAuthors(): Flow<List<WishlistAuthorEntity>>

    /** Читает запись по идентификатору. */
    @Query("SELECT * FROM wishlist_items WHERE id = :id")
    suspend fun getById(id: Long): WishlistItemEntity?

    /** Подписывает на цены одной желаемой книги. */
    @Query("SELECT * FROM price_quotes WHERE wishlistItemId = :itemId ORDER BY priceRub IS NULL, priceRub, shopName")
    fun observeQuotes(itemId: Long): Flow<List<PriceQuoteEntity>>

    /** Подписывает на все найденные цены. */
    @Query("SELECT * FROM price_quotes")
    fun observeAllQuotes(): Flow<List<PriceQuoteEntity>>

    /** Удаляет цены желаемой книги. */
    @Query("DELETE FROM price_quotes WHERE wishlistItemId = :itemId")
    suspend fun clearQuotes(itemId: Long)

    /** Добавляет найденную цену. */
    @Insert
    suspend fun insertQuote(item: PriceQuoteEntity): Long
}

@Dao
interface PeopleDao {
    /** Подписывает на все записи этой таблицы. */
    @Query("SELECT * FROM people ORDER BY name")
    fun observeAll(): Flow<List<PersonEntity>>

    /** Подписывает на одну запись по идентификатору. */
    @Query("SELECT * FROM people WHERE id = :id")
    fun observeById(id: Long): Flow<PersonEntity?>

    /** Читает запись по идентификатору. */
    @Query("SELECT * FROM people WHERE id = :id")
    suspend fun getById(id: Long): PersonEntity?

    /** Подписывает на профиль владельца. */
    @Query("SELECT * FROM people WHERE isOwner = 1 LIMIT 1")
    fun observeOwner(): Flow<PersonEntity?>

    /** Читает профиль владельца. */
    @Query("SELECT * FROM people WHERE isOwner = 1 LIMIT 1")
    suspend fun getOwner(): PersonEntity?

    /** Добавляет запись. */
    @Insert
    suspend fun insert(item: PersonEntity): Long

    /** Сохраняет запись. */
    @Update
    suspend fun update(item: PersonEntity)
}

@Dao
interface LoanDao {
    /** Подписывает на все записи этой таблицы. */
    @Query("SELECT * FROM loans ORDER BY lentAt DESC")
    fun observeAll(): Flow<List<LoanEntity>>

    /** Подписывает на открытые записи. */
    @Query("SELECT * FROM loans WHERE returnedAt IS NULL ORDER BY lentAt DESC")
    fun observeOpen(): Flow<List<LoanEntity>>

    /** Подписывает на выдачи одной книги. */
    @Query("SELECT * FROM loans WHERE bookId = :bookId ORDER BY lentAt DESC")
    fun observeForBook(bookId: Long): Flow<List<LoanEntity>>

    /** Подписывает на выдачи одного человека. */
    @Query("SELECT * FROM loans WHERE personId = :personId ORDER BY lentAt DESC")
    fun observeForPerson(personId: Long): Flow<List<LoanEntity>>

    /** Читает открытую выдачу книги. */
    @Query("SELECT * FROM loans WHERE bookId = :bookId AND returnedAt IS NULL LIMIT 1")
    suspend fun openForBook(bookId: Long): LoanEntity?

    /** Добавляет запись. */
    @Insert
    suspend fun insert(item: LoanEntity): Long

    /** Сохраняет запись. */
    @Update
    suspend fun update(item: LoanEntity)

    /** Удаляет выдачи книги. */
    @Query("DELETE FROM loans WHERE bookId = :bookId")
    suspend fun deleteForBook(bookId: Long)
}

@Dao
interface ReviewDao {
    /** Подписывает на параметры оценки. */
    @Query("SELECT * FROM rating_criteria ORDER BY position, id")
    fun observeCriteria(): Flow<List<RatingCriterionEntity>>

    /** Возвращает параметры оценки. */
    @Query("SELECT * FROM rating_criteria ORDER BY position, id")
    suspend fun criteria(): List<RatingCriterionEntity>

    /** Читает параметр оценки по идентификатору. */
    @Query("SELECT * FROM rating_criteria WHERE id = :id")
    suspend fun criterion(id: Long): RatingCriterionEntity?

    /** Считает оценки, поставленные по параметру. */
    @Query("SELECT COUNT(*) FROM work_ratings WHERE criterionId = :criterionId")
    suspend fun ratingCount(criterionId: Long): Int

    /** Добавляет параметр оценки. */
    @Insert
    suspend fun insertCriterion(item: RatingCriterionEntity): Long

    /** Сохраняет параметр оценки. */
    @Update
    suspend fun updateCriterion(item: RatingCriterionEntity)

    /** Удаляет параметр оценки. */
    @Query("DELETE FROM rating_criteria WHERE id = :id")
    suspend fun deleteCriterion(id: Long)

    /** Считает число параметров оценки. */
    @Query("SELECT COUNT(*) FROM rating_criteria")
    suspend fun criterionCount(): Int

    /** Возвращает оценки произведения. */
    @Query("SELECT * FROM work_ratings WHERE workId = :workId")
    suspend fun ratingsForWork(workId: Long): List<WorkRatingEntity>

    /** Сохраняет оценку произведения. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRating(item: WorkRatingEntity)

    /** Возвращает впечатления о произведении. */
    @Query("SELECT * FROM impressions WHERE workId = :workId ORDER BY createdAt DESC")
    suspend fun impressionsForWork(workId: Long): List<ImpressionEntity>

    /** Добавляет впечатление. */
    @Insert
    suspend fun insertImpression(item: ImpressionEntity): Long

    /** Изменяет текст впечатления. */
    @Update
    suspend fun updateImpression(item: ImpressionEntity)

    /** Читает впечатление по идентификатору. */
    @Query("SELECT * FROM impressions WHERE id = :id")
    suspend fun impressionById(id: Long): ImpressionEntity?

    /** Удаляет впечатление. */
    @Query("DELETE FROM impressions WHERE id = :id")
    suspend fun deleteImpression(id: Long)

    /** Возвращает цитаты произведения. */
    @Query("SELECT * FROM quotes WHERE workId = :workId ORDER BY id DESC")
    suspend fun quotesForWork(workId: Long): List<QuoteEntity>

    /** Добавляет найденную цену. */
    @Insert
    suspend fun insertQuote(item: QuoteEntity): Long

    /** Изменяет цитату. */
    @Update
    suspend fun updateQuote(item: QuoteEntity)

    /** Читает цитату по идентификатору. */
    @Query("SELECT * FROM quotes WHERE id = :id")
    suspend fun quoteById(id: Long): QuoteEntity?

    /** Удаляет цитату. */
    @Query("DELETE FROM quotes WHERE id = :id")
    suspend fun deleteQuote(id: Long)

    /** Удаляет оценки произведения. */
    @Query("DELETE FROM work_ratings WHERE workId = :workId")
    suspend fun deleteRatingsForWork(workId: Long)

    /** Удаляет впечатления произведения. */
    @Query("DELETE FROM impressions WHERE workId = :workId")
    suspend fun deleteImpressionsForWork(workId: Long)

    /** Удаляет цитаты произведения. */
    @Query("DELETE FROM quotes WHERE workId = :workId")
    suspend fun deleteQuotesForWork(workId: Long)
}

data class BookCard(
    val book: BookEntity,
    val publisherName: String?,
    val authorNames: String,
    val seriesLabel: String?,
    val lentTo: String?,
    val readingLabel: String,
)
