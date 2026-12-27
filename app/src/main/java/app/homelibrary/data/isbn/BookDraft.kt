package app.homelibrary.data.isbn

data class BookDraft(
    val isbn: String,
    val title: String,
    val authors: List<String> = emptyList(),
    val translators: List<String> = emptyList(),
    val publisher: String? = null,
    val year: Int? = null,
    val languageCode: String? = null,
    val pageCount: Int? = null,
    val coverUrl: String? = null,
    val seriesName: String? = null,
    val genres: List<String> = emptyList(),
    val annotation: String? = null,
    val ageRating: String? = null,
    val restrictionFlags: String? = null,
    val source: String,
    val existingBookId: Long? = null,
    val existingWishlistId: Long? = null,
    val catalogPending: Boolean = false,
)
