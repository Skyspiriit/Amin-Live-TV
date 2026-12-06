package com.enigma.aminlivetv

import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Opt-in network acceptance, separate from deterministic CI; uses the unmodified official IFrame. */
@RunWith(AndroidJUnit4::class)
class CinemaYouTubeTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private val catalogue get() = CatalogueStore(context).load()
    private val title get() = catalogue.iranianSeries.single {
        it.id == InstrumentationRegistry.getArguments().getString("seriesId", "shahrzad")
    }
    private val selected get() = title.episodes.first()
    @Before fun isolate() {
        assumeTrue("Explicit live YouTube check required", InstrumentationRegistry.getArguments().getString("realYouTube") == "true")
        check(BuildConfig.DEBUG && context.packageName.endsWith(".qa") && Build.HARDWARE in setOf("ranchu", "goldfish"))
        context.getSharedPreferences("appearance", 0).edit().putBoolean("intro-animation", false).putBoolean("intro-sound", false).commit()
        instrumentation.setInTouchMode(false)
    }

    @Test fun saveRealPlaybackWithTemporaryControlsAndCaptionsOff() {
        // The featured card correctly prefers the most recent saved episode. Isolate this
        // emulator-only title so a previous natural-next run cannot select episode 2 here.
        title.episodes.forEach { SeriesProgress(context).clear(title, it) }
        ActivityScenario.launch(IranianSeriesActivity::class.java).use { scenario ->
            startEpisode(scenario)
            waitFor { state(scenario).let { it.optString("videoId") == selected.videoId &&
                it.optInt("state") == 1 && it.optDouble("seconds") > 2 } }
            evaluate(scenario, "player.seekTo(137.25, true); true")
            waitFor { state(scenario).optDouble("seconds") >= 137 }
            SystemClock.sleep(3500)
            scenario.onActivity { activity ->
                val root = activity.window.decorView.findViewWithTag<View>("series-playback")
                val web = player(activity).view
                assertEquals(root.width, web.width); assertEquals(root.height, web.height)
                assertFalse(activity.window.decorView.findViewWithTag<View>("playback-overlay").isShown)
            }
            assertCaptionsOff(scenario)
            shot("series-fullscreen")
            val beforeSeek = state(scenario).getDouble("seconds")
            key(KeyEvent.KEYCODE_DPAD_LEFT)
            waitFor { state(scenario).optDouble("seconds") < beforeSeek - 6 }
            key(KeyEvent.KEYCODE_DPAD_RIGHT)
            waitFor { state(scenario).optDouble("seconds") >= beforeSeek - 2 }
            key(KeyEvent.KEYCODE_DPAD_CENTER)
            scenario.onActivity { assertEquals("series-pause", it.currentFocus?.tag) }
            assertEquals("First OK only reveals controls", 1, state(scenario).getInt("state"))
            shot("series-overlay")
            key(KeyEvent.KEYCODE_DPAD_CENTER)
            waitFor { state(scenario).optInt("state") == 2 }
            val paused = state(scenario).getDouble("seconds")
            SystemClock.sleep(3600)
            assertEquals(paused, state(scenario).getDouble("seconds"), .8)
            key(KeyEvent.KEYCODE_MEDIA_PLAY)
            waitFor { state(scenario).optInt("state") == 1 && state(scenario).optDouble("seconds") > paused + .4 }
            key(KeyEvent.KEYCODE_BACK)
            waitFor { SeriesProgress(context).position(title, selected)?.seconds?.let { it >= 137 } == true }
            val saved = SeriesProgress(context).position(title, selected)!!
            File(context.filesDir, "cinema-real-resume.json").writeText(JSONObject().put("seriesId", title.id).put("seconds", saved.seconds).toString())
            scenario.onActivity { assertNotNull(it.window.decorView.findViewWithTag<View>("series-detail")) }
            shot("series-detail-resume")
            report("save", JSONObject().put("seriesId", title.id).put("videoId", selected.videoId).put("savedSeconds", saved.seconds)
                .put("pauseStable", true).put("fullscreenViewport", true).put("overlayAutoHide", true).put("captionsOff", true))
        }
    }

    /** Run after force-stopping the QA app between instrumentation invocations. */
    @Test fun resumeAfterProcessRestartThenRestartAndNaturalNext() {
        val record = JSONObject(File(context.filesDir, "cinema-real-resume.json").readText())
        assertEquals(title.id, record.getString("seriesId"))
        val saved = record.getDouble("seconds")
        ActivityScenario.launch(MainActivity::class.java).use { home ->
            SystemClock.sleep(700)
            home.onActivity { assertNotNull(it.window.decorView.findViewWithTag<View>("resume-series")) }
        }
        ActivityScenario.launch(IranianSeriesActivity::class.java).use { scenario ->
            startEpisode(scenario)
            waitFor { state(scenario).optInt("state") == 1 }
            val resumed = state(scenario).getDouble("seconds")
            assertEquals(saved, resumed, 6.0)
            assertCaptionsOff(scenario)
            report("resume", JSONObject().put("savedSeconds", saved).put("resumedSeconds", resumed).put("captionsOff", true))
            // Restart through an actual D-pad-selected action.
            key(KeyEvent.KEYCODE_DPAD_CENTER)
            scenario.onActivity { it.window.decorView.findViewWithTag<View>("series-restart").requestFocus() }
            key(KeyEvent.KEYCODE_DPAD_CENTER)
            waitFor { state(scenario).optInt("state") == 1 && state(scenario).optDouble("seconds") < 15 }
            val duration = state(scenario).getDouble("duration")
            assertTrue("Full-length episode", duration > 2000)
            evaluate(scenario, "player.seekTo(player.getDuration() - 2, true); true")
            waitFor { SeriesProgress(context).position(title, selected)?.completed == true }
            // Natural completion now advances itself; never press Next and accidentally skip twice.
            waitFor { state(scenario).optString("videoId") == title.episodes[1].videoId && state(scenario).optInt("state") == 1 }
            assertCaptionsOff(scenario)
            key(KeyEvent.KEYCODE_BACK)
            scenario.onActivity { it.window.decorView.findViewWithTag<View>("series-all-episodes").requestFocus() }
            key(KeyEvent.KEYCODE_DPAD_CENTER)
            shot("episode-grid")
            report("completion", JSONObject().put("restartedAtBeginning", true).put("naturalEndAfterSeek", true)
                .put("nextVideoId", title.episodes[1].videoId).put("nextCaptionsOff", true))
        }
    }

    @Test fun comparePublishedPlayerOnSameVideo() {
        @Suppress("DEPRECATION") val version = context.packageManager.getPackageInfo(context.packageName, 0).versionCode
        assertEquals("Only the old QA counterpart for this diagnostic", 22, version)
        ActivityScenario.launch(IranianSeriesActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                IranianSeriesActivity::class.java.getDeclaredMethod("play", IranianSeries::class.java,
                    Episode::class.java, Boolean::class.javaPrimitiveType, Boolean::class.javaPrimitiveType)
                    .apply { isAccessible = true }.invoke(activity, title, selected, false, false)
            }
            var unavailable = false
            waitFor {
                scenario.onActivity { unavailable = IranianSeriesActivity::class.java.getDeclaredField("unavailable")
                    .apply { isAccessible = true }.getBoolean(it) }
                unavailable || state(scenario).optInt("state") == 1
            }
            report("old-player-comparison", JSONObject().put("versionCode", version).put("seriesId", title.id)
                .put("videoId", selected.videoId).put("unavailable", unavailable).put("playerState", state(scenario)))
        }
    }

    private fun startEpisode(scenario: ActivityScenario<IranianSeriesActivity>) {
        scenario.onActivity { activity ->
            IranianSeriesActivity::class.java.getDeclaredMethod("showEpisodes", IranianSeries::class.java, String::class.java)
                .apply { isAccessible = true }.invoke(activity, title, null)
        }
        instrumentation.waitForIdleSync()
        SystemClock.sleep(500)
        scenario.onActivity { activity ->
            val card = activity.window.decorView.findViewWithTag<View>("series-featured-episode")
            assertNotNull("Compact episode card exists", card)
            assertTrue("Episode card takes remote focus", card.requestFocus())
            assertTrue("Series window is ready for remote input", activity.window.decorView.hasWindowFocus())
        }
        key(KeyEvent.KEYCODE_DPAD_CENTER)
        scenario.onActivity { assertNotNull("Remote OK started the actual player", it.window.decorView.findViewWithTag<View>("series-playback")) }
    }
    private fun player(activity: IranianSeriesActivity) = IranianSeriesActivity::class.java.getDeclaredField("player")
        .apply { isAccessible = true }.get(activity) as YouTubePlayer
    private fun evaluate(scenario: ActivityScenario<IranianSeriesActivity>, js: String): String {
        var result = "null"; val latch = CountDownLatch(1)
        scenario.onActivity { player(it).view.evaluateJavascript(js) { value -> result = value; latch.countDown() } }
        check(latch.await(5, TimeUnit.SECONDS)) { "Official API query timed out" }
        return result
    }
    private fun state(scenario: ActivityScenario<IranianSeriesActivity>): JSONObject =
        runCatching { JSONObject(evaluate(scenario, "episodeProgress()")) }.getOrDefault(JSONObject())
    private fun assertCaptionsOff(scenario: ActivityScenario<IranianSeriesActivity>) {
        assertEquals("false", evaluate(scenario, "subtitles"))
        // getOption('captions', 'track') can retain metadata after unload and is not a
        // documented visibility API. Report it as a diagnostic, never a false visibility claim.
        instrumentation.sendStatus(2, Bundle().apply { putString("captionDiagnostic", evaluate(scenario,
            "JSON.stringify({modules: player.getOptions(), track: player.getOption('captions', 'track') || null})")) })
        scenario.onActivity { activity ->
            assertTrue(YouTubePlayer::class.java.getDeclaredField("suppressEpisodeCaptions").apply { isAccessible = true }.getBoolean(player(activity)))
        }
    }
    private fun waitFor(predicate: () -> Boolean) {
        val end = SystemClock.elapsedRealtime() + 45000
        while (SystemClock.elapsedRealtime() < end) { if (predicate()) return; SystemClock.sleep(300) }
        error("Official YouTube playback state did not arrive")
    }
    private fun key(code: Int) { instrumentation.sendKeyDownUpSync(code); instrumentation.waitForIdleSync(); SystemClock.sleep(250) }
    private fun shot(name: String) {
        val bitmap = instrumentation.uiAutomation.takeScreenshot() ?: error("Screenshot unavailable")
        val dir = File(context.filesDir, "cinematic-checks").apply { mkdirs() }
        File(dir, "real-$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
    private fun report(stage: String, data: JSONObject) {
        data.put("stage", stage).put("physicalDevice", false)
        instrumentation.sendStatus(2, Bundle().apply { putString("playbackEvidence", data.toString()) })
    }
}
