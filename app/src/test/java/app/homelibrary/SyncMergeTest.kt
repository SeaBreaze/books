package app.homelibrary

import app.homelibrary.data.sync.SyncMerge
import app.homelibrary.data.sync.SyncRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncMergeTest {
    @Test
    fun newerRemoteWins() {
        val local = SyncRecord("books", "a", 10, false, mapOf("title" to "Старое"))
        val remote = SyncRecord("books", "a", 20, false, mapOf("title" to "Новое"))
        assertEquals("Новое", SyncMerge.winner(local, remote).data["title"])
        assertTrue(SyncMerge.shouldApplyRemote(10, remote))
    }

    @Test
    fun olderRemoteDoesNotOverwriteLocal() {
        val remote = SyncRecord("books", "a", 5, true, emptyMap())
        assertFalse(SyncMerge.shouldApplyRemote(9, remote))
    }
}
