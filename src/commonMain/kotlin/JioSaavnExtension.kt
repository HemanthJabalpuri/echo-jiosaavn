package saavn

import dev.brahmkshatriya.echo.Extension
import dev.brahmkshatriya.echo.dsl.extension
import saavn.dsl.jioSaavnSearch
import saavn.dsl.jioSaavnTracks
import saavn.dsl.jioSaavnAlbums

@Extension("jiosaavn")
val jiosaavn = extension {
    jioSaavnSearch()
    jioSaavnTracks()
    jioSaavnAlbums()
}
