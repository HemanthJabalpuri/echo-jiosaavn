package saavn.api

import dev.brahmkshatriya.echo.dsl.EchoLogger
import dev.brahmkshatriya.echo.dsl.credential
import io.ktor.client.HttpClient
import kotlinx.serialization.json.JsonObject

/**
 * Base for JioSaavn endpoints that require the signed-in session.
 *
 * Attaches the host-bound `"cookie"` credential (registered via
 * `EchoCredentials.bindHttpHeader` at login) to every request through
 * [executeAuthed]. If the credential isn't bound (signed out), the host
 * injects nothing and the server treats the call as unauthenticated.
 */
open class AuthenticatedBaseApi(
    http: HttpClient,
    log: EchoLogger,
) : BaseApi(http, log) {

    protected suspend fun executeAuthed(
        call: String,
        params: Map<String, String> = emptyMap(),
        extraHeaders: Map<String, String> = emptyMap(),
    ): JsonObject = executeRequest(
        call = call,
        params = params,
        headers = extraHeaders,
        credential = "session",
    )

}

