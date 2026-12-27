package app.homelibrary.data.contents

/** Достаёт названия произведений из текста содержания. */
object ContentsParser {
    private val headings = setOf("содержание", "оглавление", "contents", "table of contents")

    /** Возвращает список произведений без номеров страниц и служебных строк. */
    fun titles(text: String): List<String> {
        return text.lines().mapNotNull(::titleFromLine).distinct()
    }

    /** Превращает одну строку содержания в название произведения. */
    private fun titleFromLine(raw: String): String? {
        var value = raw.trim()
        if (value.isBlank()) return null
        if (value.lowercase() in headings) return null
        value = value.replace(Regex("""[\.·•…]{2,}\s*\d+\s*$"""), "")
        value = value.replace(Regex("""\s+\d{1,4}\s*$"""), "")
        value = value.replace(Regex("""^\s*(?:\d+|[IVXLCDMivxlcdm]+)[\.\)]\s*"""), "")
        value = value.trim(' ', '.', '-', '—', '–')
        if (value.length < 2) return null
        if (value.none { it.isLetter() }) return null
        return value
    }
}
