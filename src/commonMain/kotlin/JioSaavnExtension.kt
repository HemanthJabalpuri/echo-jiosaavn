package saavn

import dev.brahmkshatriya.echo.Extension
import dev.brahmkshatriya.echo.dsl.extension
import dev.brahmkshatriya.echo.models.ChoiceOption
import saavn.dsl.jioSaavnSearch
import saavn.dsl.jioSaavnTracks
import saavn.dsl.jioSaavnAlbums
import saavn.dsl.jioSaavnRadio
import saavn.dsl.jioSaavnActions
import saavn.dsl.jioSaavnPlaylists
import saavn.dsl.jioSaavnArtists
import saavn.dsl.jioSaavnFeeds
import saavn.dsl.jioSaavnHome
import saavn.utils.AlbumCache
import saavn.utils.TrackCache
import saavn.utils.PlaylistCache
import saavn.utils.LANGUAGES

@Extension("jiosaavn")
val jiosaavn = extension {

    val defaultLanguages by settings.multiChoice(
        key = "default_home_languages",
        title = "Default Home Languages",
        summary = "Languages for the Default tab",
        options = LANGUAGES.map { ChoiceOption(it.lowercase(), it) },
        default = setOf(LANGUAGES.first().lowercase()),
    )

    val api = JioSaavnApi(http, log)
    val parser = JioSaavnParser()
    val trackCache = TrackCache()
    val albumCache = AlbumCache()
    val playlistCache = PlaylistCache()

    jioSaavnSearch(api, parser, defaultLanguages)
    jioSaavnTracks(api, parser, albumCache, trackCache)
    jioSaavnAlbums(api, parser, albumCache)
    jioSaavnRadio(api, parser)
    jioSaavnActions()
    jioSaavnPlaylists(api, parser, playlistCache)
    jioSaavnArtists(api, parser)
    jioSaavnFeeds(api, parser)
    jioSaavnHome(api, parser, defaultLanguages)
}
