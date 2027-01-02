plugins {
    id("dev.brahmkshatriya.echo.wasm") version "1.1.1"
}

echoExtensionRepo {
    packageId = "dev.brahmkshatriya.echo.extension.jiosaavn"
    version = "0.1.1"
    versionCode = 11
    minEchoVersion = "0.1.0"
    author("Hemanth")
    repoUrl = "https://github.com/HemanthJabalpuri/echo-jiosaavn"
    license = "GPL-3.0"

    extension("jiosaavn") {
        name = "JioSaavn"
        description = """
            # JioSaavn for Echo

            An unofficial [JioSaavn](https://www.jiosaavn.com) extension for Echo, built as a Kotlin/Wasm extension.

            > This extension is unofficial and not affiliated with JioSaavn. It uses a community-maintained API. Use at your own risk and respect JioSaavn's Terms of Service.

            ## Features
            - **Home** — multi-language home feed with 16 languages, a Default tab mixing your configured languages, and per-shelf "See more" pagination
            - **Search** — tabbed results (All, Songs, Albums, Artists, Playlists), autocomplete suggestions, top searches, top artists, and URL detection
            - **Library** — Local (no login): Recently Played and Saved Tracks/Albums/Artists/Playlists; JioSaavn (login): Liked Songs, Liked Albums, Followed Artists, and your Playlists
            - **Playback** — 48 / 96 / 160 / 320 kbps qualities, endless radio queue with an Auto-Radio setting, and related/up-next shelves
            - **Like / Follow** — like tracks and albums, follow artists and playlists (requires login)
            - **Save** — save tracks, albums, artists, and playlists locally without login
            - **Playlist editing** (login required) — create, rename, delete, add/remove/reorder tracks, and toggle privacy
            - **Share** — share any item's JioSaavn URL

            Sign-in is optional. Login happens through JioSaavn's own page in a WebView; only the session cookie is captured. To delete JioSaavn playlists, enter your `X-Request-Key` in the extension's settings.

            Enjoy Music!
        """.trimIndent()

        icon = "icon.png"
        tags("music")

        permissions {
            http("www.jiosaavn.com", "aac.saavncdn.com")
            webView("www.jiosaavn.com", "https://www.jiosaavn.com/login")
        }
    }
}
