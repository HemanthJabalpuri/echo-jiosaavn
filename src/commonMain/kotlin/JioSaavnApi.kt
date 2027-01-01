package saavn

import dev.brahmkshatriya.echo.dsl.EchoLogger
import dev.brahmkshatriya.echo.dsl.EchoAccounts
import io.ktor.client.HttpClient
import saavn.api.AlbumApi
import saavn.api.ArtistApi
import saavn.api.PlaylistApi
import saavn.api.RadioApi
import saavn.api.SearchApi
import saavn.api.TrackApi
import saavn.api.HomeApi
import saavn.api.AuthApi
import saavn.api.LibraryApi
import saavn.api.FollowApi
import saavn.api.PlaylistEditApi

class JioSaavnApi(http: HttpClient, log: EchoLogger, accounts: EchoAccounts) {
    val track = TrackApi(http, log)
    val album = AlbumApi(http, log)
    val artist = ArtistApi(http, log)
    val playlist = PlaylistApi(http, log)
    val radio = RadioApi(http, log)
    val search = SearchApi(http, log)
    val home = HomeApi(http, log)

    val auth = AuthApi(http, log)
    val library = LibraryApi(http, log, accounts)
    val follow = FollowApi(http, log, accounts)
    val playlistEdit = PlaylistEditApi(http, log, accounts)
}
