package app.homelibrary.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.homelibrary.data.db.AgeRating
import app.homelibrary.data.db.BookFormat
import app.homelibrary.data.db.ReadingStatus
import app.homelibrary.data.db.RestrictionFlag
import app.homelibrary.data.auth.AuthMode
import app.homelibrary.data.auth.AuthSession
import app.homelibrary.data.auth.AuthStore
import app.homelibrary.data.repo.LibraryRepository
import app.homelibrary.ui.scan.IsbnCameraPreview
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import java.io.File

/** Корневой экран приложения: вход, нижняя панель и навигация. */

internal object Routes {
    const val Shelf = "shelf"
    const val Wish = "wish"
    const val Lent = "lent"
    const val People = "people"
    const val Scan = "scan"
    const val Draft = "draft"
    const val Book = "book/{id}"
    const val Person = "person/{id}"
    const val AddPerson = "add-person"
    const val Lend = "lend/{id}"
    const val Author = "author/{id}"
    const val Series = "series/{id}"
    const val Publisher = "publisher/{id}"
    const val Profile = "profile"
    const val Settings = "settings"
    const val WishItem = "wish/{id}"
}

/** Показывает вход или основную библиотеку и связывает сессию с синхронизацией. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeLibraryRoot(
    repository: LibraryRepository,
    syncEngine: app.homelibrary.data.sync.SyncEngine,
    yandexToken: String? = null,
    yandexTicket: String? = null,
) {
    val context = LocalContext.current
    val store = remember { app.homelibrary.data.auth.AuthStore(context) }
    var session by remember { mutableStateOf(store.read()) }
    LaunchedEffect(session.mode, session.token, session.userId) {
        if (session.mode == app.homelibrary.data.auth.AuthMode.GUEST) {
            syncEngine.setGuestMode(true)
        } else if (session.mode == app.homelibrary.data.auth.AuthMode.ACCOUNT) {
            syncEngine.setGuestMode(false)
            syncEngine.setAccessToken(session.token, session.userId)
            syncEngine.setServerUrl(app.homelibrary.data.auth.AppServer.URL)
            val owner = repository.ensureOwner()
            val name = listOf(session.firstName, session.lastName).filter { it.isNotBlank() }.joinToString(" ")
            if (name.isNotBlank() && owner.name == "Я") {
                repository.updatePerson(owner.copy(name = name, contact = session.email.ifBlank { owner.contact }))
            }
        }
    }
    if (session.mode == app.homelibrary.data.auth.AuthMode.NONE) {
        AuthGate(
            store = store,
            yandexToken = yandexToken,
            yandexTicket = yandexTicket,
            onReady = { ready -> session = ready },
        )
        return
    }
    val nav = rememberNavController()
    val vm: LibraryViewModel = viewModel(factory = LibraryViewModel.factory(repository, syncEngine))
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val tabs = listOf(Routes.Shelf, Routes.Wish, Routes.Lent, Routes.People, Routes.Profile)
    val showBar = route in tabs

    Scaffold(
        bottomBar = {
            if (showBar) {
                val navColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    NavigationBarItem(
                        selected = route == Routes.Shelf,
                        onClick = { nav.tab(Routes.Shelf) },
                        icon = { Icon(Icons.Outlined.Home, contentDescription = "Полка") },
                        label = { Text("Полка") },
                        colors = navColors,
                    )
                    NavigationBarItem(
                        selected = route == Routes.Wish,
                        onClick = { nav.tab(Routes.Wish) },
                        icon = { Icon(Icons.Outlined.FavoriteBorder, contentDescription = "Хочу") },
                        label = { Text("Хочу") },
                        colors = navColors,
                    )
                    NavigationBarItem(
                        selected = route == Routes.Lent,
                        onClick = { nav.tab(Routes.Lent) },
                        icon = { Icon(Icons.Outlined.SwapHoriz, contentDescription = "Отдано") },
                        label = { Text("Отдано") },
                        colors = navColors,
                    )
                    NavigationBarItem(
                        selected = route == Routes.People,
                        onClick = { nav.tab(Routes.People) },
                        icon = { Icon(Icons.Outlined.People, contentDescription = "Люди") },
                        label = { Text("Люди") },
                        colors = navColors,
                    )
                    NavigationBarItem(
                        selected = route == Routes.Profile,
                        onClick = { nav.tab(Routes.Profile) },
                        icon = { Icon(Icons.Outlined.Person, contentDescription = "Профиль") },
                        label = { Text("Я") },
                        colors = navColors,
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.Shelf,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.Shelf) {
                ShelfScreen(
                    vm,
                    onScan = {
                        vm.prepareScan(false)
                        nav.navigate(Routes.Scan)
                    },
                    onBook = { nav.navigate("book/$it") },
                )
            }
            composable(Routes.Wish) {
                WishScreen(
                    vm,
                    onScan = {
                        vm.prepareScan(true)
                        nav.navigate(Routes.Scan)
                    },
                    onItem = { nav.navigate("wish/$it") },
                )
            }
            composable(Routes.WishItem) { entry ->
                val id = entry.arguments?.getString("id")?.toLongOrNull() ?: return@composable
                WishDetailScreen(vm, id, onPurchased = { nav.popBackStack() })
            }
            composable(Routes.Lent) { LentScreen(vm, onBook = { nav.navigate("book/$it") }) }
            composable(Routes.People) {
                PeopleScreen(vm, onPerson = { nav.navigate("person/$it") }, onAdd = { nav.navigate(Routes.AddPerson) })
            }
            composable(Routes.Profile) {
                ProfileScreen(vm, onSettings = { nav.navigate(Routes.Settings) })
            }
            composable(Routes.Settings) {
                SettingsScreen(
                    vm = vm,
                    session = session,
                    onSession = { session = it },
                    onBack = { nav.popBackStack() },
                )
            }
            composable(Routes.Scan) {
                ScanScreen(
                    vm,
                    onDraft = { nav.navigate(Routes.Draft) },
                    onBook = { id ->
                        nav.popBackStack()
                        nav.navigate("book/$id")
                    },
                    onWish = { id ->
                        nav.popBackStack()
                        nav.navigate("wish/$id")
                    },
                )
            }
            composable(Routes.Draft) {
                DraftScreen(
                    vm,
                    onSavedShelf = { id ->
                        nav.popBackStack(Routes.Shelf, false)
                        if (id != null) nav.navigate("book/$id")
                    },
                    onSavedWish = { id ->
                        nav.popBackStack(Routes.Wish, false)
                        if (id != null) nav.navigate("wish/$id")
                    },
                )
            }
            composable(Routes.Book) { entry ->
                val id = entry.arguments?.getString("id")?.toLongOrNull() ?: return@composable
                BookScreen(
                    vm = vm,
                    bookId = id,
                    onLend = { nav.navigate("lend/$id") },
                    onAuthor = { nav.navigate("author/$it") },
                    onSeries = { seriesId ->
                        vm.openShelfForSeries(seriesId)
                        nav.tab(Routes.Shelf)
                    },
                    onBook = { nav.navigate("book/$it") },
                    onPublisher = { nav.navigate("publisher/$it") },
                    onDeleted = { nav.popBackStack() },
                )
            }
            composable(Routes.Person) { entry ->
                val id = entry.arguments?.getString("id")?.toLongOrNull() ?: return@composable
                PersonScreen(vm, id, onBook = { nav.navigate("book/$it") })
            }
            composable(Routes.AddPerson) {
                AddPersonScreen(vm, onSaved = { nav.popBackStack() })
            }
            composable(Routes.Lend) { entry ->
                val id = entry.arguments?.getString("id")?.toLongOrNull() ?: return@composable
                LendScreen(vm, id, onDone = { nav.popBackStack() }, onAddPerson = { nav.navigate(Routes.AddPerson) })
            }
            composable(Routes.Author) { entry ->
                val id = entry.arguments?.getString("id")?.toLongOrNull() ?: return@composable
                AuthorScreen(vm, id, onBook = { nav.navigate("book/$it") })
            }
            composable(Routes.Series) { entry ->
                val id = entry.arguments?.getString("id")?.toLongOrNull() ?: return@composable
                SeriesScreen(vm, id, onBook = { nav.navigate("book/$it") })
            }
            composable(Routes.Publisher) { entry ->
                val id = entry.arguments?.getString("id")?.toLongOrNull() ?: return@composable
                PublisherScreen(vm, id, onBook = { nav.navigate("book/$it") })
            }
        }
    }
}

/** Переключает вкладку нижней панели и сохраняет состояние предыдущей вкладки. */
internal fun androidx.navigation.NavHostController.tab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

