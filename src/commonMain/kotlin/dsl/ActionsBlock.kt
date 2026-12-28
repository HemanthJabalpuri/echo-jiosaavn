package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import dev.brahmkshatriya.echo.models.StandardFeedItem
import saavn.utils.Extras

fun EchoScope<StandardFeedItem>.jioSaavnActions() {
    actions {
        share { item -> item.extras[Extras.PERMA_URL].orEmpty() }
    }
}
