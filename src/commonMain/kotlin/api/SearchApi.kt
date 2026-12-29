package saavn.api

import dev.brahmkshatriya.echo.dsl.EchoLogger
import io.ktor.client.HttpClient
import kotlinx.serialization.json.JsonObject

class SearchApi(
    http: HttpClient,
    log: EchoLogger
) : BaseApi(http, log) {

    /** Quick-search across all entity types. Omits api_version (changes response shape). */
    suspend fun all(query: String): JsonObject = executeRequest(
        call = "autocomplete.get",
        params = mapOf("query" to query),
        apiVersion = null,
    )

    suspend fun topSearches(language: String? = null): JsonObject = executeRequest(
        call = "content.getTopSearches",
        headers = if (!language.isNullOrBlank()) mapOf("Cookie" to "L=$language;") else emptyMap(),
    )

}
