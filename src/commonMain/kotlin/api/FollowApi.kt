package saavn.api

import dev.brahmkshatriya.echo.dsl.EchoLogger
import io.ktor.client.HttpClient
import kotlinx.serialization.json.JsonObject

class FollowApi(
    http: HttpClient,
    log: EchoLogger,
) : AuthenticatedBaseApi(http, log) {

    suspend fun follow(entityId: String, entityType: String): JsonObject = executeAuthed(
        call = "social.follow",
        params = mapOf("entity_id" to entityId, "type" to entityType),
    )

    suspend fun unfollow(entityId: String, entityType: String): JsonObject = executeAuthed(
        call = "social.unfollow",
        params = mapOf("entity_id" to entityId, "type" to entityType),
    )
}
