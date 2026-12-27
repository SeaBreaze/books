package app.homelibrary.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.wrapContentHeight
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
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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

/** Экран полки: поиск, фильтры и карточки книг. */

/** Показывает полку: поиск, фильтры, сетку или список книг. */
@Composable
internal fun ShelfScreen(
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
    val shelfBookCount by vm.shelfBookCount.collectAsStateWithLifecycle()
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
            ActiveFilterBar(
                labels = activeLabels,
                filter = filter,
                onClear = vm::setFilter,
                onReset = { vm.setFilter(ShelfFilter()) },
            )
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
                if (shelfBookCount == 0) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("На полке ещё нет книг.")
                        Button(onClick = onScan) { Text("Сканировать") }
                    }
                } else {
                    Text("Нет книг по текущим фильтрам.")
                }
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
                        meta = item.lentTo?.let { "У $it" },
                        grid = true,
                        pending = item.book.catalogPending,
                        ageRating = item.ageRating.takeIf { prefs.showAgeOnShelf },
                        readingStatus = item.readingStatus,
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
                            item.series,
                            item.lentTo?.let { "у $it" },
                        ).joinToString(" · "),
                        pending = item.book.catalogPending,
                        ageRating = item.ageRating.takeIf { prefs.showAgeOnShelf },
                        readingStatus = item.readingStatus,
                        onClick = { onBook(item.book.id) },
                    )
                }
            }
        }
    }
}

/** Показывает активные фильтры полки с переносом по ширине экрана. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ActiveFilterBar(
    labels: List<ActiveFilter>,
    filter: ShelfFilter,
    onClear: (ShelfFilter) -> Unit,
    onReset: () -> Unit,
) {
    var expanded by remember(labels.map { it.label }) { mutableStateOf(false) }
    var fullHeight by remember { mutableStateOf(0) }
    var chipHeight by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val spacingPx = with(density) { 8.dp.roundToPx() }
    val twoRowsPx = if (chipHeight > 0) chipHeight * 2 + spacingPx else Int.MAX_VALUE
    val overflows = fullHeight > twoRowsPx + 1
    val collapsed = overflows && !expanded
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .then(
                    if (collapsed) {
                        Modifier.height(with(density) { twoRowsPx.toDp() }).clipToBounds()
                    } else {
                        Modifier
                    },
                ),
        ) {
            ActiveFilterFlow(
                labels = labels,
                filter = filter,
                onClear = onClear,
                onReset = onReset,
                onChipHeight = { chipHeight = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(align = Alignment.Top, unbounded = true)
                    .onSizeChanged { fullHeight = it.height },
            )
            if (collapsed) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(with(density) { chipHeight.toDp() })
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.background.copy(alpha = 0f),
                                    MaterialTheme.colorScheme.background,
                                ),
                            ),
                        ),
                )
                IconButton(
                    onClick = { expanded = true },
                    modifier = Modifier.align(Alignment.BottomEnd),
                ) {
                    Icon(Icons.Outlined.ExpandMore, contentDescription = "Развернуть фильтры")
                }
            }
        }
        if (overflows && expanded) {
            IconButton(onClick = { expanded = false }) {
                Icon(Icons.Outlined.ExpandLess, contentDescription = "Свернуть фильтры")
            }
        }
    }
}

/** Рисует активные фильтры и кнопку сброса с переносом на следующую строку. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveFilterFlow(
    labels: List<ActiveFilter>,
    filter: ShelfFilter,
    onClear: (ShelfFilter) -> Unit,
    onReset: () -> Unit,
    onChipHeight: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        labels.forEach { chip ->
            InputChip(
                selected = true,
                onClick = { onClear(chip.clear(filter)) },
                label = { Text(chip.label) },
                modifier = Modifier.onSizeChanged { onChipHeight(it.height) },
            )
        }
        TextButton(onClick = onReset) { Text("Сбросить") }
    }
}

/** Собирает подписи активных фильтров полки и действия для их снятия. */
internal fun shelfFilterLabels(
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

/** Показывает лист выбора фильтров полки. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShelfFilterSheet(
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
