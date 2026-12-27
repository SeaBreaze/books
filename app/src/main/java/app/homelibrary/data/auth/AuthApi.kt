package app.homelibrary.data.auth

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class AuthApi {
    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    /** Входит по почте и паролю и возвращает сессию. */
    suspend fun login(server: String, email: String, password: String): AuthSession =
        post(server, "/auth/login", JSONObject().put("email", email).put("password", password), server)

    /** Регистрирует пользователя и возвращает сессию. */
    suspend fun register(
        server: String,
        firstName: String,
        lastName: String,
        email: String,
        password: String,
        repeatPassword: String,
        profileOpen: Boolean,
        consent: Boolean,
        ageConfirmed: Boolean,
    ): AuthSession = post(
        server,
        "/auth/register",
        JSONObject()
            .put("firstName", firstName)
            .put("lastName", lastName)
            .put("email", email)
            .put("password", password)
            .put("repeatPassword", repeatPassword)
            .put("profileOpen", profileOpen)
            .put("consent", consent)
            .put("ageConfirmed", ageConfirmed),
        server,
    )

    /** Завершает регистрацию после входа через Яндекс ID. */
    suspend fun completeYandex(
        server: String,
        ticket: String,
        firstName: String,
        lastName: String,
        email: String,
        profileOpen: Boolean,
        consent: Boolean,
        ageConfirmed: Boolean,
    ): AuthSession = post(
        server,
        "/auth/yandex/complete",
        JSONObject()
            .put("yandexTicket", ticket)
            .put("firstName", firstName)
            .put("lastName", lastName)
            .put("email", email)
            .put("profileOpen", profileOpen)
            .put("consent", consent)
            .put("ageConfirmed", ageConfirmed),
        server,
    )

    /** Читает профиль текущего пользователя по токену. */
    suspend fun me(server: String, token: String): AuthSession = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(server.trimEnd('/') + "/auth/me")
            .header("Authorization", "Bearer $token")
            .get()
            .build()
        http.newCall(request).execute().use { response ->
            val body = JSONObject(response.body?.string().orEmpty().ifBlank { "{}" })
            if (!response.isSuccessful) error(body.optString("message", "Не удалось войти"))
            AuthSession(
                mode = AuthMode.ACCOUNT,
                token = token,
                email = body.optString("email"),
                firstName = body.optString("firstName"),
                lastName = body.optString("lastName"),
                userId = body.optString("id"),
                serverUrl = server,
            )
        }
    }

    /** Удаляет аккаунт на сервере. */
    suspend fun deleteAccount(server: String, token: String) = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(server.trimEnd('/') + "/auth/me")
            .header("Authorization", "Bearer $token")
            .delete()
            .build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("Не удалось удалить аккаунт")
        }
    }

    /** Удаляет аккаунт и данные на сервере после проверки пароля. */
    suspend fun wipeAccount(server: String, token: String, password: String) = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("password", password)
        val request = Request.Builder()
            .url(server.trimEnd('/') + "/auth/wipe")
            .header("Authorization", "Bearer $token")
            .post(payload.toString().toRequestBody(jsonType))
            .build()
        http.newCall(request).execute().use { response ->
            val body = JSONObject(response.body?.string().orEmpty().ifBlank { "{}" })
            if (!response.isSuccessful) error(body.optString("message", "Не удалось удалить данные"))
        }
    }

    /** Отправляет JSON на сервер и собирает сессию из ответа. */
    private suspend fun post(server: String, path: String, payload: JSONObject, savedServer: String): AuthSession =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(server.trimEnd('/') + path)
                .post(payload.toString().toRequestBody(jsonType))
                .build()
            http.newCall(request).execute().use { response ->
                val body = JSONObject(response.body?.string().orEmpty().ifBlank { "{}" })
                if (!response.isSuccessful) error(body.optString("message", "Не удалось выполнить запрос"))
                val user = body.optJSONObject("user") ?: JSONObject()
                AuthSession(
                    mode = AuthMode.ACCOUNT,
                    token = body.optString("token"),
                    email = user.optString("email"),
                    firstName = user.optString("firstName"),
                    lastName = user.optString("lastName"),
                    userId = user.optString("id"),
                    serverUrl = savedServer,
                )
            }
        }
}
