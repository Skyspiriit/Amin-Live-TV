package com.enigma.aminlivetv

import android.os.Build
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.widget.ListView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class P3aLiveChannelTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    @Before fun isolate() {
        check(BuildConfig.DEBUG && context.packageName.endsWith(".qa") && Build.HARDWARE in setOf("ranchu", "goldfish"))
        instrumentation.setInTouchMode(false)
        context.getSharedPreferences("appearance", 0).edit().putBoolean("intro-animation", false).commit()
    }
    @Test fun listBrowsesWithoutTuningBackClosesOnlyListAndOkTunesSelectedChannel() {
        P1aFixtureServer(instrumentation.context.assets.open("p1a-fixture.mp4").use { it.readBytes() }).use { server ->
            val base = Channel("p3a-live-1", "شبکهٔ آزمایشی یک", setOf(Category.DOMESTIC), null,
                listOf(Stream(server.base + "/ok.mp4", "progressive", 1)), Origin.SATELLITE, "verified", 1)
            val channels = listOf(base, base.copy(id = "p3a-live-2", name = "شبکهٔ جهانی فرهنگ و هنر · Cinema HD 24"),
                base.copy(id = "p3a-live-3", name = "شبکهٔ آزمایشی سه"),
                base.copy(id = "p3a-programme", isProgramme = true),
                base.copy(id = "p3a-source-less", streams = emptyList()))
            ActivityScenario.launch(MainActivity::class.java).use { s ->
                s.onActivity { a ->
                    field("currentList").set(a, channels)
                    MainActivity::class.java.getDeclaredMethod("beginPlayback", Int::class.javaPrimitiveType)
                        .apply { isAccessible = true }.invoke(a, 0)
                }
                waitFor(s) { live(it).playbackEvidence().let { e -> e.playing && e.videoFrames > 10 && e.audioBuffers > 10 } }
                var identity: LivePlayer? = null
                var before: PlaybackEvidence? = null
                s.onActivity { identity = live(it); before = live(it).playbackEvidence() }
                key(KeyEvent.KEYCODE_DPAD_CENTER)
                s.onActivity {
                    assertTrue(it.window.decorView.findViewWithTag<View>("live-channel-list").isShown)
                    val rows = it.window.decorView.findViewWithTag<ListView>("live-channel-rows")
                    assertEquals(3, rows.count)
                    assertEquals(base.id, (rows.selectedItem as Channel).id)
                    for (i in 0 until rows.childCount) {
                        val text = rows.getChildAt(i) as android.widget.TextView
                        assertTrue("Long channel name must fit two lines", text.layout.getLineBottom(text.lineCount - 1) <=
                            text.height - text.compoundPaddingTop - text.compoundPaddingBottom)
                    }
                }
                key(KeyEvent.KEYCODE_DPAD_DOWN)
                SystemClock.sleep(1200)
                s.onActivity {
                    assertEquals(0, field("currentIndex").getInt(it))
                    assertSame(identity, live(it))
                    assertTrue(live(it).playbackEvidence().positionMs > before!!.positionMs + 500)
                    assertTrue(live(it).playbackEvidence().videoFrames > before!!.videoFrames)
                    assertEquals("p3a-live-2", (it.window.decorView.findViewWithTag<ListView>("live-channel-rows").selectedItem as Channel).id)
                }
                key(KeyEvent.KEYCODE_BACK)
                s.onActivity {
                    assertFalse(it.window.decorView.findViewWithTag<View>("live-channel-list").isShown)
                    assertSame(identity, live(it)); assertEquals(0, field("currentIndex").getInt(it))
                }
                key(KeyEvent.KEYCODE_DPAD_CENTER)
                key(KeyEvent.KEYCODE_DPAD_CENTER) // Current selection: close without restarting decoder.
                s.onActivity { assertSame(identity, live(it)); assertEquals(0, field("currentIndex").getInt(it)) }
                key(KeyEvent.KEYCODE_DPAD_CENTER); key(KeyEvent.KEYCODE_DPAD_DOWN); key(KeyEvent.KEYCODE_DPAD_CENTER)
                waitFor(s) { field("currentIndex").getInt(it) == 1 && live(it).playbackEvidence().confirmed }
                assertEquals("p3a-live-2", context.getSharedPreferences("viewing", 0).getString("watched-channel", null))
                key(KeyEvent.KEYCODE_DPAD_CENTER)
                // A late playback status must not steal list focus.
                s.onActivity { a ->
                    MainActivity::class.java.getDeclaredMethod("onPlaybackStarted", Channel::class.java)
                        .apply { isAccessible = true }.invoke(a, channels[1])
                    assertTrue(a.window.decorView.findViewWithTag<ListView>("live-channel-rows").hasFocus())
                }
                key(KeyEvent.KEYCODE_BACK)
                key(KeyEvent.KEYCODE_BACK)
                s.onActivity { assertNotNull(it.window.decorView.findViewWithTag<View>("cinematic-grid")) }
            }
        }
    }
    private fun field(name: String) = MainActivity::class.java.getDeclaredField(name).apply { isAccessible = true }
    private fun live(a: MainActivity) = field("livePlayer").get(a) as LivePlayer
    private fun key(code: Int) { instrumentation.sendKeyDownUpSync(code); instrumentation.waitForIdleSync(); SystemClock.sleep(180) }
    private fun waitFor(s: ActivityScenario<MainActivity>, predicate: (MainActivity) -> Boolean) {
        val deadline = SystemClock.elapsedRealtime() + 30000
        while (SystemClock.elapsedRealtime() < deadline) {
            var ok = false; s.onActivity { ok = predicate(it) }; if (ok) return
            SystemClock.sleep(180)
        }
        error("Timed out waiting for live fixture")
    }
}
