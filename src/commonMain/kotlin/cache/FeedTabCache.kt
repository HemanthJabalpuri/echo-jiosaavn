package saavn.cache

import dev.brahmkshatriya.echo.models.FeedItem

/**
 * Single-item cache of the shelves for each tab of a detail feed
 * (album, playlist, track).
 *
 * Remembers the tabs of the last-viewed item only: switching tabs of the same
 * item hits the cache (no refetch); opening a different item resets it.
 * Keys are prefixed with the feed type (`"album:…"`, `"track:…"`) to avoid
 * cross-feed id collisions.
 */
class FeedTabCache {
    private var itemKey: String? = null
    private val tabs = mutableMapOf<String, List<FeedItem>>()

    fun get(itemKey: String, tabId: String): List<FeedItem>? =
        if (itemKey == this.itemKey) tabs[tabId] else null

    fun put(itemKey: String, tabId: String, items: List<FeedItem>) {
        if (itemKey != this.itemKey) {
            tabs.clear()
            this.itemKey = itemKey
        }
        tabs[tabId] = items
    }

    fun clear(itemKey: String? = null) {
        if (itemKey == null || itemKey == this.itemKey) {
            tabs.clear()
            this.itemKey = null
        }
    }
}
