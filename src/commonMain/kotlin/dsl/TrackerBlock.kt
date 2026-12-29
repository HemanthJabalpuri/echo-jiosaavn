package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import dev.brahmkshatriya.echo.models.StandardFeedItem
import dev.brahmkshatriya.echo.models.TrackerScope
import saavn.storage.LocalRecentStore

fun EchoScope<StandardFeedItem>.jioSaavnTracker(recentStore: LocalRecentStore) {
    val logger = log
    tracker {
        scope = TrackerScope.OwnExtension
        onPlayingChanged { details, isPlaying ->
            if (isPlaying && details != null) {
                runCatching { recentStore.record(details.track) }
                    .onFailure { logger.warn("JioSaavn: recent record failed: ${it.message}") }
            }
        }
    }
}
