# JioSaavn Extension for Echo

An unofficial JioSaavn extension for [Echo](https://github.com/brahmkshatriya/echo), built as a Kotlin/Wasm extension using the [Echo extension template](https://github.com/brahmkshatriya/echo-extension-template).

> **Disclaimer:** This extension is unofficial and not affiliated with JioSaavn. It uses a community-maintained API. Use at your own risk and respect JioSaavn's Terms of Service.

## Features

- **Home** — multi-language home feed with 16 languages (Hindi, English, Punjabi, Tamil, Telugu, Marathi, Gujarati, Bengali, Kannada, Bhojpuri, Malayalam, Sanskrit, Haryanvi, Rajasthani, Odia, Assamese), a "Default" tab mixing your configured languages, and per-shelf "See more" pagination.
- **Search** — tabbed results (All, Songs, Albums, Artists, Playlists), autocomplete suggestions, top searches, top artists, and URL detection (paste a JioSaavn link to jump straight to the item).
- **Library** — two tabs:
  - **Local** (no login required) — Recently Played, plus Saved Tracks, Albums, Artists, and Playlists.
  - **JioSaavn** (login required) — Liked Songs, Liked Albums, Followed Artists, and your Playlists, each with "See more" pagination.
- **Playback** — 48 / 96 / 160 / 320 kbps qualities, endless radio queue (with an Auto-Radio setting), and related tracks / more from album / other artists shelves.
- **Like / Follow** — like tracks and albums, follow artists and playlists (requires login; state is cached and refreshed when the JioSaavn library tab opens).
- **Save** — save tracks, albums, artists, and playlists locally without login.
- **Playlist editing** (login required) — create, rename, delete, add/remove/reorder tracks, and toggle privacy. Deleting requires an `X-Request-Key` set in extension settings.
- **Share** — share any item's JioSaavn URL.

## For Users

1. Install [Echo](https://github.com/brahmkshatriya/echo).
2. Build or download the `.ewasm` package (see **Building** below).
3. Open Echo → Manage Extensions → Add → select the `.ewasm` file.

Sign-in is optional. Login happens through JioSaavn's own page in a WebView; only the session cookie is captured. To delete JioSaavn playlists, enter your `X-Request-Key` in the extension's settings.

## For Developers

### Structure

```text
src/commonMain/kotlin/
├── JioSaavnExtension.kt     # @Extension entry
├── JioSaavnApi.kt           # API bundle
├── JioSaavnParser.kt        # Parser bundle
├── api/                     # JioSaavn endpoint wrappers
├── parser/                  # JSON parsers
├── dsl/                     # DSL wiring per feature (search, tracks, albums, …)
├── cache/                   # In-memory caches (album, track, playlist, library state)
├── storage/                 # Persisted local stores (recent, saved)
└── utils/                   # Helpers, settings, session state, decryption
```

### Building and Testing

Requires JDK 21, Rust/Cargo, and a C toolchain (for the Wasm type pruner).

```bash
# Validate the extension (DSL, manifest, @Extension ID)
./gradlew echoCheck

# Run parser/store unit tests in Wasmtime
./gradlew wasmWasiWasmtimeTest

# Headless host smoke checks (add -PechoTestLive=true for live HTTP)
./gradlew echoTest

# Generate the DSL reference offline
./gradlew echoDocs

# Build the .ewasm package → build/echo/jiosaavn-<version>.ewasm
./gradlew echoPackage
```

### Links

- [Echo](https://github.com/brahmkshatriya/echo)
- [Echo extension template](https://github.com/brahmkshatriya/echo-extension-template)

## License

GPL-3.0
