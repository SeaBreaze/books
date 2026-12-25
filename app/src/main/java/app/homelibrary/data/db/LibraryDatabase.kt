package app.homelibrary.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CountryEntity::class,
        LanguageEntity::class,
        GenreEntity::class,
        PublisherEntity::class,
        AuthorEntity::class,
        WorkEntity::class,
        WorkAuthorEntity::class,
        WorkGenreEntity::class,
        BookEntity::class,
        BookWorkEntity::class,
        SeriesEntity::class,
        SeriesEntryEntity::class,
        ReadingRecordEntity::class,
        WishlistItemEntity::class,
        WishlistAuthorEntity::class,
        PersonEntity::class,
        LoanEntity::class,
        RatingCriterionEntity::class,
        WorkRatingEntity::class,
        ImpressionEntity::class,
        QuoteEntity::class,
        ShopEntity::class,
        PriceQuoteEntity::class,
        AppSettingEntity::class,
        SyncTombstoneEntity::class,
        SyncShadowEntity::class,
    ],
    version = 6,
    exportSchema = false,
)
abstract class LibraryDatabase : RoomDatabase() {
    abstract fun catalogDao(): CatalogDao
    abstract fun authorDao(): AuthorDao
    abstract fun workDao(): WorkDao
    abstract fun bookDao(): BookDao
    abstract fun seriesDao(): SeriesDao
    abstract fun readingDao(): ReadingDao
    abstract fun wishlistDao(): WishlistDao
    abstract fun peopleDao(): PeopleDao
    abstract fun loanDao(): LoanDao
    abstract fun reviewDao(): ReviewDao
    abstract fun syncDao(): SyncDao

    companion object {
        fun create(context: Context): LibraryDatabase {
            return Room.databaseBuilder(context, LibraryDatabase::class.java, "home_library.db")
                .fallbackToDestructiveMigration()
                .addCallback(SeedCallback)
                .build()
        }
    }
}

private object SeedCallback : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)
        countries.forEach { (code, name) ->
            db.execSQL("INSERT INTO countries(code, name) VALUES('$code', '$name')")
        }
        languages.forEach { (code, name) ->
            db.execSQL("INSERT INTO languages(code, name) VALUES('$code', '$name')")
        }
        genres.forEach { name ->
            db.execSQL("INSERT INTO genres(name) VALUES('$name')")
        }
        defaultCriteria.forEachIndexed { index, name ->
            db.execSQL("INSERT INTO rating_criteria(name, position) VALUES('$name', $index)")
        }
        defaultPublishers.forEach { (name, site, search) ->
            db.execSQL(
                "INSERT INTO publishers(name, websiteUrl, searchUrlTemplate) VALUES('$name', '$site', '$search')",
            )
        }
        defaultShops.forEachIndexed { index, (name, template) ->
            db.execSQL(
                "INSERT INTO shops(name, searchUrlTemplate, enabled, position) VALUES('$name', '$template', 1, $index)",
            )
        }
        db.execSQL("INSERT INTO app_settings(key, value) VALUES('showAgeOnShelf', '1')")
        db.execSQL("INSERT INTO app_settings(key, value) VALUES('hideAdultBooks', '0')")
        db.execSQL("INSERT INTO app_settings(key, value) VALUES('autoRefreshPrices', '1')")
        db.execSQL("INSERT INTO app_settings(key, value) VALUES('defaultGrid', '1')")
        db.execSQL("INSERT INTO people(name, bio, isOwner, profileOpen) VALUES('Я', 'Владелец домашней библиотеки', 1, 0)")
    }
}

private val countries = listOf(
    "RU" to "Россия",
    "GB" to "Великобритания",
    "US" to "США",
    "FR" to "Франция",
    "DE" to "Германия",
    "JP" to "Япония",
    "IT" to "Италия",
    "ES" to "Испания",
    "PL" to "Польша",
    "CZ" to "Чехия",
    "SE" to "Швеция",
    "NO" to "Норвегия",
    "CN" to "Китай",
    "UA" to "Украина",
    "BY" to "Беларусь",
)

private val languages = listOf(
    "ru" to "русский",
    "en" to "английский",
    "fr" to "французский",
    "de" to "немецкий",
    "ja" to "японский",
    "it" to "итальянский",
    "es" to "испанский",
    "pl" to "польский",
    "cs" to "чешский",
    "sv" to "шведский",
    "no" to "норвежский",
    "zh" to "китайский",
    "uk" to "украинский",
)

private val genres = listOf(
    "роман",
    "фантастика",
    "фэнтези",
    "детектив",
    "приключения",
    "классика",
    "поэзия",
    "драма",
    "история",
    "биография",
    "наука",
    "детская литература",
    "юмор",
    "ужасы",
    "антиутопия",
)

private val defaultCriteria = listOf(
    "язык",
    "сюжет",
    "герои",
    "горячесть",
    "стекло",
)

private val defaultPublishers = listOf(
    Triple("АСТ", "https://ast.ru", "https://ast.ru/search/?q={query}"),
    Triple("Эксмо", "https://eksmo.ru", "https://eksmo.ru/search/?q={query}"),
    Triple("МИФ", "https://www.mann-ivanov-ferber.ru", "https://www.mann-ivanov-ferber.ru/search/?q={query}"),
    Triple("Азбука", "https://azbooka.ru", "https://azbooka.ru/search/?q={query}"),
    Triple("Росмэн", "https://rosman.ru", "https://rosman.ru/search/?q={query}"),
)

private val defaultShops = listOf(
    "Читай-город" to "https://www.chitai-gorod.ru/search?phrase={query}",
    "Лабиринт" to "https://www.labirint.ru/search/{query}/?stype=0",
    "Book24" to "https://book24.ru/search/?q={query}",
    "Wildberries" to "https://www.wildberries.ru/catalog/0/search.aspx?search={query}",
)
