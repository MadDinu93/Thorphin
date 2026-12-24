package com.github.damontecres.wholphin.services

import android.graphics.Bitmap
import androidx.datastore.core.DataStore
import androidx.test.core.app.ApplicationProvider
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.BackdropStyle
import com.github.damontecres.wholphin.preferences.updateInterfacePreferences
import com.github.damontecres.wholphin.test.movie
import com.github.damontecres.wholphin.ui.data.RowColumn
import com.github.damontecres.wholphin.ui.main.neighborsOf
import com.github.damontecres.wholphin.ui.util.EmptyStringProvider
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.CopyOnWriteArrayList

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [30])
class BackdropServiceTest {
    private val requested = CopyOnWriteArrayList<String>()

    /** The small image the colors are taken from is held back until this completes */
    private val colorsMayLoad = CompletableDeferred<Unit>()

    private fun service(style: BackdropStyle = BackdropStyle.BACKDROP_DYNAMIC_COLOR): BackdropService {
        val interceptor =
            Interceptor { chain ->
                val url = chain.request.data.toString()
                if (chain.size.width == coil3.size.Dimension(256)) colorsMayLoad.await() else requested.add(url)
                SuccessResult(
                    image = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).asImage(),
                    request = chain.request,
                    dataSource = DataSource.NETWORK,
                )
            }
        SingletonImageLoader.setUnsafe(
            ImageLoader
                .Builder(ApplicationProvider.getApplicationContext())
                .components { add(interceptor) }
                .coroutineContext(Dispatchers.Default)
                .build(),
        )
        val preferences = mockk<DataStore<AppPreferences>>()
        every { preferences.data } returns
            flowOf(
                AppPreferences.getDefaultInstance().updateInterfacePreferences { backdropStyle = style },
            )
        val urls = mockk<ImageUrlService>()
        every { urls.getItemImageUrl(any<BaseItem>(), any(), any(), any(), any()) } answers
            { "http://server/${firstArg<BaseItem>().name}" }
        return BackdropService(ApplicationProvider.getApplicationContext(), urls, preferences)
    }

    @After
    fun tearDown() = SingletonImageLoader.reset()

    @Test
    fun `The image does not wait for the colors`() =
        runBlocking {
            val service = service()
            val job = launch { service.submit("a", "http://server/a") }

            val shown = withTimeout(5_000) { service.backdropFlow.first { it.imageUrl != null } }

            assertEquals("http://server/a", shown.imageUrl)
            assertFalse(shown.hasColors)
            colorsMayLoad.complete(Unit)
            job.join()
            assertEquals("http://server/a", service.backdropFlow.value.imageUrl)
        }

    @Test
    fun `An item scrolled past is not loaded`() =
        runBlocking {
            colorsMayLoad.complete(Unit)
            val service = service()
            val first = launch { service.submit("a", "http://server/a") }
            delay(30)
            val second = launch { service.submit("b", "http://server/b") }
            first.join()
            second.join()

            assertEquals(listOf("http://server/b"), requested)
            assertEquals("http://server/b", service.backdropFlow.value.imageUrl)
        }

    @Test
    fun `An item without a backdrop clears the image`() =
        runBlocking {
            colorsMayLoad.complete(Unit)
            val service = service()
            service.submit("a", "http://server/a")
            service.submit("b", null)

            assertNull(service.backdropFlow.value.imageUrl)
        }

    @Test
    fun `Loads ahead without changing what is shown, and not without backdrops`() =
        runBlocking {
            val items = listOf(BaseItem(movie(name = "x")), BaseItem(movie(name = "y")))

            val service = service()
            service.prefetch(items)
            assertEquals(listOf("http://server/x", "http://server/y"), requested)
            assertEquals(BackdropResult.NONE, service.backdropFlow.value)

            requested.clear()
            service(BackdropStyle.BACKDROP_NONE).prefetch(items)
            assertTrue(requested.isEmpty())
        }

    @Test
    fun `The neighbors are along the row and the start of the next row with items`() {
        fun row(vararg names: String) = HomeRowLoadingState.Success(EmptyStringProvider, names.map { BaseItem(movie(name = it)) })
        val rows = listOf(row("a", "b", "c", "d"), row(), row("e", "f"))

        assertEquals(listOf("c", "e", "d", "a"), neighborsOf(rows, RowColumn(0, 1)).map { it.name })
        assertEquals(listOf("e"), neighborsOf(rows, RowColumn(2, 1)).map { it.name })
        assertTrue(neighborsOf(rows, RowColumn(-1, -1)).isEmpty())
    }
}
