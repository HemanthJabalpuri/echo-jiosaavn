package dev.brahmkshatriya.echo.extension.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import dev.brahmkshatriya.echo.extension.api.TrackApi
import dev.brahmkshatriya.echo.extension.parser.TrackParser
import dev.brahmkshatriya.echo.models.StandardFeedItem
import dev.brahmkshatriya.echo.models.toFeedPage

private const val PAGE_SIZE = 20

fun EchoScope<StandardFeedItem>.jioSaavnSearch() {
    val trackParser = TrackParser()
    val trackApi = TrackApi(http, trackParser.json)
    search {
        feed { query ->
            page { _, cursor ->
                val page = cursor?.toIntOrNull() ?: 1
                val response = trackApi.search(query, page, PAGE_SIZE)
                val tracks = trackParser.parseSongSearchResults(response)
                val next = if (tracks.size >= PAGE_SIZE) (page + 1).toString() else null
                tracks.map { StandardFeedItem.Media(it) }.toFeedPage(nextCursor = next)
            }
        }
    }
}
