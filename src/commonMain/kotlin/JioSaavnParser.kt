package saavn

import saavn.parser.AlbumParser
import saavn.parser.ArtistParser
import saavn.parser.PlaylistParser
import saavn.parser.RadioParser
import saavn.parser.SearchParser
import saavn.parser.TrackParser
import saavn.parser.HomeParser
import saavn.parser.AuthParser
import saavn.parser.LibraryParser

class JioSaavnParser {
    val track = TrackParser()
    val album = AlbumParser(track)
    val playlist = PlaylistParser(track)
    val artist = ArtistParser(track, album, playlist)
    val radio = RadioParser(track)
    val search = SearchParser()
    val home = HomeParser(track, album, artist, playlist)

    val auth = AuthParser()
    val library = LibraryParser()
}
