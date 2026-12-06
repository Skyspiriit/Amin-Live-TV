package com.enigma.aminlivetv

import android.os.Build
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.GridView
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Matched before/after evidence: identical catalogue, title, bookmark, palette and emulator. */
@RunWith(AndroidJUnit4::class)
class P3aVisualTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    @Before fun isolate() {
        check(BuildConfig.DEBUG && context.packageName.endsWith(".qa"))
        check(Build.HARDWARE in setOf("ranchu", "goldfish"))
        instrumentation.setInTouchMode(false)
        context.getSharedPreferences("appearance", 0).edit().putString("theme", "cinema")
            .putBoolean("intro-animation", false).putBoolean("intro-sound", false).commit()
    }
    @Test fun matchedSeriesScreens() {
        val title = CatalogueStore(context).load().iranianSeries.first { it.id == "hezartou" }
        val progress = SeriesProgress(context)
        title.episodes.forEach { progress.clear(title, it) }
        progress.save(title, title.episodes[0], 1200.0, true)
        progress.save(title, title.episodes[1], 315.5, false)
        ActivityScenario.launch(IranianSeriesActivity::class.java).use { scenario ->
            idle()
            scenario.onActivity { activity ->
                val grid = activity.window.decorView.findViewWithTag<GridView>("series-poster-grid")
                val index = (0 until grid.count).first { (grid.adapter.getItem(it) as IranianSeries).id == title.id }
                grid.setSelection(index)
            }
            idle(); key(KeyEvent.KEYCODE_DPAD_CENTER); idle()
            scenario.onActivity { assertNotNull(it.window.decorView.findViewWithTag<View>("series-detail")) }
            scenario.onActivity { checkText(it.window.decorView); assertEquals(View.LAYOUT_DIRECTION_RTL, it.window.decorView.findViewWithTag<View>("series-detail").layoutDirection) }
            shot("detail")
            key(KeyEvent.KEYCODE_DPAD_DOWN)
            scenario.onActivity { assertEquals("series-all-episodes", it.currentFocus?.tag) }
            key(KeyEvent.KEYCODE_DPAD_CENTER); idle()
            scenario.onActivity {
                val grid = it.window.decorView.findViewWithTag<GridView>("episode-grid")
                assertEquals(title.episodes, (0 until grid.count).map { index -> grid.adapter.getItem(index) })
                assertEquals(title.episodes[1].id, (grid.selectedItem as Episode).id)
                assertEquals(6, grid.numColumns)
                checkText(grid)
            }
            shot("grid")
            key(KeyEvent.KEYCODE_BACK)
            scenario.onActivity { assertEquals("series-all-episodes", it.currentFocus?.tag) }
        }
        assertEquals(315.5, progress.position(title, title.episodes[1])!!.seconds, 0.001)
    }
    @Test fun palettesReducedMotionAndLargerTextKeepFocusAndChapterStatesReadable() {
        val shell = instrumentation.uiAutomation
        fun command(text: String) { shell.executeShellCommand(text).use { android.os.ParcelFileDescriptor.AutoCloseInputStream(it).readBytes() } }
        try {
            command("settings put global animator_duration_scale 0")
            command("settings put system font_scale 1.15")
            for (palette in AppTheme.palettes) {
                context.getSharedPreferences("appearance", 0).edit().putString("theme", palette.key).commit()
                ActivityScenario.launch(IranianSeriesActivity::class.java).use { s ->
                    idle(); key(KeyEvent.KEYCODE_DPAD_CENTER)
                    s.onActivity {
                        checkText(it.window.decorView)
                        val card = it.window.decorView.findViewWithTag<View>("series-featured-episode")
                        assertTrue(card.isActivated); assertEquals(1.035f, card.scaleX, .001f)
                    }
                    shot("detail-${palette.key}-large-text")
                    key(KeyEvent.KEYCODE_DPAD_DOWN); key(KeyEvent.KEYCODE_DPAD_CENTER)
                    s.onActivity { checkText(it.window.decorView) }
                    key(KeyEvent.KEYCODE_DPAD_LEFT); key(KeyEvent.KEYCODE_DPAD_DOWN)
                    s.onActivity {
                        val grid = it.window.decorView.findViewWithTag<GridView>("episode-grid")
                        assertTrue(grid.hasFocus()); assertTrue(grid.selectedView.isActivated)
                    }
                    shot("grid-${palette.key}-large-text")
                }
            }
        } finally {
            command("settings put system font_scale 1.0")
            command("settings put global animator_duration_scale 1")
            context.getSharedPreferences("appearance", 0).edit().putString("theme", "cinema").commit()
        }
    }
    private fun checkText(view: View) {
        if (view is TextView && view.isShown && view.lineCount > 0) {
            assertTrue("Clipped text: ${view.text}; line=${view.layout.getLineBottom(view.lineCount - 1)} height=${view.height} padding=${view.compoundPaddingTop + view.compoundPaddingBottom}", view.layout.getLineBottom(view.lineCount - 1) <=
                view.height - view.compoundPaddingTop - view.compoundPaddingBottom)
        }
        if (view is ViewGroup) repeat(view.childCount) { checkText(view.getChildAt(it)) }
    }
    private fun key(code: Int) { instrumentation.sendKeyDownUpSync(code); idle() }
    private fun idle() { instrumentation.waitForIdleSync(); SystemClock.sleep(500) }
    private fun shot(name: String) {
        val prefix = InstrumentationRegistry.getArguments().getString("capturePrefix", "tv")!!
        require(prefix.matches(Regex("[a-zA-Z0-9-]+")))
        val bitmap = instrumentation.uiAutomation.takeScreenshot()!!
        val dir = File(context.filesDir, "p3a-checks").apply { mkdirs() }
        File(dir, "$prefix-$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
