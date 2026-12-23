package com.github.damontecres.wholphin.ui

import android.app.Application
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.github.damontecres.wholphin.WholphinApplication
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.HomeRowConfig
import com.github.damontecres.wholphin.data.model.HomeRowViewOptions
import com.github.damontecres.wholphin.preferences.HomeScreenStyle
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.services.NavDrawerItemState
import com.github.damontecres.wholphin.test.TestActivity
import com.github.damontecres.wholphin.ui.components.DialogPopup
import com.github.damontecres.wholphin.ui.components.ExpandablePlayButtons
import com.github.damontecres.wholphin.ui.components.breakableAfterDots
import com.github.damontecres.wholphin.ui.components.chooseVersionParams
import com.github.damontecres.wholphin.ui.data.RowColumn
import com.github.damontecres.wholphin.ui.main.HomePageContent
import com.github.damontecres.wholphin.ui.main.settings.Library
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.nav.LocalTopNavBarState
import com.github.damontecres.wholphin.ui.nav.SimpleNavTabs
import com.github.damontecres.wholphin.ui.nav.TopNavBarState
import com.github.damontecres.wholphin.ui.setup.FirstRunLanguagePage
import com.github.damontecres.wholphin.ui.setup.FirstRunSubtitlesPage
import com.github.damontecres.wholphin.ui.setup.FirstRunViewModel
import com.github.damontecres.wholphin.ui.setup.SubtitleAnswer
import com.github.damontecres.wholphin.ui.theme.LiquidColors
import com.github.damontecres.wholphin.ui.theme.LiquidStyleScope
import com.github.damontecres.wholphin.ui.theme.LocalHomeScreenStyle
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.ui.util.StringStringProvider
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import io.mockk.verify
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import org.jellyfin.sdk.model.api.MediaSourceInfo
import org.jellyfin.sdk.model.api.MediaType
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDateTime
import java.util.Locale
import java.util.UUID
import kotlin.time.Duration.Companion.minutes

