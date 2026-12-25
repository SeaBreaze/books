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

private object Routes {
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
    const val Profile = "profile"
    const val WishItem = "wish/{id}"
}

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
            if (session.serverUrl.isNotBlank()) syncEngine.setServerUrl(session.serverUrl)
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
                    onScan = { nav.navigate(Routes.Scan) },
                    onBook = { nav.navigate("book/$it") },
                )
            }
            composable(Routes.Wish) {
                WishScreen(vm, onScan = { nav.navigate(Routes.Scan) }, onItem = { nav.navigate("wish/$it") })
            }
            composable(Routes.WishItem) { entry ->
                val id = entry.arguments?.getString("id")?.toLongOrNull() ?: return@composable
                WishDetailScreen(vm, id)
            }
            composable(Routes.Lent) { LentScreen(vm, onBook = { nav.navigate("book/$it") }) }
            composable(Routes.People) {
                PeopleScreen(vm, onPerson = { nav.navigate("person/$it") }, onAdd = { nav.navigate(Routes.AddPerson) })
            }
            composable(Routes.Profile) {
                ProfileScreen(vm, session, onSession = { session = it })
            }
            composable(Routes.Scan) {
                ScanScreen(vm, onDraft = { nav.navigate(Routes.Draft) })
            }
            composable(Routes.Draft) {
                DraftScreen(
                    vm,
                    onSavedShelf = { id ->
                        nav.popBackStack(Routes.Shelf, false)
                        if (id != null) nav.navigate("book/$id")
                    },
                    onSavedWish = { nav.popBackStack(Routes.Wish, false) },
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
        }
    }
}

private fun androidx.navigation.NavHostController.tab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShelfScreen(
    vm: LibraryViewModel,
    onScan: () -> Unit,
    onBook: (Long) -> Unit,
) {
    val items by vm.shelf.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val grid by vm.gridMode.collectAsStateWithLifecycle()
    val authors by vm.authorCatalog.collectAsStateWithLifecycle()
    val genres by vm.genreCatalog.collectAsStateWithLifecycle()
    val countries by vm.countryCatalog.collectAsStateWithLifecycle()
    val languages by vm.languageCatalog.collectAsStateWithLifecycle()
    val series by vm.seriesCatalog.collectAsStateWithLifecycle()
    val publishers by vm.publisherCatalog.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    var filtersOpen by remember { mutableStateOf(false) }
    val activeLabels = shelfFilterLabels(filter, authors, genres, countries, languages, series, publishers)

    Column(Modifier.fillMaxSize().padding(top = 12.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = vm::setQuery,
                modifier = Modifier.weight(1f),
                placeholder = { Text("Название, автор, серия") },
                singleLine = true,
            )
            IconButton(onClick = vm::toggleGridMode) {
                Icon(
                    if (grid) Icons.Outlined.GridView else Icons.Outlined.ViewAgenda,
                    contentDescription = if (grid) "Плитка, переключить на строки" else "Строки, переключить на плитку",
                )
            }
            IconButton(onClick = { filtersOpen = true }) {
                Icon(Icons.Outlined.FilterList, contentDescription = "Фильтры")
            }
            IconButton(onClick = onScan) {
                Icon(Icons.Outlined.QrCodeScanner, contentDescription = "Сканировать")
            }
        }
        if (activeLabels.isNotEmpty()) {
            Row(
                Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                activeLabels.forEach { chip ->
                    InputChip(
                        selected = true,
                        onClick = { vm.setFilter(chip.clear(filter)) },
                        label = { Text(chip.label) },
                    )
                }
                TextButton(onClick = { vm.setFilter(ShelfFilter()) }) { Text("Сбросить") }
            }
        }
        if (filtersOpen) {
            ShelfFilterSheet(
                filter = filter,
                authors = authors,
                genres = genres,
                countries = countries,
                languages = languages,
                series = series,
                publishers = publishers,
                onChange = vm::setFilter,
                onDismiss = { filtersOpen = false },
            )
        }

        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Нет книг по текущим фильтрам.")
            }
        } else if (grid) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(items, key = { it.book.id }) { item ->
                    BookCard(
                        coverUri = item.book.coverUri,
                        title = item.book.title,
                        authors = item.authors,
                        meta = listOfNotNull(
                            item.lentTo?.let { "У $it" } ?: item.readingLabel,
                            item.ageRating.takeIf { prefs.showAgeOnShelf },
                        ).joinToString(" · "),
                        grid = true,
                        onClick = { onBook(item.book.id) },
                    )
                }
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(items, key = { it.book.id }) { item ->
                    BookCard(
                        coverUri = item.book.coverUri,
                        title = item.book.title,
                        authors = item.authors,
                        meta = listOfNotNull(
                            item.readingLabel,
                            item.series,
                            item.lentTo?.let { "у $it" },
                            item.ageRating.takeIf { prefs.showAgeOnShelf },
                        ).joinToString(" · "),
                        onClick = { onBook(item.book.id) },
                    )
                }
            }
        }
    }
}

private data class ActiveFilter(val label: String, val clear: (ShelfFilter) -> ShelfFilter)

