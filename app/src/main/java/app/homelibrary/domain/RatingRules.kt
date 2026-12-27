package app.homelibrary.domain

/** Правила показа и удаления параметров оценки. */
object RatingRules {
    /** Проверяет, нужно ли показывать параметр у книги. */
    fun visible(hidden: Boolean, hideForNew: Boolean, score: Int?): Boolean {
        if (hidden) return false
        if (hideForNew && score == null) return false
        return true
    }

    /** Проверяет, можно ли удалить параметр оценки. */
    fun canDelete(builtIn: Boolean): Boolean = !builtIn

    /** Проверяет, нужно ли предупредить об удалении уже поставленных оценок. */
    fun needsDeleteConfirm(hasRatings: Boolean): Boolean = hasRatings
}
