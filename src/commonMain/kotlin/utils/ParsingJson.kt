package saavn.utils

import kotlinx.serialization.json.Json

/** Shared lenient JSON parser for JioSaavn response bodies and extras. */
val ParsingJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
}
