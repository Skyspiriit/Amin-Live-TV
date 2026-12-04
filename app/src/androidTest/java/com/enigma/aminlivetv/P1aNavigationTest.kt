package com.enigma.aminlivetv

import android.os.Build
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.EditText
import android.widget.GridView
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
@android.annotation.TargetApi(30)
class P1aNavigationTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private val args get() = InstrumentationRegistry.getArguments()
    @Before fun isolate() {
        assertEquals("com.enigma.aminlivetv.captions.qa", context.packageName)
        assertTrue(BuildConfig.DEBUG)
        check(Build.HARDWARE in setOf("ranchu", "goldfish")) { "Golden task permits emulator testing only" }
        instrumentation.setInTouchMode(false)
        // All state belongs to this task's separate QA package, never the family's installation.
        context.getSharedPreferences("channel-health",0).edit().clear().commit()
        context.getSharedPreferences("appearance", 0).edit().putString("theme", "cinema")
            .putBoolean("intro-animation", false).putBoolean("intro-sound", false).commit()
    }

    @Test fun remoteEntryEnglishTypingClearAndBackRestoreHomeFocus() {
        ActivityScenario.launch(MainActivity::class.java).use { s ->
            openSearch(s)
            instrumentation.sendStringSync("irib")
            idle()
            s.onActivity { assertTrue(results(it).isNotEmpty()); assertTrue(results(it).all { c -> c.englishName?.contains("IRIB") == true || c.id.contains("irib") }) }
            s.onActivity { find(it, "live-search-clear").requestFocus() }
            idle()
            key(KeyEvent.KEYCODE_DPAD_CENTER)
            s.onActivity { assertEquals("", (find(it,"live-search-input") as EditText).text.toString()); assertTrue(results(it).size > 10) }
            key(KeyEvent.KEYCODE_BACK)
            s.onActivity { assertNotNull(it.window.decorView.findViewWithTag<View>("cinematic-home")); assertEquals("live-search",it.currentFocus?.tag) }
        }
    }

    @Test fun persianVariantsEmptyStateAndHealthPolicy() {
        val channel = CatalogueStore(context).load().channels.single { it.id == "tv1" }
        val prefs = context.getSharedPreferences("channel-health",0)
        val old = prefs.getString(channel.id,null)
        val state = JSONObject().put("sources",channel.sourceSet).put("state","UNAVAILABLE")
            .put("next",System.currentTimeMillis()+86_400_000)
        prefs.edit().putString(channel.id,state.toString()).commit()
        try { ActivityScenario.launch(MainActivity::class.java).use { s ->
            openSearch(s)
            query(s,"شَبكه سه")
            s.onActivity { assertTrue(results(it).any { c -> c.id=="tv3" }) }
            query(s,"IRIB TV1")
            s.onActivity { assertTrue(results(it).none { c -> c.id=="tv1" }) }
            query(s,"zzzzmissingchannel")
            s.onActivity { assertTrue(results(it).isEmpty()); assertTrue(all(it.window.decorView).filterIsInstance<TextView>().any { v -> v.isShown && v.text==context.getString(R.string.search_empty) }) }
            shot("search-empty")
            key(KeyEvent.KEYCODE_BACK)
        }} finally {prefs.edit().apply {if(old==null)remove(channel.id) else putString(channel.id,old)}.commit()}
    }

    @Test fun keyboardOpensByRemoteBackReturnsToResultsThenExits() {
        ActivityScenario.launch(MainActivity::class.java).use { s ->
            openSearch(s)
            key(KeyEvent.KEYCODE_DPAD_CENTER)
            SystemClock.sleep(1200)
            var ime=false
            s.onActivity { ime=it.window.decorView.rootWindowInsets?.isVisible(WindowInsets.Type.ime())==true }
            assertTrue("TV keyboard should be shown",ime)
            shot("search-keyboard")
            key(KeyEvent.KEYCODE_BACK)
            s.onActivity { assertNotNull(it.window.decorView.findViewWithTag<View>("live-search-screen")); assertTrue(find(it,"live-search-results").hasFocus()) }
            key(KeyEvent.KEYCODE_BACK)
            s.onActivity { assertNotNull(it.window.decorView.findViewWithTag<View>("cinematic-home")) }
        }
    }

    @Test fun categorySearchBackRestoresCategoryAndSelectedChannel() {
        ActivityScenario.launch(MainActivity::class.java).use { s ->
            s.onActivity { all(it.window.decorView).first { v -> v.isClickable && v.contentDescription==context.getString(R.string.news) }.requestFocus() }
            key(KeyEvent.KEYCODE_DPAD_CENTER)
            // A preceding playback trial legitimately preserves a lower-row news selection.
            // Seed a non-first top-row item for this Up-to-search route, rather than assuming
            // that an older remembered position was lost. Production preferences are untouched.
            s.onActivity { activity ->
                all(activity.window.decorView).filterIsInstance<GridView>().single().apply {
                    requestFocus(); setSelection(minOf(2, count - 1))
                }
            }
            idle()
            var id=""
            s.onActivity { id=((all(it.window.decorView).filterIsInstance<GridView>().single()).selectedItem as Channel).id }
            key(KeyEvent.KEYCODE_DPAD_UP)
            key(KeyEvent.KEYCODE_DPAD_CENTER)
            query(s,"news")
            key(KeyEvent.KEYCODE_BACK)
            s.onActivity { assertNotNull(it.window.decorView.findViewWithTag<View>("cinematic-grid")); assertEquals(id,(all(it.window.decorView).filterIsInstance<GridView>().single().selectedItem as Channel).id) }
        }
    }

    @Test fun playbackBackRetainsQueryAndNativeNextPreviousDirection() {
        P1aFixtureServer(instrumentation.context.assets.open("p1a-fixture.mp4").use{it.readBytes()}).use { server ->
        ActivityScenario.launch(MainActivity::class.java).use { s ->
            s.onActivity { activity ->
                val type=MainActivity::class.java
                (type.getDeclaredField("monitor").apply{isAccessible=true}.get(activity) as ChannelMonitor).setEnabled(false)
                val field=type.getDeclaredField("catalogue").apply{isAccessible=true}
                val c=field.get(activity) as Catalogue
                field.set(activity,c.copy(channels=c.channels.map { channel ->
                    if(channel.id in setOf("tv1","tv2"))channel.copy(streams=listOf(Stream(server.base+"/ok.mp4","progressive",1),Stream(server.base+"/bad.mp4","progressive",2)))else channel
                }))
            }
            openSearch(s);query(s,"IRIB TV")
            s.onActivity { val g=find(it,"live-search-results") as GridView;g.requestFocus();g.setSelection(results(it).indexOfFirst { c -> c.id=="tv1" }) }
            idle()
            key(KeyEvent.KEYCODE_DPAD_CENTER)
            s.onActivity { assertNotNull("Selected search result must enter the native player",it.window.decorView.findViewWithTag<View>("native-player")) }
            key(KeyEvent.KEYCODE_DPAD_DOWN)
            s.onActivity { assertTrue(all(it.window.decorView).filterIsInstance<TextView>().any { v -> v.text=="شبکه دو" }) }
            key(KeyEvent.KEYCODE_DPAD_UP)
            key(KeyEvent.KEYCODE_BACK)
            s.onActivity { assertEquals("IRIB TV",(find(it,"live-search-input") as EditText).text.toString()); assertEquals("tv1",((find(it,"live-search-results") as GridView).selectedItem as Channel).id) }
            shot("search-return-from-playback")
        }}
    }

    @Test fun sourcePickerIsRemoteDrivenAndContainsNoTechnicalUrls() {
        P1aFixtureServer(instrumentation.context.assets.open("p1a-fixture.mp4").use{it.readBytes()}).use { server ->
        ActivityScenario.launch(MainActivity::class.java).use { s ->
            s.onActivity { activity ->
                val type=MainActivity::class.java
                (type.getDeclaredField("monitor").apply{isAccessible=true}.get(activity) as ChannelMonitor).setEnabled(false)
                val field=type.getDeclaredField("catalogue").apply{isAccessible=true}
                val c=field.get(activity) as Catalogue
                field.set(activity,c.copy(channels=c.channels.map { channel ->
                    if(channel.id=="tv1")channel.copy(streams=listOf(Stream(server.base+"/ok.mp4","progressive",1),Stream(server.base+"/bad.mp4","progressive",2)))else channel
                }))
            }
            openSearch(s);query(s,"IRIB TV1")
            s.onActivity { find(it,"live-search-results").requestFocus() }
            idle()
            key(KeyEvent.KEYCODE_DPAD_CENTER)
            s.onActivity { assertNotNull(it.window.decorView.findViewWithTag<View>("native-player")) }
            key(KeyEvent.KEYCODE_MENU)
            val text=instrumentation.uiAutomation.rootInActiveWindow?.let { accessibility(it) }.orEmpty()
            shot("source-picker")
            assertTrue("Expected source picker, got: $text",text.contains("منبع"));assertFalse(text.contains("https://"));assertFalse(text.contains("m3u8"))
            key(KeyEvent.KEYCODE_DPAD_CENTER)
            key(KeyEvent.KEYCODE_BACK)
            s.onActivity { assertNotNull(it.window.decorView.findViewWithTag<View>("live-search-screen")) }
        }}
    }

    private fun openSearch(s: ActivityScenario<MainActivity>) { idle();s.onActivity {find(it,"live-search").requestFocus()};key(KeyEvent.KEYCODE_DPAD_CENTER);s.onActivity {assertNotNull(it.window.decorView.findViewWithTag<View>("live-search-screen"))} }
    private fun query(s:ActivityScenario<MainActivity>,q:String){s.onActivity {(find(it,"live-search-input") as EditText).setText(q)};idle()}
    private fun results(a:MainActivity):List<Channel>{val g=find(a,"live-search-results") as GridView;return (0 until g.count).map {g.getItemAtPosition(it) as Channel}}
    private fun find(a:MainActivity,tag:Any)=a.window.decorView.findViewWithTag<View>(tag)?:error("Missing $tag")
    private fun all(v:View):List<View> = listOf(v)+if(v is ViewGroup)(0 until v.childCount).flatMap {all(v.getChildAt(it))}else emptyList()
    private fun idle(){instrumentation.waitForIdleSync();SystemClock.sleep(250)}
    private fun key(code:Int){instrumentation.sendKeyDownUpSync(code);idle()}
    private fun accessibility(n:android.view.accessibility.AccessibilityNodeInfo):String=listOfNotNull(n.text,n.contentDescription).joinToString(" ")+(0 until n.childCount).joinToString(" "){n.getChild(it)?.let(::accessibility).orEmpty()}
    private fun shot(name:String){val b=instrumentation.uiAutomation.takeScreenshot()?:return;val dir=File(context.filesDir,"p1a-checks").apply{mkdirs()};val prefix=args.getString("capturePrefix","tv");require(prefix.matches(Regex("[a-zA-Z0-9-]+")));File(dir,"$prefix-$name.png").outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}
}
