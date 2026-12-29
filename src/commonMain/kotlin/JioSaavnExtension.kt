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
import saavn.utils.AlbumCache
import saavn.utils.TrackCache
import saavn.utils.PlaylistCache

@Extension("jiosaavn")
val jiosaavn = extension {
    val trackCache = TrackCache()
    val albumCache = AlbumCache()
    val playlistCache = PlaylistCache()
    jioSaavnSearch()
    jioSaavnTracks(trackCache, albumCache)
    jioSaavnAlbums(albumCache)
    jioSaavnRadio()
    jioSaavnActions()
    jioSaavnPlaylists(playlistCache)
    jioSaavnArtists()
    jioSaavnFeeds()
}
