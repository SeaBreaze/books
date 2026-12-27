package app.homelibrary.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.homelibrary.ui.theme.LocalDarkTheme
import app.homelibrary.ui.theme.LocalSetDarkTheme

/** Переключает светлую и тёмную тему. */
@Composable
fun ThemeModeToggle(modifier: Modifier = Modifier) {
    val dark = LocalDarkTheme.current
    val setDark = LocalSetDarkTheme.current
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(if (dark) "Тёмная тема" else "Светлая тема")
        Switch(
            checked = dark,
            onCheckedChange = setDark,
        )
    }
}

/** Переключает тему кнопкой со значком. */
@Composable
fun ThemeModeIconButton() {
    val dark = LocalDarkTheme.current
    val setDark = LocalSetDarkTheme.current
    IconButton(onClick = { setDark(!dark) }) {
        Icon(
            imageVector = if (dark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
            contentDescription = if (dark) "Светлая тема" else "Тёмная тема",
        )
    }
}
