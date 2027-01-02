package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import dev.brahmkshatriya.echo.models.FeedItem
import dev.brahmkshatriya.echo.models.TrackerScope
import saavn.storage.LocalRecentStore

fun EchoScope.jioSaavnTracker(recentStore: LocalRecentStore) {
    tracker {
        scope = TrackerScope.OwnExtension

        onPlayingChanged { details, isPlaying ->
            if (isPlaying && details != null && details.isLoaded) {
                runCatching { recentStore.record(details.track) }
                    .onFailure { log.warn("JioSaavn: recent record failed: ${it.message}") }
            }
        }
    }
}
