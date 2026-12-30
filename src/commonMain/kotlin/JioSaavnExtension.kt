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
import saavn.dsl.jioSaavnLibrary
import saavn.dsl.jioSaavnTracker
import saavn.dsl.jioSaavnAuth
import saavn.library.LibraryState
import saavn.storage.LocalRecentStore
import saavn.storage.LocalSavedStore
import saavn.utils.AlbumCache
import saavn.utils.TrackCache
import saavn.utils.PlaylistCache
import saavn.utils.LANGUAGES
import saavn.utils.SessionState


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

    val recentStore = LocalRecentStore(storage)
    val savedStore = LocalSavedStore(storage)

    onStart {
        recentStore.load()
        savedStore.load()
    }

    val libraryState = LibraryState(api, parser)
    val session = SessionState()

    jioSaavnSearch(api, parser, defaultLanguages)
    jioSaavnTracks(api, parser, albumCache, trackCache)
    jioSaavnAlbums(api, parser, albumCache)
    jioSaavnRadio(api, parser)
    jioSaavnActions(savedStore, libraryState, credentials)
    jioSaavnPlaylists(api, parser, playlistCache, session, credentials)
    jioSaavnArtists(api, parser)
    jioSaavnFeeds(api, parser)
    jioSaavnHome(api, parser, defaultLanguages)
    jioSaavnLibrary(api, parser, credentials, recentStore, savedStore, libraryState)
    jioSaavnTracker(recentStore)

    jioSaavnAuth(api, parser, libraryState, session)

}