/** Draws the parts of the Simple mode the way a TV shows them */
@HiltAndroidTest
@Config(application = HiltTestApplication::class, sdk = [34], qualifiers = "w960dp-h540dp-land-television-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class SimpleModeUiTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val activityRule =
        object : TestWatcher() {
            override fun starting(description: Description?) {
                val context: Application = ApplicationProvider.getApplicationContext()
                shadowOf(context.packageManager).addOrUpdateActivity(
                    ActivityInfo().apply {
                        name = TestActivity::class.java.name
                        packageName = context.packageName
                    },
                )
            }
        }

    @get:Rule(order = 2)
    val rule = createAndroidComposeRule<TestActivity>()

    @Before
    fun setup() {
        val context: Application = ApplicationProvider.getApplicationContext()
        mockkObject(WholphinApplication.Companion)
        every { WholphinApplication.instance } returns mockk { every { resources } returns context.resources }
    }

    @After
    fun tearDown() {
        unmockkObject(WholphinApplication.Companion)
    }

    private fun show(content: @Composable () -> Unit) =
        rule.setContent {
            WholphinTheme {
                CompositionLocalProvider(
                    LocalHomeScreenStyle provides HomeScreenStyle.STYLE_SIMPLE,
                    LocalImageUrlService provides mockk<ImageUrlService>(relaxed = true),
                    LocalTopNavBarState provides TopNavBarState(),
                ) {
                    LiquidStyleScope {
                        Box(Modifier.fillMaxSize().background(LiquidColors.Canvas)) { content() }
                    }
                }
            }
        }

    /** Pictures of the screens, only with SHOTS set to a folder */
    private fun save(
        name: String,
        matcher: SemanticsMatcher = isRoot(),
    ) {
        val folder = System.getenv("SHOTS") ?: return
        File(folder, "$name.png").outputStream().use {
            rule
                .onNode(matcher)
                .captureToImage()
                .asAndroidBitmap()
                .compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun movie(
        title: String,
        released: LocalDateTime = LocalDateTime.now().minusYears(3),
    ) = BaseItem(
        BaseItemDto(
            id = UUID.randomUUID(),
            type = BaseItemKind.MOVIE,
            mediaType = MediaType.VIDEO,
            name = title,
            overview = "A long time ago something happened to somebody, and now they have to find out who did it. ".repeat(4),
            productionYear = released.year,
            premiereDate = released,
            runTimeTicks = 130.minutes.inWholeMilliseconds * 10_000,
        ),
        false,
    )

    @Test
    fun versionsShowTheWholeFileName() {
        val sources =
            List(6) { index ->
                val id = UUID.randomUUID().toString()
                mockk<MediaSourceInfo>(relaxed = true) {
                    every { this@mockk.id } returns id
                    every { path } returns
                        "/remux/$id/Doctor.Strange.in.the.Multiverse.of.Madness.2022.IMAX.2160p.DSNP.WEB-DL.DTS-X.DV.HDR.H.265-GROUP$index"
                    every { name } returns
                        "4K  \u26A1\n\u2329Web\u232A\nDoctor Strange\u2026 (2022)\nHEVC  HDR10\nDD+ \u00B7 TrueHD 7.1 \u00B7 5.1\n" +
                        "17 GB \u00B7 17.9 Mbps \u00B7 14h\n[TB] ComeTorz \u00B7 WGZ\nEN \u00B7 SUB"
                    every { mediaStreams } returns null
                    every { bitrate } returns 17_940_000
                    every { runTimeTicks } returns 127.minutes.inWholeMilliseconds * 10_000
                }
            }
        show {
            DialogPopup(
                params = chooseVersionParams(LocalResources.current, sources, null) {},
                onDismissRequest = {},
            )
        }
        rule.onNodeWithText("H.265-GROUP0".breakableAfterDots(), substring = true, useUnmergedTree = true).assertIsDisplayed()
        save("versions", isDialog())
    }

    @Test
    fun homeHasTheHeroWithWordsAndMarksWhatIsNew() {
        val rows =
            listOf(
                HomeRowLoadingState.Success(
                    title = StringStringProvider("Movies"),
                    items =
                        listOf(movie("First film")) + movie("New film", LocalDateTime.now().minusDays(3)) + List(8) { movie("Film $it") },
                    viewOptions = HomeRowViewOptions(),
                    rowType = null as HomeRowConfig?,
                ),
            )
        show {
            HomePageContent(
                homeRows = rows,
                position = RowColumn(0, 0),
                onFocusPosition = {},
                onClickItem = { _, _ -> },
                onLongClickItem = { _, _ -> },
                onClickPlay = { _, _ -> },
                showClock = false,
                onUpdateBackdrop = {},
                showLogo = false,
                showViewMore = false,
                modifier = Modifier.padding(start = 16.dp, top = 76.dp, end = 32.dp),
            )
        }
        rule.waitForIdle()
        save("home")
        rule.onNodeWithText("Play").assertIsDisplayed()
        rule.onNodeWithText("Details").assertIsDisplayed()
        rule.onNodeWithText("New").assertIsDisplayed()
    }

    @Test
    fun menuHasTheSameTabsOnEveryServer() {
        show {
            Row(Modifier.padding(32.dp)) {
                SimpleNavTabs(
                    destination = Destination.AllMovies,
                    state =
                        NavDrawerItemState(
                            allLibraries =
                                listOf(
                                    Library(UUID.randomUUID(), "Catalog 1", BaseItemKind.COLLECTION_FOLDER, CollectionType.MOVIES, false),
                                    Library(UUID.randomUUID(), "Live TV", BaseItemKind.USER_VIEW, CollectionType.LIVETV, false),
                                ),
                        ),
                    viewModel = mockk(relaxed = true),
                    onClearBackdrop = {},
                    homeFocusRequester = FocusRequester(),
                    selectedFocusRequester = FocusRequester(),
                )
            }
        }
        rule.waitForIdle()
        save("menu")
        for (label in listOf("Home", "Movies", "TV Shows", "Live TV", "Search", "My list")) {
            rule.onNodeWithText(label).assertIsDisplayed()
        }
        rule.onAllNodesWithText("Catalog 1").fetchSemanticsNodes().let { assert(it.isEmpty()) }
    }

    @Test
    fun firstStartAsksForTheLanguage() {
        val viewModel =
            mockk<FirstRunViewModel>(relaxed = true) {
                every { locales } returns listOf("de", "en", "fr", "ro").map(Locale::forLanguageTag)
            }
        show { FirstRunLanguagePage(viewModel = viewModel) }
        rule.waitForIdle()
        save("language")
        rule
            .onNodeWithText("Română")
            .assertIsDisplayed()
            .requestFocus()
            .performClickEnter()
        verify { viewModel.chooseLanguage(Locale.forLanguageTag("ro")) }
    }

    @Test
    fun firstStartAsksAboutSubtitles() {
        val viewModel = mockk<FirstRunViewModel>(relaxed = true)
        show { FirstRunSubtitlesPage(viewModel = viewModel) }
        rule.waitForIdle()
        save("subtitles")
        rule
            .onNodeWithText("No subtitles")
            .assertIsDisplayed()
            .requestFocus()
            .performClickEnter()
        verify { viewModel.answerSubtitles(SubtitleAnswer.NEVER, any()) }
    }

    @Test
    fun detailsButtonsAlwaysHaveTheirLabels() {
        show {
            ExpandablePlayButtons(
                title = "Movie",
                resumePosition = 10.minutes,
                watched = false,
                favorite = false,
                canDelete = true,
                trailers = emptyList(),
                playOnClick = {},
                watchOnClick = {},
                favoriteOnClick = {},
                moreOnClick = {},
                trailerOnClick = {},
                onConfirmDelete = {},
                chooseVersionParams = null,
                buttonOnFocusChanged = {},
                modifier = Modifier.padding(32.dp),
            )
        }
        rule.waitForIdle()
        save("buttons")
        for (label in listOf("Resume", "Restart", "Add to My list", "More")) rule.onNodeWithText(label).assertIsDisplayed()
        rule.onAllNodesWithText("Delete").fetchSemanticsNodes().let { assert(it.isEmpty()) }
    }
}
