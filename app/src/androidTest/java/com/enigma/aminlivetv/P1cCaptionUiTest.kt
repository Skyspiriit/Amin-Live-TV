package com.enigma.aminlivetv

import android.os.Build
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class P1cCaptionUiTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    @Before fun isolate() {
        assertEquals("com.enigma.aminlivetv.captions.qa", context.packageName)
        check(Build.HARDWARE in setOf("ranchu", "goldfish") && BuildConfig.DEBUG)
        CaptionSettings(context).clear()
        context.getSharedPreferences("appearance", 0).edit().putBoolean("intro-animation", false).putBoolean("intro-sound", false).commit()
        instrumentation.setInTouchMode(false)
    }
    @Test fun ownerPairingSurvivesRecreationWithTokenEncryptedAtRest() {
        val settings = CaptionSettings(context)
        val endpoint = CaptionEndpoint("https://127.0.0.1:18765", "a".repeat(64), "t".repeat(43))
        try {
            settings.save(endpoint)
            val stored = context.getSharedPreferences("live-caption-service", 0).getString("encrypted", "")!!
            assertFalse(stored.contains(endpoint.token)); assertFalse(stored.contains(endpoint.address))
            assertEquals(endpoint, CaptionSettings(context).load())
        } finally { settings.clear() }
        assertNull(CaptionSettings(context).load())
    }
    @Test fun remoteMenuOffersOnlySupportedChannelsWithCaptionsOffAndHonestSetupState() {
        P1aFixtureServer(instrumentation.context.assets.open("p1a-fixture.mp4").use { it.readBytes() }).use { fixture ->
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                val channels = listOf("dw-english", "france24-english", "test-other").map { id ->
                    Channel(id, "آزمایش زیرنویس", setOf(Category.NEWS), null,
                        listOf(Stream(fixture.base + "/ok.mp4", "progressive", 1)), Origin.SATELLITE, "verified", 1)
                }
                scenario.onActivity { activity ->
                    MainActivity::class.java.getDeclaredField("currentList").apply { isAccessible = true }.set(activity, channels)
                    MainActivity::class.java.getDeclaredMethod("beginPlayback", Int::class.javaPrimitiveType).apply { isAccessible = true }.invoke(activity, 0)
                    assertEquals(View.GONE, activity.window.decorView.findViewWithTag<View>("live-persian-caption").visibility)
                }
                key(KeyEvent.KEYCODE_MENU)
                scenario.onActivity { activity ->
                    val dialog = MainActivity::class.java.getDeclaredField("sourceDialog").apply { isAccessible = true }.get(activity) as? android.app.AlertDialog
                    assertTrue("Remote Menu opens playback options", dialog?.isShowing == true)
                    assertTrue(dialog!!.window!!.decorView.findViewWithTag<TextView>("live-captions-toggle").text.toString().contains("زیرنویس زنده فارسی"))
                }
                key(KeyEvent.KEYCODE_DPAD_CENTER)
                scenario.onActivity {
                    assertEquals(context.getString(R.string.live_captions_setup_required), it.window.decorView.findViewWithTag<TextView>("live-caption-status").text.toString())
                    assertFalse(captions(it).enabled)
                }
                key(KeyEvent.KEYCODE_DPAD_DOWN)
                scenario.onActivity { assertFalse(captions(it).enabled); assertEquals(View.GONE, it.window.decorView.findViewWithTag<View>("live-caption-status").visibility) }
                key(KeyEvent.KEYCODE_DPAD_DOWN)
                scenario.onActivity { assertFalse(captions(it).supports(channels[2])) }
                key(KeyEvent.KEYCODE_CAPTIONS)
                scenario.onActivity { assertFalse(captions(it).enabled) }
                key(KeyEvent.KEYCODE_BACK)
                scenario.onActivity { assertNotNull(it.window.decorView.findViewWithTag<View>("cinematic-grid")) }
            }
        }
    }
    private fun captions(activity: MainActivity) = MainActivity::class.java.getDeclaredField("liveCaptions").apply { isAccessible = true }.get(activity) as LiveCaptionUi
    private fun key(code: Int) { instrumentation.sendKeyDownUpSync(code); instrumentation.waitForIdleSync(); SystemClock.sleep(250) }
}
