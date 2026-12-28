package saavn.api

import dev.brahmkshatriya.echo.dsl.EchoLogger
import io.ktor.client.HttpClient
import kotlinx.serialization.json.JsonObject

class RadioApi(
    http: HttpClient,
    log: EchoLogger
) : BaseApi(http, log) {

    override val defaultCtx: String = Ctx.ANDROID

    suspend fun createSongStation(songId: String): JsonObject = executeRequest(
        call = "webradio.createEntityStation",
        params = mapOf(
            "entity_id" to "[\"$songId\"]",
            "entity_type" to "queue",
        ),
    )

    suspend fun getSongSuggestions(
        stationId: String,
        limit: Int = DEFAULT_SEARCH_LIMIT,
    ): JsonObject = executeRequest(
        call = "webradio.getSong",
        params = mapOf(
            "stationid" to stationId,
            "k" to limit.toString(),
            "next" to "1",
        ),
    )
}
