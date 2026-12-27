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
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.ViewAgenda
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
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
import app.homelibrary.data.db.WorkType
import app.homelibrary.data.auth.AuthMode
import app.homelibrary.data.auth.AuthSession
import app.homelibrary.data.auth.AuthStore
import app.homelibrary.data.repo.LibraryRepository
import app.homelibrary.data.contents.ContentsOcr
import java.time.Instant
import java.time.ZoneOffset
import app.homelibrary.data.contents.ContentsParser
import app.homelibrary.ui.scan.ContentsCamera
import app.homelibrary.ui.scan.IsbnCameraPreview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import java.io.File

/** Экраны поиска книги, черновика, карточки книги, автора и серии. */

/** Ищет книгу по камере, ISBN или ссылке Читай-города. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ScanScreen(
    vm: LibraryViewModel,
    onDraft: () -> Unit,
    onBook: (Long) -> Unit,
    onWish: (Long) -> Unit,
) {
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
    var scanEpoch by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { if (!hasCamera) launcher.launch(Manifest.permission.CAMERA) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Box(
            Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            if (hasCamera) {
                key(scanEpoch) {
                    IsbnCameraPreview(Modifier.fillMaxSize()) { isbn ->
                        vm.lookupIsbn(isbn) { found ->
                            if (found == null) scanEpoch++ else openLookup(found, onDraft, onBook, onWish)
                        }
                    }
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
            onClick = { vm.lookupIsbn(manual) { found -> found?.let { openLookup(it, onDraft, onBook, onWish) } } },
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
            onClick = { vm.lookupIsbn(chitaiLink) { found -> found?.let { openLookup(it, onDraft, onBook, onWish) } } },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            enabled = chitaiLink.isNotBlank() && !busy,
        ) { Text("Найти по ссылке") }
    }
}

/** Открывает уже сохранённую карточку или черновик новой книги. */
private fun openLookup(
    found: app.homelibrary.data.isbn.BookDraft,
    onDraft: () -> Unit,
    onBook: (Long) -> Unit,
    onWish: (Long) -> Unit,
) {
    val bookId = found.existingBookId
    val wishId = found.existingWishlistId
    when {
        bookId != null -> onBook(bookId)
        wishId != null -> onWish(wishId)
        else -> onDraft()
    }
}

/** Показывает поле карточки товара, которое нельзя править. */
@Composable
private fun CatalogLine(label: String, value: String) {
    if (value.isBlank()) return
    Text("$label: $value", style = MaterialTheme.typography.bodySmall)
}

