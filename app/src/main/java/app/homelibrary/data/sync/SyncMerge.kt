package app.homelibrary.data.sync

data class SyncRecord(
    val entity: String,
    val syncId: String,
    val updatedAt: Long,
    val deleted: Boolean,
    val data: Map<String, Any?>,
)

object SyncMerge {
    fun winner(local: SyncRecord?, remote: SyncRecord): SyncRecord {
        if (local == null) return remote
        return if (remote.updatedAt >= local.updatedAt) remote else local
    }

    fun shouldApplyRemote(localUpdatedAt: Long?, remote: SyncRecord): Boolean {
        if (localUpdatedAt == null) return true
        return remote.updatedAt >= localUpdatedAt
    }
}
