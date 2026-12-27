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

/** Экраны выдач, списка людей и карточки человека. */

/** Показывает книги, которые сейчас отданы другим людям. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LentScreen(vm: LibraryViewModel, onBook: (Long) -> Unit) {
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
                        ageRating = item.book.ageRating,
                        onClick = { onBook(item.book.id) },
                    )
                }
            }
        }
    }
}

/** Показывает список людей и поиск по открытым профилям. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PeopleScreen(vm: LibraryViewModel, onPerson: (Long) -> Unit, onAdd: () -> Unit) {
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

/** Показывает карточку человека, книги на руках и историю выдач. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PersonScreen(vm: LibraryViewModel, personId: Long, onBook: (Long) -> Unit) {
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
                        ageRating = book.ageRating,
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

/** Добавляет человека в список библиотеки. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddPersonScreen(vm: LibraryViewModel, onSaved: () -> Unit) {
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

/** Выдаёт книгу выбранному человеку. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LendScreen(vm: LibraryViewModel, bookId: Long, onDone: () -> Unit, onAddPerson: () -> Unit) {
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
