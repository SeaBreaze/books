package app.homelibrary.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import app.homelibrary.R

val Montserrat = FontFamily(
    Font(R.font.montserrat_regular, FontWeight.Normal),
    Font(R.font.montserrat_medium, FontWeight.Medium),
    Font(R.font.montserrat_semibold, FontWeight.SemiBold),
    Font(R.font.montserrat_bold, FontWeight.Bold),
)

/** Подставляет шрифт Montserrat в стиль текста. */
private fun TextStyle.montserrat(): TextStyle = copy(fontFamily = Montserrat)

val HomeLibraryTypography = Typography().run {
    Typography(
        displayLarge = displayLarge.montserrat(),
        displayMedium = displayMedium.montserrat(),
        displaySmall = displaySmall.montserrat(),
        headlineLarge = headlineLarge.montserrat(),
        headlineMedium = headlineMedium.montserrat(),
        headlineSmall = headlineSmall.montserrat(),
        titleLarge = titleLarge.montserrat(),
        titleMedium = titleMedium.montserrat(),
        titleSmall = titleSmall.montserrat(),
        bodyLarge = bodyLarge.montserrat(),
        bodyMedium = bodyMedium.montserrat(),
        bodySmall = bodySmall.montserrat(),
        labelLarge = labelLarge.montserrat(),
        labelMedium = labelMedium.montserrat(),
        labelSmall = labelSmall.montserrat(),
    )
}