private fun shelfFilterLabels(
    filter: ShelfFilter,
    authors: List<app.homelibrary.data.db.AuthorEntity>,
    genres: List<app.homelibrary.data.db.GenreEntity>,
    countries: List<app.homelibrary.data.db.CountryEntity>,
    languages: List<app.homelibrary.data.db.LanguageEntity>,
    series: List<app.homelibrary.data.db.SeriesEntity>,
    publishers: List<app.homelibrary.data.db.PublisherEntity>,
): List<ActiveFilter> = buildList {
    filter.reading?.let {
        add(ActiveFilter(if (it == "read") "Прочитано" else "Не прочитано") { current -> current.copy(reading = null) })
    }
    filter.lentOnly?.let {
        add(ActiveFilter(if (it) "Отдано" else "Дома") { current -> current.copy(lentOnly = null) })
    }
    filter.authorIds.forEach { id ->
        authors.firstOrNull { it.id == id }?.let { author ->
            add(ActiveFilter(displayName(author)) { current -> current.copy(authorIds = current.authorIds - id) })
        }
    }
    filter.genres.forEach { genre ->
        add(ActiveFilter(genre) { current -> current.copy(genres = current.genres - genre) })
    }
    filter.countryCodes.forEach { code ->
        countries.firstOrNull { it.code == code }?.let { country ->
            add(ActiveFilter(country.name) { current -> current.copy(countryCodes = current.countryCodes - code) })
        }
    }
    filter.languageCodes.forEach { code ->
        languages.firstOrNull { it.code == code }?.let { language ->
            add(ActiveFilter(language.name) { current -> current.copy(languageCodes = current.languageCodes - code) })
        }
    }
    filter.seriesIds.forEach { id ->
        series.firstOrNull { it.id == id }?.let { item ->
            add(ActiveFilter(item.name) { current -> current.copy(seriesIds = current.seriesIds - id) })
        }
    }
    filter.publishers.forEach { name ->
        add(ActiveFilter(name) { current -> current.copy(publishers = current.publishers - name) })
    }
    filter.formats.forEach { format ->
        val label = when (format) {
            BookFormat.PAPERBACK -> "мягкий"
            BookFormat.EBOOK -> "электронная"
            else -> "твёрдый"
        }
        add(ActiveFilter(label) { current -> current.copy(formats = current.formats - format) })
    }
    filter.ageRatings.forEach { age ->
        add(ActiveFilter(age) { current -> current.copy(ageRatings = current.ageRatings - age) })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShelfFilterSheet(
    filter: ShelfFilter,
    authors: List<app.homelibrary.data.db.AuthorEntity>,
    genres: List<app.homelibrary.data.db.GenreEntity>,
    countries: List<app.homelibrary.data.db.CountryEntity>,
    languages: List<app.homelibrary.data.db.LanguageEntity>,
    series: List<app.homelibrary.data.db.SeriesEntity>,
    publishers: List<app.homelibrary.data.db.PublisherEntity>,
    onChange: (ShelfFilter) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Фильтры", style = MaterialTheme.typography.titleLarge)
            Text("Можно выбрать несколько значений в каждом списке.", style = MaterialTheme.typography.bodySmall)
            Text("Прочтение")
            ChoiceRow(
                options = listOf(null to "Все", "read" to "Прочитано", "unread" to "Не прочитано"),
                selected = filter.reading,
                onSelect = { onChange(filter.copy(reading = it)) },
            )
            Text("Где книга")
            ChoiceRow(
                options = listOf(null to "Все", false to "Дома", true to "Отдано"),
                selected = filter.lentOnly,
                onSelect = { onChange(filter.copy(lentOnly = it)) },
            )
            MultiChoice("Автор", authors.map { it.id to displayName(it) }, filter.authorIds) {
                onChange(filter.copy(authorIds = it))
            }
            MultiChoice("Жанр", genres.map { it.name to it.name }, filter.genres) {
                onChange(filter.copy(genres = it))
            }
            MultiChoice("Страна", countries.map { it.code to it.name }, filter.countryCodes) {
                onChange(filter.copy(countryCodes = it))
            }
            MultiChoice("Язык", languages.map { it.code to it.name }, filter.languageCodes) {
                onChange(filter.copy(languageCodes = it))
            }
            MultiChoice("Серия", series.map { it.id to it.name }, filter.seriesIds) {
                onChange(filter.copy(seriesIds = it))
            }
            MultiChoice("Издательство", publishers.map { it.name to it.name }, filter.publishers) {
                onChange(filter.copy(publishers = it))
            }
            MultiChoice(
                "Формат",
                listOf(BookFormat.HARDCOVER to "твёрдый", BookFormat.PAPERBACK to "мягкий", BookFormat.EBOOK to "электронная"),
                filter.formats,
            ) { onChange(filter.copy(formats = it)) }
            MultiChoice("Возраст", AgeRating.ALL.map { it to it }, filter.ageRatings) {
                onChange(filter.copy(ageRatings = it))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 24.dp)) {
                OutlinedButton(onClick = { onChange(ShelfFilter()) }, modifier = Modifier.weight(1f)) { Text("Сбросить") }
                Button(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Показать") }
            }
        }
    }
}

@Composable
private fun <T> ChoiceRow(
    options: List<Pair<T?, String>>,
    selected: T?,
    onSelect: (T?) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (value, label) ->
            SegmentedButton(
                selected = selected == value,
                onClick = { onSelect(value) },
                shape = androidx.compose.material3.SegmentedButtonDefaults.itemShape(index, options.size),
            ) { Text(label) }
        }
    }
}

