package saavn

import saavn.cache.AlbumCache
import saavn.cache.FeedTabCache
import saavn.cache.PlaylistCache
import saavn.cache.TrackCache

class JioSaavnCache {
    val album = AlbumCache()
    val track = TrackCache()
    val playlist = PlaylistCache()
    val feed = FeedTabCache()
}
