package com.enigma.aminlivetv

import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.widget.TextView
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Opt-in real backend test. No canned caption text is injected by this instrumentation. */
@OptIn(UnstableApi::class)
@RunWith(AndroidJUnit4::class)
class P1cCaptionPipelineTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    @Test fun realAsrTranslationTlsRemoteLifecycleAndOriginalAudio() {
        assertEquals("com.enigma.aminlivetv.captions.qa", context.packageName)
        check(Build.HARDWARE in setOf("ranchu", "goldfish") && BuildConfig.DEBUG)
        val configFile = File(context.filesDir, "caption-qa-pair.json")
        assumeTrue("Explicit real local backend and owned HLS fixture required", configFile.exists())
        val config = JSONObject(configFile.readText()); configFile.delete()
        val endpoint = CaptionEndpoint(config.getString("address"), config.getString("pin"))
        val pair = CaptionHttp(endpoint).use { it.request("/v1/pair", JSONObject().put("code", config.getString("code"))) }
        val paired = endpoint.copy(token = pair.getString("token"))
        CaptionSettings(context).save(paired)
        // A wrong certificate pin must fail even though this is a loopback test server.
        assertTrue(runCatching { CaptionHttp(paired.copy(pin = "0".repeat(64))).use { it.request("/v1/channels") } }.isFailure)
        val report = JSONObject().put("physicalDevice", false).put("media", "creator-owned synthetic English speech/test pattern; NOT live news")
            .put("realModelsRequired", true).put("tlsWrongPinRejected", true)
        val directory = File(context.filesDir, "p1c-checks").apply { mkdirs() }
        context.getSharedPreferences("appearance", 0).edit().putBoolean("intro-animation", false).putBoolean("intro-sound", false).commit()
        instrumentation.setInTouchMode(false)
        val channels = listOf("dw-english", "france24-english").map { id ->
            Channel(id, "آزمایش مجاز — خبر زنده نیست", setOf(Category.NEWS), null,
                // This flag describes the generated fixture, not either broadcaster's live service.
                listOf(Stream("http://127.0.0.1:18766/live.m3u8", "hls", 1)), Origin.SATELLITE, "verified", 1)
        }
        try { ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                MainActivity::class.java.getDeclaredField("currentList").apply { isAccessible = true }.set(activity, channels)
                MainActivity::class.java.getDeclaredMethod("beginPlayback", Int::class.javaPrimitiveType).apply { isAccessible = true }.invoke(activity, 0)
            }
            waitFor(40000) { var good = false; scenario.onActivity { good = player(it).captionClock().let { c -> c.playing && c.mediaMs != null } }; good }
            var beforeAudio = 0; var beforePosition = 0L; var beforeProgramme = 0L
            SystemClock.sleep(10000) // Warm the same Media3 stream before the off/on memory comparison.
            scenario.onActivity { activity ->
                assertFalse(captions(activity).enabled)
                player(activity).playbackEvidence().also { beforeAudio = it.audioBuffers; beforePosition = it.positionMs }
                beforeProgramme = player(activity).captionClock().mediaMs!!
            }
            fun memorySamples(): JSONArray = JSONArray().apply { repeat(3) { put(android.os.Debug.getPss()); SystemClock.sleep(500) } }
            report.put("captionsOffPssKiB", memorySamples())
            key(KeyEvent.KEYCODE_CAPTIONS)
            waitFor(90000) { var visible = false; scenario.onActivity { visible = caption(it).isShown && caption(it).text.any { c -> c in '\u0600'..'\u06ff' } }; visible }
            scenario.onActivity { activity ->
                val evidence = player(activity).playbackEvidence()
                assertTrue(evidence.videoFrames > 20 && evidence.audioBuffers > beforeAudio && player(activity).captionClock().mediaMs!! > beforeProgramme)
                assertTrue(evidence.playing)
                assertEquals(2, caption(activity).maxLines)
                assertEquals(context.getString(R.string.live_captions_test_media), activity.window.decorView.findViewWithTag<TextView>("live-caption-status").text.toString())
                report.put("decodedVideoFrames", evidence.videoFrames).put("decodedAudioBuffers", evidence.audioBuffers)
                    .put("positionAdvanceMs", evidence.positionMs - beforePosition).put("persianDisplayed", caption(activity).text.toString())
                    .put("firstRenderTiming", captions(activity).renderEvidence)
                    .put("programmeAdvanceMs", player(activity).captionClock().mediaMs!! - beforeProgramme)
            }
            instrumentation.uiAutomation.takeScreenshot()?.let { image ->
                File(directory, "real-owned-media-captions.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }; image.recycle()
            }
            val timings = LinkedHashMap<String, JSONObject>()
            val sampleUntil = SystemClock.elapsedRealtime() + 30000
            while (SystemClock.elapsedRealtime() < sampleUntil) {
                scenario.onActivity { activity -> captions(activity).renderEvidence?.let { sample -> timings[sample.getString("event")] = JSONObject(sample.toString()) } }
                SystemClock.sleep(100)
            }
            report.put("renderTimingSamples", JSONArray(timings.values.toList()))
            report.put("captionsOnPssKiB", memorySamples())
            // Media3 pause keeps source/cursor; text is hidden until content starts advancing again.
            scenario.onActivity { activity ->
                val view = MainActivity::class.java.getDeclaredField("playerView").apply { isAccessible = true }.get(activity) as androidx.media3.ui.PlayerView
                view.player!!.pause()
            }
            SystemClock.sleep(400)
            scenario.onActivity { activity -> assertFalse(caption(activity).isShown)
                val view = MainActivity::class.java.getDeclaredField("playerView").apply { isAccessible = true }.get(activity) as androidx.media3.ui.PlayerView
                view.player!!.play()
            }
            waitFor(40000) { var visible=false; scenario.onActivity { visible=caption(it).isShown };visible }
            val control = File(directory, "transport-control.json")
            control.writeText("{\"phase\":\"disconnect\"}")
            waitFor(20000) { var failed=false; scenario.onActivity {
                failed=it.window.decorView.findViewWithTag<TextView>("live-caption-status").text.toString()==context.getString(R.string.live_captions_unavailable)
            };failed }
            scenario.onActivity { assertFalse(caption(it).isShown); assertTrue(player(it).playbackEvidence().playing) }
            control.writeText("{\"phase\":\"reconnect\"}")
            waitFor(45000) { var visible=false;scenario.onActivity {visible=caption(it).isShown};visible }
            control.delete()
            report.put("captionTransportOutageKeepsVideoAndRecovers", true)
            key(KeyEvent.KEYCODE_CAPTIONS)
            scenario.onActivity { assertFalse(captions(it).enabled); assertFalse(caption(it).isShown) }
            key(KeyEvent.KEYCODE_CAPTIONS)
            key(KeyEvent.KEYCODE_DPAD_DOWN)
            scenario.onActivity { assertFalse(captions(it).enabled); assertFalse(caption(it).isShown) }
            // Same reusable transport/clock on the second allowlisted ID, using owned test audio only.
            key(KeyEvent.KEYCODE_MENU); key(KeyEvent.KEYCODE_DPAD_CENTER)
            waitFor(90000) { var visible=false;scenario.onActivity {visible=caption(it).isShown};visible }
            report.put("bothAllowlistedIds", true).put("pauseResume", true).put("channelChangeDefaultsOff", true).put("remoteToggle", true)
            key(KeyEvent.KEYCODE_BACK)
            scenario.onActivity { assertNull(MainActivity::class.java.getDeclaredField("liveCaptions").apply { isAccessible = true }.get(it)) }
            report.put("backCancelsTransport", true)
            File(directory, "owned-media-result.json").writeText(report.toString(2))
        }} finally { CaptionSettings(context).clear() }
    }
    private fun caption(a: MainActivity) = a.window.decorView.findViewWithTag<TextView>("live-persian-caption")
    private fun player(a: MainActivity) = MainActivity::class.java.getDeclaredField("livePlayer").apply { isAccessible = true }.get(a) as LivePlayer
    private fun captions(a: MainActivity) = MainActivity::class.java.getDeclaredField("liveCaptions").apply { isAccessible = true }.get(a) as LiveCaptionUi
    private fun key(code: Int) { instrumentation.sendKeyDownUpSync(code); instrumentation.waitForIdleSync(); SystemClock.sleep(250) }
    private fun waitFor(ms: Long, predicate: () -> Boolean) { val end=SystemClock.elapsedRealtime()+ms;while(SystemClock.elapsedRealtime()<end){if(predicate())return;SystemClock.sleep(100)};error("Real caption pipeline timed out") }
}
