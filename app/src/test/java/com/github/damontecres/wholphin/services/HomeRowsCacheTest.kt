package com.github.damontecres.wholphin.services

import android.content.Context
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.test.movie
import com.github.damontecres.wholphin.ui.util.EmptyStringProvider
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [30])
class HomeRowsCacheTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val serverId = UUID.randomUUID()
    private val userId = UUID.randomUUID()

    private fun cache(): HomeRowsCache {
        val context = mockk<Context>()
        every { context.cacheDir } returns folder.root
        return HomeRowsCache(context, TestScope())
    }

    private fun row(count: Int) = HomeRowLoadingState.Success(EmptyStringProvider, List(count) { BaseItem(movie(name = "Movie $it")) })

    @Test
    fun `Keeps the first items of the first rows`() =
        runTest {
            cache().save(serverId, userId, List(6) { row(20) })

            val rows = cache().load(serverId, userId)!!

            assertEquals(6, rows.size)
            val first = rows.first() as HomeRowLoadingState.Success
            assertEquals(HomeRowsCache.ITEMS_PER_ROW, first.items.size)
            assertEquals("Movie 0", first.items.first()?.name)
            assertTrue(rows.last() is HomeRowLoadingState.Pending)
        }

    @Test
    fun `Is kept per server and user`() =
        runTest {
            cache().save(serverId, userId, listOf(row(1)))

            assertNull(cache().load(serverId, UUID.randomUUID()))
            assertNull(cache().load(UUID.randomUUID(), userId))
        }

    @Test
    fun `A damaged file is ignored`() =
        runTest {
            cache().save(serverId, userId, listOf(row(1)))
            folder.root
                .walk()
                .filter { it.isFile }
                .forEach { it.writeText("{") }

            assertNull(cache().load(serverId, userId))
        }
}
