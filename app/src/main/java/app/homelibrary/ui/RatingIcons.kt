package app.homelibrary.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.ui.graphics.vector.ImageVector

/** Пиктограммы параметров оценки. */
object RatingIcons {
    const val STAR = "star"

    val ALL = listOf(
        "star" to "Звезда",
        "favorite" to "Сердце",
        "whatshot" to "Огонь",
        "menu_book" to "Книга",
        "person" to "Человек",
        "translate" to "Язык",
        "mood" to "Настроение",
        "bolt" to "Молния",
    )

    /** Возвращает заполненную пиктограмму параметра. */
    fun filled(code: String): ImageVector = when (code) {
        "favorite" -> Icons.Filled.Favorite
        "whatshot" -> Icons.Filled.Whatshot
        "menu_book" -> Icons.AutoMirrored.Filled.MenuBook
        "person" -> Icons.Filled.Person
        "translate" -> Icons.Filled.Translate
        "mood" -> Icons.Filled.Mood
        "bolt" -> Icons.Filled.Bolt
        else -> Icons.Filled.Star
    }

    /** Возвращает контурную пиктограмму параметра. */
    fun outlined(code: String): ImageVector = when (code) {
        "favorite" -> Icons.Outlined.FavoriteBorder
        "whatshot" -> Icons.Outlined.Whatshot
        "menu_book" -> Icons.AutoMirrored.Outlined.MenuBook
        "person" -> Icons.Outlined.Person
        "translate" -> Icons.Outlined.Translate
        "mood" -> Icons.Outlined.Mood
        "bolt" -> Icons.Outlined.Bolt
        else -> Icons.Outlined.StarBorder
    }
}
