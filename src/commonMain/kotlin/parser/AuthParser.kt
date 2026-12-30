package saavn.parser

import dev.brahmkshatriya.echo.models.Account
import kotlinx.serialization.json.JsonObject

class AuthParser : BaseParser() {

    /** Parses `user_state` into an [Account] if the cookie is logged in, else `null`. */
    fun parseUser(response: JsonObject): Account? {
        val userState = response.obj("user_state") ?: return null
        if (userState.int("user_logged_in") != 1) return null
        val uid = userState.str("uid")?.takeIf { it.isNotBlank() } ?: return null

        val first = userState.str("firstname") ?: ""
        val last = userState.str("lastname") ?: ""
        val email = userState.str("email") ?: ""
        val name = "$first $last".trim().ifBlank { email.ifBlank { "User" } }

        return Account(
            id = uid,
            name = name,
            subtitle = email.ifBlank { null },
        )
    }
}
