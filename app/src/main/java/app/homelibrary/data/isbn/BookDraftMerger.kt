package app.homelibrary.data.isbn

object BookDraftMerger {
    /** Объединяет черновик книги с данными издательства. */
    fun merge(base: BookDraft?, publisher: BookDraft?): BookDraft? {
        if (base == null) return publisher
        if (publisher == null) return base
        return base.copy(
            isbn = publisher.isbn.ifBlank { base.isbn },
            title = pick(publisher.title, base.title),
            authors = publisher.authors.ifEmpty { base.authors },
            translators = publisher.translators.ifEmpty { base.translators },
            publisher = publisher.publisher?.ifBlank { null } ?: base.publisher,
            year = publisher.year ?: base.year,
            languageCode = publisher.languageCode ?: base.languageCode,
            pageCount = publisher.pageCount ?: base.pageCount,
            coverUrl = publisher.coverUrl ?: base.coverUrl,
            seriesName = publisher.seriesName ?: base.seriesName,
            genres = publisher.genres.ifEmpty { base.genres },
            annotation = longer(publisher.annotation, base.annotation),
            ageRating = publisher.ageRating ?: base.ageRating,
            restrictionFlags = RestrictionParser.union(base.restrictionFlags, publisher.restrictionFlags),
            source = listOf(base.source, publisher.source).filter { it.isNotBlank() }.distinct().joinToString("+"),
        )
    }

    /** Выбирает непустое предпочтительное значение. */
    private fun pick(preferred: String, fallback: String): String {
        return preferred.ifBlank { fallback }
    }

    /** Выбирает более длинный непустой текст. */
    private fun longer(preferred: String?, fallback: String?): String? {
        val first = preferred?.trim().orEmpty()
        val second = fallback?.trim().orEmpty()
        return when {
            first.length >= second.length && first.isNotBlank() -> first
            second.isNotBlank() -> second
            else -> null
        }
    }
}
