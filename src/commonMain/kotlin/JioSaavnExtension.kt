package dev.brahmkshatriya.echo.extension

import dev.brahmkshatriya.echo.Extension
import dev.brahmkshatriya.echo.dsl.extension
import dev.brahmkshatriya.echo.extension.dsl.jioSaavnSearch
import dev.brahmkshatriya.echo.extension.dsl.jioSaavnTracks
import dev.brahmkshatriya.echo.extension.dsl.jioSaavnAlbums

@Extension("jiosaavn")
val jiosaavn = extension {
    jioSaavnSearch()
    jioSaavnTracks()
    jioSaavnAlbums()
}
