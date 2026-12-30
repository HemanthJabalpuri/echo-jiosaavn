plugins {
    id("dev.brahmkshatriya.echo.wasm") version "1.0.0"
}

echoExtensionRepo {
    packageId = "dev.brahmkshatriya.echo.extension.jiosaavn"
    version = "0.0.6"
    versionCode = 6
    minEchoVersion = "0.1.0"
    author("Hemanth")
    repoUrl = "https://github.com/HemanthJabalpuri/echo-jiosaavn"
    license = "GPL-3.0"

    // sharedPermissions {
    //     storage()
    //     credentials()
    // }

    extension("jiosaavn") {
        name = "JioSaavn"
        description = "Saavn Music Extension for Echo."
        icon = "icon.png" // optional: place in assets/icon.png
        tags("music")
        // adultContent("no") // "no" (default), "maybe", or "yes"

        permissions {
            // Allowlist only the hosts and capabilities your extension needs.
            http("www.jiosaavn.com", "aac.saavncdn.com")
            // webSocket("realtime.example.com")
            // tcp("192.168.1.50:6600")
            // udp("239.255.255.250:1900")
            webView("www.jiosaavn.com", "https://www.jiosaavn.com/login")
            storage()
            credentials()
            // extensions()
        }

        // links {
        //     https("example.com", "www.example.com")
        //     custom("example")
        // }
    }
}
