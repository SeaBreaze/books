package app.homelibrary.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface SyncDao {
    /** Читает жанры для синхронизации. */
    @Query("SELECT * FROM genres")
    suspend fun genres(): List<GenreEntity>

    /** Ищет запись синхронизации по syncId. */
    @Query("SELECT * FROM genres WHERE syncId = :syncId LIMIT 1")
    suspend fun genreBySyncId(syncId: String): GenreEntity?

    /** Добавляет жанр. */
    @Insert
    suspend fun insertGenre(item: GenreEntity): Long

    /** Сохраняет запись. */
    @Update
    suspend fun updateGenre(item: GenreEntity)

    /** Удаляет запись. */
    @Query("DELETE FROM genres WHERE syncId = :syncId")
    suspend fun deleteGenre(syncId: String)

    /** Читает издательства для синхронизации. */
    @Query("SELECT * FROM publishers")
    suspend fun publishers(): List<PublisherEntity>

    /** Ищет запись синхронизации по syncId. */
    @Query("SELECT * FROM publishers WHERE syncId = :syncId LIMIT 1")
    suspend fun publisherBySyncId(syncId: String): PublisherEntity?

    /** Сохраняет издательство. */
    @Update
    suspend fun updatePublisher(item: PublisherEntity)

    /** Удаляет запись. */
    @Query("DELETE FROM publishers WHERE syncId = :syncId")
    suspend fun deletePublisher(syncId: String)

    /** Читает авторов для синхронизации. */
    @Query("SELECT * FROM authors")
    suspend fun authors(): List<AuthorEntity>

    /** Ищет запись синхронизации по syncId. */
    @Query("SELECT * FROM authors WHERE syncId = :syncId LIMIT 1")
    suspend fun authorBySyncId(syncId: String): AuthorEntity?

    /** Добавляет запись синхронизации. */
    @Insert
    suspend fun insertAuthor(item: AuthorEntity): Long

    /** Сохраняет запись. */
    @Update
    suspend fun updateAuthor(item: AuthorEntity)

    /** Удаляет запись. */
    @Query("DELETE FROM authors WHERE syncId = :syncId")
    suspend fun deleteAuthor(syncId: String)

    /** Читает произведения для синхронизации. */
    @Query("SELECT * FROM works")
    suspend fun works(): List<WorkEntity>

    /** Ищет запись синхронизации по syncId. */
    @Query("SELECT * FROM works WHERE syncId = :syncId LIMIT 1")
    suspend fun workBySyncId(syncId: String): WorkEntity?

    /** Добавляет запись синхронизации. */
    @Insert
    suspend fun insertWork(item: WorkEntity): Long

    /** Сохраняет запись. */
    @Update
    suspend fun updateWork(item: WorkEntity)

    /** Удаляет запись. */
    @Query("DELETE FROM works WHERE syncId = :syncId")
    suspend fun deleteWork(syncId: String)

    /** Читает связи произведений и авторов для синхронизации. */
    @Query("SELECT * FROM work_authors")
    suspend fun workAuthors(): List<WorkAuthorEntity>

    /** Ищет запись синхронизации по syncId. */
    @Query("SELECT * FROM work_authors WHERE syncId = :syncId LIMIT 1")
    suspend fun workAuthorBySyncId(syncId: String): WorkAuthorEntity?

    /** Создаёт или обновляет запись. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkAuthor(item: WorkAuthorEntity)

    /** Удаляет запись. */
    @Query("DELETE FROM work_authors WHERE syncId = :syncId")
    suspend fun deleteWorkAuthor(syncId: String)

    /** Читает связи произведений и жанров для синхронизации. */
    @Query("SELECT * FROM work_genres")
    suspend fun workGenres(): List<WorkGenreEntity>

    /** Ищет запись синхронизации по syncId. */
    @Query("SELECT * FROM work_genres WHERE syncId = :syncId LIMIT 1")
    suspend fun workGenreBySyncId(syncId: String): WorkGenreEntity?

    /** Создаёт или обновляет запись. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkGenre(item: WorkGenreEntity)

    /** Удаляет запись. */
    @Query("DELETE FROM work_genres WHERE syncId = :syncId")
    suspend fun deleteWorkGenre(syncId: String)

    /** Читает книги для синхронизации. */
    @Query("SELECT * FROM books")
    suspend fun books(): List<BookEntity>

    /** Ищет запись синхронизации по syncId. */
    @Query("SELECT * FROM books WHERE syncId = :syncId LIMIT 1")
    suspend fun bookBySyncId(syncId: String): BookEntity?

    /** Добавляет запись синхронизации. */
    @Insert
    suspend fun insertBook(item: BookEntity): Long

    /** Сохраняет запись. */
    @Update
    suspend fun updateBook(item: BookEntity)

    /** Удаляет запись. */
    @Query("DELETE FROM books WHERE syncId = :syncId")
    suspend fun deleteBook(syncId: String)

    /** Читает связи книг и произведений для синхронизации. */
    @Query("SELECT * FROM book_works")
    suspend fun bookWorks(): List<BookWorkEntity>

    /** Ищет запись синхронизации по syncId. */
    @Query("SELECT * FROM book_works WHERE syncId = :syncId LIMIT 1")
    suspend fun bookWorkBySyncId(syncId: String): BookWorkEntity?

    /** Создаёт или обновляет запись. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookWork(item: BookWorkEntity)

    /** Удаляет запись. */
    @Query("DELETE FROM book_works WHERE syncId = :syncId")
    suspend fun deleteBookWork(syncId: String)

    /** Читает серии для синхронизации. */
    @Query("SELECT * FROM series")
    suspend fun series(): List<SeriesEntity>

    /** Ищет запись синхронизации по syncId. */
    @Query("SELECT * FROM series WHERE syncId = :syncId LIMIT 1")
    suspend fun seriesBySyncId(syncId: String): SeriesEntity?

    /** Добавляет запись. */
    @Insert
    suspend fun insertSeries(item: SeriesEntity): Long

    /** Сохраняет запись. */
    @Update
    suspend fun updateSeries(item: SeriesEntity)

    /** Удаляет запись. */
    @Query("DELETE FROM series WHERE syncId = :syncId")
    suspend fun deleteSeries(syncId: String)

    /** Возвращает книги серии. */
    @Query("SELECT * FROM series_entries")
    suspend fun seriesEntries(): List<SeriesEntryEntity>

    /** Ищет запись синхронизации по syncId. */
    @Query("SELECT * FROM series_entries WHERE syncId = :syncId LIMIT 1")
    suspend fun seriesEntryBySyncId(syncId: String): SeriesEntryEntity?

    /** Добавляет запись синхронизации. */
    @Insert
    suspend fun insertSeriesEntry(item: SeriesEntryEntity): Long

    /** Сохраняет запись. */
    @Update
    suspend fun updateSeriesEntry(item: SeriesEntryEntity)

    /** Удаляет запись. */
    @Query("DELETE FROM series_entries WHERE syncId = :syncId")
    suspend fun deleteSeriesEntry(syncId: String)

    /** Читает записи чтения для синхронизации. */
    @Query("SELECT * FROM reading_records")
    suspend fun reading(): List<ReadingRecordEntity>

    /** Ищет запись синхронизации по syncId. */
    @Query("SELECT * FROM reading_records WHERE syncId = :syncId LIMIT 1")
    suspend fun readingBySyncId(syncId: String): ReadingRecordEntity?

    /** Добавляет запись синхронизации. */
    @Insert
    suspend fun insertReading(item: ReadingRecordEntity): Long

    /** Сохраняет запись. */
    @Update
    suspend fun updateReading(item: ReadingRecordEntity)

    /** Удаляет запись. */
    @Query("DELETE FROM reading_records WHERE syncId = :syncId")
    suspend fun deleteReading(syncId: String)

    /** Читает желания для синхронизации. */
    @Query("SELECT * FROM wishlist_items")
    suspend fun wishlist(): List<WishlistItemEntity>

    /** Ищет запись синхронизации по syncId. */
    @Query("SELECT * FROM wishlist_items WHERE syncId = :syncId LIMIT 1")
    suspend fun wishlistBySyncId(syncId: String): WishlistItemEntity?

    /** Добавляет запись синхронизации. */
    @Insert
    suspend fun insertWishlist(item: WishlistItemEntity): Long

    /** Сохраняет запись. */
    @Update
    suspend fun updateWishlist(item: WishlistItemEntity)

    /** Удаляет запись. */
    @Query("DELETE FROM wishlist_items WHERE syncId = :syncId")
    suspend fun deleteWishlist(syncId: String)

    /** Читает авторов желаний для синхронизации. */
    @Query("SELECT * FROM wishlist_authors")
    suspend fun wishlistAuthors(): List<WishlistAuthorEntity>

    /** Ищет запись синхронизации по syncId. */
    @Query("SELECT * FROM wishlist_authors WHERE syncId = :syncId LIMIT 1")
    suspend fun wishlistAuthorBySyncId(syncId: String): WishlistAuthorEntity?

    /** Создаёт или обновляет запись. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWishlistAuthor(item: WishlistAuthorEntity)

    /** Удаляет запись. */
    @Query("DELETE FROM wishlist_authors WHERE syncId = :syncId")
    suspend fun deleteWishlistAuthor(syncId: String)

    /** Читает людей для синхронизации. */
    @Query("SELECT * FROM people")
    suspend fun people(): List<PersonEntity>

    /** Ищет запись синхронизации по syncId. */
    @Query("SELECT * FROM people WHERE syncId = :syncId LIMIT 1")
    suspend fun personBySyncId(syncId: String): PersonEntity?

    /** Добавляет запись синхронизации. */
    @Insert
    suspend fun insertPerson(item: PersonEntity): Long

    /** Сохраняет карточку человека. */
    @Update
    suspend fun updatePerson(item: PersonEntity)

    /** Удаляет запись. */
    @Query("DELETE FROM people WHERE syncId = :syncId")
    suspend fun deletePerson(syncId: String)

    /** Читает выдачи для синхронизации. */
    @Query("SELECT * FROM loans")
    suspend fun loans(): List<LoanEntity>

    /** Ищет запись синхронизации по syncId. */
    @Query("SELECT * FROM loans WHERE syncId = :syncId LIMIT 1")
    suspend fun loanBySyncId(syncId: String): LoanEntity?

    /** Добавляет запись синхронизации. */
    @Insert
    suspend fun insertLoan(item: LoanEntity): Long

    /** Сохраняет запись. */
    @Update
    suspend fun updateLoan(item: LoanEntity)

    /** Удаляет запись. */
    @Query("DELETE FROM loans WHERE syncId = :syncId")
    suspend fun deleteLoan(syncId: String)

    /** Возвращает параметры оценки. */
    @Query("SELECT * FROM rating_criteria")
    suspend fun criteria(): List<RatingCriterionEntity>

    /** Ищет запись синхронизации по syncId. */
    @Query("SELECT * FROM rating_criteria WHERE syncId = :syncId LIMIT 1")
    suspend fun criterionBySyncId(syncId: String): RatingCriterionEntity?

    /** Ищет запись по имени или syncId. */
    @Query("SELECT * FROM rating_criteria WHERE name = :name LIMIT 1")
    suspend fun criterionByName(name: String): RatingCriterionEntity?

    /** Добавляет параметр оценки. */
    @Insert
    suspend fun insertCriterion(item: RatingCriterionEntity): Long

    /** Сохраняет параметр оценки. */
    @Update
    suspend fun updateCriterion(item: RatingCriterionEntity)

    /** Удаляет параметр оценки. */
    @Query("DELETE FROM rating_criteria WHERE syncId = :syncId")
    suspend fun deleteCriterion(syncId: String)

    /** Читает оценки для синхронизации. */
    @Query("SELECT * FROM work_ratings")
    suspend fun ratings(): List<WorkRatingEntity>

    /** Ищет запись синхронизации по syncId. */
    @Query("SELECT * FROM work_ratings WHERE syncId = :syncId LIMIT 1")
    suspend fun ratingBySyncId(syncId: String): WorkRatingEntity?

    /** Сохраняет оценку произведения. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRating(item: WorkRatingEntity)

    /** Удаляет запись. */
    @Query("DELETE FROM work_ratings WHERE syncId = :syncId")
    suspend fun deleteRating(syncId: String)

    /** Читает впечатления для синхронизации. */
    @Query("SELECT * FROM impressions")
    suspend fun impressions(): List<ImpressionEntity>

    /** Ищет запись синхронизации по syncId. */
    @Query("SELECT * FROM impressions WHERE syncId = :syncId LIMIT 1")
    suspend fun impressionBySyncId(syncId: String): ImpressionEntity?

    /** Добавляет впечатление. */
    @Insert
    suspend fun insertImpression(item: ImpressionEntity): Long

    /** Изменяет текст впечатления. */
    @Update
    suspend fun updateImpression(item: ImpressionEntity)

    /** Удаляет впечатление. */
    @Query("DELETE FROM impressions WHERE syncId = :syncId")
    suspend fun deleteImpression(syncId: String)

    /** Читает цитаты для синхронизации. */
    @Query("SELECT * FROM quotes")
    suspend fun quotes(): List<QuoteEntity>

    /** Ищет запись синхронизации по syncId. */
    @Query("SELECT * FROM quotes WHERE syncId = :syncId LIMIT 1")
    suspend fun quoteBySyncId(syncId: String): QuoteEntity?

    /** Добавляет найденную цену. */
    @Insert
    suspend fun insertQuote(item: QuoteEntity): Long

    /** Изменяет цитату. */
    @Update
    suspend fun updateQuote(item: QuoteEntity)

    /** Удаляет цитату. */
    @Query("DELETE FROM quotes WHERE syncId = :syncId")
    suspend fun deleteQuote(syncId: String)

    /** Читает магазины для синхронизации. */
    @Query("SELECT * FROM shops")
    suspend fun shops(): List<ShopEntity>

    /** Ищет запись синхронизации по syncId. */
    @Query("SELECT * FROM shops WHERE syncId = :syncId LIMIT 1")
    suspend fun shopBySyncId(syncId: String): ShopEntity?

    /** Ищет запись по имени или syncId. */
    @Query("SELECT * FROM shops WHERE name = :name LIMIT 1")
    suspend fun shopByName(name: String): ShopEntity?

    /** Добавляет магазин. */
    @Insert
    suspend fun insertShop(item: ShopEntity): Long

    /** Сохраняет магазин. */
    @Update
    suspend fun updateShop(item: ShopEntity)

    /** Удаляет магазин. */
    @Query("DELETE FROM shops WHERE syncId = :syncId")
    suspend fun deleteShop(syncId: String)

    /** Читает настройки для синхронизации. */
    @Query("SELECT * FROM app_settings")
    suspend fun settings(): List<AppSettingEntity>

    /** Сохраняет настройку. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetting(item: AppSettingEntity)

    /** Читает удаления для синхронизации. */
    @Query("SELECT * FROM sync_tombstones")
    suspend fun tombstones(): List<SyncTombstoneEntity>

    /** Создаёт или обновляет запись. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTombstone(item: SyncTombstoneEntity)

    /** Удаляет запись. */
    @Query("DELETE FROM sync_tombstones WHERE entity = :entity AND syncId = :syncId")
    suspend fun deleteTombstone(entity: String, syncId: String)

    /** Читает прошлый снимок идентификаторов синхронизации. */
    @Query("SELECT * FROM sync_shadow")
    suspend fun shadow(): List<SyncShadowEntity>

    /** Создаёт или обновляет запись. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShadow(item: SyncShadowEntity)

    /** Удаляет запись. */
    @Query("DELETE FROM sync_shadow WHERE entity = :entity AND syncId = :syncId")
    suspend fun deleteShadow(entity: String, syncId: String)

    /** Очищает прошлый снимок идентификаторов синхронизации. */
    @Query("DELETE FROM sync_shadow")
    suspend fun clearShadow()
}
