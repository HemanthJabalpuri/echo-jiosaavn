package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoLogger
import dev.brahmkshatriya.echo.dsl.PlaylistEditScope
import dev.brahmkshatriya.echo.dsl.SettingsScope
import dev.brahmkshatriya.echo.models.EchoError
import dev.brahmkshatriya.echo.models.Playlist
import dev.brahmkshatriya.echo.models.Track
import dev.brahmkshatriya.echo.models.asException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import saavn.JioSaavnApi
import saavn.JioSaavnParser
import saavn.cache.PlaylistCache
import saavn.utils.SessionState

fun PlaylistEditScope.jioSaavnEditing(
    api: JioSaavnApi,
    parser: JioSaavnParser,
    cache: PlaylistCache,
    session: SessionState,
    settings: SettingsScope,
    logger: EchoLogger,
) {
    val xRequestKey by settings.text(
        key = "x_request_key",
        title = "X-Request-Key",
        default = "",
        summary = "Required for deleting JioSaavn playlists (64 hex chars)",
        secret = true,
    )

    editablePlaylists { track ->
        val currentUser = session.accountId ?: return@editablePlaylists emptyList()
        val response = api.playlistEdit.listMyPlaylists()
        parser.playlist.parsePlaylistResults(response)
            .filter { it.extras["uid"] == currentUser }
            .map { playlist ->
                val contents = playlist.extras["contents"].orEmpty()
                val contains = track != null &&
                    contents.split(",").any { it.trim() == track.id }
                playlist.copy(isEditable = true) to contains
            }
    }

    create { title, description ->
        if (description != null && description.isNotBlank()) {
            logger.warn("JioSaavn: playlist descriptions are not supported — ignoring")
        }
        val response = api.playlistEdit.create(name = title, contents = "", share = true)
        response.requireSuccess("playlist.create")
        parser.playlist.parseCreatedPlaylist(response)
            ?: throw EchoError.Custom("playlist_create_failed", "Failed to parse created playlist")
                .asException()
    }

    delete { playlist ->
        val key = xRequestKey.value
        if (key.isBlank()) {
            throw EchoError.NotSupported.asException("Deleting JioSaavn playlists requires X-Request-Key in settings")
        }
        try {
            val response = api.playlistEdit.delete(playlist.id, key)
            response.requireSuccess("playlist.delete")
        } finally {
            cache.clear()
        }
    }

    editMetadata { playlist, title, description ->
        try {
            val response = api.playlistEdit.rename(playlist.id, title)
            response.requireSuccess("playlist.rename")
        } finally {
            cache.clear()
        }
    }

    addTracks { playlist, _, _, newTracks ->
        requireOwned(playlist, session)
        try {
            val response = api.playlistEdit.add(playlist.id, encodeTracks(newTracks))
            response.requireSuccess("playlist.add")
        } finally {
            cache.clear()
        }
    }

    removeTracks { playlist, existing, indices ->
        requireOwned(playlist, session)
        val pids = indices.mapNotNull { existing.getOrNull(it)?.id }.distinct()
        if (pids.isEmpty()) return@removeTracks
        try {
            pids.forEach { pid -> api.playlistEdit.remove(playlist.id, pid) }
        } finally {
            cache.clear()
        }
    }

    moveTrack { playlist, existing, fromIndex, toIndex ->
        requireOwned(playlist, session)
        if (fromIndex == toIndex) return@moveTrack
        if (fromIndex !in existing.indices || toIndex !in existing.indices) return@moveTrack
        val newOrder = existing.toMutableList()
        val moved = newOrder.removeAt(fromIndex)
        newOrder.add(toIndex, moved)
        val minN = maxOf(fromIndex, toIndex) + 1
        val pageN = ((minN + 49) / 50) * 50
        val n = minOf(pageN, existing.size)
        try {
            val response = api.playlistEdit.save(playlist.id, n, encodeTracks(newOrder.take(n)))
            response.requireSuccess("playlist.save")
        } finally {
            cache.clear()
        }
    }

    editPrivacy { playlist, isPrivate ->
        requireOwned(playlist, session)
        try {
            val response = if (isPrivate) {
                api.playlistEdit.makePrivate(playlist.id)
            } else {
                api.playlistEdit.makePublic(playlist.id)
            }
            response.requireSuccess(
                if (isPrivate) "playlist.makePrivate" else "playlist.makePublic",
            )
        } finally {
            cache.clear()
        }
    }

}

private fun encodeTracks(tracks: List<Track>): String =
    tracks.joinToString("^") { track ->
        "~~${track.id}~${track.extras["language"].orEmpty()}"
    }

private fun requireOwned(playlist: Playlist, session: SessionState) {
    val uid = playlist.extras["uid"].orEmpty()
    if (session.accountId == null || uid.isBlank() || uid != session.accountId) {
        throw EchoError.NotSupported.asException("Not authorized to edit this playlist")
    }
}

private fun JsonObject.requireSuccess(op: String) {
    val status = (this["status"] as? JsonPrimitive)?.contentOrNull ?: ""
    if (status != "ok" && status != "success") {
        throw EchoError.Custom("${op}_failed", "status=$status").asException()
    }
}
