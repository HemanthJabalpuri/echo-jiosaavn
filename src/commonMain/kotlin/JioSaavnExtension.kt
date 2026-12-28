package saavn

import dev.brahmkshatriya.echo.Extension
import dev.brahmkshatriya.echo.dsl.extension
import saavn.dsl.jioSaavnSearch
import saavn.dsl.jioSaavnTracks
import saavn.dsl.jioSaavnAlbums
import saavn.dsl.jioSaavnRadio
import saavn.dsl.jioSaavnActions
import saavn.utils.AlbumCache
import saavn.utils.TrackCache

@Extension("jiosaavn")
val jiosaavn = extension {
    val trackCache = TrackCache()
    val albumCache = AlbumCache()
    jioSaavnSearch()
    jioSaavnTracks(trackCache, albumCache)
    jioSaavnAlbums(albumCache)
    jioSaavnRadio()
    jioSaavnActions()
}
