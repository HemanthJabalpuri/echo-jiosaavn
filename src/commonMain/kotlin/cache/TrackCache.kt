package saavn.cache

import kotlinx.serialization.json.JsonObject

class TrackCache {
    private var token: String? = null
    private var response: JsonObject? = null

    fun get(token: String): JsonObject? = if (token == this.token) response else null

    fun put(token: String, response: JsonObject) {
        this.token = token
        this.response = response
    }
}
