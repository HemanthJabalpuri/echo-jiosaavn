package saavn.api

import dev.brahmkshatriya.echo.dsl.EchoLogger
import dev.brahmkshatriya.echo.dsl.EchoAccounts
import io.ktor.client.HttpClient
import kotlinx.serialization.json.JsonObject

class PlaylistEditApi(
    http: HttpClient,
    log: EchoLogger,
    accounts: EchoAccounts,
) : AuthenticatedBaseApi(http, log, accounts) {

    suspend fun listMyPlaylists(): JsonObject = executeAuthed(
        call = "playlist.list",
        params = mapOf(
            "all_playlists" to "true",
            "contents" to "1",
            "onlypids" to "true",
        ),
    )

    suspend fun add(listId: String, contents: String): JsonObject = executeAuthed(
        call = "playlist.add",
        params = mapOf("listid" to listId, "contents" to contents),
    )

    suspend fun remove(listId: String, pid: String): JsonObject = executeAuthed(
        call = "playlist.remove",
        params = mapOf("listid" to listId, "pid" to pid),
    )

    suspend fun save(listId: String, n: Int, contents: String): JsonObject = executeAuthed(
        call = "playlist.save",
        params = mapOf("listid" to listId, "n" to n.toString(), "contents" to contents),
    )

    suspend fun create(name: String, contents: String = "", share: Boolean = true): JsonObject =
        executeAuthed(
            call = "playlist.create",
            params = mapOf(
                "listname" to name,
                "contents" to contents,
                "share" to share.toString(),
            ),
        )

    suspend fun rename(listId: String, name: String): JsonObject = executeAuthed(
        call = "playlist.rename",
        params = mapOf("listid" to listId, "listname" to name),
    )

    suspend fun makePrivate(listId: String): JsonObject = executeAuthed(
        call = "playlist.makePrivate",
        params = mapOf("listid" to listId),
    )

    suspend fun makePublic(listId: String): JsonObject = executeAuthed(
        call = "playlist.makePublic",
        params = mapOf("listid" to listId),
    )

    suspend fun delete(listId: String, xRequestKey: String): JsonObject = executeAuthed(
        call = "playlist.delete",
        params = mapOf("listid" to listId),
        extraHeaders = mapOf("X-Request-Key" to xRequestKey),
    )
}
