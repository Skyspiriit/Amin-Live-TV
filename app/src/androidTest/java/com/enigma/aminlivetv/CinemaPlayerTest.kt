package com.enigma.aminlivetv

import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@OptIn(UnstableApi::class)
@RunWith(AndroidJUnit4::class)
class CinemaPlayerTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    @Before fun isolate() {
        check(BuildConfig.DEBUG && context.packageName.endsWith(".qa") && Build.HARDWARE in setOf("ranchu", "goldfish"))
        context.getSharedPreferences("appearance", 0).edit().putBoolean("intro-animation", false).putBoolean("intro-sound", false).commit()
        instrumentation.setInTouchMode(false)
    }

    @Test fun fullscreenFourByThreeRemotePauseDoesNotTriggerFailoverAndBackReturns() {
        val bytes = instrumentation.context.assets.open("cinema-4x3.mp4").use { it.readBytes() }
        P1aFixtureServer(bytes).use { server ->
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                val channel = Channel("cinema-fit-test", "آزمایش تصویر ۴:۳", setOf(Category.DOMESTIC), null,
                    listOf(Stream(server.base + "/ok.mp4", "progressive", 1), Stream(server.base + "/bad.mp4", "progressive", 2)),
                    Origin.SATELLITE, "verified", 1)
                scenario.onActivity { activity ->
                    MainActivity::class.java.getDeclaredField("currentList").apply { isAccessible = true }.set(activity, listOf(channel))
                    MainActivity::class.java.getDeclaredMethod("beginPlayback", Int::class.javaPrimitiveType).apply { isAccessible = true }.invoke(activity, 0)
                    live(activity).setPlaying(false)
                    // Exercise the startup watchdog immediately while deliberately paused.
                    LivePlayer::class.java.getDeclaredField("lastProgress").apply { isAccessible = true }
                        .setLong(live(activity), SystemClock.elapsedRealtime() - 30000)
                }
                fun evidence(): PlaybackEvidence { var result: PlaybackEvidence? = null; scenario.onActivity { result = live(it).playbackEvidence() }; return result!! }
                SystemClock.sleep(1800)
                assertEquals("Pause during initial buffering must not fail over", 0, server.requests("/bad.mp4"))
                scenario.onActivity { live(it).setPlaying(true) }
                waitFor { evidence().let { it.confirmed && it.videoFrames > 10 && it.audioBuffers > 10 } }
                waitFor { var hidden = false; scenario.onActivity { hidden = !it.window.decorView.findViewWithTag<View>("playback-overlay").isShown }; hidden }
                scenario.onActivity { activity ->
                    val view = MainActivity::class.java.getDeclaredField("playerView").apply { isAccessible = true }.get(activity) as PlayerView
                    val root = activity.window.decorView.findViewWithTag<View>("native-player")
                    assertEquals(root.width, view.width); assertEquals(root.height, view.height)
                    assertEquals(AspectRatioFrameLayout.RESIZE_MODE_FIT, view.resizeMode)
                    val content = view.findViewById<View>(androidx.media3.ui.R.id.exo_content_frame)
                    assertEquals(4.0 / 3.0, content.width.toDouble() / content.height, .015)
                    assertEquals(root.height, content.height)
                    assertTrue("4:3 must have side bars on a widescreen TV", content.width < root.width)
                }
                shot("fullscreen-4x3")
                key(KeyEvent.KEYCODE_DPAD_CENTER)
                scenario.onActivity { assertTrue(it.window.decorView.findViewWithTag<View>("live-channel-list").isShown) }
                assertTrue("Opening the list must not pause", evidence().playing)
                shot("live-channel-list")
                key(KeyEvent.KEYCODE_DPAD_LEFT)
                scenario.onActivity { assertEquals("native-pause", it.currentFocus?.tag) }
                assertTrue("Revealing controls must not also pause", evidence().playing)
                shot("fullscreen-controls")
                // Reset the three-second deadline with actual D-pad movement.
                SystemClock.sleep(1600); key(KeyEvent.KEYCODE_DPAD_LEFT)
                scenario.onActivity { assertEquals("native-previous", it.currentFocus?.tag) }
                SystemClock.sleep(1700)
                scenario.onActivity { assertTrue(it.window.decorView.findViewWithTag<View>("playback-overlay").isShown) }
                key(KeyEvent.KEYCODE_DPAD_RIGHT); key(KeyEvent.KEYCODE_DPAD_CENTER)
                waitFor { !evidence().playing }
                val paused = evidence().positionMs
                SystemClock.sleep(26500) // Exceeds the existing 24-second stalled-stream watchdog.
                assertEquals("Pause must not switch to a backup", 0, server.requests("/bad.mp4"))
                assertEquals(paused.toDouble(), evidence().positionMs.toDouble(), 350.0)
                key(KeyEvent.KEYCODE_MEDIA_PLAY)
                waitFor { evidence().let { it.playing && it.positionMs > paused + 700 } }
                key(KeyEvent.KEYCODE_DPAD_CENTER)
                key(KeyEvent.KEYCODE_DPAD_LEFT)
                repeat(3) { key(KeyEvent.KEYCODE_DPAD_LEFT) }
                scenario.onActivity { assertEquals("native-source", it.currentFocus?.tag) }
                key(KeyEvent.KEYCODE_DPAD_CENTER)
                scenario.onActivity { assertTrue((MainActivity::class.java.getDeclaredField("sourceDialog")
                    .apply { isAccessible = true }.get(it) as android.app.AlertDialog).isShowing) }
                key(KeyEvent.KEYCODE_BACK)
                key(KeyEvent.KEYCODE_DPAD_CENTER)
                key(KeyEvent.KEYCODE_DPAD_LEFT)
                scenario.onActivity { assertEquals("native-pause", it.currentFocus?.tag) }
                key(KeyEvent.KEYCODE_BACK)
                scenario.onActivity { assertNotNull(it.window.decorView.findViewWithTag<View>("cinematic-grid")) }
                // Also verify a real licensed widescreen film through the same production UI.
                P1aFixtureServer(instrumentation.context.assets.open("p1a-fixture.mp4").use { it.readBytes() }).use { film ->
                    val movie = channel.copy(id = "cinema-film-test", name = "آزمایش پخش فیلم · Sintel",
                        streams = listOf(Stream(film.base + "/ok.mp4", "progressive", 1)))
                    scenario.onActivity { activity ->
                        MainActivity::class.java.getDeclaredField("currentList").apply { isAccessible = true }.set(activity, listOf(movie))
                        MainActivity::class.java.getDeclaredMethod("beginPlayback", Int::class.javaPrimitiveType).apply { isAccessible = true }.invoke(activity, 0)
                    }
                    waitFor { evidence().let { it.confirmed && it.videoFrames > 10 && it.audioBuffers > 10 } }
                    scenario.onActivity { activity ->
                        (MainActivity::class.java.getDeclaredField("playerView").apply { isAccessible = true }.get(activity) as PlayerView).player!!.seekTo(24000)
                    }
                    waitFor {
                        var hidden = false
                        scenario.onActivity { hidden = !it.window.decorView.findViewWithTag<View>("playback-overlay").isShown }
                        hidden && evidence().let { it.playing && it.positionMs > 24500 }
                    }
                    // Let the disappearing focus layer reach the compositor before capture.
                    SystemClock.sleep(1000)
                    instrumentation.waitForIdleSync()
                    scenario.onActivity { assertFalse(it.window.decorView.findViewWithTag<View>("playback-overlay").isShown) }
                    shot("fullscreen-film")
                    key(KeyEvent.KEYCODE_BACK)
                    scenario.onActivity { assertNotNull(it.window.decorView.findViewWithTag<View>("cinematic-grid")) }
                }
            }
        }
    }

    private fun live(activity: MainActivity) = MainActivity::class.java.getDeclaredField("livePlayer").apply { isAccessible = true }.get(activity) as LivePlayer
    private fun key(code: Int) { instrumentation.sendKeyDownUpSync(code); instrumentation.waitForIdleSync(); SystemClock.sleep(180) }
    private fun waitFor(predicate: () -> Boolean) {
        val end = SystemClock.elapsedRealtime() + 35000
        while (SystemClock.elapsedRealtime() < end) { if (predicate()) return; SystemClock.sleep(180) }
        error("Playback state did not arrive")
    }
    private fun shot(name: String) {
        val bitmap = instrumentation.uiAutomation.takeScreenshot() ?: error("Screenshot unavailable")
        val dir = File(context.filesDir, "cinematic-checks").apply { mkdirs() }
        val prefix = InstrumentationRegistry.getArguments().getString("capturePrefix", "tv")
        File(dir, "$prefix-$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
