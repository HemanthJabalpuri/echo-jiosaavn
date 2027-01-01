package saavn.api

import dev.brahmkshatriya.echo.dsl.EchoLogger
import dev.brahmkshatriya.echo.dsl.EchoAccounts
import io.ktor.client.HttpClient
import kotlinx.serialization.json.JsonObject

class LibraryApi(
    http: HttpClient,
    log: EchoLogger,
    accounts: EchoAccounts,
) : AuthenticatedBaseApi(http, log, accounts) {

    suspend fun getAll(): JsonObject = executeAuthed(call = "library.getAll")

    suspend fun getDetails(
        entityIds: List<String>,
        entityType: String = "song",
        count: Int = 50,
    ): JsonObject = executeAuthed(
        call = "library.getDetails",
        params = mapOf(
            "entity_ids" to entityIds.joinToString(","),
            "entity_type" to entityType,
            "n" to count.toString(),
        ),
    )

    suspend fun add(entityId: String, entityType: String): JsonObject = executeAuthed(
        call = "library.add",
        params = mapOf("entity_ids" to entityId, "entity_type" to entityType),
    )

    suspend fun delete(entityId: String, entityType: String): JsonObject = executeAuthed(
        call = "library.delete",
        params = mapOf("entity_ids" to entityId, "entity_type" to entityType),
    )
}
