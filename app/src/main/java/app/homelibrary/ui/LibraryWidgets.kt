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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Schedule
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
import app.homelibrary.data.db.WorkType
import app.homelibrary.domain.ReadingRules
import app.homelibrary.data.db.RestrictionFlag
import app.homelibrary.data.auth.AuthMode
import app.homelibrary.data.auth.AuthSession
import app.homelibrary.data.auth.AuthStore
import app.homelibrary.data.repo.LibraryRepository
import app.homelibrary.ui.scan.IsbnCameraPreview
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import java.io.File

/** Общие виджеты карточек, обложек, фильтров и профиля. */

internal data class ActiveFilter(val label: String, val clear: (ShelfFilter) -> ShelfFilter)

@Composable
internal fun <T> ChoiceRow(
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

/** Показывает раскрывающийся список фильтра с выбором нескольких значений. */
@Composable
internal fun <T> MultiChoice(
    label: String,
    options: List<Pair<T, String>>,
    selected: Set<T>,
    emptyLabel: String = "$label: любой",
    showSelectedNames: Boolean = false,
    onChange: (Set<T>) -> Unit,
) {
    if (options.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val visible = options.filter { matchesFilterQuery(it.second, query) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surface)
                .clickable { open = !open }
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                when {
                    selected.isEmpty() -> emptyLabel
                    showSelectedNames -> "$label: " + options.filter { it.first in selected }.joinToString { it.second }
                    else -> "$label: ${selected.size}"
                },
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (open) "Список раскрыт" else "Список свернут",
            )
        }
        if (open) {
            if (options.size > 10) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Поиск") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            }
            visible.forEach { (value, name) ->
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

/** Проверяет, подходит ли название пункта списка под строку поиска. */
internal fun matchesFilterQuery(name: String, query: String): Boolean {
    val needle = query.trim()
    return needle.isEmpty() || name.contains(needle, ignoreCase = true)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> ChoiceMenu(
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

/** Показывает статус чтения раскрывающимся списком. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StatusMenu(status: String, onStatus: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val options = buildList {
        add(ReadingStatus.NOT_STARTED to "Не начато")
        add(ReadingStatus.READING to "Читаю")
        add(ReadingStatus.READ to "Прочитано")
        if (status == ReadingStatus.ABANDONED) add(ReadingStatus.ABANDONED to "Брошено")
    }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = options.firstOrNull { it.first == status }?.second ?: ReadingRules.label(status),
            onValueChange = {},
            readOnly = true,
            label = { Text("Статус") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (value, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        onStatus(value)
                        expanded = false
                    },
                )
            }
        }
    }
}

/** Показывает тип произведения раскрывающимся списком. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WorkTypeMenu(workType: String, onType: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = WorkType.label(workType),
            onValueChange = {},
            readOnly = true,
            label = { Text("Тип произведения") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            WorkType.ALL.forEach { value ->
                DropdownMenuItem(
                    text = { Text(WorkType.label(value)) },
                    onClick = {
                        onType(value)
                        expanded = false
                    },
                )
            }
        }
    }
}

/** Показывает место хранения как выпадающий список с возможностью ввести новое. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LocationMenu(value: String, locations: List<String>, onChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            label = { Text("Место на полке") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryEditable).fillMaxWidth(),
            singleLine = true,
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            locations.forEach { place ->
                DropdownMenuItem(
                    text = { Text(place) },
                    onClick = {
                        onChange(place)
                        expanded = false
                    },
                )
            }
        }
    }
}

/** Показывает переключатель настройки с подписью. */
@Composable
internal fun SettingToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label)
    }
}

/** Показывает круг с инициалами человека. */
@Composable
internal fun PersonAvatar(name: String, size: androidx.compose.ui.unit.Dp) {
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

/** Показывает шапку профиля со статистикой и кнопкой правки. */
@Composable
internal fun ProfileHero(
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

/** Показывает карточку книги так же, как на полке. */
@Composable
internal fun ShelfBookCard(
    item: ShelfItem,
    grid: Boolean,
    showAge: Boolean,
    onBook: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    BookCard(
        coverUri = item.book.coverUri,
        title = item.book.title,
        authors = item.authors,
        meta = if (grid) {
            item.lentTo?.let { "У $it" }
        } else {
            listOfNotNull(item.series, item.lentTo?.let { "у $it" }).joinToString(" · ")
        },
        grid = grid,
        pending = item.book.catalogPending,
        ageRating = item.ageRating.takeIf { showAge },
        readingStatus = item.readingStatus,
        onClick = { onBook(item.book.id) },
        modifier = modifier,
    )
}

/** Показывает книги плиткой или строками, как на полке. */
@Composable
internal fun ShelfBooks(
    items: List<ShelfItem>,
    grid: Boolean,
    showAge: Boolean,
    onBook: (Long) -> Unit,
) {
    if (grid) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { item ->
                        ShelfBookCard(item, grid = true, showAge = showAge, onBook = onBook, modifier = Modifier.weight(1f))
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items.forEach { item ->
                ShelfBookCard(item, grid = false, showAge = showAge, onBook = onBook)
            }
        }
    }
}

/** Показывает серии: книги листаются вбок или раскрываются как на полке. */
@Composable
internal fun SeriesBookGroups(
    items: List<ShelfItem>,
    grid: Boolean,
    showAge: Boolean,
    onBook: (Long) -> Unit,
) {
    val groups = items.groupBy { it.seriesId to (it.series ?: "Без серии") }
        .toList()
        .sortedWith(compareBy({ it.first.first == null }, { it.first.second }))
    var expanded by remember { mutableStateOf(setOf<String>()) }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        groups.forEach { (key, books) ->
            val groupKey = "${key.first}:${key.second}"
            val open = groupKey in expanded
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    Modifier.fillMaxWidth().clickable {
                        expanded = if (open) expanded - groupKey else expanded + groupKey
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(key.second, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                    Icon(
                        imageVector = if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (open) "Свернуть серию" else "Раскрыть серию",
                    )
                }
                if (open) {
                    ShelfBooks(books, grid, showAge, onBook)
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(books, key = { it.book.id }) { item ->
                            ShelfBookCard(
                                item = item,
                                grid = true,
                                showAge = showAge,
                                onBook = onBook,
                                modifier = Modifier.width(140.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Показывает карточку книги в сетке или строке. */
@Composable
internal fun BookCard(
    coverUri: String?,
    title: String,
    authors: String,
    meta: String?,
    onClick: () -> Unit,
    grid: Boolean = false,
    pending: Boolean = false,
    ageRating: String? = null,
    readingStatus: String? = null,
    footer: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val authorLine = shortAuthors(authors)
    if (grid) {
        Column(modifier.clickable(onClick = onClick)) {
            CoverWithBadges(coverUri, title, Modifier.fillMaxWidth().aspectRatio(0.68f), ageRating, readingStatus)
            Spacer(Modifier.height(6.dp))
            BookTitle(title, pending)
            if (authorLine.isNotBlank()) Text(authorLine, style = MaterialTheme.typography.bodySmall)
            meta?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            }
            footer?.invoke()
        }
    } else {
        Column(modifier.fillMaxWidth().clickable(onClick = onClick)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CoverWithBadges(coverUri, title, Modifier.size(84.dp, 120.dp), ageRating, readingStatus)
                Column(Modifier.weight(1f)) {
                    BookTitle(title, pending)
                    if (authorLine.isNotBlank()) {
                        Text(authorLine, style = MaterialTheme.typography.bodySmall)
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

/** Показывает обложку и в правом верхнем углу возраст и статус. */
@Composable
private fun CoverWithBadges(
    coverUri: String?,
    title: String,
    modifier: Modifier,
    ageRating: String?,
    readingStatus: String?,
) {
    Box(modifier) {
        Cover(coverUri, title, Modifier.fillMaxSize())
        Row(
            Modifier.align(Alignment.TopEnd).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ageRating?.takeIf { it.isNotBlank() }?.let { age ->
                Text(
                    age,
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(6.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
            readingStatus?.let { status ->
                Icon(
                    imageVector = readingIcon(status),
                    contentDescription = ReadingRules.label(status),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                        .padding(2.dp)
                        .size(16.dp),
                )
            }
        }
    }
}

/** Возвращает пиктограмму статуса чтения. */
private fun readingIcon(status: String) = when (status) {
    ReadingStatus.READ -> Icons.Outlined.CheckCircle
    ReadingStatus.READING -> Icons.AutoMirrored.Outlined.MenuBook
    ReadingStatus.ABANDONED -> Icons.Outlined.RemoveCircleOutline
    else -> Icons.Outlined.RadioButtonUnchecked
}

/** Оставляет двух авторов и заменяет остальных многоточием. */
internal fun shortAuthors(authors: String): String {
    val names = authors.split(",").map { it.trim() }.filter { it.isNotBlank() }
    if (names.size <= 2) return names.joinToString(", ")
    return names.take(2).joinToString(", ") + "…"
}

/** Показывает название книги и значок ожидания карточки. */
@Composable
private fun BookTitle(title: String, pending: Boolean) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(title, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f, fill = false))
        if (pending) {
            Icon(
                Icons.Outlined.Schedule,
                contentDescription = "Карточка загружается",
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

/** Показывает обложку книги или название, если обложки нет. */
@Composable
internal fun Cover(uri: String?, title: String, modifier: Modifier = Modifier) {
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
