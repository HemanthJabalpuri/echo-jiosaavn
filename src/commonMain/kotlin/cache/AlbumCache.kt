package saavn.cache

import kotlinx.serialization.json.JsonObject

/**
 * Single-entry cache of the most recent album `getDetails` response, shared
 * between the albums block and the track feed's "More from Album" shelf.
 *
 * Bounded to one album (like the old AlbumService cache) so browsing doesn't
 * retain every album response.
 */
class AlbumCache {
    private var token: String? = null
    private var response: JsonObject? = null

    fun get(token: String): JsonObject? = if (token == this.token) response else null

    fun put(token: String, response: JsonObject) {
        this.token = token
        this.response = response
    }
}
