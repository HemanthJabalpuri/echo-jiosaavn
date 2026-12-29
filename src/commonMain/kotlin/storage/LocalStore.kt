package saavn.storage

import dev.brahmkshatriya.echo.dsl.EchoStorage
import kotlinx.serialization.KSerializer
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

abstract class LocalStore<T>(
    protected val storage: EchoStorage,
    protected val area: EchoStorage.StorageArea,
    protected val path: String,
    private val serializer: KSerializer<T>,
) {
    protected val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = false
    }

    protected var current: T = defaultValue()
        private set

    protected abstract fun defaultValue(): T

    fun snapshot(): T = current

    suspend fun load() {
        current = readRaw()
            ?.let { runCatching { json.decodeFromString(serializer, it) }.getOrNull() }
            ?: defaultValue()
    }

    protected suspend fun persist() {
        writeRaw(json.encodeToString(serializer, current))
    }

    protected suspend fun update(transform: (T) -> T): T {
        current = transform(current)
        persist()
        return current
    }

    protected suspend fun readRaw(): String? = storage.readText(area, path)

    protected suspend fun writeRaw(text: String) {
        storage.writeText(area, path, text)
    }

    suspend fun clear() {
        storage.delete(area, path)
        current = defaultValue()
    }

    suspend fun exists(): Boolean = storage.readBytes(area, path) != null
}
