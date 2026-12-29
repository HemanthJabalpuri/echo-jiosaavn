package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import dev.brahmkshatriya.echo.models.StandardFeedItem
import saavn.utils.Extras
import saavn.storage.LocalSavedStore


fun EchoScope<StandardFeedItem>.jioSaavnActions(savedStore: LocalSavedStore) {

    val logger = log

    actions {

        share { item -> item.extras[Extras.PERMA_URL].orEmpty() }

        save {
            check { item -> savedStore.contains(item) }
            set { item, saved ->
                runCatching {
                    if (saved) savedStore.save(item) else savedStore.remove(item)
                }.onFailure { logger.warn("JioSaavn: save toggle failed: ${it.message}") }
            }
        }

    }

}
