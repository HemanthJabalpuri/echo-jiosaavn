package saavn.api

import dev.brahmkshatriya.echo.dsl.EchoLogger
import dev.brahmkshatriya.echo.dsl.EchoAccounts
import io.ktor.client.HttpClient
import kotlinx.serialization.json.JsonObject

class FollowApi(
    http: HttpClient,
    log: EchoLogger,
    accounts: EchoAccounts,
) : AuthenticatedBaseApi(http, log, accounts) {

    suspend fun follow(entityId: String, entityType: String): JsonObject = executeAuthed(
        call = "social.follow",
        params = mapOf("entity_id" to entityId, "type" to entityType),
    )

    suspend fun unfollow(entityId: String, entityType: String): JsonObject = executeAuthed(
        call = "social.unfollow",
        params = mapOf("entity_id" to entityId, "type" to entityType),
    )
}
