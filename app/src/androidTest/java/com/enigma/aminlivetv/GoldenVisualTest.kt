package com.enigma.aminlivetv

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.GridView
import android.widget.ListView
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class GoldenVisualTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    @Before fun safety() {
        assertEquals("com.enigma.aminlivetv.captions.qa", context.packageName)
        assertTrue(BuildConfig.DEBUG && Build.HARDWARE in setOf("ranchu", "goldfish"))
        instrumentation.setInTouchMode(false)
        context.getSharedPreferences("appearance", 0).edit().putString("theme", "cinema")
            .putBoolean("intro-animation", false).putBoolean("intro-sound", false).commit()
    }

    @Test fun reducedMotionKeepsIlluminatedFocusAndRapidReversalSettles() {
        val original = shell("settings get global animator_duration_scale").trim()
        try {
            shell("settings put global animator_duration_scale 0")
            ActivityScenario.launch(MainActivity::class.java).use { s ->
                idle()
                s.onActivity { a ->
                    val v = a.window.decorView.findViewWithTag<View>(Category.NEWS)
                    v.requestFocus()
                    assertEquals(1.035f, v.scaleX, .001f)
                    assertTrue(v.isActivated)
                    assertTrue((v.background as DecoDrawable).illuminated)
                    assertTrue(v.onFocusChangeListener != null)
                }
                shot("focus-without-animation")
                shell("settings put global animator_duration_scale 1")
                // Interrupt and reverse before the 180ms transition finishes.
                repeat(6) { i -> s.onActivity { a -> a.window.decorView.findViewWithTag<View>(if (i % 2 == 0) Category.DOMESTIC else Category.NEWS).requestFocus() }; SystemClock.sleep(35) }
                idle()
                s.onActivity { a ->
                    val selected = a.window.decorView.findViewWithTag<View>(Category.NEWS)
                    val old = a.window.decorView.findViewWithTag<View>(Category.DOMESTIC)
                    assertEquals(1.035f, selected.scaleX, .001f)
                    assertEquals(1f, old.scaleX, .001f)
                    assertFalse(old.isActivated)
                    assertEquals(View.LAYER_TYPE_NONE, selected.layerType)
                    assertEquals(View.LAYER_TYPE_NONE, old.layerType)
                }
                shot("focus-after-reversal")
            }
        } finally { shell("settings put global animator_duration_scale ${if (original == "null") "1" else original}") }
    }

    @Test fun focusedChannelPostersAndEpisodeRowsHaveRoomWithoutOverlap() {
        ActivityScenario.launch(MainActivity::class.java).use { s ->
            idle(); s.onActivity { it.window.decorView.findViewWithTag<View>(Category.NEWS).performClick() }; idle()
            s.onActivity { a -> checkSelection(all(a.window.decorView).filterIsInstance<GridView>().single()) }
            shot("channel-focus-spacing")
        }
        ActivityScenario.launch(IranianSeriesActivity::class.java).use { s ->
            idle()
            shot("poster-initial-focus")
            s.onActivity { a -> checkSelection(all(a.window.decorView).filterIsInstance<GridView>().single()) }
            shot("poster-focus-spacing")
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER); idle()
            s.onActivity { a -> a.window.decorView.findViewWithTag<View>("series-all-episodes").requestFocus() }
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER); idle()
            s.onActivity { a -> checkSelection(all(a.window.decorView).filterIsInstance<GridView>().single()) }
            shot("episode-focus-spacing")
            // Render the real series controls; external YouTube A/V availability is NOT asserted.
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER); idle()
            s.onActivity { a ->
                assertNotNull(a.window.decorView.findViewWithTag<View>("series-playback"))
                a.window.decorView.findViewWithTag<View>("series-player-episodes").requestFocus()
            }
            idle()
            s.onActivity { a ->
                val control = a.currentFocus!!
                assertTrue(control.isActivated)
                assertEquals(1.035f, control.scaleX, .001f)
                assertTrue((control.background as DecoDrawable).illuminated)
            }
            shot("series-player-controls")
        }
    }

    @Test fun longPersianAndMixedLabelsRemainReadableAndRtl() {
        val label = "شبکهٔ جهانی فرهنگ و هنر · Cinema HD 24"
        ActivityScenario.launch(MainActivity::class.java).use { s ->
            idle()
            shot("long-persian-mixed-label")
            s.onActivity { a ->
                val tile = a.window.decorView.findViewWithTag<ViewGroup>(Category.DOMESTIC)
                val text = all(tile).filterIsInstance<TextView>().last()
                text.text = label
                tile.contentDescription = label
                tile.requestFocus()
                assertEquals(View.LAYOUT_DIRECTION_RTL, tile.layoutDirection)
                assertEquals(View.TEXT_DIRECTION_FIRST_STRONG_RTL, text.textDirection)
                assertTrue(text.textSize / text.resources.displayMetrics.scaledDensity >= 19f)
                // WebView can recreate Android's font/asset cache, changing native Typeface
                // identity. Compare the rendered bundled-font metrics, not object identity.
                val expected = android.graphics.Paint(text.paint).apply { typeface = context.resources.getFont(R.font.vazirmatn_bold) }
                assertEquals(expected.measureText(label), text.paint.measureText(label), .05f)
                assertEquals(expected.fontMetrics.ascent, text.paint.fontMetrics.ascent, .05f)
                assertEquals(expected.fontMetrics.descent, text.paint.fontMetrics.descent, .05f)
            }
            idle()
            s.onActivity { a ->
                val tile = a.window.decorView.findViewWithTag<ViewGroup>(Category.DOMESTIC)
                val text = all(tile).filterIsInstance<TextView>().last()
                assertTrue(text.lineCount in 1..2)
                assertTrue("Text bottom=${text.layout.getLineBottom(text.lineCount - 1)} height=${text.height} padding=${text.compoundPaddingBottom}", text.layout.getLineBottom(text.lineCount - 1) <= text.height - text.compoundPaddingTop - text.compoundPaddingBottom)
                assertEquals(label, tile.contentDescription.toString())
            }
            shot("long-persian-mixed-label")
        }
    }

    @Test fun allSavedPalettesHaveDistinctFocusedPressedAndDisabledSurfaces() {
        // Pixel evidence catches an invisible focus border when system animations are disabled.
        for (palette in AppTheme.palettes) {
            val drawable = DecoDrawable(context, palette)
            drawable.setBounds(0, 0, 320, 100)
            fun pixels(state: IntArray): IntArray {
                drawable.state = state
                val bitmap = Bitmap.createBitmap(320, 100, Bitmap.Config.ARGB_8888)
                drawable.draw(Canvas(bitmap))
                val pixels = IntArray(32000)
                bitmap.getPixels(pixels, 0, 320, 0, 0, 320, 100); bitmap.recycle()
                return pixels
            }
            val enabled = android.R.attr.state_enabled
            val normal = pixels(intArrayOf(enabled))
            val focus = pixels(intArrayOf(enabled, android.R.attr.state_focused))
            val pressed = pixels(intArrayOf(enabled, android.R.attr.state_focused, android.R.attr.state_pressed))
            val disabled = pixels(intArrayOf())
            assertTrue("${palette.key}: visible static focus", normal.indices.count { normal[it] != focus[it] } > 500)
            assertFalse(focus.contentEquals(pressed))
            assertFalse(normal.contentEquals(disabled))
        }
    }

    private fun checkSelection(parent: android.widget.AbsListView) {
        val item = parent.selectedView ?: error("Selection missing")
        assertTrue("${parent.javaClass.simpleName}: parentFocus=${parent.hasFocus()} childFocus=${item.hasFocus()} selected=${item.isSelected} scale=${item.scaleX}", item.isActivated)
        assertTrue((item.background as DecoDrawable).illuminated)
        assertEquals(1.035f, item.scaleX, .001f)
        val extraX = item.width * (item.scaleX - 1f) / 2f
        val extraY = item.height * (item.scaleY - 1f) / 2f
        assertTrue(item.left - extraX >= 0f)
        assertTrue(item.right + extraX <= parent.width)
        assertTrue("${parent.javaClass.simpleName} top=${item.top} extraY=$extraY padding=${parent.paddingTop} scroll=${parent.scrollY}", item.top - extraY >= 0f)
        val left = item.left - extraX; val right = item.right + extraX
        val top = item.top - extraY; val bottom = item.bottom + extraY
        for (i in 0 until parent.childCount) {
            val other = parent.getChildAt(i)
            if (other !== item) assertFalse("Focus overlaps adjacent control",
                left < other.right && right > other.left && top < other.bottom && bottom > other.top)
        }
        assertFalse(parent.clipChildren); assertFalse(parent.clipToPadding)
        for (text in all(parent).filterIsInstance<TextView>().filter { it.visibility == View.VISIBLE && it.lineCount > 0 }) {
            assertTrue("Clipped title: ${text.text}, ${text.height}, ${text.layout.getLineBottom(text.lineCount - 1)}",
                text.layout.getLineBottom(text.lineCount - 1) <= text.height - text.compoundPaddingTop - text.compoundPaddingBottom)
        }
    }
    private fun shell(command: String): String = instrumentation.uiAutomation.executeShellCommand(command).use {
        android.os.ParcelFileDescriptor.AutoCloseInputStream(it).bufferedReader().use { reader -> reader.readText() }
    }
    private fun idle() { instrumentation.waitForIdleSync(); SystemClock.sleep(500) }
    private fun all(view: View): List<View> = listOf(view) + if (view is ViewGroup) (0 until view.childCount).flatMap { all(view.getChildAt(it)) } else emptyList()
    private fun shot(name: String) {
        val prefix = InstrumentationRegistry.getArguments().getString("capturePrefix", "tv")
        require(prefix.matches(Regex("[a-zA-Z0-9-]+")))
        val bitmap = instrumentation.uiAutomation.takeScreenshot() ?: error("No screenshot")
        val directory = File(context.filesDir, "golden-checks").apply { mkdirs() }
        File(directory, "$prefix-$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
