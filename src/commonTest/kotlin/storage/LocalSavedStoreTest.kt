package saavn.storage

import dev.brahmkshatriya.echo.dsl.EchoStorage
import dev.brahmkshatriya.echo.models.album
import dev.brahmkshatriya.echo.models.artist
import dev.brahmkshatriya.echo.models.playlist
import dev.brahmkshatriya.echo.models.track
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LocalSavedStoreTest {

    private class FakeStorage : EchoStorage {
        private val files = mutableMapOf<String, ByteArray>()
        override suspend fun readBytes(area: EchoStorage.StorageArea, path: String): ByteArray? = files[path]
        override suspend fun writeBytes(area: EchoStorage.StorageArea, path: String, bytes: ByteArray) { files[path] = bytes }
        override suspend fun delete(area: EchoStorage.StorageArea, path: String): Boolean = files.remove(path) != null
        override suspend fun list(area: EchoStorage.StorageArea, dir: String): List<String> = emptyList()
    }

    @Test
    fun savesAndChecksAllTypes() = runTest {
        val store = LocalSavedStore(FakeStorage())
        store.load()

        val t = track("t1", "Track One")
        val a = album("a1", "Album One")
        val ar = artist("ar1", "Artist One")
        val p = playlist("p1", "Playlist One")

        store.save(t); store.save(a); store.save(ar); store.save(p)

        assertTrue(store.contains(t))
        assertTrue(store.contains(a))
        assertTrue(store.contains(ar))
        assertTrue(store.contains(p))
        assertEquals(1, store.tracks.size)
        assertEquals(1, store.albums.size)
        assertEquals(1, store.artists.size)
        assertEquals(1, store.playlists.size)
    }

    @Test
    fun reSaveKeepsPositionAndUnsaveRemoves() = runTest {
        val store = LocalSavedStore(FakeStorage())
        store.load()
        store.save(track("t1", "One"))
        store.save(track("t2", "Two"))
        store.save(track("t1", "One"))   // no-op — t1 stays at the end (original position)

        assertEquals(listOf("t2", "t1"), store.tracks.map { it.id })

        store.remove(track("t1", "One"))
        assertEquals(listOf("t2"), store.tracks.map { it.id })
        assertFalse(store.contains(track("t1", "One")))
    }

    @Test
    fun persistsAndReloads() = runTest {
        val storage = FakeStorage()
        val store = LocalSavedStore(storage)
        store.load()
        store.save(album("a1", "Album One"))

        val reloaded = LocalSavedStore(storage)
        reloaded.load()
        assertEquals(listOf("a1"), reloaded.albums.map { it.id })
    }
}
