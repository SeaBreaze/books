package app.homelibrary.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Показывает профиль владельца и кнопку настроек. */
@Composable
internal fun ProfileScreen(vm: LibraryViewModel, onSettings: () -> Unit) {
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
        Button(
            onClick = onSettings,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
        ) { Text("Настройки") }
    }
}
