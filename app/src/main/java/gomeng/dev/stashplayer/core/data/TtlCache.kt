package gomeng.dev.stashplayer.core.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Small in-memory cache with a time limit per entry. Two callers asking for the same key at the same time share
 * one request (the second waits for the first). Failures are not cached.
 */
class TtlCache<K : Any, V>(
    private val ttlMs: Long,
    private val maxEntries: Int = 200,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private data class Entry<V>(val value: V, val storedAt: Long)

    private val mutex = Mutex()
    private val entries = LinkedHashMap<K, Entry<V>>(16, 0.75f, true)
    private val inFlight = mutableMapOf<K, CompletableDeferred<V>>()

    suspend fun get(key: K, load: suspend () -> V): V {
        val waitFor: CompletableDeferred<V>
        val owner: Boolean
        mutex.withLock {
            entries[key]?.let { if (now() - it.storedAt < ttlMs) return it.value else entries.remove(key) }
            val running = inFlight[key]
            if (running != null) {
                waitFor = running
                owner = false
            } else {
                waitFor = CompletableDeferred<V>().also { inFlight[key] = it }
                owner = true
            }
        }
        if (!owner) return waitFor.await()
        return try {
            val value = load()
            mutex.withLock {
                entries[key] = Entry(value, now())
                while (entries.size > maxEntries) entries.remove(entries.keys.first())
                inFlight.remove(key)
            }
            waitFor.complete(value)
            value
        } catch (t: Throwable) {
            mutex.withLock { inFlight.remove(key) }
            waitFor.completeExceptionally(t)
            throw t
        }
    }

    suspend fun invalidate(key: K) {
        mutex.withLock { entries.remove(key) }
    }

    suspend fun clear() {
        mutex.withLock { entries.clear() }
    }
}
