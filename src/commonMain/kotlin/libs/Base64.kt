package dev.brahmkshatriya.echo.extension.libs

private const val B64_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

internal fun decodeBase64(input: String): ByteArray {
    val str = input.trimEnd('=')
    val out = ByteArray((str.length * 3) / 4)
    var outIdx = 0
    var i = 0
    while (i < str.length) {
        val c1 = B64_CHARS.indexOf(str[i])
        val c2 = if (i + 1 < str.length) B64_CHARS.indexOf(str[i + 1]) else -1
        val c3 = if (i + 2 < str.length) B64_CHARS.indexOf(str[i + 2]) else -1
        val c4 = if (i + 3 < str.length) B64_CHARS.indexOf(str[i + 3]) else -1

        val byte1 = (c1 shl 2) or (c2 shr 4)
        out[outIdx++] = byte1.toByte()

        if (c3 != -1 && i + 2 < str.length) {
            val byte2 = ((c2 and 15) shl 4) or (c3 shr 2)
            out[outIdx++] = byte2.toByte()
        }
        if (c4 != -1 && i + 3 < str.length) {
            val byte3 = ((c3 and 3) shl 6) or c4
            out[outIdx++] = byte3.toByte()
        }
        i += 4
    }
    return if (outIdx == out.size) out else out.copyOf(outIdx)
}
