package app.homelibrary.data.isbn

import app.homelibrary.data.db.RestrictionFlag

/** Достаёт ограничения по законодательству РФ из текста карточки. */
object RestrictionParser {
    /** Возвращает коды ограничений, найденные в тексте карточки. */
    fun parse(text: String?): String? {
        val value = text.orEmpty().lowercase()
        if (value.isBlank()) return null
        val flags = mutableSetOf<String>()
        if (value.contains("нецензурн")) flags += RestrictionFlag.PROFANITY
        if (value.contains("иностранн") && value.contains("агент")) flags += RestrictionFlag.FOREIGN_AGENT
        if (containsDrugInfo(value)) flags += RestrictionFlag.DRUGS
        if (value.contains("запрещ") && value.contains("дет")) flags += RestrictionFlag.ADULT_INFO
        if (value.contains("экстремистск") && value.contains("материал")) flags += RestrictionFlag.EXTREMIST
        return RestrictionFlag.join(flags)
    }

    /** Объединяет ограничения из нескольких источников. */
    fun union(vararg raw: String?): String? {
        val flags = raw.flatMap { RestrictionFlag.parse(it) }.toSet()
        return RestrictionFlag.join(flags)
    }

    /** Проверяет, что текст говорит о содержании сведений о наркотиках, а не об общем предупреждении. */
    private fun containsDrugInfo(value: String): Boolean {
        return value.contains("наркоти") && (value.contains("содержит") || value.contains("сведени") || value.contains("информац"))
    }
}