@Composable
private fun <T> MultiChoice(
    label: String,
    options: List<Pair<T, String>>,
    selected: Set<T>,
    onChange: (Set<T>) -> Unit,
) {
    if (options.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(onClick = { open = !open }) {
            Text(if (selected.isEmpty()) "$label: любой" else "$label: ${selected.size}")
        }
        if (open) {
            options.forEach { (value, name) ->
                Row(
                    Modifier.fillMaxWidth().clickable {
                        onChange(if (value in selected) selected - value else selected + value)
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = value in selected,
                        onCheckedChange = { checked ->
                            onChange(if (checked) selected + value else selected - value)
                        },
                    )
                    Text(name)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> ChoiceMenu(
    label: String,
    anyLabel: String,
    options: List<Pair<T, String>>,
    selected: T?,
    onSelect: (T?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val current = options.firstOrNull { it.first == selected }?.second ?: anyLabel
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = current,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text(anyLabel) }, onClick = { onSelect(null); expanded = false })
            options.forEach { (value, name) ->
                DropdownMenuItem(text = { Text(name) }, onClick = { onSelect(value); expanded = false })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScanScreen(vm: LibraryViewModel, onDraft: () -> Unit) {
    val context = LocalContext.current
    var manual by remember { mutableStateOf("") }
    var chitaiLink by remember { mutableStateOf("") }
    var hasCamera by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCamera = granted
    }
    val message by vm.lookupMessage.collectAsStateWithLifecycle()
    val busy by vm.lookupInProgress.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { if (!hasCamera) launcher.launch(Manifest.permission.CAMERA) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Box(
            Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            if (hasCamera) {
                IsbnCameraPreview(Modifier.fillMaxSize()) { isbn ->
                    vm.lookupIsbn(isbn) { ok -> if (ok) onDraft() }
                }
            } else {
                Text("Разрешите камеру или введите ISBN либо ссылку")
            }
        }
        Spacer(Modifier.height(12.dp))
        if (busy) Text("Ищем книгу…")
        message?.let { Text(it) }
        OutlinedTextField(manual, { manual = it }, modifier = Modifier.fillMaxWidth(), label = { Text("ISBN вручную") })
        Button(
            onClick = { vm.lookupIsbn(manual) { ok -> if (ok) onDraft() } },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            enabled = manual.isNotBlank() && !busy,
        ) { Text("Найти по ISBN") }
        OutlinedTextField(
            chitaiLink,
            { chitaiLink = it },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            label = { Text("Ссылка из Читай-города") },
        )
        Button(
            onClick = { vm.lookupIsbn(chitaiLink) { ok -> if (ok) onDraft() } },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            enabled = chitaiLink.isNotBlank() && !busy,
        ) { Text("Найти по ссылке") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DraftScreen(
    vm: LibraryViewModel,
    onSavedShelf: (Long?) -> Unit,
    onSavedWish: () -> Unit,
) {
    val draft by vm.draft.collectAsStateWithLifecycle()
    val message by vm.lookupMessage.collectAsStateWithLifecycle()
    val current = draft
    if (current == null) {
        Column(Modifier.padding(16.dp)) { Text("Черновик не найден") }
        return
    }
    var title by remember(current.isbn) { mutableStateOf(current.title) }
    var authors by remember(current.isbn) { mutableStateOf(current.authors.joinToString(", ")) }
    var translators by remember(current.isbn) { mutableStateOf(current.translators.joinToString(", ")) }
    var publisher by remember(current.isbn) { mutableStateOf(current.publisher.orEmpty()) }
    var year by remember(current.isbn) { mutableStateOf(current.year?.toString().orEmpty()) }
    var pages by remember(current.isbn) { mutableStateOf(current.pageCount?.toString().orEmpty()) }
    var language by remember(current.isbn) { mutableStateOf(current.languageCode.orEmpty()) }
    var series by remember(current.isbn) { mutableStateOf(current.seriesName.orEmpty()) }
    var location by remember { mutableStateOf("") }
    var extraWorks by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("") }
    var ageRating by remember(current.isbn) { mutableStateOf(current.ageRating.orEmpty()) }
    var flags by remember { mutableStateOf(RestrictionFlag.parse(current.restrictionFlags)) }
    var restrictionNote by remember { mutableStateOf("") }
    var toWishlist by remember { mutableStateOf(false) }
    var reviewed by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Cover(current.coverUrl, title, Modifier.size(108.dp, 156.dp))
            Column {
                Text(
                    if (current.isbn.isBlank()) "ISBN не указан" else "ISBN ${current.isbn}",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(title.ifBlank { "Без названия" }, style = MaterialTheme.typography.titleLarge)
                Text(authors)
            }
        }
        message?.let { Text(it) }
        OutlinedTextField(title, { title = it }, label = { Text("Название") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(authors, { authors = it }, label = { Text("Авторы") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(translators, { translators = it }, label = { Text("Переводчик") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(publisher, { publisher = it }, label = { Text("Издательство") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(year, { year = it }, label = { Text("Год") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(pages, { pages = it }, label = { Text("Страниц") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(language, { language = it }, label = { Text("Язык, код") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(series, { series = it }, label = { Text("Серия") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(genre, { genre = it }, label = { Text("Жанр") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(location, { location = it }, label = { Text("Место на полке") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(extraWorks, { extraWorks = it }, label = { Text("Произведения сборника, по одному в строке") }, modifier = Modifier.fillMaxWidth())
        Text("Возрастная маркировка, 436-ФЗ")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AgeRating.ALL.forEach { age ->
                FilterChip(
                    selected = ageRating == age,
                    onClick = { ageRating = if (ageRating == age) "" else age },
                    label = { Text(age) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                )
            }
        }
        Text("Ограничения по законодательству РФ")
        RestrictionFlag.ALL.forEach { code ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = code in flags,
                    onCheckedChange = { checked -> flags = if (checked) flags + code else flags - code },
                )
                Text(RestrictionFlag.label(code))
            }
        }
        OutlinedTextField(restrictionNote, { restrictionNote = it }, label = { Text("Текст предупреждения, если нужен") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !toWishlist, onClick = { toWishlist = false }, label = { Text("На полку") })
            FilterChip(selected = toWishlist, onClick = { toWishlist = true }, label = { Text("Хочу купить") })
        }
        FilterChip(selected = reviewed, onClick = { reviewed = !reviewed }, label = { Text("Карточка проверена") })
        Button(
            onClick = {
                vm.saveDraft(toWishlist, title, authors, translators, publisher, year, pages, language, series, location, extraWorks, genre, ageRating, flags, restrictionNote) { id ->
                    if (toWishlist) onSavedWish() else onSavedShelf(id)
                }
            },
            enabled = reviewed && title.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Сохранить") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookScreen(
    vm: LibraryViewModel,
    bookId: Long,
    onLend: () -> Unit,
    onAuthor: (Long) -> Unit,
    onSeries: (Long) -> Unit,
    onBook: (Long) -> Unit,
) {
    val details by vm.selectedBook.collectAsStateWithLifecycle()
    val lent by vm.lentItems.collectAsStateWithLifecycle()
    LaunchedEffect(bookId, lent) { vm.openBook(bookId) }
    val book = details
    var newWork by remember { mutableStateOf("") }
    var newWorkAuthors by remember { mutableStateOf("") }
    if (book == null || book.book.id != bookId) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Загрузка…") }
        return
    }
    val holder = lent.firstOrNull { it.book.id == bookId }
    val uriHandler = LocalUriHandler.current
    var ageRating by remember(book.book.id, book.book.ageRating) { mutableStateOf(book.book.ageRating.orEmpty()) }
    var flags by remember(book.book.id, book.book.restrictionFlags) { mutableStateOf(RestrictionFlag.parse(book.book.restrictionFlags)) }
    var restrictionNote by remember(book.book.id, book.book.restrictionNote) { mutableStateOf(book.book.restrictionNote.orEmpty()) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Cover(book.book.coverUri, book.book.title, Modifier.size(108.dp, 156.dp))
            Column {
                Text(book.book.title, style = MaterialTheme.typography.titleLarge)
                book.authors.forEach { author ->
                    Text(
                        author.name,
                        modifier = Modifier.clickable { onAuthor(author.id) },
                        color = MaterialTheme.colorScheme.primary,
                        textDecoration = TextDecoration.Underline,
                    )
                }
                if (book.translators.isNotBlank()) Text("Перевод: ${book.translators}")
                Text(
                    listOfNotNull(book.publisher, book.book.year?.toString(), book.book.isbn, book.book.ageRating).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                )
                book.publisherUrl?.let { url ->
                    Text(
                        url,
                        modifier = Modifier.clickable { uriHandler.openUri(url) },
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Text(holder?.let { "Сейчас у ${it.person.name}" } ?: "Дома", color = MaterialTheme.colorScheme.secondary)
            }
        }
        RestrictionFlag.parse(book.book.restrictionFlags).forEach { code ->
            Text(RestrictionFlag.label(code), style = MaterialTheme.typography.bodySmall)
        }
        book.book.restrictionNote?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        Text("Возраст и ограничения")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AgeRating.ALL.forEach { age ->
                FilterChip(
                    selected = ageRating == age,
                    onClick = { ageRating = if (ageRating == age) "" else age },
                    label = { Text(age) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                )
            }
        }
        RestrictionFlag.ALL.forEach { code ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = code in flags,
                    onCheckedChange = { checked -> flags = if (checked) flags + code else flags - code },
                )
                Text(RestrictionFlag.label(code), style = MaterialTheme.typography.bodySmall)
            }
        }
        OutlinedTextField(restrictionNote, { restrictionNote = it }, label = { Text("Текст предупреждения") }, modifier = Modifier.fillMaxWidth())
        OutlinedButton(onClick = { vm.updateBookLegal(bookId, ageRating.ifBlank { null }, flags, restrictionNote) }) {
            Text("Сохранить маркировку")
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(book.readingLabel, fontWeight = FontWeight.Medium)
            if (book.multiVolume) {
                StatusButtons { vm.setVolumeStatus(bookId, it) }
            } else if (!book.anthology) {
                book.works.firstOrNull()?.let { work ->
                    StatusButtons { vm.setWorkStatus(bookId, work.workId, it) }
                }
            }
        }
        Text("Произведения", fontWeight = FontWeight.Medium)
        book.works.forEach { work ->
            WorkBlock(
                work = work,
                showReading = book.anthology,
                onAuthor = onAuthor,
                onStatus = { vm.setWorkStatus(bookId, work.workId, it) },
                onRate = { criterionId, score -> vm.setRating(bookId, work.workId, criterionId, score) },
                onImpression = { vm.addImpression(bookId, work.workId, it) },
                onEditImpression = { id, text -> vm.updateImpression(bookId, id, text) },
                onDeleteImpression = { vm.deleteImpression(bookId, it) },
                onQuote = { text, page -> vm.addQuote(bookId, work.workId, text, page) },
                onEditQuote = { id, text, page -> vm.updateQuote(bookId, id, text, page) },
                onDeleteQuote = { vm.deleteQuote(bookId, it) },
            )
        }
        OutlinedTextField(newWork, { newWork = it }, label = { Text("Добавить произведение в книгу") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(newWorkAuthors, { newWorkAuthors = it }, label = { Text("Авторы произведения") }, modifier = Modifier.fillMaxWidth())
        OutlinedButton(onClick = {
            if (newWork.isNotBlank()) {
                vm.addWork(bookId, newWork, newWorkAuthors)
                newWork = ""
                newWorkAuthors = ""
            }
        }) { Text("Добавить в сборник") }
        if (holder == null) {
            Button(onClick = onLend, modifier = Modifier.fillMaxWidth()) { Text("Отдать") }
        } else {
            Button(onClick = { vm.giveBack(bookId) }, modifier = Modifier.fillMaxWidth()) { Text("Вернули") }
        }
        book.seriesId?.let { seriesId ->
            Column(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    book.series ?: "Серия",
                    modifier = Modifier.clickable { onSeries(seriesId) },
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                    textDecoration = TextDecoration.Underline,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(book.seriesBooks, key = { it.id }) { item ->
                        Column(
                            Modifier.width(88.dp).clickable { onBook(item.id) },
                        ) {
                            Cover(item.coverUri, item.title, Modifier.fillMaxWidth().aspectRatio(0.68f))
                            Spacer(Modifier.height(4.dp))
                            Text(item.title, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkBlock(
    work: WorkUi,
    showReading: Boolean,
    onAuthor: (Long) -> Unit,
    onStatus: (String) -> Unit,
    onRate: (Long, Int) -> Unit,
    onImpression: (String) -> Unit,
    onEditImpression: (Long, String) -> Unit,
    onDeleteImpression: (Long) -> Unit,
    onQuote: (String, String) -> Unit,
    onEditQuote: (Long, String, String) -> Unit,
    onDeleteQuote: (Long) -> Unit,
) {
    var impression by remember(work.workId) { mutableStateOf("") }
    var quote by remember(work.workId) { mutableStateOf("") }
    var quotePage by remember(work.workId) { mutableStateOf("") }
    var editingImpressionId by remember(work.workId) { mutableStateOf<Long?>(null) }
    var editingQuoteId by remember(work.workId) { mutableStateOf<Long?>(null) }
    var editingDiary by remember(work.workId) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(work.title, fontWeight = FontWeight.Medium)
        work.authors.forEach { author ->
            Text(
                author.name,
                modifier = Modifier.clickable { onAuthor(author.id) },
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            listOfNotNull(
                work.pageCount?.let { "$it стр." },
                work.languageCode,
                work.genres.joinToString().ifBlank { null },
                work.volumeNumber?.let { "том $it" },
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
        )
        work.annotation?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        if (showReading) {
            Text(work.statusLabel, style = MaterialTheme.typography.bodySmall)
            StatusButtons(onStatus)
        }
        if (work.status == ReadingStatus.READ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Оценки", fontWeight = FontWeight.Medium)
                IconButton(onClick = { editingDiary = !editingDiary }) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Изменить впечатления")
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                work.ratings.forEach { rating ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(rating.name, modifier = Modifier.width(96.dp))
                        (1..5).forEach { score ->
                            Icon(
                                imageVector = if ((rating.score ?: 0) >= score) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = "$score",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clickable { onRate(rating.criterionId, score) }
                                    .padding(2.dp),
                            )
                        }
                    }
                }
            }
            Text("Впечатления", fontWeight = FontWeight.Medium)
            work.impressions.forEach { item ->
                if (editingDiary && editingImpressionId == item.id) {
                    OutlinedTextField(impression, { impression = it }, label = { Text("Впечатление") }, modifier = Modifier.fillMaxWidth())
                    Row {
                        TextButton(onClick = {
                            if (impression.isNotBlank()) onEditImpression(item.id, impression)
                            editingImpressionId = null
                            impression = ""
                        }) { Text("Сохранить") }
                        TextButton(onClick = { editingImpressionId = null; impression = "" }) { Text("Отмена") }
                    }
                } else {
                    Text(
                        item.text,
                        modifier = if (editingDiary) Modifier.clickable { editingImpressionId = item.id; impression = item.text } else Modifier,
                    )
                    if (editingDiary) {
                        TextButton(onClick = { onDeleteImpression(item.id) }) { Text("Удалить") }
                    }
                }
                item.previews.forEach { preview ->
                    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)).padding(8.dp)) {
                        Text(preview.title, fontWeight = FontWeight.Medium)
                        if (preview.description.isNotBlank()) Text(preview.description, style = MaterialTheme.typography.bodySmall)
                        Text(preview.url, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (editingDiary && editingImpressionId == null) {
                OutlinedTextField(impression, { impression = it }, label = { Text("Впечатление или ссылка") }, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = {
                    if (impression.isNotBlank()) {
                        onImpression(impression)
                        impression = ""
                    }
                }) { Text("Сохранить впечатление") }
            }
            Text("Цитаты", fontWeight = FontWeight.Medium)
            work.quotes.forEach { quoteItem ->
                if (editingDiary && editingQuoteId == quoteItem.id) {
                    OutlinedTextField(quote, { quote = it }, label = { Text("Цитата") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(quotePage, { quotePage = it }, label = { Text("Страница") }, modifier = Modifier.fillMaxWidth())
                    Row {
                        TextButton(onClick = {
                            if (quote.isNotBlank()) onEditQuote(quoteItem.id, quote, quotePage)
                            editingQuoteId = null
                            quote = ""
                            quotePage = ""
                        }) { Text("Сохранить") }
                        TextButton(onClick = { editingQuoteId = null; quote = ""; quotePage = "" }) { Text("Отмена") }
                    }
                } else {
                    Text(
                        "«${quoteItem.text}»" + (quoteItem.page?.let { " · стр. $it" } ?: ""),
                        modifier = if (editingDiary) {
                            Modifier.clickable {
                                editingQuoteId = quoteItem.id
                                quote = quoteItem.text
                                quotePage = quoteItem.page?.toString().orEmpty()
                            }
                        } else {
                            Modifier
                        },
                    )
                    if (editingDiary) {
                        TextButton(onClick = { onDeleteQuote(quoteItem.id) }) { Text("Удалить") }
                    }
                }
            }
            if (editingDiary && editingQuoteId == null) {
                OutlinedTextField(quote, { quote = it }, label = { Text("Цитата") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(quotePage, { quotePage = it }, label = { Text("Страница") }, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = {
                    if (quote.isNotBlank()) {
                        onQuote(quote, quotePage)
                        quote = ""
                        quotePage = ""
                    }
                }) { Text("Добавить цитату") }
            }
        }
    }
}

@Composable
private fun StatusButtons(onStatus: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = { onStatus(ReadingStatus.READING) }) { Text("Читаю") }
        TextButton(onClick = { onStatus(ReadingStatus.READ) }) { Text("Прочитано") }
        TextButton(onClick = { onStatus(ReadingStatus.NOT_STARTED) }) { Text("Не начато") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthorScreen(vm: LibraryViewModel, authorId: Long, onBook: (Long) -> Unit) {
    val authorUi by vm.selectedAuthor.collectAsStateWithLifecycle()
    LaunchedEffect(authorId) { vm.openAuthor(authorId) }
    val current = authorUi
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (current == null) {
            Text("Загрузка…")
            return
        }
        current.author.photoUri?.let { photo ->
            Cover(photo, displayName(current.author), Modifier.size(96.dp))
        }
        current.author.countryCode?.let { Text("Страна: $it") }
        current.author.languageCode?.let { Text("Язык: $it") }
        if (current.loadingBio) Text("Загружаем сведения об авторе…")
        Text(current.author.bio ?: "Биография пока не найдена. Можно дополнить позже.")
        current.author.sourceUrl?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        Text("Книги на полке", fontWeight = FontWeight.Medium)
        current.books.forEach { book ->
            Text(book.title, modifier = Modifier.clickable { onBook(book.id) }, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeriesScreen(vm: LibraryViewModel, seriesId: Long, onBook: (Long) -> Unit) {
    val seriesUi by vm.selectedSeries.collectAsStateWithLifecycle()
    LaunchedEffect(seriesId) { vm.openSeries(seriesId) }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        seriesUi?.books?.forEach { book ->
            Text(book.title, modifier = Modifier.clickable { onBook(book.id) }, color = MaterialTheme.colorScheme.primary)
        } ?: Text("Загрузка…")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileScreen(vm: LibraryViewModel, session: AuthSession, onSession: (AuthSession) -> Unit) {
    val owner by vm.owner.collectAsStateWithLifecycle()
    val atHome by vm.booksAtHome.collectAsStateWithLifecycle()
    val lent by vm.lentItems.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf(false) }
    var name by remember(owner?.id, owner?.name) { mutableStateOf(owner?.name.orEmpty()) }
    var contact by remember(owner?.id, owner?.contact) { mutableStateOf(owner?.contact.orEmpty()) }
    var bio by remember(owner?.id, owner?.bio) { mutableStateOf(owner?.bio.orEmpty()) }
    var profileOpen by remember(owner?.id, owner?.profileOpen) { mutableStateOf(owner?.profileOpen == true) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ProfileHero(
            name = owner?.name ?: "Я",
            bio = owner?.bio,
            contact = owner?.contact,
            profileOpen = owner?.profileOpen == true,
            stats = listOf(
                "${atHome.size + lent.size}" to "книг",
                "${atHome.size}" to "дома",
                "${lent.size}" to "отдано",
            ),
            onEdit = { editing = !editing },
        )
        if (editing) {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Имя") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(contact, { contact = it }, label = { Text("Контакт") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(bio, { bio = it }, label = { Text("О себе") }, modifier = Modifier.fillMaxWidth())
                SettingToggle("Профиль открыт для поиска", profileOpen) { profileOpen = it }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { editing = false }, modifier = Modifier.weight(1f)) { Text("Отмена") }
                    Button(
                        onClick = {
                            vm.updateOwner(name, contact, bio, profileOpen)
                            editing = false
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Сохранить") }
                }
            }
        }
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            SettingsBlock(vm, session, onSession)
        }
    }
}

@Composable
private fun SettingsBlock(vm: LibraryViewModel, session: AuthSession, onSession: (AuthSession) -> Unit) {
    val criteria by vm.criteria.collectAsStateWithLifecycle()
    val shops by vm.shops.collectAsStateWithLifecycle()
    val publishers by vm.publisherCatalog.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val sync by vm.syncStatus.collectAsStateWithLifecycle()
    var serverUrl by remember(sync.serverUrl) { mutableStateOf(sync.serverUrl) }
    var name by remember { mutableStateOf("") }
    var shopName by remember { mutableStateOf("") }
    var shopUrl by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Настройки", style = MaterialTheme.typography.titleLarge)
        ThemeModeToggle()
        Text("Синхронизация", fontWeight = FontWeight.Medium)
        Text(sync.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
        Text(
            "Без сети приложение работает с локальной копией. Когда сеть появится, изменения уйдут на сервер.",
            style = MaterialTheme.typography.bodySmall,
        )
        OutlinedTextField(
            serverUrl,
            { serverUrl = it },
            label = { Text("Адрес сервера") },
            placeholder = { Text("http://10.0.2.2:8787") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        if (sync.libraryKey.isNotBlank()) {
            Text("Ключ библиотеки: ${sync.libraryKey}", style = MaterialTheme.typography.bodySmall)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.setServerUrl(serverUrl) }) { Text("Сохранить адрес") }
            OutlinedButton(onClick = { vm.syncNow() }, enabled = sync.serverUrl.isNotBlank() && !sync.syncing) {
                Text(if (sync.syncing) "Синхронизация…" else "Синхронизировать")
            }
        }
        val authContext = LocalContext.current
        val authStore = remember { AuthStore(authContext) }
        val scope = rememberCoroutineScope()
        var loadingServer by remember { mutableStateOf(false) }
        var confirmDeleteAccount by remember { mutableStateOf(false) }
        var confirmWipe by remember { mutableStateOf(false) }
        var wipePassword by remember { mutableStateOf("") }
        var actionError by remember { mutableStateOf<String?>(null) }
        var wiping by remember { mutableStateOf(false) }
        if (session.mode == AuthMode.GUEST) {
            Text("Вы вошли без регистрации. Данные остаются только на этом устройстве.", style = MaterialTheme.typography.bodySmall)
        }
        if (loadingServer) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                Text("Загружаю данные с сервера...")
            }
        }
        actionError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                authStore.clear()
                vm.logout()
                onSession(AuthSession())
            }) { Text("Выйти") }
        }
        if (session.mode == AuthMode.ACCOUNT) {
            OutlinedButton(
                onClick = {
                    actionError = null
                    scope.launch {
                        loadingServer = true
                        vm.pullFromServer()
                        loadingServer = false
                        confirmDeleteAccount = true
                    }
                },
                enabled = !loadingServer && !wiping,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Удалить аккаунт") }
        }
        OutlinedButton(
            onClick = {
                actionError = null
                wipePassword = ""
                confirmWipe = true
            },
            enabled = !loadingServer && !wiping,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Удалить все данные") }
        if (confirmDeleteAccount) {
            AlertDialog(
                onDismissRequest = { confirmDeleteAccount = false },
                text = {
                    Text("Дальнейшее согласие приведёт к удалению ваших данных на сервере. Далее синхронизация будет недоступна. Вы сможете пользоваться только приложением на данном устройстве. Вы уверены, что хотите продолжить?")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            confirmDeleteAccount = false
                            vm.deleteAccountKeepLocal(
                                session,
                                onDone = {
                                    authStore.saveGuest(session.serverUrl)
                                    onSession(AuthSession(mode = AuthMode.GUEST, serverUrl = session.serverUrl))
                                },
                                onError = { actionError = it },
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                    ) { Text("Да") }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDeleteAccount = false }) { Text("Нет") }
                },
            )
        }
        if (confirmWipe) {
            AlertDialog(
                onDismissRequest = { if (!wiping) confirmWipe = false },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Вы пытаетесь удалить все свои данные: и с сервера, и локальные. После этой операции восстановление будет невозможно. Вы уверены, что хотите продолжить?")
                        if (session.mode == AuthMode.ACCOUNT) {
                            OutlinedTextField(
                                wipePassword,
                                { wipePassword = it },
                                label = { Text("Пароль") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.error,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.error,
                                    focusedLabelColor = MaterialTheme.colorScheme.error,
                                    unfocusedLabelColor = MaterialTheme.colorScheme.error,
                                    cursorColor = MaterialTheme.colorScheme.error,
                                ),
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            wiping = true
                            actionError = null
                            vm.wipeAllData(
                                session,
                                wipePassword,
                                onDone = {
                                    wiping = false
                                    confirmWipe = false
                                    authStore.clear()
                                    onSession(AuthSession())
                                },
                                onError = {
                                    wiping = false
                                    actionError = it
                                },
                            )
                        },
                        enabled = !wiping && (session.mode != AuthMode.ACCOUNT || wipePassword.isNotBlank()),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                    ) { Text("Удалить") }
                },
                dismissButton = {
                    TextButton(onClick = { confirmWipe = false }, enabled = !wiping) { Text("Отмена") }
                },
            )
        }
        Text("Параметры оценки", fontWeight = FontWeight.Medium)
        Text("Каждый параметр оценивается от 1 до 5 после прочтения.")
        criteria.forEach { item ->
            var criterionName by remember(item.id, item.name) { mutableStateOf(item.name) }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    criterionName,
                    { criterionName = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                TextButton(onClick = { vm.renameCriterion(item, criterionName) }, enabled = criterionName.isNotBlank()) { Text("Ок") }
                TextButton(onClick = { vm.deleteCriterion(item.id) }) { Text("Удалить") }
            }
        }
        OutlinedTextField(name, { name = it }, label = { Text("Новый параметр") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            if (name.isNotBlank()) {
                vm.addCriterion(name)
                name = ""
            }
        }, enabled = name.isNotBlank()) { Text("Добавить") }

        Text("Любимые магазины", fontWeight = FontWeight.Medium)
        Text("В шаблоне поиска используйте {query}: туда подставится ISBN или название.", style = MaterialTheme.typography.bodySmall)
        shops.forEach { shop ->
            var editedName by remember(shop.id, shop.name) { mutableStateOf(shop.name) }
            var editedUrl by remember(shop.id, shop.searchUrlTemplate) { mutableStateOf(shop.searchUrlTemplate) }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = shop.enabled, onCheckedChange = { vm.setShopEnabled(shop, it) })
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedTextField(editedName, { editedName = it }, label = { Text("Магазин") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(editedUrl, { editedUrl = it }, label = { Text("Поиск с {query}") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    TextButton(
                        onClick = { vm.updateShop(shop, editedName, editedUrl) },
                        enabled = editedName.isNotBlank() && editedUrl.contains("{query}"),
                    ) { Text("Сохранить магазин") }
                }
                TextButton(onClick = { vm.deleteShop(shop.id) }) { Text("Удалить") }
            }
        }
        OutlinedTextField(shopName, { shopName = it }, label = { Text("Название магазина") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(shopUrl, { shopUrl = it }, label = { Text("Ссылка поиска с {query}") }, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = {
                if (shopName.isNotBlank() && shopUrl.contains("{query}")) {
                    vm.addShop(shopName, shopUrl)
                    shopName = ""
                    shopUrl = ""
                }
            },
            enabled = shopName.isNotBlank() && shopUrl.contains("{query}"),
        ) { Text("Добавить магазин") }

        Text("Сайты издательств", fontWeight = FontWeight.Medium)
        publishers.forEach { publisher ->
            var site by remember(publisher.id, publisher.websiteUrl) { mutableStateOf(publisher.websiteUrl.orEmpty()) }
            var search by remember(publisher.id, publisher.searchUrlTemplate) { mutableStateOf(publisher.searchUrlTemplate.orEmpty()) }
            Text(publisher.name, fontWeight = FontWeight.Medium)
            OutlinedTextField(site, { site = it }, label = { Text("Сайт") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(search, { search = it }, label = { Text("Поиск, шаблон с {query}") }, modifier = Modifier.fillMaxWidth())
            TextButton(onClick = { vm.updatePublisherSite(publisher.id, site, search) }) { Text("Сохранить сайт") }
        }

        Text("Полка и цены", fontWeight = FontWeight.Medium)
        SettingToggle("Показывать возраст на полке", prefs.showAgeOnShelf) { vm.setPref("showAgeOnShelf", it) }
        SettingToggle("Скрывать книги 18+", prefs.hideAdultBooks) { vm.setPref("hideAdultBooks", it) }
        SettingToggle("Обновлять цены при открытии списка желаний", prefs.autoRefreshPrices) { vm.setPref("autoRefreshPrices", it) }
        SettingToggle("Плитка по умолчанию", prefs.defaultGrid) { vm.setPref("defaultGrid", it) }
    }
}

@Composable
private fun SettingToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WishScreen(vm: LibraryViewModel, onScan: () -> Unit, onItem: (Long) -> Unit) {
    val items by vm.wishlistItems.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().padding(top = 12.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.End) {
            IconButton(onClick = onScan) {
                Icon(Icons.Outlined.QrCodeScanner, contentDescription = "Сканировать")
            }
        }
        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Список желаний пуст.") }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(items, key = { it.item.id }) { item ->
                    BookCard(
                        coverUri = item.item.coverUri,
                        title = item.item.title,
                        authors = item.authors.ifBlank { item.publisher.orEmpty() },
                        meta = item.item.ageRating,
                        onClick = { onItem(item.item.id) },
                        footer = {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    item.minPrice?.let { "от $it ₽" } ?: "цена ещё не найдена",
                                    color = if (item.minPrice != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                TextButton(onClick = { vm.purchase(item) }) { Text("Куплено") }
                            }
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WishDetailScreen(vm: LibraryViewModel, itemId: Long) {
    val items by vm.wishlistItems.collectAsStateWithLifecycle()
    val selected by vm.selectedWish.collectAsStateWithLifecycle()
    val busy by vm.priceBusy.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    LaunchedEffect(itemId, items) { vm.openWish(itemId) }
    val item = selected?.takeIf { it.item.id == itemId } ?: items.firstOrNull { it.item.id == itemId }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { vm.refreshWishPrices(itemId) }) { Text("Обновить") }
        }
        if (item == null) {
            Text("Загрузка…")
            return
        }
        BookCard(
            coverUri = item.item.coverUri,
            title = item.item.title,
            authors = item.authors,
            meta = listOfNotNull(item.publisher, item.item.isbn?.let { "ISBN $it" }, item.item.ageRating).joinToString(" · "),
            onClick = {},
        )
        if (busy) Text("Ищем цены на сайте издательства и в магазинах…")
        Text("Цены", fontWeight = FontWeight.Medium)
        if (item.quotes.isEmpty() && !busy) {
            Text("Цены пока не загружены.")
        }
        item.quotes.forEach { quote ->
            val cheapest = item.minPrice != null && quote.priceRub == item.minPrice
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable { uriHandler.openUri(quote.url) }
                    .padding(vertical = 6.dp),
            ) {
                Text(quote.shopName, fontWeight = FontWeight.Medium)
                Text(
                    quote.priceRub?.let { "$it ₽" } ?: (quote.note ?: "цена не найдена"),
                    color = if (cheapest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (cheapest) FontWeight.Medium else FontWeight.Normal,
                )
            }
        }
        Button(onClick = { vm.purchase(item) }, modifier = Modifier.fillMaxWidth()) { Text("Куплено") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LentScreen(vm: LibraryViewModel, onBook: (Long) -> Unit) {
    val items by vm.lentItems.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().padding(top = 12.dp)) {
        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Сейчас все книги дома.") }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(items, key = { it.loan.id }) { item ->
                    BookCard(
                        coverUri = item.book.coverUri,
                        title = item.book.title,
                        authors = "",
                        meta = "${item.person.name} · с ${formatDate(item.loan.lentAt)}",
                        onClick = { onBook(item.book.id) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeopleScreen(vm: LibraryViewModel, onPerson: (Long) -> Unit, onAdd: () -> Unit) {
    val items by vm.peopleItems.collectAsStateWithLifecycle()
    val query by vm.peopleQuery.collectAsStateWithLifecycle()
    val visible = if (query.isBlank()) {
        items
    } else {
        items.filter { item ->
            item.person.profileOpen && listOf(item.person.name, item.person.contact, item.person.bio, item.person.note)
                .any { it.orEmpty().contains(query, ignoreCase = true) }
        }
    }
    Column(Modifier.fillMaxSize().padding(top = 12.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = vm::setPeopleQuery,
                modifier = Modifier.weight(1f),
                placeholder = { Text("Поиск по открытым профилям") },
                singleLine = true,
            )
            TextButton(onClick = onAdd) { Text("Добавить") }
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(visible, key = { it.person.id }) { item ->
                Row(
                    Modifier.fillMaxWidth().clickable { onPerson(item.person.id) }.padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PersonAvatar(item.person.name, 48.dp)
                    Column(Modifier.weight(1f)) {
                        Text(item.person.name, fontWeight = FontWeight.Medium)
                        Text(
                            listOf(
                                if (item.person.profileOpen) "открытый профиль" else "закрытый профиль",
                                item.current.joinToString { it.title }.ifBlank { "сейчас без книг" },
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PersonScreen(vm: LibraryViewModel, personId: Long, onBook: (Long) -> Unit) {
    val items by vm.peopleItems.collectAsStateWithLifecycle()
    val person = items.firstOrNull { it.person.id == personId }
    var editing by remember { mutableStateOf(false) }
    var name by remember(person?.person?.id, person?.person?.name) { mutableStateOf(person?.person?.name.orEmpty()) }
    var contact by remember(person?.person?.id, person?.person?.contact) { mutableStateOf(person?.person?.contact.orEmpty()) }
    var bio by remember(person?.person?.id, person?.person?.bio) { mutableStateOf(person?.person?.bio.orEmpty()) }
    var profileOpen by remember(person?.person?.id, person?.person?.profileOpen) { mutableStateOf(person?.person?.profileOpen == true) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ProfileHero(
            name = person?.person?.name ?: "Человек",
            bio = person?.person?.bio ?: person?.person?.note,
            contact = person?.person?.contact,
            profileOpen = person?.person?.profileOpen == true,
            stats = listOf(
                "${person?.current?.size ?: 0}" to "на руках",
                "${person?.history?.size ?: 0}" to "выдач",
            ),
            onEdit = { editing = !editing },
        )
        if (editing) {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Имя") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(contact, { contact = it }, label = { Text("Контакт") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(bio, { bio = it }, label = { Text("Описание") }, modifier = Modifier.fillMaxWidth())
                SettingToggle("Профиль открыт для поиска", profileOpen) { profileOpen = it }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { editing = false }, modifier = Modifier.weight(1f)) { Text("Отмена") }
                    Button(
                        onClick = {
                            person?.person?.let { vm.updatePersonProfile(it, name, contact, bio, profileOpen) }
                            editing = false
                        },
                        enabled = person != null,
                        modifier = Modifier.weight(1f),
                    ) { Text("Сохранить") }
                }
            }
        }
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Сейчас на руках", fontWeight = FontWeight.Medium)
            if (person?.current.isNullOrEmpty()) {
                Text("Сейчас книг нет.", color = MaterialTheme.colorScheme.secondary)
            } else {
                person?.current?.forEach { book ->
                    BookCard(
                        coverUri = book.coverUri,
                        title = book.title,
                        authors = "",
                        meta = null,
                        onClick = { onBook(book.id) },
                    )
                }
            }
            Text("История", fontWeight = FontWeight.Medium)
            if (person?.history.isNullOrEmpty()) {
                Text("Выдач ещё не было.", color = MaterialTheme.colorScheme.secondary)
            } else {
                person?.history?.forEach { (loan, book) ->
                    val returned = loan.returnedAt?.let { "вернул(а) ${formatDate(it)}" } ?: "ещё не вернул(а)"
                    Text("${book?.title ?: "Книга"} · ${formatDate(loan.lentAt)} · $returned")
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPersonScreen(vm: LibraryViewModel, onSaved: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var profileOpen by remember { mutableStateOf(false) }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(name, { name = it }, label = { Text("Имя") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(contact, { contact = it }, label = { Text("Контакт") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(note, { note = it }, label = { Text("Заметка") }, modifier = Modifier.fillMaxWidth())
        SettingToggle("Профиль открыт для поиска", profileOpen) { profileOpen = it }
        Button(onClick = { vm.addPerson(name, contact, note, profileOpen) { onSaved() } }, enabled = name.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
            Text("Сохранить")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LendScreen(vm: LibraryViewModel, bookId: Long, onDone: () -> Unit, onAddPerson: () -> Unit) {
    val people by vm.peopleList.collectAsStateWithLifecycle()
    var selected by remember { mutableStateOf<Long?>(null) }
    var note by remember { mutableStateOf("") }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (people.isEmpty()) {
            Text("Сначала добавьте человека.")
            Button(onClick = onAddPerson) { Text("Добавить человека") }
        } else {
            people.forEach { person ->
                FilterChip(selected = selected == person.id, onClick = { selected = person.id }, label = { Text(person.name) })
            }
            OutlinedTextField(note, { note = it }, label = { Text("Заметка") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = { selected?.let { vm.lend(bookId, it, note, onDone) } }, enabled = selected != null, modifier = Modifier.fillMaxWidth()) {
                Text("Отдать")
            }
        }
    }
}

@Composable
private fun PersonAvatar(name: String, size: androidx.compose.ui.unit.Dp) {
    val initials = name.split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "?" }
    Box(
        Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center,
    ) {
        Text(initials, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ProfileHero(
    name: String,
    bio: String?,
    contact: String?,
    profileOpen: Boolean,
    stats: List<Pair<String, String>>,
    onEdit: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(156.dp)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(108.dp)
                    .background(MaterialTheme.colorScheme.primary),
            )
            Row(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Box(
                    Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.background)
                        .padding(4.dp),
                ) {
                    PersonAvatar(name, 80.dp)
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
                ) {
                    Icon(
                        Icons.Outlined.Edit,
                        contentDescription = "Редактировать",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Medium)
            Text(
                if (profileOpen) "Открытый профиль" else "Закрытый профиль",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
            )
            bio?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(8.dp))
                Text(it)
            }
            contact?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(4.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                stats.forEach { (value, label) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(value, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.titleMedium)
                        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
    }
}

@Composable
private fun BookCard(
    coverUri: String?,
    title: String,
    authors: String,
    meta: String?,
    onClick: () -> Unit,
    grid: Boolean = false,
    footer: (@Composable () -> Unit)? = null,
) {
    if (grid) {
        Column(Modifier.clickable(onClick = onClick)) {
            Cover(coverUri, title, Modifier.fillMaxWidth().aspectRatio(0.68f))
            Spacer(Modifier.height(6.dp))
            Text(title, fontWeight = FontWeight.Medium, maxLines = 2)
            if (authors.isNotBlank()) Text(authors, style = MaterialTheme.typography.bodySmall)
            meta?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            }
            footer?.invoke()
        }
    } else {
        Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Cover(coverUri, title, Modifier.size(56.dp, 80.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, fontWeight = FontWeight.Medium)
                    if (authors.isNotBlank()) {
                        Text(authors.ifBlank { "Автор не указан" }, style = MaterialTheme.typography.bodySmall)
                    }
                    meta?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
            footer?.invoke()
        }
    }
}

@Composable
private fun Cover(uri: String?, title: String, modifier: Modifier = Modifier) {
    val model = when {
        uri.isNullOrBlank() -> null
        uri.startsWith("http") -> uri
        else -> File(uri)
    }
    Box(
        modifier.clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.BottomStart,
    ) {
        if (model != null) {
            AsyncImage(model = model, contentDescription = title, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Text(title, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.padding(8.dp), maxLines = 4)
        }
    }
}
