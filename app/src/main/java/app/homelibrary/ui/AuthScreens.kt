package app.homelibrary.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import app.homelibrary.data.auth.AuthApi
import app.homelibrary.data.auth.AuthMode
import app.homelibrary.data.auth.AuthSession
import app.homelibrary.data.auth.AuthStore
import app.homelibrary.data.auth.LegalDocs
import kotlinx.coroutines.launch

private enum class AuthPage { LOGIN, REGISTER, CONSENT, PRIVACY }

/** Показывает вход, регистрацию и юридические документы. */
@Composable
fun AuthGate(
    store: AuthStore,
    yandexToken: String?,
    yandexTicket: String?,
    onReady: (AuthSession) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val api = remember { AuthApi() }
    var page by remember { mutableStateOf(if (yandexTicket.isNullOrBlank()) AuthPage.LOGIN else AuthPage.REGISTER) }
    var serverUrl by remember { mutableStateOf(store.read().serverUrl) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    var profileOpen by remember { mutableStateOf(false) }
    var consent by remember { mutableStateOf(false) }
    var ageConfirmed by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var guestWarning by remember { mutableStateOf(false) }
    var legalText by remember { mutableStateOf("") }
    var legalError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(page) {
        if (page != AuthPage.CONSENT && page != AuthPage.PRIVACY) return@LaunchedEffect
        legalText = ""
        legalError = null
        val kind = if (page == AuthPage.PRIVACY) "privacy" else "consent"
        val result = runCatching { LegalDocs.load(context, kind) }
        result.onSuccess { legalText = it }.onFailure { legalError = "Не удалось загрузить документ" }
    }

    LaunchedEffect(yandexToken) {
        val token = yandexToken?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        busy = true
        val result = runCatching { api.me(serverUrl, token) }
        busy = false
        result.onSuccess {
            store.saveAccount(it)
            onReady(it)
        }.onFailure { error = it.message }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ThemeModeToggle()
        when (page) {
            AuthPage.CONSENT -> {
                LegalMarkdown(
                    text = legalText,
                    error = legalError,
                    onPrivacy = { page = AuthPage.PRIVACY },
                    onConsent = { page = AuthPage.CONSENT },
                )
                Button(onClick = { page = AuthPage.REGISTER }) { Text("Вернуться к регистрации") }
            }
            AuthPage.PRIVACY -> {
                LegalMarkdown(
                    text = legalText,
                    error = legalError,
                    onPrivacy = { page = AuthPage.PRIVACY },
                    onConsent = { page = AuthPage.CONSENT },
                )
                Button(onClick = { page = AuthPage.REGISTER }) { Text("Вернуться к регистрации") }
            }
            AuthPage.LOGIN -> {
                Text("Вход", style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(serverUrl, { serverUrl = it }, label = { Text("Адрес сервера") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(email, { email = it }, label = { Text("Почта") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(
                    password,
                    { password = it },
                    label = { Text("Пароль") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Button(
                    onClick = {
                        val problem = validateLogin(email, password)
                        if (problem != null) {
                            error = problem
                            return@Button
                        }
                        scope.launch {
                            busy = true
                            error = null
                            store.saveServer(serverUrl)
                            val result = runCatching { api.login(serverUrl, email.trim(), password) }
                            busy = false
                            result.onSuccess {
                                store.saveAccount(it)
                                onReady(it)
                            }.onFailure { error = it.message ?: "Не удалось войти" }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (busy) "Входим…" else "Войти") }
                OutlinedButton(
                    onClick = {
                        store.saveServer(serverUrl)
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(serverUrl.trimEnd('/') + "/auth/yandex?from=app")))
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Войти через Яндекс ID") }
                Spacer(Modifier.height(24.dp))
                TextButton(onClick = { page = AuthPage.REGISTER }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Зарегистрироваться")
                }
                TextButton(onClick = { guestWarning = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Продолжить без регистрации")
                }
            }
            AuthPage.REGISTER -> {
                Text("Регистрация", style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(serverUrl, { serverUrl = it }, label = { Text("Адрес сервера") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(firstName, { firstName = it }, label = { Text("Имя") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(lastName, { lastName = it }, label = { Text("Фамилия") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(email, { email = it }, label = { Text("Почта") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                if (yandexTicket.isNullOrBlank()) {
                    OutlinedTextField(
                        password,
                        { password = it },
                        label = { Text("Пароль") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                    )
                    OutlinedTextField(
                        repeat,
                        { repeat = it },
                        label = { Text("Повторите пароль") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                    )
                }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(if (profileOpen) "Открытый профиль" else "Закрытый профиль")
                    Switch(checked = profileOpen, onCheckedChange = { profileOpen = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = ageConfirmed, onCheckedChange = { ageConfirmed = it })
                    Text("Мне есть 14 лет, либо согласие даёт законный представитель")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = consent, onCheckedChange = { consent = it })
                    Text("Даю согласие на обработку персональных данных")
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Button(
                    onClick = {
                        val problem = validateRegister(
                            firstName,
                            lastName,
                            email,
                            password,
                            repeat,
                            ageConfirmed,
                            consent,
                            !yandexTicket.isNullOrBlank(),
                        )
                        if (problem != null) {
                            error = problem
                            return@Button
                        }
                        scope.launch {
                            busy = true
                            error = null
                            store.saveServer(serverUrl)
                            val result = runCatching {
                                if (!yandexTicket.isNullOrBlank()) {
                                    api.completeYandex(serverUrl, yandexTicket, firstName, lastName, email, profileOpen, consent, ageConfirmed)
                                } else {
                                    api.register(serverUrl, firstName, lastName, email, password, repeat, profileOpen, consent, ageConfirmed)
                                }
                            }
                            busy = false
                            result.onSuccess {
                                store.saveAccount(it)
                                onReady(it)
                            }.onFailure { error = it.message ?: "Не удалось зарегистрироваться" }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Зарегистрироваться") }
                TextButton(onClick = { page = AuthPage.CONSENT }) { Text("Согласие на обработку персональных данных") }
                TextButton(onClick = { page = AuthPage.PRIVACY }) { Text("Политика конфиденциальности") }
                TextButton(onClick = { page = AuthPage.LOGIN }) { Text("Уже есть аккаунт") }
            }
        }
    }

    if (guestWarning) {
        AlertDialog(
            onDismissRequest = { guestWarning = false },
            title = { Text("Вход без регистрации") },
            text = { Text("Данные будут доступны только на этом устройстве. На другом телефоне и на сайте эта библиотека не появится.") },
            confirmButton = {
                TextButton(onClick = {
                    guestWarning = false
                    store.saveGuest(serverUrl)
                    onReady(AuthSession(mode = AuthMode.GUEST, serverUrl = serverUrl))
                }) { Text("Продолжить") }
            },
            dismissButton = {
                TextButton(onClick = { guestWarning = false }) { Text("Отмена") }
            },
        )
    }
}

/** Показывает текст согласия или политики построчно. */
@Composable
private fun LegalMarkdown(
    text: String,
    error: String?,
    onPrivacy: () -> Unit,
    onConsent: () -> Unit,
) {
    when {
        error != null -> Text(error, color = MaterialTheme.colorScheme.error)
        text.isBlank() -> Text("Загружаем документ…")
        else -> text.replace("\r\n", "\n").split("\n").forEach { line ->
            val trimmed = line.trim()
            when {
                trimmed.isEmpty() -> Spacer(Modifier.height(4.dp))
                trimmed.startsWith("# ") -> Text(trimmed.removePrefix("# "), style = MaterialTheme.typography.headlineSmall)
                trimmed.startsWith("[") && trimmed.contains("](") -> {
                    val label = trimmed.substringAfter("[").substringBefore("]")
                    val href = trimmed.substringAfter("](").substringBefore(")")
                    TextButton(onClick = { if (href == "privacy") onPrivacy() else onConsent() }) { Text(label) }
                }
                else -> Text(trimmed)
            }
        }
    }
}
