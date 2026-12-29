package saavn.storage

import dev.brahmkshatriya.echo.dsl.EchoStorage
import dev.brahmkshatriya.echo.models.track
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LocalRecentStoreTest {

    private class FakeStorage : EchoStorage {
        private val files = mutableMapOf<String, ByteArray>()
        override suspend fun readBytes(area: EchoStorage.StorageArea, path: String): ByteArray? = files[path]
        override suspend fun writeBytes(area: EchoStorage.StorageArea, path: String, bytes: ByteArray) {
            files[path] = bytes
        }
        override suspend fun delete(area: EchoStorage.StorageArea, path: String): Boolean =
            files.remove(path) != null
        override suspend fun list(area: EchoStorage.StorageArea, dir: String): List<String> = emptyList()
    }

    @Test
    fun recordsDedupesAndCaps() = runTest {
        val store = LocalRecentStore(FakeStorage())
        store.load()
        repeat(60) { i -> store.record(track("t$i", "Title $i")) }

        assertEquals(50, store.tracks.size)
        assertEquals("t59", store.tracks.first().id)

        store.record(track("t30", "Title 30"))
        assertEquals("t30", store.tracks.first().id)
        assertEquals(50, store.tracks.size)
        assertEquals(1, store.tracks.count { it.id == "t30" })
    }

    @Test
    fun persistsAndReloads() = runTest {
        val storage = FakeStorage()
        val store = LocalRecentStore(storage)
        store.load()
        store.record(track("t1", "One"))
        store.record(track("t2", "Two"))

        val reloaded = LocalRecentStore(storage)
        reloaded.load()
        assertEquals(listOf("t2", "t1"), reloaded.tracks.map { it.id })
    }

    @Test
    fun clearResets() = runTest {
        val store = LocalRecentStore(FakeStorage())
        store.load()
        store.record(track("t1", "One"))
        store.clear()
        assertTrue(store.tracks.isEmpty())
    }
}
