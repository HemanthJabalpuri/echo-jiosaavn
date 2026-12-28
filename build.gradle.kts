plugins {
    id("dev.brahmkshatriya.echo.wasm") version "1.0.0"
}

echoExtensionRepo {
    packageId = "dev.brahmkshatriya.echo.extension.jiosaavn"
    version = "0.0.1"
    versionCode = 1
    minEchoVersion = "0.1.0"
    author("TAbhishekkumar6", "https://github.com/TAbhishekkumar6")
    repoUrl = "https://github.com/Abhishek890/Echo-Saavn-Extension"
    license = "GPL-3.0"

    // sharedPermissions {
    //     storage()
    //     credentials()
    // }

    extension("jiosaavn") {
        name = "JioSaavn"
        description = "Saavn Music Extension for Echo."
        // icon = "icon.png" // optional: place in assets/icon.png
        tags("music")
        // adultContent("no") // "no" (default), "maybe", or "yes"

        permissions {
            // Allowlist only the hosts and capabilities your extension needs.
            http("www.jiosaavn.com", "aac.saavncdn.com")
            // webSocket("realtime.example.com")
            // tcp("192.168.1.50:6600")
            // udp("239.255.255.250:1900")
            // webView("example.com", "*.example.com")
            storage()
            // credentials()
            // extensions()
        }

        // links {
        //     https("example.com", "www.example.com")
        //     custom("example")
        // }
    }
}
