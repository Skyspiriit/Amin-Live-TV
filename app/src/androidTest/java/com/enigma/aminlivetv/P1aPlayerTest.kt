package com.enigma.aminlivetv

import android.os.Build
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicInteger

@OptIn(UnstableApi::class)
@RunWith(AndroidJUnit4::class)
class P1aPlayerTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    @Before fun isolate() {
        assertEquals("com.enigma.aminlivetv.p1a.qa",context.packageName)
        assertTrue(BuildConfig.DEBUG)
        check(Build.HARDWARE in setOf("ranchu","goldfish") || InstrumentationRegistry.getArguments().getString("allowPhysicalQa")=="true")
        context.getSharedPreferences("appearance",0).edit().putBoolean("intro-animation",false).putBoolean("intro-sound",false).commit()
        instrumentation.setInTouchMode(false)
    }
    private fun fixture() = P1aFixtureServer(instrumentation.context.assets.open("p1a-fixture.mp4").use{it.readBytes()})
    private fun channel(id:String,sources:List<Stream>)=Channel(id,"آزمایش منبع",setOf(Category.DOMESTIC),null,sources,Origin.SATELLITE,"verified",1)

    @Test fun automaticFailoverAndExplicitManualFailurePreserveSuccessfulPreference() {
        fixture().use { server -> ActivityScenario.launch(P1aProbeActivity::class.java).use { s ->
            val c=channel("p1a-fixture-auto",listOf(Stream(server.base+"/bad.mp4","progressive",1),Stream(server.base+"/ok.mp4","progressive",2)))
            context.getSharedPreferences("channel-health",0).edit().remove(c.id).commit()
            val history=ChannelHistory(context,ScanTimings(false));var p:LivePlayer?=null;val failure=AtomicInteger(0)
            s.onActivity { p=LivePlayer(it,it.playerView,history,{label,_->failure.set(label?:0)}, {}) ;p!!.select(c) }
            try {
                waitFor { var good=false;s.onActivity{good=p!!.playbackEvidence().let{e->e.confirmed&&e.videoFrames>0&&e.audioBuffers>0&&e.sourcePriority==2}};good }
                assertEquals(c.streams[1].key,history.forChannel(c,System.currentTimeMillis()).lastSource)
                val goodRequests=server.requests("/ok.mp4")
                s.onActivity { assertFalse(p!!.selectSource(99));assertTrue(p!!.selectSource(1)) }
                waitFor {failure.get()==R.string.source_failed}
                SystemClock.sleep(1800)
                assertEquals("Manual failure must not silently cycle to the good source",goodRequests,server.requests("/ok.mp4"))
                assertEquals(c.streams[1].key,history.forChannel(c,System.currentTimeMillis()).lastSource)
                assertEquals(c.streams[1].key,ChannelHistory(context,ScanTimings(false)).forChannel(c,System.currentTimeMillis()).lastSource)
                assertEquals(Availability.AVAILABLE,history.forChannel(c,System.currentTimeMillis()).availability)
                s.onActivity { assertTrue(p!!.selectSource(2)) }
                waitFor {var good=false;s.onActivity {good=p!!.playbackEvidence().let{e->e.confirmed&&e.audioBuffers>0&&e.sourcePriority==2}};good}
            }finally{s.onActivity{p?.close()}}
        }}
    }

    @Test fun unavailableEndpointCanRecoverByExplicitRetryWithoutChangingChannel() {
        fixture().use { server -> ActivityScenario.launch(P1aProbeActivity::class.java).use { s ->
            val c=channel("p1a-fixture-recovery",listOf(Stream(server.base+"/recovery.mp4","progressive",1)))
            context.getSharedPreferences("channel-health",0).edit().remove(c.id).commit()
            val history=ChannelHistory(context,ScanTimings(false));var p:LivePlayer?=null;val failure=AtomicInteger(0);var playedId:String?=null
            s.onActivity {p=LivePlayer(it,it.playerView,history,{label,_->failure.set(label?:0)}, {playedId=it.id});p!!.select(c)}
            try {
                waitFor{failure.get()==R.string.all_sources_failed}
                s.onActivity {assertTrue(p!!.alternativeSources().isEmpty())}
                assertNull(history.forChannel(c,System.currentTimeMillis()).lastSource)
                server.recovered=true
                s.onActivity{p!!.retry()}
                waitFor {var good=false;s.onActivity{good=p!!.playbackEvidence().let{e->e.confirmed&&e.audioBuffers>0&&e.videoFrames>0}};good}
                assertEquals(c.id,playedId)
                assertEquals(c.streams.single().key,history.forChannel(c,System.currentTimeMillis()).lastSource)
            }finally{s.onActivity{p?.close()}}
        }}
    }

    @Test fun failedPlayerOffersRemoteSourcePickerAndRecoversWithoutLeakingUrls() {
        fixture().use { server -> ActivityScenario.launch(MainActivity::class.java).use { s ->
            val c=channel("p1a-fixture-ui",listOf(Stream(server.base+"/recovery.mp4","progressive",1),Stream(server.base+"/bad.mp4","progressive",2)))
            s.onActivity { activity ->
                MainActivity::class.java.getDeclaredField("currentList").apply{isAccessible=true}.set(activity,listOf(c))
                MainActivity::class.java.getDeclaredMethod("beginPlayback",Int::class.javaPrimitiveType).apply{isAccessible=true}.invoke(activity,0)
            }
            waitFor {var visible=false;s.onActivity{visible=it.window.decorView.findViewWithTag<View>("player-failure-actions")?.isShown==true};visible}
            s.onActivity{assertEquals("retry-source",it.currentFocus?.tag)}
            key(KeyEvent.KEYCODE_DPAD_LEFT)
            s.onActivity{assertEquals("alternative-source",it.currentFocus?.tag)}
            key(KeyEvent.KEYCODE_DPAD_CENTER)
            val text=instrumentation.uiAutomation.rootInActiveWindow?.let(::accessibility).orEmpty()
            assertTrue(text.contains("منبع"));assertFalse(text.contains("127.0.0.1"));assertFalse(text.contains("mp4"))
            server.recovered=true
            key(KeyEvent.KEYCODE_DPAD_CENTER)
            waitFor {context.getSharedPreferences("viewing",0).getString("watched-channel",null)==c.id}
            s.onActivity{assertFalse(it.window.decorView.findViewWithTag<View>("player-failure-actions")?.isShown==true)}
            key(KeyEvent.KEYCODE_BACK)
            s.onActivity{assertNotNull(it.window.decorView.findViewWithTag<View>("cinematic-grid"))}
        }}
    }

    private fun waitFor(predicate:()->Boolean){val end=SystemClock.elapsedRealtime()+35000;while(SystemClock.elapsedRealtime()<end){if(predicate())return;SystemClock.sleep(250)};error("Timed out waiting for expected playback state")}
    private fun key(code:Int){instrumentation.sendKeyDownUpSync(code);instrumentation.waitForIdleSync();SystemClock.sleep(250)}
    private fun accessibility(n:android.view.accessibility.AccessibilityNodeInfo):String=listOfNotNull(n.text,n.contentDescription).joinToString(" ")+(0 until n.childCount).joinToString(" "){n.getChild(it)?.let(::accessibility).orEmpty()}
}
