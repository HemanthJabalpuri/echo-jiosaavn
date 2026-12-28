package dev.brahmkshatriya.echo.extension.api

import io.ktor.client.HttpClient
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

class SearchApi(
    http: HttpClient,
    json: Json,
) : BaseApi(http, json) {

    /** Quick-search across all entity types. Omits api_version (changes response shape). */
    suspend fun all(query: String): JsonObject = executeRequest(
        call = "autocomplete.get",
        params = mapOf("query" to query),
        apiVersion = null,
    )
}
