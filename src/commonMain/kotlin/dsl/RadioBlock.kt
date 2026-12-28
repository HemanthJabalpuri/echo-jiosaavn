package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import dev.brahmkshatriya.echo.models.Actionable
import dev.brahmkshatriya.echo.models.Radio
import dev.brahmkshatriya.echo.models.StandardFeedItem
import dev.brahmkshatriya.echo.models.Track
import dev.brahmkshatriya.echo.models.radio
import dev.brahmkshatriya.echo.models.toFeedPage
import saavn.api.RadioApi
import saavn.parser.RadioParser
import saavn.parser.TrackParser
import saavn.utils.Extras
import saavn.utils.ParsingJson

fun EchoScope<StandardFeedItem>.jioSaavnRadio() {
    val autoRadio by settings.switch(
        key = "auto_radio",
        title = "Auto-Radio",
        default = true,
        summary = "Auto-add similar tracks when the queue ends",
    )
    val radioParser = RadioParser(TrackParser())
    val radioApi = RadioApi(http, log)

    radio {
        from { item, _ ->
            if (!autoRadio.value || item !is Track) return@from disabledRadio(item)

            if (item !is Track) return@from disabledRadio(item)

            val stationId = runCatching {
                radioParser.parseStationId(radioApi.createSongStation(item.id))
            }.getOrNull()

            radio("radio_${item.id}", "${item.title} Radio") {
                subtitle = "Similar to ${item.title}"
                cover = item.cover
                if (stationId != null) extra(Extras.STATION_ID, stationId)
            }
        }

        tracks { station, _ ->
            val stationId = station.extras[Extras.STATION_ID]
                ?: return@tracks emptyList<Track>().toFeedPage()
            runCatching {
                radioParser.parseSongSuggestions(
                    radioApi.getSongSuggestions(stationId, limit = 20)
                )
            }.getOrElse { emptyList() }
                .toFeedPage(nextCursor = "next")
        }
    }
}

private fun disabledRadio(item: Actionable): Radio =
    radio("radio_disabled_${item.id}", "")
