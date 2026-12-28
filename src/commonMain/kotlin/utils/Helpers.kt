package dev.brahmkshatriya.echo.extension.utils

import dev.brahmkshatriya.echo.models.PartialDate
import dev.brahmkshatriya.echo.models.MediaItem

fun String?.extractToken(): String {
    if (this.isNullOrBlank()) return ""
    return substringAfterLast("/").takeIf { it.isNotBlank() } ?: ""
}

fun MediaItem.getToken(): String = extras[Extras.PERMA_URL].extractToken()

fun convertImageUrl(url: String?): String =
    url
        ?.replace("50x50", "500x500")
        ?.replace("150x150", "500x500")
        ?: ""

fun parseDurationMs(duration: String): Long? =
    duration.toLongOrNull()?.times(1000)

fun parseDateToPartial(dateStr: String?): PartialDate? {
    if (dateStr.isNullOrBlank()) return null
    return try {
        val parts = dateStr.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val month = parts.getOrNull(1)?.toIntOrNull()
        val day = parts.getOrNull(2)?.toIntOrNull()
        PartialDate(year = year, month = month, day = day)
    } catch (e: Exception) {
        null
    }
}
