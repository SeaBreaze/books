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

/** Экран профиля владельца и настроек приложения. */

/** Показывает профиль владельца и настройки. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProfileScreen(vm: LibraryViewModel, session: AuthSession, onSession: (AuthSession) -> Unit) {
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


/** Показывает настройки синхронизации, оценки, магазинов и полки. */
@Composable
internal fun SettingsBlock(vm: LibraryViewModel, session: AuthSession, onSession: (AuthSession) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Настройки", style = MaterialTheme.typography.titleLarge)
        ThemeModeToggle()
        SyncSettings(vm)
        AccountSettings(vm, session, onSession)
        RatingSettings(vm)
        ShopSettings(vm)
        PublisherSettings(vm)
        ShelfPriceSettings(vm)
    }
}

/** Показывает адрес сервера и ручную синхронизацию. */
@Composable
private fun SyncSettings(vm: LibraryViewModel) {
    val sync by vm.syncStatus.collectAsStateWithLifecycle()
    var serverUrl by remember(sync.serverUrl) { mutableStateOf(sync.serverUrl) }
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
}

/** Показывает выход, удаление аккаунта и полное стирание данных. */
@Composable
private fun AccountSettings(vm: LibraryViewModel, session: AuthSession, onSession: (AuthSession) -> Unit) {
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
        DeleteAccountDialog(
            onConfirm = {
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
            onDismiss = { confirmDeleteAccount = false },
        )
    }
    if (confirmWipe) {
        WipeDataDialog(
            session = session,
            password = wipePassword,
            wiping = wiping,
            onPassword = { wipePassword = it },
            onConfirm = {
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
            onDismiss = { if (!wiping) confirmWipe = false },
        )
    }
}

/** Спрашивает подтверждение удаления аккаунта. */
@Composable
private fun DeleteAccountDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            Text("Дальнейшее согласие приведёт к удалению ваших данных на сервере. Далее синхронизация будет недоступна. Вы сможете пользоваться только приложением на данном устройстве. Вы уверены, что хотите продолжить?")
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) { Text("Да") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Нет") }
        },
    )
}

/** Спрашивает подтверждение и пароль перед полным удалением данных. */
@Composable
private fun WipeDataDialog(
    session: AuthSession,
    password: String,
    wiping: Boolean,
    onPassword: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Вы пытаетесь удалить все свои данные: и с сервера, и локальные. После этой операции восстановление будет невозможно. Вы уверены, что хотите продолжить?")
                if (session.mode == AuthMode.ACCOUNT) {
                    OutlinedTextField(
                        password,
                        onPassword,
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
                onClick = onConfirm,
                enabled = !wiping && (session.mode != AuthMode.ACCOUNT || password.isNotBlank()),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) { Text("Удалить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !wiping) { Text("Отмена") }
        },
    )
}

/** Показывает и правит параметры оценки. */
@Composable
private fun RatingSettings(vm: LibraryViewModel) {
    val criteria by vm.criteria.collectAsStateWithLifecycle()
    var name by remember { mutableStateOf("") }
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
}

/** Показывает и правит любимые магазины. */
@Composable
private fun ShopSettings(vm: LibraryViewModel) {
    val shops by vm.shops.collectAsStateWithLifecycle()
    var shopName by remember { mutableStateOf("") }
    var shopUrl by remember { mutableStateOf("") }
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
}

/** Показывает и правит сайты издательств. */
@Composable
private fun PublisherSettings(vm: LibraryViewModel) {
    val publishers by vm.publisherCatalog.collectAsStateWithLifecycle()
    Text("Сайты издательств", fontWeight = FontWeight.Medium)
    publishers.forEach { publisher ->
        var site by remember(publisher.id, publisher.websiteUrl) { mutableStateOf(publisher.websiteUrl.orEmpty()) }
        var search by remember(publisher.id, publisher.searchUrlTemplate) { mutableStateOf(publisher.searchUrlTemplate.orEmpty()) }
        Text(publisher.name, fontWeight = FontWeight.Medium)
        OutlinedTextField(site, { site = it }, label = { Text("Сайт") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(search, { search = it }, label = { Text("Поиск, шаблон с {query}") }, modifier = Modifier.fillMaxWidth())
        TextButton(onClick = { vm.updatePublisherSite(publisher.id, site, search) }) { Text("Сохранить сайт") }
    }
}

/** Показывает настройки полки, возраста и обновления цен. */
@Composable
private fun ShelfPriceSettings(vm: LibraryViewModel) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    Text("Полка и цены", fontWeight = FontWeight.Medium)
    SettingToggle("Показывать возраст на полке", prefs.showAgeOnShelf) { vm.setPref("showAgeOnShelf", it) }
    SettingToggle("Скрывать книги 18+", prefs.hideAdultBooks) { vm.setPref("hideAdultBooks", it) }
    SettingToggle("Обновлять цены при открытии списка желаний", prefs.autoRefreshPrices) { vm.setPref("autoRefreshPrices", it) }
    SettingToggle("Плитка по умолчанию", prefs.defaultGrid) { vm.setPref("defaultGrid", it) }
}
