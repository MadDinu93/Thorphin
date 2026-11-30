package com.github.damontecres.wholphin.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class MemoryCacheTest {
    @Test
    fun evictsTheOneUsedLongestAgo() {
        val cache = MemoryCache<String, Int>(maxSize = 2)
        cache.put("a", 1)
        cache.put("b", 2)
        cache.get("a")
        cache.put("c", 3)

        assertEquals(2, cache.size)
        assertEquals(1, cache.get("a"))
        assertNull(cache.get("b"))
        assertEquals(3, cache.get("c"))
    }

    @Test
    fun forgetsAValueOnceItExpires() {
        val time = TestTimeSource()
        val cache = MemoryCache<String, Int>(maxSize = 2, expireAfterWrite = 1.hours, timeSource = time)
        cache.put("a", 1)

        time += 59.minutes
        assertEquals(1, cache.get("a"))
        time += 1.minutes
        assertNull(cache.get("a"))
        assertEquals(0, cache.size)
    }

    @Test
    fun getOrPut_createsOnceAndDoesNotCacheNull() =
        runTest {
            val cache = MemoryCache<String, Int>(maxSize = 2)
            var created = 0

            assertNull(cache.getOrPut("a") { null })
            assertEquals(1, cache.getOrPut("a") { ++created })
            assertEquals(1, cache.getOrPut("a") { ++created })
            assertEquals(1, created)
        }

    @Test
    fun getOrPut_keepsAValuePutWhileCreating() =
        runTest {
            val cache = MemoryCache<String, String>(maxSize = 2)

            val result =
                cache.getOrPut("a") {
                    cache.put("a", "newer")
                    "from disk"
                }

            assertEquals("newer", result)
            assertEquals("newer", cache.get("a"))
        }

    // What froze the app with Kache: more keys than fit, from many threads at once
    @Test
    fun manyThreadsAndMoreKeysThanFit() =
        runBlocking {
            val cache = MemoryCache<String, Int>(maxSize = 8)
            withTimeout(60.seconds) {
                (0 until 64)
                    .map { worker ->
                        async(Dispatchers.IO) {
                            repeat(5_000) { round ->
                                val key = "library${(worker + round) % 40}"
                                cache.getOrPut(key) { if (round % 3 == 0) null else round }
                                if (round % 2 == 0) cache.put(key, round)
                            }
                        }
                    }.awaitAll()
            }
            assertTrue(cache.size <= 8)
        }
}
