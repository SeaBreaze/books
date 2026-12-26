package app.homelibrary.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.homelibrary.data.auth.AppServer
import app.homelibrary.data.auth.AuthMode
import app.homelibrary.data.auth.AuthSession
import app.homelibrary.data.auth.AuthStore
import app.homelibrary.data.db.RatingCriterionEntity
import app.homelibrary.domain.RatingRules
import kotlinx.coroutines.launch

private enum class SettingsSection(val title: String) {
    Theme("Тема"),
    Sync("Синхронизация"),
    Ratings("Оценки"),
    Shops("Магазины"),
    Shelf("Полка"),
}

/** Показывает страницу настроек: разделы слева, поля справа. */
@Composable
internal fun SettingsScreen(
    vm: LibraryViewModel,
    session: AuthSession,
    onSession: (AuthSession) -> Unit,
    onBack: () -> Unit,
) {
    var section by remember { mutableStateOf(SettingsSection.Theme) }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
            }
            Text("Настройки", style = MaterialTheme.typography.titleLarge)
        }
        Row(Modifier.weight(1f).fillMaxWidth()) {
            SettingsSectionList(section) { section = it }
            Column(
                Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (section) {
                    SettingsSection.Theme -> ThemeSettings()
                    SettingsSection.Sync -> SyncSettings(vm)
                    SettingsSection.Ratings -> RatingSettings(vm)
                    SettingsSection.Shops -> ShopSettings(vm)
                    SettingsSection.Shelf -> ShelfPriceSettings(vm)
                }
            }
        }
        AccountSettings(vm, session, onSession)
    }
}

/** Показывает список разделов настроек. */
@Composable
private fun SettingsSectionList(selected: SettingsSection, onSelect: (SettingsSection) -> Unit) {
    Column(
        Modifier.width(148.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
    ) {
        SettingsSection.entries.forEach { item ->
            val active = item == selected
            Text(
                item.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background)
                    .clickable { onSelect(item) }
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
            )
        }
    }
}

/** Показывает переключатель темы. */
@Composable
private fun ThemeSettings() {
    Text("Тема", fontWeight = FontWeight.Medium)
    ThemeModeToggle()
}

/** Показывает состояние синхронизации с общим сервером. */
@Composable
private fun SyncSettings(vm: LibraryViewModel) {
    val sync by vm.syncStatus.collectAsStateWithLifecycle()
    Text("Синхронизация", fontWeight = FontWeight.Medium)
    Text(sync.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
    Text(
        "Без сети приложение работает с локальной копией. Когда сеть появится, изменения уйдут на общий сервер.",
        style = MaterialTheme.typography.bodySmall,
    )
    OutlinedButton(onClick = { vm.syncNow() }, enabled = !sync.syncing) {
        Text(if (sync.syncing) "Синхронизация…" else "Синхронизировать")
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
    Column(
        Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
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
        OutlinedButton(
            onClick = {
                authStore.clear()
                vm.logout()
                onSession(AuthSession())
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Выйти") }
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
    }
    if (confirmDeleteAccount) {
        DeleteAccountDialog(
            onConfirm = {
                confirmDeleteAccount = false
                vm.deleteAccountKeepLocal(
                    session,
                    onDone = {
                        authStore.saveGuest(AppServer.URL)
                        onSession(AuthSession(mode = AuthMode.GUEST, serverUrl = AppServer.URL))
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
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<RatingCriterionEntity?>(null) }
    Text("Параметры оценки", fontWeight = FontWeight.Medium)
    Text("Каждый параметр оценивается от 1 до 5 после прочтения.")
    criteria.forEach { item ->
        RatingCriterionEditor(
            item = item,
            onRename = { vm.renameCriterion(item, it) },
            onIcon = { vm.updateCriterionIcon(item, it) },
            onHideForNew = { vm.setCriterionHideForNew(item, it) },
            onHidden = { vm.setCriterionHidden(item, it) },
            onDelete = {
                scope.launch {
                    if (RatingRules.needsDeleteConfirm(vm.criterionHasRatings(item.id))) {
                        pendingDelete = item
                    } else {
                        vm.deleteCriterion(item.id)
                    }
                }
            },
        )
    }
    OutlinedTextField(name, { name = it }, label = { Text("Новый параметр") }, modifier = Modifier.fillMaxWidth())
    Button(onClick = {
        if (name.isNotBlank()) {
            vm.addCriterion(name)
            name = ""
        }
    }, enabled = name.isNotBlank()) { Text("Добавить") }
    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            text = { Text("Удаление приведёт в том числе удаление значений в книгах. Хотите продолжить?") },
            confirmButton = {
                Button(
                    onClick = {
                        vm.deleteCriterion(item.id)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) { Text("Да") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Нет") }
            },
        )
    }
}

/** Показывает поля одного параметра оценки. */
@Composable
private fun RatingCriterionEditor(
    item: RatingCriterionEntity,
    onRename: (String) -> Unit,
    onIcon: (String) -> Unit,
    onHideForNew: (Boolean) -> Unit,
    onHidden: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    var criterionName by remember(item.id, item.name) { mutableStateOf(item.name) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                criterionName,
                { criterionName = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
            TextButton(onClick = { onRename(criterionName) }, enabled = criterionName.isNotBlank()) { Text("Ок") }
        }
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RatingIcons.ALL.forEach { (code, label) ->
                IconButton(onClick = { onIcon(code) }, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = if (item.icon == code) RatingIcons.filled(code) else RatingIcons.outlined(code),
                        contentDescription = label,
                        tint = if (item.icon == code) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        SettingToggle("Скрывать в дальнейшем", item.hideForNew, onHideForNew)
        SettingToggle("Скрыть у всех", item.hidden, onHidden)
        if (RatingRules.canDelete(item.builtIn)) {
            TextButton(onClick = onDelete) { Text("Удалить") }
        }
    }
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
