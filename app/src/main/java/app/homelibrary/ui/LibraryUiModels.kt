package app.homelibrary.ui

import app.homelibrary.data.db.AuthorEntity
import app.homelibrary.data.db.BookEntity
import app.homelibrary.data.db.PublisherEntity
import app.homelibrary.data.db.LoanEntity
import app.homelibrary.data.db.PersonEntity
import app.homelibrary.data.db.SeriesEntity
import app.homelibrary.data.db.WishlistItemEntity
import app.homelibrary.data.link.LinkPreview
import app.homelibrary.data.db.PriceQuoteEntity
import app.homelibrary.data.db.QuoteEntity

/** Карточка книги на полке после поиска и фильтров. */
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

/** Выбранные фильтры полки. */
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

/** Автор в карточке книги: идентификатор и отображаемое имя. */
data class AuthorRef(
    val id: Long,
    val name: String,
)

/** Оценка произведения по одному параметру. */
data class RatingUi(
    val criterionId: Long,
    val name: String,
    val score: Int?,
    val icon: String = "star",
)

/** Впечатление о произведении и превью ссылок из текста. */
data class ImpressionUi(
    val id: Long,
    val text: String,
    val previews: List<LinkPreview> = emptyList(),
)

/** Произведение внутри карточки книги. */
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
    val workType: String,
    val ratings: List<RatingUi>,
    val impressions: List<ImpressionUi>,
    val quotes: List<QuoteEntity>,
    val startedAt: Long? = null,
    val finishedAt: Long? = null,
)

/** Полная карточка книги для экрана издания. */
data class BookUi(
    val book: BookEntity,
    val publisher: String?,
    val publisherId: Long?,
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
    val startedAt: Long? = null,
    val finishedAt: Long? = null,
    val holder: PersonEntity?,
    val history: List<Pair<LoanEntity, PersonEntity?>>,
)

/** Издательство, его адрес и книги на полке. */
data class PublisherUi(
    val publisher: PublisherEntity,
    val books: List<BookEntity>,
)

/** Серия и книги, которые к ней относятся. */
data class SeriesUi(
    val series: SeriesEntity,
    val books: List<BookEntity>,
)

/** Автор и его книги на полке. */
data class AuthorUi(
    val author: AuthorEntity,
    val books: List<BookEntity>,
    val loadingBio: Boolean = false,
)

/** Желаемая книга со авторами и найденными ценами. */
data class WishlistUi(
    val item: WishlistItemEntity,
    val authors: String,
    val publisher: String?,
    val minPrice: Int?,
    val quotes: List<PriceQuoteEntity> = emptyList(),
)

/** Пользовательские настройки полки, возраста и цен. */
data class AppPrefs(
    val showAgeOnShelf: Boolean = true,
    val hideAdultBooks: Boolean = false,
    val autoRefreshPrices: Boolean = true,
    val defaultGrid: Boolean = true,
)

/** Книга, которая сейчас у другого человека. */
data class LentUi(
    val loan: LoanEntity,
    val book: BookEntity,
    val person: PersonEntity,
)

/** Человек, книги на руках и история выдач. */
data class PersonUi(
    val person: PersonEntity,
    val current: List<BookEntity>,
    val history: List<Pair<LoanEntity, BookEntity?>>,
)

/** Собирает отображаемое имя автора из имени, отчества и фамилии. */
fun displayName(author: AuthorEntity): String {
    return listOf(author.firstName, author.middleName, author.lastName)
        .filter { !it.isNullOrBlank() }
        .joinToString(" ")
        .ifBlank { author.lastName }
}

/** Форматирует дату выдачи или возврата по-русски. */
fun formatDate(millis: Long): String {
    val formatter = java.text.SimpleDateFormat("d MMMM yyyy", java.util.Locale("ru"))
    return formatter.format(java.util.Date(millis))
}
