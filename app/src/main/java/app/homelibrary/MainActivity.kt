package app.homelibrary

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import app.homelibrary.ui.HomeLibraryRoot
import app.homelibrary.ui.theme.HomeLibraryTheme
import app.homelibrary.ui.theme.LocalDarkTheme
import app.homelibrary.ui.theme.LocalSetDarkTheme
import app.homelibrary.ui.theme.ThemeStore

class MainActivity : ComponentActivity() {
    /** Показывает корневой экран приложения и принимает возврат из Яндекс ID. */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as HomeLibraryApp
        val data = intent?.data
        val themeStore = ThemeStore(this)
        setContent {
            var darkTheme by remember { mutableStateOf(themeStore.isDark()) }
            val view = LocalView.current
            SideEffect {
                val window = window
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
            CompositionLocalProvider(
                LocalDarkTheme provides darkTheme,
                LocalSetDarkTheme provides { value ->
                    darkTheme = value
                    themeStore.setDark(value)
                },
            ) {
                HomeLibraryTheme(darkTheme = darkTheme) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        HomeLibraryRoot(
                            repository = app.repository,
                            syncEngine = app.syncEngine,
                            yandexToken = data?.getQueryParameter("token"),
                            yandexTicket = data?.getQueryParameter("yandexTicket"),
                        )
                    }
                }
            }
        }
    }
}