/** Показывает черновик карточки книги перед сохранением. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DraftScreen(
    vm: LibraryViewModel,
    onSavedShelf: (Long?) -> Unit,
    onSavedWish: (Long?) -> Unit,
) {
    val draft by vm.draft.collectAsStateWithLifecycle()
    val message by vm.lookupMessage.collectAsStateWithLifecycle()
    val locations by vm.locations.collectAsStateWithLifecycle()
    val scanAddsToWishlist by vm.scanAddsToWishlist.collectAsStateWithLifecycle()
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
    val bookAuthors = current.authors.map { it.trim() }.filter { it.isNotBlank() }
    var works by remember(current.isbn) {
        mutableStateOf(listOf(newWorkInput(current.title, bookAuthors, current.genres)))
    }
    var genre by remember { mutableStateOf("") }
    var ageRating by remember(current.isbn) { mutableStateOf(current.ageRating.orEmpty()) }
    var flags by remember { mutableStateOf(RestrictionFlag.parse(current.restrictionFlags)) }
    var restrictionNote by remember { mutableStateOf("") }
    var toWishlist by remember(current.isbn, scanAddsToWishlist) { mutableStateOf(scanAddsToWishlist) }
    var scanningContents by remember { mutableStateOf(false) }
    var contentsBusy by remember { mutableStateOf(false) }
    var contentsMessage by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    var hasCamera by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCamera = granted
        if (granted) scanningContents = true
    }

    if (scanningContents) {
        ContentsScanPane(
            hasCamera = hasCamera,
            busy = contentsBusy,
            message = contentsMessage,
            onBusy = { contentsBusy = it },
            onMessage = { contentsMessage = it },
            onTitles = { titles ->
                works = appendScannedWorks(works, titles, bookAuthors, current.genres, current.title)
                contentsMessage = "Добавлено произведений: ${titles.size}"
                scanningContents = false
            },
            onClose = { scanningContents = false },
        )
        return
    }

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
        OutlinedTextField(title, { title = it }, label = { Text("Название на полке") }, modifier = Modifier.fillMaxWidth())
        CatalogLine("Название", current.title)
        CatalogLine("Авторы", authors)
        CatalogLine("Переводчик", translators)
        CatalogLine("Издательство", publisher)
        CatalogLine("Год", year)
        CatalogLine("Страниц", pages)
        CatalogLine("Язык", language)
        CatalogLine("Серия", series)
        CatalogLine("Жанр", current.genres.joinToString(", "))
        LocationMenu(location, locations) { location = it }
        WorksEditor(
            works = works,
            bookAuthors = bookAuthors,
            message = contentsMessage,
            onWorks = { works = it },
            onScan = {
                if (hasCamera) scanningContents = true else cameraLauncher.launch(Manifest.permission.CAMERA)
            },
        )
        Text("Возрастная маркировка, 436-ФЗ")
        Text(ageRating.ifBlank { "Нет данных издательства" })
        Text("Ограничения по законодательству РФ")
        if (flags.isEmpty()) {
            Text("Нет данных издательства и Читай-города")
        } else {
            flags.forEach { code -> Text(RestrictionFlag.label(code)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !toWishlist, onClick = { toWishlist = false }, label = { Text("На полку") })
            FilterChip(selected = toWishlist, onClick = { toWishlist = true }, label = { Text("Хочу купить") })
        }
        Button(
            onClick = {
                vm.saveDraft(toWishlist, title, authors, translators, publisher, year, pages, language, series, location, works, genre, ageRating, flags, restrictionNote) { id ->
                    if (toWishlist) onSavedWish(id) else onSavedShelf(id)
                }
            },
            enabled = title.isNotBlank() || current.isbn.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Сохранить") }
    }
}

/** Показывает карточку книги, чтение, выдачу и произведения. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BookScreen(
    vm: LibraryViewModel,
    bookId: Long,
    onLend: () -> Unit,
    onAuthor: (Long) -> Unit,
    onSeries: (Long) -> Unit,
    onBook: (Long) -> Unit,
    onPublisher: (Long) -> Unit,
    onDeleted: () -> Unit,
) {
    val details by vm.selectedBook.collectAsStateWithLifecycle()
    val lent by vm.lentItems.collectAsStateWithLifecycle()
    val locations by vm.locations.collectAsStateWithLifecycle()
    LaunchedEffect(bookId, lent) { vm.openBook(bookId) }
    val book = details
    if (book == null || book.book.id != bookId) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Загрузка…") }
        return
    }
    val holder = lent.firstOrNull { it.book.id == bookId }
    var editing by remember(book.book.id) { mutableStateOf(false) }
    var confirmDelete by remember(book.book.id) { mutableStateOf(false) }
    var shelfTitle by remember(book.book.id, book.book.title) { mutableStateOf(book.book.title) }
    var location by remember(book.book.id, book.book.location) { mutableStateOf(book.book.location.orEmpty()) }
    var workRows by remember(book.book.id) { mutableStateOf(book.works.map { it.toWorkInput() }) }
    var scanningContents by remember(book.book.id) { mutableStateOf(false) }
    var contentsBusy by remember(book.book.id) { mutableStateOf(false) }
    var editMessage by remember(book.book.id) { mutableStateOf<String?>(null) }
    var refreshing by remember(book.book.id) { mutableStateOf(false) }
    val context = LocalContext.current
    var hasCamera by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCamera = granted
        if (granted) scanningContents = true
    }
    if (scanningContents) {
        ContentsScanPane(
            hasCamera = hasCamera,
            busy = contentsBusy,
            message = editMessage,
            onBusy = { contentsBusy = it },
            onMessage = { editMessage = it },
            onTitles = { titles ->
                workRows = appendScannedWorks(
                    workRows,
                    titles,
                    book.authors.map { it.name },
                    book.works.flatMap { it.genres }.distinct(),
                    book.book.title,
                )
                editMessage = "Добавлено произведений: ${titles.size}"
                scanningContents = false
            },
            onClose = { scanningContents = false },
        )
        return
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (!editing) {
                IconButton(
                    onClick = {
                        workRows = book.works.map { it.toWorkInput() }
                        shelfTitle = book.book.title
                        location = book.book.location.orEmpty()
                        editing = true
                    },
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Редактировать")
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Cover(book.book.coverUri, book.book.title, Modifier.size(108.dp, 156.dp))
            Column {
                Text(book.book.title, style = MaterialTheme.typography.titleLarge)
                AuthorNames(book.authors, onAuthor)
                if (book.translators.isNotBlank()) Text("Перевод: ${book.translators}")
                book.publisher?.let { name ->
                    val publisherId = book.publisherId
                    Text(
                        name,
                        modifier = if (publisherId != null) Modifier.clickable { onPublisher(publisherId) } else Modifier,
                        color = if (publisherId != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (publisherId != null) TextDecoration.Underline else TextDecoration.None,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Text(holder?.let { "Сейчас у ${it.person.name}" } ?: "Дома", color = MaterialTheme.colorScheme.secondary)
                if (!editing) {
                    book.book.location?.let { Text("Место на полке: $it", style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
        if (book.book.catalogPending) {
            Text("Карточка загрузится, когда появится сеть", style = MaterialTheme.typography.bodySmall)
        }
        if (editing) {
            OutlinedTextField(shelfTitle, { shelfTitle = it }, label = { Text("Название на полке") }, modifier = Modifier.fillMaxWidth())
            LocationMenu(location, locations) { location = it }
            WorksEditor(
                works = workRows,
                bookAuthors = book.authors.map { it.name },
                message = null,
                onWorks = { workRows = it },
                onScan = {
                    if (hasCamera) scanningContents = true else cameraLauncher.launch(Manifest.permission.CAMERA)
                },
            )
            OutlinedButton(
                onClick = {
                    refreshing = true
                    editMessage = "Обновляем карточку…"
                    vm.refreshBookCatalog(bookId) { updated ->
                        refreshing = false
                        editMessage = if (updated) "Карточка обновлена" else "Не удалось обновить карточку"
                    }
                },
                enabled = !refreshing && !book.book.isbn.isNullOrBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Обновить с издательства и Читай-города") }
            editMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        vm.saveBookEdits(
                            bookId,
                            shelfTitle,
                            location,
                            workRows,
                        )
                        editing = false
                    },
                    enabled = shelfTitle.isNotBlank(),
                ) { Text("Сохранить") }
                OutlinedButton(
                    onClick = {
                        shelfTitle = book.book.title
                        location = book.book.location.orEmpty()
                        workRows = book.works.map { it.toWorkInput() }
                        editMessage = null
                        editing = false
                    },
                ) { Text("Отмена") }
            }
        }
        book.book.ageRating?.let { Text("Возраст: $it", style = MaterialTheme.typography.bodySmall) }
        RestrictionFlag.parse(book.book.restrictionFlags).forEach { code ->
            Text(RestrictionFlag.label(code), style = MaterialTheme.typography.bodySmall)
        }
        book.book.restrictionNote?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        if (book.multiVolume) {
            StatusMenu(book.readingStatus) { vm.setVolumeStatus(bookId, it) }
            if (book.readingStatus == ReadingStatus.READ || book.readingStatus == ReadingStatus.READING) {
                ReadingDates(book.startedAt, book.finishedAt, book.readingStatus == ReadingStatus.READ) { started, finished ->
                    vm.setBookReadingDates(bookId, started, finished)
                }
            }
        } else if (!book.anthology) {
            book.works.firstOrNull()?.let { work ->
                StatusMenu(work.status) { vm.setWorkStatus(bookId, work.workId, it) }
                if (work.status == ReadingStatus.READ || work.status == ReadingStatus.READING) {
                    ReadingDates(work.startedAt, work.finishedAt, work.status == ReadingStatus.READ) { started, finished ->
                        vm.setWorkReadingDates(bookId, work.workId, started, finished)
                    }
                }
            }
        }
        if (!book.anthology) {
            Text("Описание", fontWeight = FontWeight.Medium)
            book.works.firstOrNull()?.annotation?.let { ExpandableText(it) }
        } else {
            Text("Произведения", fontWeight = FontWeight.Medium)
        }
        if (!book.anthology) BookSpecs(book, onSeries)
        book.works.forEach { work ->
            if (book.anthology || work.status == ReadingStatus.READ) {
                WorkBlock(
                    work = work,
                    showHeading = book.anthology,
                    showAuthors = book.anthology,
                    showAnnotation = book.anthology,
                    showReading = book.anthology,
                    onAuthor = onAuthor,
                    onStatus = { vm.setWorkStatus(bookId, work.workId, it) },
                    onDates = { started, finished -> vm.setWorkReadingDates(bookId, work.workId, started, finished) },
                    onRate = { criterionId, score -> vm.setRating(bookId, work.workId, criterionId, score) },
                    onImpression = { vm.addImpression(bookId, work.workId, it) },
                    onEditImpression = { id, text -> vm.updateImpression(bookId, id, text) },
                    onDeleteImpression = { vm.deleteImpression(bookId, it) },
                    onQuote = { text, page -> vm.addQuote(bookId, work.workId, text, page) },
                    onEditQuote = { id, text, page -> vm.updateQuote(bookId, id, text, page) },
                    onDeleteQuote = { vm.deleteQuote(bookId, it) },
                )
            }
        }
        if (book.anthology) BookSpecs(book, onSeries)
        if (holder == null) {
            Button(onClick = onLend, modifier = Modifier.fillMaxWidth()) { Text("Отдать") }
        } else {
            Button(onClick = { vm.giveBack(bookId) }, modifier = Modifier.fillMaxWidth()) { Text("Вернули") }
        }
        TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) { Text("Удалить") }
        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                text = { Text("Вы точно хотите удалить эту книгу?") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            confirmDelete = false
                            vm.deleteBook(bookId, onDeleted)
                        },
                    ) { Text("Удалить") }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDelete = false }) { Text("Отмена") }
                },
            )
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

/** Показывает одно произведение, оценки, впечатления и цитаты. */
@Composable
internal fun WorkBlock(
    work: WorkUi,
    showHeading: Boolean,
    showAuthors: Boolean,
    showAnnotation: Boolean,
    showReading: Boolean,
    onAuthor: (Long) -> Unit,
    onStatus: (String) -> Unit,
    onDates: (Long?, Long?) -> Unit,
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
        if (showHeading) Text(work.title, fontWeight = FontWeight.Medium)
        if (showAuthors) AuthorNames(work.authors, onAuthor)
        if (showHeading) {
            Text(
                listOfNotNull(
                    work.languageCode,
                    work.volumeNumber?.let { "том $it" },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (showAnnotation) work.annotation?.let { ExpandableText(it) }
        if (showReading) StatusMenu(work.status, onStatus)
        if (showReading && (work.status == ReadingStatus.READ || work.status == ReadingStatus.READING)) {
            ReadingDates(work.startedAt, work.finishedAt, work.status == ReadingStatus.READ, onDates)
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
                                imageVector = if ((rating.score ?: 0) >= score) RatingIcons.filled(rating.icon) else RatingIcons.outlined(rating.icon),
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
            if (work.impressions.isNotEmpty()) {
                Text("Впечатления", fontWeight = FontWeight.Medium)
            }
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
            if (work.quotes.isNotEmpty()) {
                Text("Цитаты", fontWeight = FontWeight.Medium)
            }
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

/** Показывает автора, биографию и его книги на полке. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AuthorScreen(vm: LibraryViewModel, authorId: Long, onBook: (Long) -> Unit) {
    val authorUi by vm.selectedAuthor.collectAsStateWithLifecycle()
    val shelf by vm.shelf.collectAsStateWithLifecycle()
    val grid by vm.gridMode.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    LaunchedEffect(authorId) { vm.openAuthor(authorId) }
    val current = authorUi
    val books = shelf.filter { authorId in it.authorIds }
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
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Книги на полке", modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
            IconButton(onClick = vm::toggleGridMode) {
                Icon(
                    if (grid) Icons.Outlined.GridView else Icons.Outlined.ViewAgenda,
                    contentDescription = if (grid) "Плитка, переключить на строки" else "Строки, переключить на плитку",
                )
            }
        }
        ShelfBooks(books, grid, prefs.showAgeOnShelf, onBook)
    }
}

/** Показывает необязательные даты начала и окончания чтения. */
@Composable
private fun ReadingDates(
    startedAt: Long?,
    finishedAt: Long?,
    showFinished: Boolean,
    onChange: (Long?, Long?) -> Unit,
) {
    DateChoice("Дата начала", startedAt) { onChange(it, finishedAt) }
    if (showFinished) {
        DateChoice("Дата окончания", finishedAt) { onChange(startedAt, it) }
    }
}

/** Показывает одну необязательную дату чтения и открывает календарь. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateChoice(label: String, value: Long?, onChange: (Long?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { open = true }) {
            Text(value?.let { "$label: ${formatReadingDate(it)}" } ?: label)
        }
        if (value != null) {
            TextButton(onClick = { onChange(null) }) { Text("Убрать") }
        }
    }
    if (open) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = value)
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        picker.selectedDateMillis?.let(onChange)
                        open = false
                    },
                ) { Text("Выбрать") }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Отмена") } },
        ) {
            DatePicker(state = picker)
        }
    }
}

/** Показывает дату чтения в виде дня, месяца и года. */
private fun formatReadingDate(millis: Long): String {
    val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
    return "%02d.%02d.%04d".format(date.dayOfMonth, date.monthValue, date.year)
}

/** Собирает строку редактора для нового произведения. */
private fun newWorkInput(title: String, authors: List<String>, genres: List<String>): app.homelibrary.domain.WorkInput {
    return app.homelibrary.domain.WorkInput(
        title = title,
        authors = authors,
        workType = WorkType.detect(title, genres) ?: WorkType.NOVEL,
    )
}

/** Переводит произведение книги в строку редактора. */
private fun WorkUi.toWorkInput(): app.homelibrary.domain.WorkInput {
    return app.homelibrary.domain.WorkInput(
        workId = workId,
        title = title,
        authors = authors.map { it.name },
        workType = workType,
    )
}

/** Добавляет отсканированные названия к списку произведений. */
private fun appendScannedWorks(
    current: List<app.homelibrary.domain.WorkInput>,
    titles: List<String>,
    authors: List<String>,
    genres: List<String>,
    starterTitle: String,
): List<app.homelibrary.domain.WorkInput> {
    val known = current.map { it.title.trim() }.filter { it.isNotBlank() }.toMutableSet()
    val starterOnly = current.size == 1 && current.first().workId == null && current.first().title.trim() == starterTitle.trim()
    val base = if (starterOnly) emptyList() else current
    if (starterOnly) known.clear()
    val added = titles.map { it.trim() }.filter { it.isNotBlank() && known.add(it) }.map { title ->
        newWorkInput(title, authors, genres)
    }
    return base + added
}

/** Показывает список произведений: название, авторы и тип. */
@Composable
private fun WorksEditor(
    works: List<app.homelibrary.domain.WorkInput>,
    bookAuthors: List<String>,
    message: String?,
    onWorks: (List<app.homelibrary.domain.WorkInput>) -> Unit,
    onScan: () -> Unit,
) {
    Text("Произведения", fontWeight = FontWeight.Medium)
    OutlinedButton(onClick = onScan, modifier = Modifier.fillMaxWidth()) {
        Text("Сканировать содержание")
    }
    message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    works.forEachIndexed { index, work ->
        Column(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = work.title,
                onValueChange = { title ->
                    onWorks(works.toMutableList().also { it[index] = work.copy(title = title) })
                },
                label = { Text("Название") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            val authorOptions = (bookAuthors + work.authors).distinct().map { it to it }
            MultiChoice(
                label = "Авторы",
                options = authorOptions,
                selected = work.authors.toSet(),
                onChange = { selected ->
                    onWorks(works.toMutableList().also { rows ->
                        rows[index] = work.copy(authors = authorOptions.map { it.first }.filter { it in selected })
                    })
                },
                emptyLabel = "Авторы",
                showSelectedNames = true,
            )
            WorkTypeMenu(work.workType) { type ->
                onWorks(works.toMutableList().also { it[index] = work.copy(workType = type) })
            }
            TextButton(onClick = { onWorks(works.filterIndexed { row, _ -> row != index }) }) {
                Text("Убрать")
            }
        }
    }
    OutlinedButton(
        onClick = { onWorks(works + newWorkInput("", bookAuthors, emptyList())) },
        modifier = Modifier.fillMaxWidth(),
    ) { Text("Добавить произведение") }
}

/** Показывает камеру для съёмки страницы содержания. */
@Composable
private fun ContentsScanPane(
    hasCamera: Boolean,
    busy: Boolean,
    message: String?,
    onBusy: (Boolean) -> Unit,
    onMessage: (String?) -> Unit,
    onTitles: (List<String>) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxSize()) {
        if (hasCamera) {
            ContentsCamera(
                enabled = !busy,
                onCaptured = { photo ->
                    onBusy(true)
                    onMessage("Читаем содержание…")
                    scope.launch {
                        val titles = runCatching {
                            withContext(Dispatchers.IO) {
                                ContentsParser.titles(ContentsOcr(context).read(photo))
                            }
                        }.getOrDefault(emptyList())
                        photo.delete()
                        if (titles.isEmpty()) {
                            onMessage("Не удалось прочитать содержание. Снимите страницу ещё раз")
                        } else {
                            onTitles(titles)
                        }
                        onBusy(false)
                    }
                },
                onError = { text ->
                    onMessage(text)
                    onBusy(false)
                },
            )
        } else {
            Text("Разрешите камеру, чтобы снять содержание", modifier = Modifier.padding(16.dp))
        }
        TextButton(
            onClick = onClose,
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
        ) { Text("Закрыть") }
        if (busy) {
            Text("Читаем содержание…", modifier = Modifier.align(Alignment.Center))
        } else {
            message?.let {
                Text(
                    it,
                    modifier = Modifier.align(Alignment.Center).padding(16.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}

/** Показывает первых трёх авторов и раскрывает остальных. */
@Composable
private fun AuthorNames(authors: List<AuthorRef>, onAuthor: (Long) -> Unit) {
    var expanded by remember(authors) { mutableStateOf(false) }
    val shown = if (expanded || authors.size <= 3) authors else authors.take(3)
    shown.forEach { author ->
        Text(
            author.name,
            modifier = Modifier.clickable { onAuthor(author.id) },
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline,
        )
    }
    if (authors.size > 3) {
        TextButton(onClick = { expanded = !expanded }) {
            Icon(
                if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "Свернуть авторов" else "Показать всех авторов",
            )
            Text(if (expanded) "Свернуть" else "Ещё ${authors.size - 3}")
        }
    }
}

/** Показывает первые восемь строк текста и раскрывает остальное. */
@Composable
private fun ExpandableText(text: String) {
    var expanded by remember(text) { mutableStateOf(false) }
    var canExpand by remember(text) { mutableStateOf(false) }
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        maxLines = if (expanded) Int.MAX_VALUE else 8,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { if (!expanded && it.hasVisualOverflow) canExpand = true },
    )
    if (canExpand || expanded) {
        TextButton(onClick = { expanded = !expanded }) {
            Text(if (expanded) "Свернуть" else "Показать полностью")
        }
    }
}

/** Показывает характеристики книги в два столбца. */
@Composable
private fun BookSpecs(book: BookUi, onSeries: (Long) -> Unit) {
    val genres = book.works.flatMap { it.genres }.distinct()
    val rows = buildList {
        book.book.isbn?.takeIf { it.isNotBlank() }?.let { add("ISBN" to it) }
        book.series?.let { add("Книга цикла" to it) }
        book.book.year?.let { add("Год издания" to it.toString()) }
        if (genres.isNotEmpty()) add("Жанры" to genres.joinToString())
        book.book.pageCount?.let { add("Количество страниц" to it.toString()) }
        if (!book.anthology) {
            book.works.firstOrNull()?.let { add("Тип произведения" to WorkType.label(it.workType)) }
        }
    }
    if (rows.isEmpty()) return
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("Характеристики", fontWeight = FontWeight.Medium)
        rows.forEach { (name, value) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                val seriesId = book.seriesId
                if (name == "Книга цикла" && seriesId != null) {
                    Text(
                        value,
                        modifier = Modifier.weight(1f).clickable { onSeries(seriesId) },
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    Text(value, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

/** Показывает издательство, его адрес и книги на полке. */
@Composable
internal fun PublisherScreen(vm: LibraryViewModel, publisherId: Long, onBook: (Long) -> Unit) {
    val publisherUi by vm.selectedPublisher.collectAsStateWithLifecycle()
    val shelf by vm.shelf.collectAsStateWithLifecycle()
    val grid by vm.gridMode.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    LaunchedEffect(publisherId) { vm.openPublisher(publisherId) }
    val current = publisherUi
    var groupBySeries by remember(publisherId) { mutableStateOf(false) }
    val books = shelf.filter { it.book.publisherId == publisherId }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (current == null || current.publisher.id != publisherId) {
            Text("Загрузка…")
            return
        }
        Text(current.publisher.name, style = MaterialTheme.typography.titleLarge)
        val address = current.publisher.websiteUrl
        if (address.isNullOrBlank()) {
            Text("Адрес пока не указан")
        } else {
            Text("Адрес", fontWeight = FontWeight.Medium)
            Text(
                address,
                modifier = Modifier.clickable { uriHandler.openUri(address) },
                color = MaterialTheme.colorScheme.primary,
                textDecoration = TextDecoration.Underline,
            )
        }
        current.publisher.note?.let { Text(it) }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Книги на полке", modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
            IconButton(onClick = vm::toggleGridMode) {
                Icon(
                    if (grid) Icons.Outlined.GridView else Icons.Outlined.ViewAgenda,
                    contentDescription = if (grid) "Плитка, переключить на строки" else "Строки, переключить на плитку",
                )
            }
        }
        FilterChip(
            selected = groupBySeries,
            onClick = { groupBySeries = !groupBySeries },
            label = { Text("Сгруппировать по сериям") },
        )
        if (groupBySeries) {
            SeriesBookGroups(books, grid, prefs.showAgeOnShelf, onBook)
        } else {
            ShelfBooks(books, grid, prefs.showAgeOnShelf, onBook)
        }
    }
}

/** Показывает книги выбранной серии. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SeriesScreen(vm: LibraryViewModel, seriesId: Long, onBook: (Long) -> Unit) {
    val seriesUi by vm.selectedSeries.collectAsStateWithLifecycle()
    LaunchedEffect(seriesId) { vm.openSeries(seriesId) }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        seriesUi?.books?.forEach { book ->
            Text(book.title, modifier = Modifier.clickable { onBook(book.id) }, color = MaterialTheme.colorScheme.primary)
        } ?: Text("Загрузка…")
    }
}
