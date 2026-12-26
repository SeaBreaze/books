package app.homelibrary.data.isbn

import app.homelibrary.data.db.RestrictionFlag

/** Достаёт ограничения по законодательству РФ из текста карточки. */
object RestrictionParser {
    /** Возвращает коды ограничений, найденные в тексте издательства. */
    fun parse(text: String?): String? {
        val value = text.orEmpty().lowercase()
        if (value.isBlank()) return null
        val flags = mutableSetOf<String>()
        if (value.contains("нецензурн") || value.contains("бран")) flags += RestrictionFlag.PROFANITY
        if (value.contains("иностранн") && value.contains("агент")) flags += RestrictionFlag.FOREIGN_AGENT
        if (value.contains("наркоти")) flags += RestrictionFlag.DRUGS
        if (value.contains("запрещ") && value.contains("дет")) flags += RestrictionFlag.ADULT_INFO
        if (value.contains("экстремист")) flags += RestrictionFlag.EXTREMIST
        return RestrictionFlag.join(flags)
    }
}
