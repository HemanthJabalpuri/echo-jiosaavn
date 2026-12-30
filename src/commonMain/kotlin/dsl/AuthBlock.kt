package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import dev.brahmkshatriya.echo.models.AuthResult
import dev.brahmkshatriya.echo.models.EchoError
import dev.brahmkshatriya.echo.models.StandardFeedItem
import dev.brahmkshatriya.echo.models.WebProfile
import dev.brahmkshatriya.echo.models.asException
import saavn.JioSaavnApi
import saavn.JioSaavnParser
import saavn.library.LibraryState
import saavn.utils.SessionState

fun EchoScope<StandardFeedItem>.jioSaavnAuth(
    api: JioSaavnApi,
    parser: JioSaavnParser,
    libraryState: LibraryState,
    session: SessionState,
) {
    val logger = log
    val creds = credentials

    auth {
        onAccountChanged { account ->
            libraryState.clear()
            session.accountId = account?.id
            if (account == null) {
                creds.remove("session")
                creds.remove("cookie")
                return@onAccountChanged
            }
            val cookie = creds.get("cookie:${account.id}")
            creds.remove("session")
            if (cookie == null) {
                creds.remove("cookie")
                return@onAccountChanged
            }
            creds.put("cookie", cookie)
            creds.bindHttpHeader(
                name = "session",
                headerName = "Cookie",
                headerValue = cookie,
                allowedHosts = listOf("www.jiosaavn.com"),
            )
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

                creds.put("cookie:${account.id}", cookie)   // per-account store
                creds.put("cookie", cookie)                  // active
                creds.remove("session")
                creds.bindHttpHeader(
                    name = "session",
                    headerName = "Cookie",
                    headerValue = cookie,
                    allowedHosts = listOf("www.jiosaavn.com"),
                )
                AuthResult(account)
            }
        }
    }


}
