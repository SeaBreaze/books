package app.homelibrary.data.auth

import android.content.Context

enum class AuthMode { NONE, GUEST, ACCOUNT }

data class AuthSession(
    val mode: AuthMode = AuthMode.NONE,
    val token: String = "",
    val email: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val userId: String = "",
    val serverUrl: String = "http://10.0.2.2:3000/api",
)

class AuthStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("auth", Context.MODE_PRIVATE)

    /** Читает сохранённую сессию входа. */
    fun read(): AuthSession {
        val mode = when (prefs.getString(KEY_MODE, "none")) {
            "guest" -> AuthMode.GUEST
            "account" -> AuthMode.ACCOUNT
            else -> AuthMode.NONE
        }
        return AuthSession(
            mode = mode,
            token = prefs.getString(KEY_TOKEN, "").orEmpty(),
            email = prefs.getString(KEY_EMAIL, "").orEmpty(),
            firstName = prefs.getString(KEY_FIRST, "").orEmpty(),
            lastName = prefs.getString(KEY_LAST, "").orEmpty(),
            userId = prefs.getString(KEY_USER, "").orEmpty(),
            serverUrl = prefs.getString(KEY_SERVER, "http://10.0.2.2:3000/api").orEmpty().ifBlank { "http://10.0.2.2:3000/api" },
        )
    }

    /** Сохраняет гостевой вход без синхронизации. */
    fun saveGuest(serverUrl: String) {
        prefs.edit()
            .putString(KEY_MODE, "guest")
            .putString(KEY_TOKEN, "")
            .putString(KEY_SERVER, serverUrl)
            .apply()
    }

    /** Сохраняет сессию аккаунта. */
    fun saveAccount(session: AuthSession) {
        prefs.edit()
            .putString(KEY_MODE, "account")
            .putString(KEY_TOKEN, session.token)
            .putString(KEY_EMAIL, session.email)
            .putString(KEY_FIRST, session.firstName)
            .putString(KEY_LAST, session.lastName)
            .putString(KEY_USER, session.userId)
            .putString(KEY_SERVER, session.serverUrl)
            .apply()
    }

    /** Сохраняет адрес сервера. */
    fun saveServer(serverUrl: String) {
        prefs.edit().putString(KEY_SERVER, serverUrl).apply()
    }

    /** Удаляет сохранённую сессию входа. */
    fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val KEY_MODE = "mode"
        private const val KEY_TOKEN = "token"
        private const val KEY_EMAIL = "email"
        private const val KEY_FIRST = "firstName"
        private const val KEY_LAST = "lastName"
        private const val KEY_USER = "userId"
        private const val KEY_SERVER = "serverUrl"
    }
}
