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
import saavn.cache.LibraryState
import saavn.cache.AlbumCache
import saavn.cache.TrackCache
import saavn.cache.PlaylistCache
import saavn.storage.LocalRecentStore
import saavn.storage.LocalSavedStore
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

    val api = JioSaavnApi(http, log, accounts)
    val parser = JioSaavnParser()
    val cache = JioSaavnCache()

    val recentStore = LocalRecentStore(storage)
    val savedStore = LocalSavedStore(storage)

    onStart {
        recentStore.load()
        savedStore.load()
    }

    val libraryState = LibraryState(api, parser)
    val session = SessionState()

    jioSaavnSearch(api, parser, defaultLanguages)
    jioSaavnTracks(api, parser, cache)
    jioSaavnAlbums(api, parser, cache)
    jioSaavnRadio(api, parser)
    jioSaavnActions(savedStore, libraryState)
    jioSaavnPlaylists(api, parser, cache, session)
    jioSaavnArtists(api, parser)
    jioSaavnFeeds(api, parser)
    jioSaavnHome(api, parser, defaultLanguages)
    jioSaavnLibrary(api, parser, recentStore, savedStore, libraryState)
    jioSaavnTracker(recentStore)

    jioSaavnAuth(api, parser, libraryState, session)

}
