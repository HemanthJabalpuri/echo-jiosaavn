package saavn.library

import dev.brahmkshatriya.echo.models.Actionable
import dev.brahmkshatriya.echo.models.Album
import dev.brahmkshatriya.echo.models.Artist
import dev.brahmkshatriya.echo.models.Playlist
import dev.brahmkshatriya.echo.models.Track
import kotlinx.serialization.json.JsonObject
import saavn.JioSaavnApi
import saavn.JioSaavnParser

class LibraryState(
    private val api: JioSaavnApi,
    private val parser: JioSaavnParser,
) {
    private var loaded = false
    private var songIds = emptySet<String>()
    private var albumIds = emptySet<String>()
    private var artistIds = emptySet<String>()
    private var playlistIds = emptySet<String>()

    /** Invalidate the cache (account switch / sign-in / sign-out). */
    fun clear() {
        loaded = false
        songIds = emptySet()
        albumIds = emptySet()
        artistIds = emptySet()
        playlistIds = emptySet()
    }

    /** Populate the id sets from a `library.getAll` response (also refreshes the cache). */
    fun updateFrom(library: JsonObject) {
        songIds = parser.library.parseSongIds(library).toSet()
        albumIds = parser.library.parseAlbumIds(library).toSet()
        artistIds = parser.library.parseArtistIds(library).toSet()
        playlistIds = parser.library.parsePlaylistIds(library).toSet()
        loaded = true
    }

    private suspend fun ensureLoaded() {
        if (loaded) return
        updateFrom(api.library.getAll())
    }

    suspend fun contains(item: Actionable): Boolean {
        ensureLoaded()
        return when (item) {
            is Track -> item.id in songIds
            is Album -> item.id in albumIds
            is Artist -> item.id in artistIds
            is Playlist -> item.id in playlistIds
            else -> false
        }
    }

    suspend fun set(item: Actionable, value: Boolean) {
        ensureLoaded()
        when (item) {
            is Track -> {
                if (value) api.library.add(item.id, "song") else api.library.delete(item.id, "song")
                songIds = if (value) songIds + item.id else songIds - item.id
            }
            is Album -> {
                if (value) api.library.add(item.id, "album") else api.library.delete(item.id, "album")
                albumIds = if (value) albumIds + item.id else albumIds - item.id
            }
            is Artist -> {
                if (value) api.follow.follow(item.id, "artist") else api.follow.unfollow(item.id, "artist")
                artistIds = if (value) artistIds + item.id else artistIds - item.id
            }
            is Playlist -> {
                if (value) api.follow.follow(item.id, "playlist") else api.follow.unfollow(item.id, "playlist")
                playlistIds = if (value) playlistIds + item.id else playlistIds - item.id
            }
            else -> {}
        }
    }
}
