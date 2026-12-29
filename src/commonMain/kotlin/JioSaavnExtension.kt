package saavn

import dev.brahmkshatriya.echo.Extension
import dev.brahmkshatriya.echo.dsl.extension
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

@Extension("jiosaavn")
val jiosaavn = extension {
    val api = JioSaavnApi(http, log)
    val parser = JioSaavnParser()
    val trackCache = TrackCache()
    val albumCache = AlbumCache()
    val playlistCache = PlaylistCache()

    jioSaavnSearch(api, parser)
    jioSaavnTracks(api, parser, albumCache, trackCache)
    jioSaavnAlbums(api, parser, albumCache)
    jioSaavnRadio(api, parser)
    jioSaavnActions()
    jioSaavnPlaylists(api, parser, playlistCache)
    jioSaavnArtists(api, parser)
    jioSaavnFeeds(api, parser)
    jioSaavnHome(api, parser)
}
