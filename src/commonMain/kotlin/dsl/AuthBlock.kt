package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import dev.brahmkshatriya.echo.models.AuthResult
import dev.brahmkshatriya.echo.models.EchoError
import dev.brahmkshatriya.echo.models.FeedItem
import dev.brahmkshatriya.echo.models.FormField
import dev.brahmkshatriya.echo.models.WebProfile
import dev.brahmkshatriya.echo.models.asException
import saavn.JioSaavnApi
import saavn.JioSaavnParser
import saavn.cache.LibraryState
import saavn.utils.SessionState

fun EchoScope.jioSaavnAuth(
    api: JioSaavnApi,
    parser: JioSaavnParser,
    libraryState: LibraryState,
    session: SessionState,
) {
    auth {
        onAccountChanged { account, _ ->
            libraryState.clear()
            session.accountId = account?.id
        }

        webLogin(id = "web", label = "Sign in", initialUrl = "https://www.jiosaavn.com/login") {
            profile = WebProfile.Persistent("jiosaavn-login")
            stopUrlPattern = "^https://www\\.jiosaavn\\.com/?$"
            captureCookieUrls = listOf("https://www.jiosaavn.com")

            onComplete { result ->
                val cookie = result.cookies.values.flatten()
                    .filter { it.name.isNotBlank() && it.value.isNotBlank() }
                    .distinctBy { it.name }
                    .joinToString("; ") { "${it.name}=${it.value}" }
                if (cookie.isBlank()) throw EchoError.LoginRequired.asException()

                val response = api.auth.getConfigDetailsCSR(cookie)
                val account = parser.auth.parseUser(response)
                    ?: throw EchoError.LoginRequired.asException()

                // The per-account vault stores the secret via AuthResult.secrets.
                AuthResult(account, mapOf("cookie" to cookie))
            }
        }

        formLogin("cookie", "Sign in with Cookie") {
            field(
                key = "cookie",
                label = "Session Cookie",
                type = FormField.FieldType.Multiline,
                required = true,
                hint = "Paste the Cookie header from www.jiosaavn.com",
            )
            onSubmit { values ->
                val raw = values["cookie"]?.trim().orEmpty()
                val cookie = raw.substringAfter("Cookie:", raw).trim()
                if (cookie.isBlank()) throw EchoError.LoginRequired.asException("Cookie is empty")

                val response = api.auth.getConfigDetailsCSR(cookie)
                val account = parser.auth.parseUser(response)
                    ?: throw EchoError.LoginRequired.asException("Invalid session cookie")

                AuthResult(account, mapOf("cookie" to cookie))
            }
        }
    }
}
