package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import dev.brahmkshatriya.echo.dsl.EchoCredentials
import dev.brahmkshatriya.echo.models.asException
import dev.brahmkshatriya.echo.models.StandardFeedItem
import dev.brahmkshatriya.echo.models.EchoError
import saavn.library.LibraryState
import saavn.utils.Extras
import saavn.storage.LocalSavedStore

fun EchoScope<StandardFeedItem>.jioSaavnActions(
    savedStore: LocalSavedStore,
    libraryState: LibraryState,
    credentials: EchoCredentials,
) {
    val logger = log
    val creds = credentials

    actions {
        share { item -> item.extras[Extras.PERMA_URL].orEmpty() }

        save {
            check { item -> savedStore.contains(item) }
            set { item, saved ->
                runCatching { if (saved) savedStore.save(item) else savedStore.remove(item) }
                    .onFailure { logger.warn("JioSaavn: save toggle failed: ${it.message}") }
            }
        }

        like {
            check { item -> if (creds.get("cookie") == null) false else libraryState.contains(item) }
            set { item, liked ->
                if (creds.get("cookie") == null) throw EchoError.LoginRequired.asException()
                runCatching { libraryState.set(item, liked) }
                    .onFailure { logger.warn("JioSaavn: like toggle failed: ${it.message}") }
            }
        }

        follow {
            check { item -> if (creds.get("cookie") == null) false else libraryState.contains(item) }
            set { item, following ->
                if (creds.get("cookie") == null) throw EchoError.LoginRequired.asException()
                runCatching { libraryState.set(item, following) }
                    .onFailure { logger.warn("JioSaavn: follow toggle failed: ${it.message}") }
            }
        }
    }
}
