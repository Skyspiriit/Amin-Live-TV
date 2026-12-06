package com.enigma.aminlivetv

import android.content.Intent
import android.os.Build
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Run separately AFTER force-stop; do not include in the normal suite that clears QA bookmarks. */
@RunWith(AndroidJUnit4::class)
@OptIn(UnstableApi::class)
class P3aProcessResumeTest {
    @Test fun persistedBookmarkReopensInANewProcessWithCaptionsOff() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        check(BuildConfig.DEBUG && context.packageName.endsWith(".qa") && Build.HARDWARE in setOf("ranchu", "goldfish"))
        val record = JSONObject(File(context.filesDir, "p3a-process-resume.json").readText())
        assertNotEquals("Must be a fresh process", record.getInt("pid"), android.os.Process.myPid())
        val title = CatalogueStore(context).load().iranianSeries.single { it.id == record.getString("seriesId") }
        val episode = title.episodes.single { it.id == record.getString("episodeId") }
        assertEquals(record.getDouble("seconds"), SeriesProgress(context).position(title, episode)!!.seconds, .001)
        P1aFixtureServer(instrumentation.context.assets.open("cinema-4x3.mp4").use { it.readBytes() }).use { server ->
            val intent = Intent(context, P3aSeriesFixtureActivity::class.java).putExtra("fixtureUrl", server.base + "/ok.mp4")
            ActivityScenario.launch<P3aSeriesFixtureActivity>(intent).use { s ->
                s.onActivity { IranianSeriesActivity::class.java.getDeclaredMethod("play", IranianSeries::class.java, Episode::class.java,
                    Boolean::class.javaPrimitiveType, Boolean::class.javaPrimitiveType).apply { isAccessible = true }
                    .invoke(it, title, episode, false, false) }
                val deadline = SystemClock.elapsedRealtime() + 20000
                var playing = false
                while (SystemClock.elapsedRealtime() < deadline && !playing) {
                    s.onActivity { playing = it.fixtures.last().engine.isPlaying }
                    SystemClock.sleep(150)
                }
                assertTrue("Actual fixture playback resumed", playing)
                s.onActivity {
                    assertEquals(record.getDouble("seconds"), it.fixtures.last().startedAt, .001)
                    assertFalse(it.fixtures.last().captionsRequested)
                }
            }
        }
    }
}
