package dev.brahmkshatriya.echo.extension.utils

/**
 * JioSaavn's decrypted media URL always points at the 96kbps file (`…_96.mp4`).
 * Other qualities are obtained by swapping the suffix.
 */
fun qualityUrl(url96: String, quality: Int): String = when (quality) {
    320 -> url96.replace("_96.mp4", "_320.mp4")
    160 -> url96.replace("_96.mp4", "_160.mp4")
    96  -> url96
    48  -> url96.replace("_96.mp4", "_48.mp4")
    else -> url96
}
