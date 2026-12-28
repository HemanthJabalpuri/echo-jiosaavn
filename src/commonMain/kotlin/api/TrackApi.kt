package dev.brahmkshatriya.echo.extension.api

import io.ktor.client.HttpClient
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

class TrackApi(
    http: HttpClient,
    json: Json,
) : BaseApi(http, json) {

    suspend fun search(
        query: String,
        page: Int = 1,
        limit: Int = DEFAULT_SEARCH_LIMIT,
    ): JsonObject = executeRequest(
        call = "search.getResults",
        params = mapOf(
            "q" to query,
            "p" to page.toString(),
            "n" to limit.toString(),
        ),
    )

    suspend fun getDetails(songId: String): JsonObject = executeRequest(
        call = "webapi.get",
        params = mapOf(
            "type" to "song",
            "token" to songId,
        ),
    )

    suspend fun getSongReco(songId: String): JsonObject = executeRequest(
        call = "reco.getreco",
        params = mapOf("pid" to songId),
        ctx = Ctx.ANDROID,
    )
}
