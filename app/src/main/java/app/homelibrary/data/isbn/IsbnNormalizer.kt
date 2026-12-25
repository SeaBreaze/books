package app.homelibrary.data.isbn

object IsbnNormalizer {
    fun normalizeToIsbn13(raw: String): String? {
        val compact = raw.uppercase().filter { it.isDigit() || it == 'X' }
        return when (compact.length) {
            13 -> compact.takeIf { isValidIsbn13(it) }
            10 -> convertIsbn10(compact)?.takeIf { isValidIsbn13(it) }
            else -> null
        }
    }

    fun isValidIsbn13(isbn13: String): Boolean {
        if (isbn13.length != 13 || isbn13.any { !it.isDigit() }) return false
        if (!isbn13.startsWith("978") && !isbn13.startsWith("979")) return false
        val sum = isbn13.mapIndexed { index, char ->
            val digit = char.digitToInt()
            if (index % 2 == 0) digit else digit * 3
        }.sum()
        return sum % 10 == 0
    }

    private fun convertIsbn10(isbn10: String): String? {
        if (isbn10.length != 10) return null
        val body = isbn10.dropLast(1)
        if (body.any { !it.isDigit() }) return null
        val check = isbn10.last()
        if (!check.isDigit() && check != 'X') return null
        val sum = body.mapIndexed { index, char -> char.digitToInt() * (10 - index) }.sum() +
            if (check == 'X') 10 else check.digitToInt()
        if (sum % 11 != 0) return null
        val isbn12 = "978$body"
        val check13 = isbn13CheckDigit(isbn12)
        return isbn12 + check13
    }

    private fun isbn13CheckDigit(isbn12: String): Int {
        val sum = isbn12.mapIndexed { index, char ->
            val digit = char.digitToInt()
            if (index % 2 == 0) digit else digit * 3
        }.sum()
        return (10 - (sum % 10)) % 10
    }
}
