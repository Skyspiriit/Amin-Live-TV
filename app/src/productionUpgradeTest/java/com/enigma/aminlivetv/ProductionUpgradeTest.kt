package com.enigma.aminlivetv

import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.Bundle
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

/** Local opt-in source set only. This original-key-signed test APK is never published. */
@RunWith(AndroidJUnit4::class)
class ProductionUpgradeTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private val fromVersion get() = InstrumentationRegistry.getArguments().getString("fromVersionCode", "22").toInt()
    @Before fun isolate() {
        assumeTrue("Explicit original-app emulator upgrade trial required",
            InstrumentationRegistry.getArguments().getString("originalUpgrade") == "true")
        check(Build.HARDWARE in setOf("ranchu", "goldfish")) { "Physical-device instrumentation is forbidden" }
        assertEquals("com.enigma.aminlivetv", context.packageName)
        assertEquals(0, context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE)
    }
    @Test fun seedOldInstallation() {
        @Suppress("DEPRECATION") val version = context.packageManager.getPackageInfo(context.packageName, 0).versionCode
        assertEquals(fromVersion, version)
        context.getSharedPreferences("viewing", 0).edit().putString("watched-channel", "tv1")
            .putString("watched-category", "domestic").putString("category", "news")
            .putString("position-news", "dw-english").putString("release-test-marker", "preserve-viewing").commit()
        context.getSharedPreferences("appearance", 0).edit().putString("theme", "golden")
            .putBoolean("intro-animation", false).putBoolean("intro-sound", false).commit()
        val progress = JSONObject().put("seriesId", "hezartou").put("episodeId", "s1e1")
            .put("videoId", "D_VP8L4z0X0").put("seconds", 91.25).put("completed", false)
            .put("updated", System.currentTimeMillis())
        context.getSharedPreferences("iranian-series-progress", 0).edit().putString("hezartou/s1e1", progress.toString()).commit()
        context.getSharedPreferences("documentary-rounds", 0).edit().putLong("order", 42)
            .putLong("video:D_VP8L4z0X0", -42).putString("release-test-marker", "preserve-rounds").commit()
        context.getSharedPreferences("update", 0).edit().putString("release-test-marker", "preserve-update").commit()
        File(context.filesDir, "original-upgrade-seed").writeText("from:$fromVersion")
        evidence(JSONObject().put("seededVersionCode", version).put("syntheticDataOnly", true))
    }
    @Test fun verifyUpgradedInstallation() {
        assertEquals("from:$fromVersion", File(context.filesDir, "original-upgrade-seed").readText())
        @Suppress("DEPRECATION") val installed = context.packageManager.getPackageInfo(context.packageName, 0)
        @Suppress("DEPRECATION") assertEquals(BuildConfig.VERSION_CODE, installed.versionCode)
        assertEquals(BuildConfig.VERSION_NAME, installed.versionName)
        val viewing = context.getSharedPreferences("viewing", 0)
        assertEquals("preserve-viewing", viewing.getString("release-test-marker", null))
        assertEquals("tv1", viewing.getString("watched-channel", null))
        assertEquals("dw-english", viewing.getString("position-news", null))
        val saved = JSONObject(context.getSharedPreferences("iranian-series-progress", 0).getString("hezartou/s1e1", null)!!)
        assertEquals(91.25, saved.getDouble("seconds"), 0.0001)
        assertEquals("D_VP8L4z0X0", saved.getString("videoId"))
        assertEquals(-42L, context.getSharedPreferences("documentary-rounds", 0).getLong("video:D_VP8L4z0X0", 0))
        assertEquals("preserve-update", context.getSharedPreferences("update", 0).getString("release-test-marker", null))
        ActivityScenario.launch(MainActivity::class.java).use { scenario -> scenario.onActivity { activity ->
            assertNotNull(activity.window.decorView.findViewWithTag<android.view.View>("cinematic-home"))
            MainActivity::class.java.getDeclaredMethod("showThemePicker").apply { isAccessible = true }.invoke(activity)
            assertFalse(BuildConfig.DEBUG)
            if (Build.VERSION.SDK_INT >= 29) {
                assertTrue(android.view.inspector.WindowInspector.getGlobalWindowViews().none {
                    it.findViewWithTag<android.view.View>("live-captions-pair") != null
                })
            }
        } }
        val appearance = context.getSharedPreferences("appearance", 0)
        assertEquals("cinema", appearance.getString("theme", null))
        assertFalse(appearance.getBoolean("intro-animation", true)); assertFalse(appearance.getBoolean("intro-sound", true))
        evidence(JSONObject().put("fromVersionCode", fromVersion).put("toVersionCode", BuildConfig.VERSION_CODE).put("package", context.packageName)
            .put("inPlaceUpgrade", true).put("viewingPreserved", true).put("episodePositionSeconds", 91.25)
            .put("documentaryHistoryPreserved", true).put("introPreferencesPreserved", true)
            .put("themeMigratedAsExpected", true).put("physicalDevice", false))
    }
    private fun evidence(value: JSONObject) { instrumentation.sendStatus(2, Bundle().apply { putString("upgradeEvidence", value.toString()) }) }
}
