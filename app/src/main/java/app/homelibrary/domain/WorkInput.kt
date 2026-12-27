package app.homelibrary.domain

/** Черновик одного произведения: название, авторы и тип. */
data class WorkInput(
    val workId: Long? = null,
    val title: String,
    val authors: List<String>,
    val workType: String,
)
