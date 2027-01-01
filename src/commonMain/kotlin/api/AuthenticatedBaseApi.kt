package saavn.api

import dev.brahmkshatriya.echo.dsl.EchoAccounts
import dev.brahmkshatriya.echo.dsl.EchoLogger
import dev.brahmkshatriya.echo.models.EchoError
import dev.brahmkshatriya.echo.models.asException
import io.ktor.client.HttpClient
import kotlinx.serialization.json.JsonObject

open class AuthenticatedBaseApi(
    http: HttpClient,
    log: EchoLogger,
    protected val accounts: EchoAccounts,
) : BaseApi(http, log) {

    protected suspend fun executeAuthed(
        call: String,
        params: Map<String, String> = emptyMap(),
        extraHeaders: Map<String, String> = emptyMap(),
    ): JsonObject {
        val cookie = accounts.getSecret("cookie")
            ?: throw EchoError.LoginRequired.asException("Not signed in")
        return executeRequest(
            call = call,
            params = params,
            headers = extraHeaders + mapOf("Cookie" to cookie),
        )
    }
}
