package saavn.storage

import dev.brahmkshatriya.echo.dsl.EchoStorage
import dev.brahmkshatriya.echo.models.Actionable
import dev.brahmkshatriya.echo.models.Album
import dev.brahmkshatriya.echo.models.Artist
import dev.brahmkshatriya.echo.models.Playlist
import dev.brahmkshatriya.echo.models.Track
import kotlinx.serialization.Serializable

@Serializable
data class SavedState(
    val tracks: List<Track> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
)

class LocalSavedStore(
    storage: EchoStorage,
) : LocalStore<SavedState>(
    storage = storage,
    area = EchoStorage.StorageArea.Persistent,
    path = "library/saved.json",
    serializer = SavedState.serializer(),
) {
    val tracks: List<Track> get() = snapshot().tracks
    val albums: List<Album> get() = snapshot().albums
    val artists: List<Artist> get() = snapshot().artists
    val playlists: List<Playlist> get() = snapshot().playlists

    override fun defaultValue(): SavedState = SavedState()

    fun contains(item: Actionable): Boolean = when (item) {
        is Track -> snapshot().tracks.any { it.id == item.id }
        is Album -> snapshot().albums.any { it.id == item.id }
        is Artist -> snapshot().artists.any { it.id == item.id }
        is Playlist -> snapshot().playlists.any { it.id == item.id }
        else -> false
    }

    suspend fun save(item: Actionable) {
        update { state ->
            when (item) {
                is Track -> {
                    if (state.tracks.any { it.id == item.id }) state
                    else state.copy(tracks = listOf(item.copy(streamables = emptyList())) + state.tracks)
                }
                is Album -> {
                    if (state.albums.any { it.id == item.id }) state
                    else state.copy(albums = listOf(item) + state.albums)
                }
                is Artist -> {
                    if (state.artists.any { it.id == item.id }) state
                    else state.copy(artists = listOf(item) + state.artists)
                }
                is Playlist -> {
                    if (state.playlists.any { it.id == item.id }) state
                    else state.copy(playlists = listOf(item) + state.playlists)
                }
                else -> state
            }
        }
    }

    suspend fun remove(item: Actionable) {
        update { state ->
            when (item) {
                is Track -> state.copy(tracks = state.tracks.filterNot { it.id == item.id })
                is Album -> state.copy(albums = state.albums.filterNot { it.id == item.id })
                is Artist -> state.copy(artists = state.artists.filterNot { it.id == item.id })
                is Playlist -> state.copy(playlists = state.playlists.filterNot { it.id == item.id })
                else -> state
            }
        }
    }
}
