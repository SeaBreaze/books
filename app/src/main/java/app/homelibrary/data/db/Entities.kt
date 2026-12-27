package app.homelibrary.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "countries")
data class CountryEntity(
    @PrimaryKey val code: String,
    val name: String,
)

@Entity(tableName = "languages")
data class LanguageEntity(
    @PrimaryKey val code: String,
    val name: String,
)

@Entity(tableName = "genres")
data class GenreEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(defaultValue = "") val syncId: String = "",
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

@Entity(tableName = "publishers")
data class PublisherEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val note: String? = null,
    val websiteUrl: String? = null,
    val searchUrlTemplate: String? = null,
    @ColumnInfo(defaultValue = "") val syncId: String = "",
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

@Entity(
    tableName = "authors",
    foreignKeys = [
        ForeignKey(
            entity = CountryEntity::class,
            parentColumns = ["code"],
            childColumns = ["countryCode"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = LanguageEntity::class,
            parentColumns = ["code"],
            childColumns = ["languageCode"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("lastName"), Index("countryCode"), Index("languageCode")],
)
data class AuthorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lastName: String,
    val firstName: String,
    val middleName: String? = null,
    val originalName: String? = null,
    val countryCode: String? = null,
    val languageCode: String? = null,
    val birthYear: Int? = null,
    val deathYear: Int? = null,
    val note: String? = null,
    val photoUri: String? = null,
    val bio: String? = null,
    val sourceUrl: String? = null,
    @ColumnInfo(defaultValue = "") val syncId: String = "",
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

@Entity(
    tableName = "works",
    foreignKeys = [
        ForeignKey(
            entity = LanguageEntity::class,
            parentColumns = ["code"],
            childColumns = ["languageCode"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("title"), Index("languageCode")],
)
data class WorkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val originalTitle: String? = null,
    val workType: String = WorkType.NOVEL,
    val languageCode: String? = null,
    val isTranslation: Boolean = false,
    val firstPublishedYear: Int? = null,
    val annotation: String? = null,
    val rating: Int? = null,
    val note: String? = null,
    val pageCount: Int? = null,
    @ColumnInfo(defaultValue = "") val syncId: String = "",
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

@Entity(
    tableName = "work_authors",
    primaryKeys = ["workId", "authorId", "role"],
    foreignKeys = [
        ForeignKey(
            entity = WorkEntity::class,
            parentColumns = ["id"],
            childColumns = ["workId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = AuthorEntity::class,
            parentColumns = ["id"],
            childColumns = ["authorId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workId"), Index("authorId")],
)
data class WorkAuthorEntity(
    val workId: Long,
    val authorId: Long,
    val role: String,
    @ColumnInfo(defaultValue = "") val syncId: String = "",
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

@Entity(
    tableName = "work_genres",
    primaryKeys = ["workId", "genreId"],
    foreignKeys = [
        ForeignKey(
            entity = WorkEntity::class,
            parentColumns = ["id"],
            childColumns = ["workId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = GenreEntity::class,
            parentColumns = ["id"],
            childColumns = ["genreId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workId"), Index("genreId")],
)
data class WorkGenreEntity(
    val workId: Long,
    val genreId: Long,
    @ColumnInfo(defaultValue = "") val syncId: String = "",
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

@Entity(
    tableName = "books",
    foreignKeys = [
        ForeignKey(
            entity = PublisherEntity::class,
            parentColumns = ["id"],
            childColumns = ["publisherId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = LanguageEntity::class,
            parentColumns = ["code"],
            childColumns = ["languageCode"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index("title"),
        Index("publisherId"),
        Index("languageCode"),
        Index(value = ["isbn"], unique = true),
    ],
)
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val publisherId: Long? = null,
    val year: Int? = null,
    val isbn: String? = null,
    val languageCode: String? = null,
    val pageCount: Int? = null,
    val format: String = BookFormat.HARDCOVER,
    val location: String? = null,
    val acquiredAt: Long? = null,
    val condition: String? = null,
    val coverUri: String? = null,
    val note: String? = null,
    val ageRating: String? = null,
    val restrictionFlags: String? = null,
    val restrictionNote: String? = null,
    @ColumnInfo(defaultValue = "0") val catalogPending: Boolean = false,
    @ColumnInfo(defaultValue = "") val syncId: String = "",
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

@Entity(
    tableName = "book_works",
    primaryKeys = ["bookId", "workId"],
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = WorkEntity::class,
            parentColumns = ["id"],
            childColumns = ["workId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("bookId"), Index("workId")],
)
data class BookWorkEntity(
    val bookId: Long,
    val workId: Long,
    val position: Int = 0,
    val volumeNumber: Int? = null,
    val pageFrom: Int? = null,
    val pageTo: Int? = null,
    @ColumnInfo(defaultValue = "") val syncId: String = "",
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

@Entity(tableName = "series")
data class SeriesEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val note: String? = null,
    val isComplete: Boolean = false,
    @ColumnInfo(defaultValue = "") val syncId: String = "",
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

@Entity(
    tableName = "series_entries",
    foreignKeys = [
        ForeignKey(
            entity = SeriesEntity::class,
            parentColumns = ["id"],
            childColumns = ["seriesId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = WorkEntity::class,
            parentColumns = ["id"],
            childColumns = ["workId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("seriesId"), Index("workId"), Index("bookId")],
)
data class SeriesEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val seriesId: Long,
    val workId: Long? = null,
    val bookId: Long? = null,
    val sequenceNumber: Int? = null,
    val label: String? = null,
    @ColumnInfo(defaultValue = "") val syncId: String = "",
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

@Entity(
    tableName = "reading_records",
    foreignKeys = [
        ForeignKey(
            entity = WorkEntity::class,
            parentColumns = ["id"],
            childColumns = ["workId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workId"), Index("bookId"), Index("status")],
)
data class ReadingRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workId: Long? = null,
    val bookId: Long? = null,
    val status: String = ReadingStatus.NOT_STARTED,
    val startedAt: Long? = null,
    val finishedAt: Long? = null,
    val currentPage: Int? = null,
    @ColumnInfo(defaultValue = "") val syncId: String = "",
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

@Entity(
    tableName = "wishlist_items",
    foreignKeys = [
        ForeignKey(
            entity = WorkEntity::class,
            parentColumns = ["id"],
            childColumns = ["workId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = PublisherEntity::class,
            parentColumns = ["id"],
            childColumns = ["publisherId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("isbn"), Index("workId"), Index("publisherId")],
)
data class WishlistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val isbn: String? = null,
    val workId: Long? = null,
    val publisherId: Long? = null,
    val priority: Int = 0,
    val note: String? = null,
    val addedAt: Long,
    val isPurchased: Boolean = false,
    val coverUri: String? = null,
    val ageRating: String? = null,
    @ColumnInfo(defaultValue = "") val syncId: String = "",
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

@Entity(
    tableName = "wishlist_authors",
    primaryKeys = ["wishlistItemId", "authorId"],
    foreignKeys = [
        ForeignKey(
            entity = WishlistItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["wishlistItemId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = AuthorEntity::class,
            parentColumns = ["id"],
            childColumns = ["authorId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("wishlistItemId"), Index("authorId")],
)
data class WishlistAuthorEntity(
    val wishlistItemId: Long,
    val authorId: Long,
    @ColumnInfo(defaultValue = "") val syncId: String = "",
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

@Entity(tableName = "people")
data class PersonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val contact: String? = null,
    val note: String? = null,
    val bio: String? = null,
    val isOwner: Boolean = false,
    val profileOpen: Boolean = false,
    @ColumnInfo(defaultValue = "") val syncId: String = "",
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

@Entity(
    tableName = "loans",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("bookId"), Index("personId"), Index("returnedAt")],
)
data class LoanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val personId: Long,
    val lentAt: Long,
    val dueAt: Long? = null,
    val returnedAt: Long? = null,
    val note: String? = null,
    @ColumnInfo(defaultValue = "") val syncId: String = "",
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

object WorkType {
    const val NOVEL = "novel"
    const val NOVELLA = "novella"
    const val STORY = "story"
    const val TALE = "tale"
    const val FAIRY = "fairy"
    const val PLAY = "play"
    const val POEM = "poem"
    const val ESSAY = "essay"

    val ALL = listOf(NOVEL, NOVELLA, STORY, TALE, FAIRY, PLAY, POEM, ESSAY)

    /** Возвращает русское название типа произведения. */
    fun label(code: String): String = when (code) {
        NOVEL -> "роман"
        NOVELLA -> "новелла"
        STORY -> "рассказ"
        TALE -> "повесть"
        FAIRY -> "сказка"
        PLAY -> "пьеса"
        POEM -> "поэма"
        ESSAY -> "эссе"
        else -> code
    }

    /** Определяет тип произведения по названию и жанрам. */
    fun detect(title: String, genres: List<String>): String? {
        val words = (listOf(title) + genres).joinToString(" ").lowercase().split(Regex("[^\\p{L}]+")).filter { it.isNotBlank() }
        return when {
            words.any { it.startsWith("сказк") } -> FAIRY
            words.any { it.startsWith("поэм") } -> POEM
            words.any { it.startsWith("рассказ") } -> STORY
            words.any { it.startsWith("новелл") } -> NOVELLA
            words.any { it.startsWith("повест") } -> TALE
            words.any { it.startsWith("пьес") } -> PLAY
            words.any { it == "эссе" } -> ESSAY
            words.any { it.startsWith("роман") && !it.startsWith("романти") } -> NOVEL
            else -> null
        }
    }
}

object BookFormat {
    const val HARDCOVER = "hardcover"
    const val PAPERBACK = "paperback"
    const val EBOOK = "ebook"
}

object AuthorRole {
    const val AUTHOR = "author"
    const val TRANSLATOR = "translator"
    const val EDITOR = "editor"
    const val COMPILER = "compiler"
}

object ReadingStatus {
    const val NOT_STARTED = "not_started"
    const val READING = "reading"
    const val READ = "read"
    const val ABANDONED = "abandoned"
}

object AgeRating {
    const val ZERO = "0+"
    const val SIX = "6+"
    const val TWELVE = "12+"
    const val SIXTEEN = "16+"
    const val EIGHTEEN = "18+"
    val ALL = listOf(ZERO, SIX, TWELVE, SIXTEEN, EIGHTEEN)

    /** Приводит возрастную маркировку к виду 0+, 6+, 12+, 16+ или 18+. */
    fun normalize(raw: String?): String? {
        val value = raw?.trim().orEmpty()
        if (value.isBlank()) return null
        ALL.sortedByDescending { it.length }.firstOrNull { rating ->
            Regex("""(?<!\d)${Regex.escape(rating)}""").containsMatchIn(value)
        }?.let { return it }
        val digits = Regex("""(\d{1,2})""").find(value)?.groupValues?.get(1)?.toIntOrNull() ?: return null
        return when {
            digits <= 0 -> ZERO
            digits <= 6 -> SIX
            digits <= 12 -> TWELVE
            digits <= 16 -> SIXTEEN
            else -> EIGHTEEN
        }
    }
}

object RestrictionFlag {
    const val PROFANITY = "profanity"
    const val FOREIGN_AGENT = "foreign_agent"
    const val DRUGS = "drugs"
    const val ADULT_INFO = "adult_info"
    const val EXTREMIST = "extremist"

    val ALL = listOf(PROFANITY, FOREIGN_AGENT, DRUGS, ADULT_INFO, EXTREMIST)

    /** Возвращает подпись статуса или ограничения. */
    fun label(code: String): String = when (code) {
        PROFANITY -> "содержит нецензурную брань"
        FOREIGN_AGENT -> "материал произведён иностранным агентом"
        DRUGS -> "содержит информацию о наркотических средствах"
        ADULT_INFO -> "информация, запрещённая для детей"
        EXTREMIST -> "в списке экстремистских материалов"
        else -> code
    }

    /** Разбирает сохранённую строку ограничений или карточку книги. */
    fun parse(raw: String?): Set<String> =
        raw.orEmpty().split(',').map { it.trim() }.filter { it.isNotBlank() }.toSet()

    /** Собирает выбранные ограничения в строку для хранения. */
    fun join(flags: Set<String>): String? =
        flags.filter { it in ALL }.sorted().joinToString(",").ifBlank { null }
}

@Entity(tableName = "rating_criteria")
data class RatingCriterionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val position: Int = 0,
    @ColumnInfo(defaultValue = "") val syncId: String = "",
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
    @ColumnInfo(defaultValue = "star") val icon: String = "star",
    @ColumnInfo(defaultValue = "0") val hideForNew: Boolean = false,
    @ColumnInfo(defaultValue = "0") val hidden: Boolean = false,
    @ColumnInfo(defaultValue = "0") val builtIn: Boolean = false,
)

@Entity(
    tableName = "work_ratings",
    primaryKeys = ["workId", "criterionId"],
    foreignKeys = [
        ForeignKey(
            entity = WorkEntity::class,
            parentColumns = ["id"],
            childColumns = ["workId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = RatingCriterionEntity::class,
            parentColumns = ["id"],
            childColumns = ["criterionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workId"), Index("criterionId")],
)
data class WorkRatingEntity(
    val workId: Long,
    val criterionId: Long,
    val score: Int,
    @ColumnInfo(defaultValue = "") val syncId: String = "",
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

@Entity(
    tableName = "impressions",
    foreignKeys = [
        ForeignKey(
            entity = WorkEntity::class,
            parentColumns = ["id"],
            childColumns = ["workId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workId")],
)
data class ImpressionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workId: Long,
    val text: String,
    val createdAt: Long,
    @ColumnInfo(defaultValue = "") val syncId: String = "",
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

@Entity(
    tableName = "quotes",
    foreignKeys = [
        ForeignKey(
            entity = WorkEntity::class,
            parentColumns = ["id"],
            childColumns = ["workId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workId")],
)
data class QuoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workId: Long,
    val text: String,
    val page: Int? = null,
    @ColumnInfo(defaultValue = "") val syncId: String = "",
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

@Entity(tableName = "shops")
data class ShopEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val searchUrlTemplate: String,
    val enabled: Boolean = true,
    val position: Int = 0,
    @ColumnInfo(defaultValue = "") val syncId: String = "",
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

@Entity(
    tableName = "price_quotes",
    foreignKeys = [
        ForeignKey(
            entity = WishlistItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["wishlistItemId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("wishlistItemId")],
)
data class PriceQuoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val wishlistItemId: Long,
    val shopName: String,
    val priceRub: Int? = null,
    val url: String,
    val fetchedAt: Long,
    val note: String? = null,
)

@Entity(tableName = "app_settings")
data class AppSettingEntity(
    @PrimaryKey val key: String,
    val value: String,
    @ColumnInfo(defaultValue = "") val syncId: String = "",
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

@Entity(tableName = "sync_tombstones", primaryKeys = ["entity", "syncId"])
data class SyncTombstoneEntity(
    val entity: String,
    val syncId: String,
    val deletedAt: Long,
)

@Entity(tableName = "sync_shadow", primaryKeys = ["entity", "syncId"])
data class SyncShadowEntity(
    val entity: String,
    val syncId: String,
)
