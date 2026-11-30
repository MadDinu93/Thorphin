package com.github.damontecres.wholphin.util

import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * A small in memory LRU cache which is safe to use from many threads at once.
 *
 * Used instead of Kache's InMemoryKache (2.1.1), which reads and changes its internal maps without a common lock. With
 * more keys than fit and callers on several threads, those maps get corrupted and a lookup can then loop forever,
 * taking a thread with it each time until the app has none left to talk to the server
 * (https://github.com/MayakaApps/Kache/issues/401).
 */
class MemoryCache<K : Any, V : Any>(
    private val maxSize: Int,
    private val expireAfterWrite: Duration = Duration.INFINITE,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) {
    private class Entry<V>(
        val value: V,
        val written: TimeMark,
    )

    // In access order, so the eldest is the one used longest ago. Every use must hold its lock, reads included
    private val entries =
        object : LinkedHashMap<K, Entry<V>>(16, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, Entry<V>>?): Boolean = size > maxSize
        }

    val size: Int get() = synchronized(entries) { entries.size }

    fun get(key: K): V? =
        synchronized(entries) {
            val entry = entries[key]
            if (entry != null && entry.written.elapsedNow() >= expireAfterWrite) {
                entries.remove(key)
                null
            } else {
                entry?.value
            }
        }

    fun put(
        key: K,
        value: V,
    ) {
        synchronized(entries) { entries[key] = Entry(value, timeSource.markNow()) }
    }

    /**
     * The cached value, otherwise the one [create] returns, which is cached unless it is null. [create] runs without the
     * lock, so a value put in the meantime is newer and wins.
     */
    suspend fun getOrPut(
        key: K,
        create: suspend (K) -> V?,
    ): V? {
        get(key)?.let { return it }
        val created = create(key) ?: return get(key)
        return synchronized(entries) { get(key) ?: created.also { put(key, it) } }
    }
}
