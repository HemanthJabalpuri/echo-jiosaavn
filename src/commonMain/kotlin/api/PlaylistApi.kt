package saavn.api

import dev.brahmkshatriya.echo.dsl.EchoLogger
import io.ktor.client.HttpClient
import kotlinx.serialization.json.JsonObject

class PlaylistApi(
    http: HttpClient,
    log: EchoLogger,
) : BaseApi(http, log) {

    suspend fun search(
        query: String,
        page: Int = 1,
        limit: Int = DEFAULT_SEARCH_LIMIT,
    ): JsonObject = executeRequest(
        call = "search.getPlaylistResults",
        params = mapOf(
            "q" to query,
            "p" to page.toString(),
            "n" to limit.toString(),
        ),
    )

    suspend fun getDetails(
        token: String,
        page: Int = 1,
        count: Int = 50,
    ): JsonObject = executeRequest(
        call = "webapi.get",
        params = mapOf(
            "type" to "playlist",
            "token" to token,
            "p" to page.toString(),
            "n" to count.toString(),
        ),
    )

    suspend fun getPlaylistReco(listId: String): JsonObject = executeRequest(
        call = "reco.getPlaylistReco",
        params = mapOf("listid" to listId),
    )
}
