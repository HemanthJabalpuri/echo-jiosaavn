package saavn.storage

import dev.brahmkshatriya.echo.dsl.EchoStorage
import dev.brahmkshatriya.echo.models.Track
import kotlinx.serialization.builtins.ListSerializer

class LocalRecentStore(
    storage: EchoStorage,
) : LocalStore<List<Track>>(
    storage = storage,
    area = EchoStorage.StorageArea.Persistent,
    path = "library/recent.json",
    serializer = ListSerializer(Track.serializer()),
) {
    val tracks: List<Track> get() = snapshot()

    override fun defaultValue(): List<Track> = emptyList()

    suspend fun record(track: Track) {
        val partial = track.copy(streamables = emptyList())
        update { list ->
            (listOf(partial) + list.filterNot { it.id == partial.id }).take(MAX_ENTRIES)
        }
    }

    companion object {
        const val MAX_ENTRIES = 50
    }
}
