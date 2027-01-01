plugins {
    id("dev.brahmkshatriya.echo.wasm") version "1.1.1"
}

echoExtensionRepo {
    packageId = "dev.brahmkshatriya.echo.extension.jiosaavn"
    version = "0.1.0"
    versionCode = 10
    minEchoVersion = "0.1.0"
    author("Hemanth")
    repoUrl = "https://github.com/HemanthJabalpuri/echo-jiosaavn"
    license = "GPL-3.0"

    extension("jiosaavn") {
        name = "JioSaavn"
        description = "Saavn Music Extension for Echo."
        icon = "icon.png"
        tags("music")

        permissions {
            http("www.jiosaavn.com", "aac.saavncdn.com")
            webView("www.jiosaavn.com", "https://www.jiosaavn.com/login")
        }
    }
}
