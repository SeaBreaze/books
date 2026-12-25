package app.homelibrary.data.sync

data class SyncStatus(
    val online: Boolean = false,
    val dirty: Boolean = false,
    val syncing: Boolean = false,
    val lastSyncAt: Long? = null,
    val message: String = "Сервер не указан",
    val serverUrl: String = "",
    val libraryKey: String = "",
)
