package saavn.api

import dev.brahmkshatriya.echo.dsl.EchoLogger
import io.ktor.client.HttpClient
import kotlinx.serialization.json.JsonObject

class AuthApi(
    http: HttpClient,
    log: EchoLogger,
) : BaseApi(http, log) {

    /**
     * Verifies a candidate session cookie by asking the server who it belongs to.
     * The candidate cookie is passed as a literal `Cookie` header (it's a parameter,
     * not the active credential — so this is a public `BaseApi`, not authenticated).
     */
    suspend fun getConfigDetailsCSR(cookie: String): JsonObject = executeRequest(
        call = "webapi.getConfigDetailsCSR",
        headers = mapOf("Cookie" to cookie),
    )
}
