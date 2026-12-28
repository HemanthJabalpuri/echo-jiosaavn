package dev.brahmkshatriya.echo.extension.utils

import dev.brahmkshatriya.echo.extension.libs.decodeBase64
import dev.brahmkshatriya.echo.extension.libs.desDecrypt

// Keys pre-computed from "38346591" — JioSaavn's fixed DES key.
private val KEYS = intArrayOf(
    36443656, 338827529, 170141697, 338826299, 170272797, 875566612, 170276616, 941097494,
    153487137, 941103620, 154281006, 940128288, 221380890, 688468270, 621941049, 688727305,
    622007300, 151861785, 890309646, 184882698, 874054925, 50799890, 874062625, 117842443,
    805908001, 119942188, 839720978, 102894652, 302780946, 103954180, 302782501, 338829583,
)

internal fun decryptMediaUrl(encryptedBase64: String): String {
    val decoded = decodeBase64(encryptedBase64)
    val decrypted = desDecrypt(decoded, KEYS)
    val padLen = decrypted.last().toInt() and 0xFF
    return decrypted.copyOf(decrypted.size - padLen).decodeToString()
}
