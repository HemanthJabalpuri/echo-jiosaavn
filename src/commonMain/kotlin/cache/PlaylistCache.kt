package saavn.cache

import kotlinx.serialization.json.JsonObject

/** Single-entry cache of the most recent playlist page-1 `getDetails` response. */
class PlaylistCache {
    private var token: String? = null
    private var response: JsonObject? = null

    fun get(token: String): JsonObject? = if (token == this.token) response else null

    fun put(token: String, response: JsonObject) {
        this.token = token
        this.response = response
    }

    fun clear() {
        token = null
        response = null
    }
}
