package com.enigma.aminlivetv

import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import androidx.annotation.OptIn
import androidx.lifecycle.Lifecycle
import androidx.media3.common.util.UnstableApi
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Actual decoded licensed test media exercises the real Activity/store, not YouTube availability. */
@OptIn(UnstableApi::class)
@RunWith(AndroidJUnit4::class)
class P3aSeriesPlaybackTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private val title get() = CatalogueStore(context).load().iranianSeries.first { it.id == "hezartou" }
    @Before fun isolate() {
        check(BuildConfig.DEBUG && context.packageName.endsWith(".qa") && Build.HARDWARE in setOf("ranchu", "goldfish"))
        instrumentation.setInTouchMode(false)
        context.getSharedPreferences("appearance", 0).edit().putBoolean("intro-animation", false).commit()
        title.episodes.forEach { SeriesProgress(context).clear(title, it) }
    }
    @Test fun naturalCompletionAutoplaysOnceInOrderWithSavedNextPositionAndCaptionsOff() = fixture { s ->
        SeriesProgress(context).save(title, title.episodes[1], 7.25, false)
        start(s, title.episodes[0])
        ready(s)
        s.onActivity { assertFalse(it.fixtures.last().captionsRequested); nearEnd(it.fixtures.last()) }
        waitFor(s) { it.fixtures.size == 2 && it.fixtures.last().engine.isPlaying }
        s.onActivity {
            assertEquals(title.episodes[1].id, it.fixtures.last().selected.id)
            assertEquals(7.25, it.fixtures.last().startedAt, .001)
            assertFalse(it.fixtures.last().captionsRequested)
            // Stale duplicate ENDED from the old video must not advance the new episode.
            sample(it, EpisodePlayback(title.episodes[0].videoId, 0, 45.0, 45.0))
        }
        SystemClock.sleep(1300)
        s.onActivity { assertEquals(2, it.fixtures.size) }
        assertTrue(SeriesProgress(context).position(title, title.episodes[0])!!.completed)
    }
    @Test fun backStopPauseAndBackgroundKeepEpisodeAndAccuratePositionAcrossRecreation() = fixture { s ->
        SeriesProgress(context).save(title, title.episodes[0], 5.25, false)
        start(s, title.episodes[0]); ready(s)
        key(KeyEvent.KEYCODE_MEDIA_PAUSE)
        var paused = 0L
        s.onActivity { paused = it.fixtures.last().engine.currentPosition; assertFalse(it.fixtures.last().engine.playWhenReady) }
        SystemClock.sleep(1600)
        s.onActivity { assertEquals(1, it.fixtures.size); assertEquals(paused, it.fixtures.last().engine.currentPosition) }
        key(KeyEvent.KEYCODE_BACK)
        s.onActivity { assertNotNull(it.window.decorView.findViewWithTag<View>("series-detail")) }
        val saved = SeriesProgress(context).position(title, title.episodes[0])!!
        assertEquals(paused / 1000.0, saved.seconds, .05)
        assertFalse(saved.completed)
        s.recreate()
        start(s, title.episodes[0]); ready(s)
        s.onActivity { assertEquals(saved.seconds, it.fixtures.last().startedAt, .001); assertFalse(it.fixtures.last().captionsRequested) }
        s.moveToState(Lifecycle.State.CREATED)
        SystemClock.sleep(1200)
        s.moveToState(Lifecycle.State.RESUMED)
        s.onActivity { assertEquals(1, it.fixtures.size); assertFalse(it.fixtures.last().engine.playWhenReady) }
        key(KeyEvent.KEYCODE_MEDIA_STOP)
        SystemClock.sleep(1200)
        s.onActivity { assertEquals(1, it.fixtures.size); assertNotNull(it.window.decorView.findViewWithTag<View>("series-detail")) }
        val persisted = SeriesProgress(context).position(title, title.episodes[0])!!
        java.io.File(context.filesDir, "p3a-process-resume.json").writeText(org.json.JSONObject()
            .put("seriesId", title.id).put("episodeId", title.episodes[0].id)
            .put("seconds", persisted.seconds).put("pid", android.os.Process.myPid()).toString())
    }
    @Test fun manualExitWinsOverAnEndedSampleAndFinalEpisodeNeverWraps() = fixture { s ->
        start(s, title.episodes[0]); ready(s)
        s.onActivity { a ->
            // Queue an end and exit within the same UI turn, before the posted autoplay runs.
            sample(a, EpisodePlayback(title.episodes[0].videoId, 0, 45.0, 45.0))
            a.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_STOP))
            a.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_STOP))
        }
        SystemClock.sleep(1300)
        s.onActivity { assertEquals(1, it.fixtures.size); assertNotNull(it.window.decorView.findViewWithTag<View>("series-detail")) }
        start(s, title.episodes.last()); ready(s)
        s.onActivity { nearEnd(it.fixtures.last()) }
        waitFor(s) { SeriesProgress(context).position(title, title.episodes.last())?.completed == true }
        s.onActivity { assertEquals(2, it.fixtures.size); assertEquals(title.episodes.last().id, it.fixtures.last().selected.id) }
    }
    private fun fixture(block: (ActivityScenario<P3aSeriesFixtureActivity>) -> Unit) {
        P1aFixtureServer(instrumentation.context.assets.open("cinema-4x3.mp4").use { it.readBytes() }).use { server ->
            val intent = Intent(context, P3aSeriesFixtureActivity::class.java).putExtra("fixtureUrl", server.base + "/ok.mp4")
            ActivityScenario.launch<P3aSeriesFixtureActivity>(intent).use(block)
        }
    }
    private fun start(s: ActivityScenario<P3aSeriesFixtureActivity>, episode: Episode) {
        s.onActivity { IranianSeriesActivity::class.java.getDeclaredMethod("play", IranianSeries::class.java, Episode::class.java,
            Boolean::class.javaPrimitiveType, Boolean::class.javaPrimitiveType).apply { isAccessible = true }
            .invoke(it, title, episode, false, false) }
    }
    private fun sample(a: IranianSeriesActivity, sample: EpisodePlayback) {
        IranianSeriesActivity::class.java.getDeclaredMethod("recordSample", EpisodePlayback::class.java,
            Boolean::class.javaPrimitiveType).apply { isAccessible = true }.invoke(a, sample, false)
    }
    private fun nearEnd(p: FixtureEpisodePlayer) { p.engine.seekTo(p.engine.duration - 350) }
    private fun ready(s: ActivityScenario<P3aSeriesFixtureActivity>) = waitFor(s) {
        it.fixtures.last().engine.let { player -> player.isPlaying && player.duration > 10000 &&
            (player.videoDecoderCounters?.renderedOutputBufferCount ?: 0) > 3 &&
            (player.audioDecoderCounters?.renderedOutputBufferCount ?: 0) > 3 }
    }
    private fun waitFor(s: ActivityScenario<P3aSeriesFixtureActivity>, predicate: (P3aSeriesFixtureActivity) -> Boolean) {
        val deadline = SystemClock.elapsedRealtime() + 30000
        while (SystemClock.elapsedRealtime() < deadline) {
            var ok = false; s.onActivity { ok = predicate(it) }; if (ok) return
            SystemClock.sleep(150)
        }
        error("Timed out waiting for fixture playback")
    }
    private fun key(code: Int) { instrumentation.sendKeyDownUpSync(code); instrumentation.waitForIdleSync(); SystemClock.sleep(200) }
}
