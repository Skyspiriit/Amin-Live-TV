package com.enigma.aminlivetv

import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.GridView
import android.widget.ListView
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Presentation regression checks. Synthetic bookmarks belong only to the disposable emulator QA app. */
@RunWith(AndroidJUnit4::class)
class CinematicNavigationTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private val appearance get() = context.getSharedPreferences("appearance", 0)
    private val catalogue get() = CatalogueStore(context).load()
    private val capturePrefix get() = InstrumentationRegistry.getArguments().getString("capturePrefix", "tv").also {
        require(it.matches(Regex("[a-zA-Z0-9-]+")))
    }

    @Before fun isolate() {
        assertTrue("Never run against production", context.packageName.endsWith(".qa") && BuildConfig.DEBUG)
        assumeTrue("Disposable emulator only", Build.HARDWARE in setOf("ranchu", "goldfish"))
        instrumentation.setInTouchMode(false)
        appearance.edit().putString("theme", "cinema").putBoolean("intro-animation", false)
            .putBoolean("intro-sound", false).commit()
        val first = catalogue.iranianSeries.first()
        SeriesProgress(context).save(first, first.episodes.first(), 137.25, false)
    }

    @Test fun legacyThemeMigrationPreservesOtherPreferencesAndExactBookmark() {
        val first = catalogue.iranianSeries.first()
        val bookmark = SeriesProgress(context).position(first, first.episodes.first())
        appearance.edit().putString("keep-for-test", "unchanged").commit()
        for ((old, replacement) in mapOf("golden" to "cinema", "saffron" to "cinema", "emerald" to "turquoise",
                "lapis" to "turquoise", "turquoise" to "turquoise", "violet" to "pomegranate", "ruby" to "pomegranate")) {
            appearance.edit().putString("theme", old).commit()
            AppTheme.load(context)
            assertEquals(replacement, AppTheme.current.key)
            assertEquals(replacement, appearance.getString("theme", null))
            assertFalse(AppTheme.introAnimation(context))
            assertFalse(AppTheme.introSound(context))
            assertEquals("unchanged", appearance.getString("keep-for-test", null))
            assertEquals(bookmark, SeriesProgress(context).position(first, first.episodes.first()))
        }
    }

    @Test fun homeHasIllustratedCollectionsAndRtlRemoteRestoresTheGridPosition() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            idle()
            scenario.onActivity { activity ->
                val cards = all(activity.window.decorView).filter { it.tag is Category || it.tag == "iranian-series" }
                    .filter { it.isClickable }
                assertTrue(cards.size >= 8)
                assertTrue("Different collection layouts", cards.map { it.height }.distinct().size >= 2)
                val live = cards.filter { it.tag in setOf(Category.DOMESTIC, Category.NEWS, Category.SPORTS, Category.FILM) }
                assertEquals(1, live.map { it.height }.distinct().size)
                assertTrue(live.maxOf { it.width } - live.minOf { it.width } <= 1)
                assertTrue(cards.all { all(it).any { child -> child.background is CinemaCardArt } })
                val homeCard = find(activity.window.decorView, Category.DOMESTIC)!!
                homeCard.requestFocus()
                assertEquals("Illustrated card focus is immediate", 1.035f, homeCard.scaleX, .001f)
                assertEquals(View.LAYER_TYPE_NONE, homeCard.layerType)
                assertNotNull(find(activity.window.decorView, "resume-series"))
                assertTrue(find(activity.window.decorView, Category.DOMESTIC)!!.requestFocus())
            }
            shot("home-cinema")
            key(KeyEvent.KEYCODE_DPAD_LEFT)
            scenario.onActivity { assertEquals(Category.NEWS, it.currentFocus?.tag) }
            key(KeyEvent.KEYCODE_DPAD_CENTER)
            idle()
            var expectedId: String? = null
            scenario.onActivity { activity ->
                val grid = all(activity.window.decorView).filterIsInstance<GridView>().single()
                assertTrue(grid.numColumns >= 5)
            }
            key(KeyEvent.KEYCODE_DPAD_LEFT)
            scenario.onActivity { activity ->
                expectedId = (all(activity.window.decorView).filterIsInstance<GridView>().single().selectedItem as Channel).id
            }
            shot("news-grid")
            key(KeyEvent.KEYCODE_BACK)
            scenario.onActivity { assertEquals(Category.NEWS, it.currentFocus?.tag) }
            key(KeyEvent.KEYCODE_DPAD_CENTER)
            idle()
            scenario.onActivity { activity ->
                val grid = all(activity.window.decorView).filterIsInstance<GridView>().single()
                assertEquals(expectedId, (grid.selectedItem as Channel).id)
            }
        }
    }

    @Test fun threeThemesSettingsAndIntroSwitchesRemainRemoteOperable() {
        for (theme in AppTheme.palettes) {
            appearance.edit().putString("theme", theme.key).putBoolean("intro-animation", false)
                .putBoolean("intro-sound", false).commit()
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                idle()
                shot("home-${theme.key}")
                scenario.onActivity { activity -> find(activity.window.decorView, "theme")!!.performClick() }
                idle()
                val accessible = accessibilityText(instrumentation.uiAutomation.rootInActiveWindow)
                AppTheme.palettes.forEach { assertTrue("Theme ${it.name} is visible", accessible.contains(it.name)) }
                assertFalse(accessible.contains("قصر لاجورد"))
                shot("settings-${theme.key}")
                key(KeyEvent.KEYCODE_DPAD_DOWN)
                key(KeyEvent.KEYCODE_DPAD_CENTER)
                assertTrue("Animation switch saves", AppTheme.introAnimation(context))
                key(KeyEvent.KEYCODE_DPAD_DOWN)
                key(KeyEvent.KEYCODE_DPAD_CENTER)
                assertTrue("Sound switch saves", AppTheme.introSound(context))
                key(KeyEvent.KEYCODE_BACK)
                scenario.onActivity { assertEquals("theme", it.currentFocus?.tag) }
                assertEquals(theme.key, appearance.getString("theme", null))
            }
        }
    }

    @Test fun seriesPostersKeepChronologicalEpisodesAndBackRestoresTheTitle() {
        val bookmarkTitle = catalogue.iranianSeries.first()
        val before = SeriesProgress(context).position(bookmarkTitle, bookmarkTitle.episodes.first())
        ActivityScenario.launch(IranianSeriesActivity::class.java).use { scenario ->
            idle()
            var selected: IranianSeries? = null
            scenario.onActivity { activity ->
                val grid = find(activity.window.decorView, "series-poster-grid") as GridView
                assertTrue(grid.numColumns >= 5)
                grid.setSelection(3)
            }
            idle()
            scenario.onActivity { activity -> selected = (find(activity.window.decorView, "series-poster-grid") as GridView).selectedItem as IranianSeries }
            shot("series-library")
            key(KeyEvent.KEYCODE_DPAD_CENTER)
            idle()
            scenario.onActivity { activity ->
                assertNotNull(find(activity.window.decorView, "series-detail"))
                assertNotNull(find(activity.window.decorView, "series-featured-episode"))
                assertTrue(all(activity.window.decorView).none { it is ListView })
            }
            shot("series-detail")
            key(KeyEvent.KEYCODE_DPAD_DOWN)
            scenario.onActivity { assertEquals("series-all-episodes", it.currentFocus?.tag) }
            key(KeyEvent.KEYCODE_DPAD_CENTER)
            scenario.onActivity { activity ->
                val grid = find(activity.window.decorView, "episode-grid") as GridView
                assertTrue(grid.numColumns >= 4)
                assertEquals(selected!!.episodes, (0 until grid.count).map { grid.adapter.getItem(it) })
            }
            shot("episode-grid")
            key(KeyEvent.KEYCODE_BACK)
            scenario.onActivity { assertEquals("series-all-episodes", it.currentFocus?.tag) }
            key(KeyEvent.KEYCODE_BACK)
            idle()
            scenario.onActivity { activity ->
                val grid = find(activity.window.decorView, "series-poster-grid") as GridView
                assertEquals(selected!!.id, (grid.selectedItem as IranianSeries).id)
            }
            assertEquals(before, SeriesProgress(context).position(bookmarkTitle, bookmarkTitle.episodes.first()))
        }
    }

    @Test fun categoryGridsAndDocumentaryTabsKeepTheirExistingRoutes() {
        val routes = listOf(
            R.string.domestic to "domestic", R.string.sports to "sports", R.string.film to "film",
            R.string.movies to "movies", R.string.home_documentaries to "documentaries",
            R.string.science to "science", R.string.home_other_topics to "other-topics", R.string.series to "international-series")
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            idle()
            for ((label, name) in routes) {
                var present = false
                scenario.onActivity { activity ->
                    val tile = all(activity.window.decorView).firstOrNull {
                        it.isClickable && it.contentDescription?.toString() == context.getString(label)
                    }
                    present = tile != null
                    tile?.requestFocus()
                }
                if (!present) {
                    // Preserve the real health rules: a source-less category must remain hidden.
                    println("Cinematic route hidden by existing availability rules: $name")
                    continue
                }
                key(KeyEvent.KEYCODE_DPAD_CENTER)
                scenario.onActivity { activity ->
                    assertNotNull(find(activity.window.decorView, "cinematic-grid"))
                    assertTrue(all(activity.window.decorView).filterIsInstance<GridView>().single().count > 0)
                }
                shot("grid-$name")
                if (label == R.string.home_documentaries) {
                    key(KeyEvent.KEYCODE_DPAD_UP)
                    scenario.onActivity { assertTrue(it.currentFocus?.tag in setOf(Category.DOCUMENTARY, Category.WILDLIFE, Category.NATURE)) }
                    // The app intentionally remembers the last hub tab. Start this left-navigation
                    // assertion on the first tab, even on a repeated run after Nature was saved.
                    scenario.onActivity { activity -> find(activity.window.decorView, Category.DOCUMENTARY)!!.requestFocus() }
                    key(KeyEvent.KEYCODE_DPAD_LEFT)
                    scenario.onActivity { assertTrue(it.currentFocus?.tag in setOf(Category.WILDLIFE, Category.NATURE)) }
                    key(KeyEvent.KEYCODE_DPAD_CENTER)
                    scenario.onActivity { assertNotNull(find(it.window.decorView, "cinematic-grid")) }
                    shot("grid-documentary-tab")
                }
                key(KeyEvent.KEYCODE_BACK)
                // Health callbacks can rebuild home asynchronously; await the actual focus rather
                // than assuming one fixed sleep fits a loaded software emulator.
                var restored = false
                val deadline = SystemClock.uptimeMillis() + 3000
                while (!restored && SystemClock.uptimeMillis() < deadline) {
                    scenario.onActivity { restored = it.currentFocus?.contentDescription?.toString() == context.getString(label) }
                    if (!restored) SystemClock.sleep(100)
                }
                scenario.onActivity {
                    assertEquals("Home=${find(it.window.decorView, "cinematic-home") != null}, focus=${it.currentFocus?.javaClass?.simpleName}",
                        context.getString(label), it.currentFocus?.contentDescription?.toString())
                }
            }
        }
    }

    @Test fun startupIntroCanBeSkippedAndDisabled() {
        appearance.edit().putBoolean("intro-animation", true).putBoolean("intro-sound", false).commit()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            key(KeyEvent.KEYCODE_DPAD_CENTER)
            SystemClock.sleep(500)
            scenario.onActivity { activity ->
                assertTrue(all(activity.window.decorView).none { it is IntroView })
                assertNotNull(activity.currentFocus)
                assertNotNull(find(activity.window.decorView, "cinematic-home"))
            }
        }
        appearance.edit().putBoolean("intro-animation", false).commit()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            idle()
            scenario.onActivity { assertTrue(all(it.window.decorView).none { view -> view is IntroView }) }
        }
    }

    private fun idle() { instrumentation.waitForIdleSync(); SystemClock.sleep(500) }
    private fun key(code: Int) { instrumentation.sendKeyDownUpSync(code); idle() }
    private fun all(view: View): List<View> = listOf(view) + if (view is ViewGroup)
        (0 until view.childCount).flatMap { all(view.getChildAt(it)) } else emptyList()
    private fun find(root: View, tag: Any): View? = all(root).firstOrNull { it.tag == tag }
    private fun accessibilityText(node: AccessibilityNodeInfo?): String = if (node == null) "" else
        listOfNotNull(node.text?.toString(), node.contentDescription?.toString()).joinToString(" ") +
            (0 until node.childCount).joinToString(" ") { accessibilityText(node.getChild(it)) }
    private fun shot(name: String) {
        val bitmap = instrumentation.uiAutomation.takeScreenshot() ?: error("Screenshot unavailable")
        val directory = File(context.filesDir, "cinematic-checks").apply { check(isDirectory || mkdirs()) }
        val file = File(directory, "$capturePrefix-$name.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
