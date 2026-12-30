package saavn.api

import dev.brahmkshatriya.echo.dsl.EchoLogger
import dev.brahmkshatriya.echo.dsl.credential
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

import saavn.utils.ParsingJson

object Ctx {
    const val WEB = "web6dot0"
    const val ANDROID = "android"
}

open class BaseApi(
    protected val http: HttpClient,
    protected val log: EchoLogger
) {

    protected val json = ParsingJson

    protected open val defaultCtx: String = Ctx.WEB
    protected open val defaultApiVersion: String? = "4"

    protected suspend fun executeRequest(
        call: String,
        params: Map<String, String> = emptyMap(),
        headers: Map<String, String> = emptyMap(),
        apiVersion: String? = defaultApiVersion,
        ctx: String? = defaultCtx,
        credential: String? = null,
    ): JsonObject {
        log.info("JioSaavn: $call $params")
        val response = http.get(BASE_URL) {
            parameter("__call", call)
            parameter("_format", "json")
            parameter("_marker", "0")
            if (apiVersion != null) parameter("api_version", apiVersion)
            if (ctx != null) parameter("ctx", ctx)
            params.forEach { (k, v) -> parameter(k, v) }
            headers.forEach { (k, v) -> header(k, v) }
            if (credential != null) credential(credential)
        }
        if (response.status.value !in 200..299) {
            throw Exception("HTTP ${response.status.value}")
        }
        val body = response.bodyAsText()
        if (body.isBlank()) throw Exception("Empty response body")
        val element = json.parseToJsonElement(body)
        return when (element) {
            is JsonObject -> element
            is JsonArray -> buildJsonObject { put("results", element) }
            else -> throw Exception("Unexpected JSON type")
        }
    }

    companion object {
        const val BASE_URL = "https://www.jiosaavn.com/api.php"
        const val DEFAULT_SEARCH_LIMIT = 20
        const val DEFAULT_SONG_COUNT = 10
        const val DEFAULT_ALBUM_COUNT = 10
    }
}
