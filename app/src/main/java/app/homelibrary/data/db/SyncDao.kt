package app.homelibrary.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface SyncDao {
    @Query("SELECT * FROM genres")
    suspend fun genres(): List<GenreEntity>

    @Query("SELECT * FROM genres WHERE syncId = :syncId LIMIT 1")
    suspend fun genreBySyncId(syncId: String): GenreEntity?

    @Insert
    suspend fun insertGenre(item: GenreEntity): Long

    @Update
    suspend fun updateGenre(item: GenreEntity)

    @Query("DELETE FROM genres WHERE syncId = :syncId")
    suspend fun deleteGenre(syncId: String)

    @Query("SELECT * FROM publishers")
    suspend fun publishers(): List<PublisherEntity>

    @Query("SELECT * FROM publishers WHERE syncId = :syncId LIMIT 1")
    suspend fun publisherBySyncId(syncId: String): PublisherEntity?

    @Update
    suspend fun updatePublisher(item: PublisherEntity)

    @Query("DELETE FROM publishers WHERE syncId = :syncId")
    suspend fun deletePublisher(syncId: String)

    @Query("SELECT * FROM authors")
    suspend fun authors(): List<AuthorEntity>

    @Query("SELECT * FROM authors WHERE syncId = :syncId LIMIT 1")
    suspend fun authorBySyncId(syncId: String): AuthorEntity?

    @Insert
    suspend fun insertAuthor(item: AuthorEntity): Long

    @Update
    suspend fun updateAuthor(item: AuthorEntity)

    @Query("DELETE FROM authors WHERE syncId = :syncId")
    suspend fun deleteAuthor(syncId: String)

    @Query("SELECT * FROM works")
    suspend fun works(): List<WorkEntity>

    @Query("SELECT * FROM works WHERE syncId = :syncId LIMIT 1")
    suspend fun workBySyncId(syncId: String): WorkEntity?

    @Insert
    suspend fun insertWork(item: WorkEntity): Long

    @Update
    suspend fun updateWork(item: WorkEntity)

    @Query("DELETE FROM works WHERE syncId = :syncId")
    suspend fun deleteWork(syncId: String)

    @Query("SELECT * FROM work_authors")
    suspend fun workAuthors(): List<WorkAuthorEntity>

    @Query("SELECT * FROM work_authors WHERE syncId = :syncId LIMIT 1")
    suspend fun workAuthorBySyncId(syncId: String): WorkAuthorEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkAuthor(item: WorkAuthorEntity)

    @Query("DELETE FROM work_authors WHERE syncId = :syncId")
    suspend fun deleteWorkAuthor(syncId: String)

    @Query("SELECT * FROM work_genres")
    suspend fun workGenres(): List<WorkGenreEntity>

    @Query("SELECT * FROM work_genres WHERE syncId = :syncId LIMIT 1")
    suspend fun workGenreBySyncId(syncId: String): WorkGenreEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkGenre(item: WorkGenreEntity)

    @Query("DELETE FROM work_genres WHERE syncId = :syncId")
    suspend fun deleteWorkGenre(syncId: String)

    @Query("SELECT * FROM books")
    suspend fun books(): List<BookEntity>

    @Query("SELECT * FROM books WHERE syncId = :syncId LIMIT 1")
    suspend fun bookBySyncId(syncId: String): BookEntity?

    @Insert
    suspend fun insertBook(item: BookEntity): Long

    @Update
    suspend fun updateBook(item: BookEntity)

    @Query("DELETE FROM books WHERE syncId = :syncId")
    suspend fun deleteBook(syncId: String)

    @Query("SELECT * FROM book_works")
    suspend fun bookWorks(): List<BookWorkEntity>

    @Query("SELECT * FROM book_works WHERE syncId = :syncId LIMIT 1")
    suspend fun bookWorkBySyncId(syncId: String): BookWorkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookWork(item: BookWorkEntity)

    @Query("DELETE FROM book_works WHERE syncId = :syncId")
    suspend fun deleteBookWork(syncId: String)

    @Query("SELECT * FROM series")
    suspend fun series(): List<SeriesEntity>

    @Query("SELECT * FROM series WHERE syncId = :syncId LIMIT 1")
    suspend fun seriesBySyncId(syncId: String): SeriesEntity?

    @Insert
    suspend fun insertSeries(item: SeriesEntity): Long

    @Update
    suspend fun updateSeries(item: SeriesEntity)

    @Query("DELETE FROM series WHERE syncId = :syncId")
    suspend fun deleteSeries(syncId: String)

    @Query("SELECT * FROM series_entries")
    suspend fun seriesEntries(): List<SeriesEntryEntity>

    @Query("SELECT * FROM series_entries WHERE syncId = :syncId LIMIT 1")
    suspend fun seriesEntryBySyncId(syncId: String): SeriesEntryEntity?

    @Insert
    suspend fun insertSeriesEntry(item: SeriesEntryEntity): Long

    @Update
    suspend fun updateSeriesEntry(item: SeriesEntryEntity)

    @Query("DELETE FROM series_entries WHERE syncId = :syncId")
    suspend fun deleteSeriesEntry(syncId: String)

    @Query("SELECT * FROM reading_records")
    suspend fun reading(): List<ReadingRecordEntity>

    @Query("SELECT * FROM reading_records WHERE syncId = :syncId LIMIT 1")
    suspend fun readingBySyncId(syncId: String): ReadingRecordEntity?

    @Insert
    suspend fun insertReading(item: ReadingRecordEntity): Long

    @Update
    suspend fun updateReading(item: ReadingRecordEntity)

    @Query("DELETE FROM reading_records WHERE syncId = :syncId")
    suspend fun deleteReading(syncId: String)

    @Query("SELECT * FROM wishlist_items")
    suspend fun wishlist(): List<WishlistItemEntity>

    @Query("SELECT * FROM wishlist_items WHERE syncId = :syncId LIMIT 1")
    suspend fun wishlistBySyncId(syncId: String): WishlistItemEntity?

    @Insert
    suspend fun insertWishlist(item: WishlistItemEntity): Long

    @Update
    suspend fun updateWishlist(item: WishlistItemEntity)

    @Query("DELETE FROM wishlist_items WHERE syncId = :syncId")
    suspend fun deleteWishlist(syncId: String)

    @Query("SELECT * FROM wishlist_authors")
    suspend fun wishlistAuthors(): List<WishlistAuthorEntity>

    @Query("SELECT * FROM wishlist_authors WHERE syncId = :syncId LIMIT 1")
    suspend fun wishlistAuthorBySyncId(syncId: String): WishlistAuthorEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWishlistAuthor(item: WishlistAuthorEntity)

    @Query("DELETE FROM wishlist_authors WHERE syncId = :syncId")
    suspend fun deleteWishlistAuthor(syncId: String)

    @Query("SELECT * FROM people")
    suspend fun people(): List<PersonEntity>

    @Query("SELECT * FROM people WHERE syncId = :syncId LIMIT 1")
    suspend fun personBySyncId(syncId: String): PersonEntity?

    @Insert
    suspend fun insertPerson(item: PersonEntity): Long

    @Update
    suspend fun updatePerson(item: PersonEntity)

    @Query("DELETE FROM people WHERE syncId = :syncId")
    suspend fun deletePerson(syncId: String)

    @Query("SELECT * FROM loans")
    suspend fun loans(): List<LoanEntity>

    @Query("SELECT * FROM loans WHERE syncId = :syncId LIMIT 1")
    suspend fun loanBySyncId(syncId: String): LoanEntity?

    @Insert
    suspend fun insertLoan(item: LoanEntity): Long

    @Update
    suspend fun updateLoan(item: LoanEntity)

    @Query("DELETE FROM loans WHERE syncId = :syncId")
    suspend fun deleteLoan(syncId: String)

    @Query("SELECT * FROM rating_criteria")
    suspend fun criteria(): List<RatingCriterionEntity>

    @Query("SELECT * FROM rating_criteria WHERE syncId = :syncId LIMIT 1")
    suspend fun criterionBySyncId(syncId: String): RatingCriterionEntity?

    @Query("SELECT * FROM rating_criteria WHERE name = :name LIMIT 1")
    suspend fun criterionByName(name: String): RatingCriterionEntity?

    @Insert
    suspend fun insertCriterion(item: RatingCriterionEntity): Long

    @Update
    suspend fun updateCriterion(item: RatingCriterionEntity)

    @Query("DELETE FROM rating_criteria WHERE syncId = :syncId")
    suspend fun deleteCriterion(syncId: String)

    @Query("SELECT * FROM work_ratings")
    suspend fun ratings(): List<WorkRatingEntity>

    @Query("SELECT * FROM work_ratings WHERE syncId = :syncId LIMIT 1")
    suspend fun ratingBySyncId(syncId: String): WorkRatingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRating(item: WorkRatingEntity)

    @Query("DELETE FROM work_ratings WHERE syncId = :syncId")
    suspend fun deleteRating(syncId: String)

    @Query("SELECT * FROM impressions")
    suspend fun impressions(): List<ImpressionEntity>

    @Query("SELECT * FROM impressions WHERE syncId = :syncId LIMIT 1")
    suspend fun impressionBySyncId(syncId: String): ImpressionEntity?

    @Insert
    suspend fun insertImpression(item: ImpressionEntity): Long

    @Update
    suspend fun updateImpression(item: ImpressionEntity)

    @Query("DELETE FROM impressions WHERE syncId = :syncId")
    suspend fun deleteImpression(syncId: String)

    @Query("SELECT * FROM quotes")
    suspend fun quotes(): List<QuoteEntity>

    @Query("SELECT * FROM quotes WHERE syncId = :syncId LIMIT 1")
    suspend fun quoteBySyncId(syncId: String): QuoteEntity?

    @Insert
    suspend fun insertQuote(item: QuoteEntity): Long

    @Update
    suspend fun updateQuote(item: QuoteEntity)

    @Query("DELETE FROM quotes WHERE syncId = :syncId")
    suspend fun deleteQuote(syncId: String)

    @Query("SELECT * FROM shops")
    suspend fun shops(): List<ShopEntity>

    @Query("SELECT * FROM shops WHERE syncId = :syncId LIMIT 1")
    suspend fun shopBySyncId(syncId: String): ShopEntity?

    @Query("SELECT * FROM shops WHERE name = :name LIMIT 1")
    suspend fun shopByName(name: String): ShopEntity?

    @Insert
    suspend fun insertShop(item: ShopEntity): Long

    @Update
    suspend fun updateShop(item: ShopEntity)

    @Query("DELETE FROM shops WHERE syncId = :syncId")
    suspend fun deleteShop(syncId: String)

    @Query("SELECT * FROM app_settings")
    suspend fun settings(): List<AppSettingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetting(item: AppSettingEntity)

    @Query("SELECT * FROM sync_tombstones")
    suspend fun tombstones(): List<SyncTombstoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTombstone(item: SyncTombstoneEntity)

    @Query("DELETE FROM sync_tombstones WHERE entity = :entity AND syncId = :syncId")
    suspend fun deleteTombstone(entity: String, syncId: String)

    @Query("SELECT * FROM sync_shadow")
    suspend fun shadow(): List<SyncShadowEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShadow(item: SyncShadowEntity)

    @Query("DELETE FROM sync_shadow WHERE entity = :entity AND syncId = :syncId")
    suspend fun deleteShadow(entity: String, syncId: String)

    @Query("DELETE FROM sync_shadow")
    suspend fun clearShadow()
}
