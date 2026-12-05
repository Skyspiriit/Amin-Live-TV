package com.enigma.aminlivetv

import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.view.FrameMetrics
import android.view.KeyEvent
import android.view.View
import android.view.Window
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

/** Matched before/after workload, emulator only. No instrumentation hook in the release app. */
@RunWith(AndroidJUnit4::class)
class GoldenBenchmarkTest {
    private val instrumentation=InstrumentationRegistry.getInstrumentation()
    private val context get()=instrumentation.targetContext
    @Before fun safety(){
        assertEquals("com.enigma.aminlivetv.captions.qa",context.packageName)
        assertTrue(BuildConfig.DEBUG && Build.HARDWARE in setOf("ranchu","goldfish"))
        instrumentation.setInTouchMode(false)
    }

    @Test fun prepareMatchedHomeState(){
        context.getSharedPreferences("appearance",0).edit().putString("theme","cinema")
            .putBoolean("intro-animation",false).putBoolean("intro-sound",false).commit()
        // Only this disposable QA package is cleared; production data is inaccessible here.
        for(name in listOf("viewing","iranian-series-progress"))context.getSharedPreferences(name,0).edit().clear().commit()
        val now=System.currentTimeMillis();val edit=context.getSharedPreferences("channel-health",0).edit().clear()
        for(c in CatalogueStore(context).load().channels.filter{it.streams.isNotEmpty()}){
            edit.putString(c.id,JSONObject().put("sources",c.sourceSet).put("state","AVAILABLE")
                .put("checked",now).put("next",now+7*86_400_000L).toString())
        }
        assertTrue(edit.commit())
    }

    @Test fun measureHomeFocusNavigation(){
        val thread=HandlerThread("Golden-frame-observer").apply{start()}
        val frames=LongArray(4096);val count=AtomicInteger();val lost=AtomicInteger()
        val listener=Window.OnFrameMetricsAvailableListener { _, metrics, dropped ->
            lost.addAndGet(dropped)
            if(metrics.getMetric(FrameMetrics.FIRST_DRAW_FRAME)==0L){
                val slot=count.getAndIncrement()
                if(slot<frames.size)frames[slot]=metrics.getMetric(FrameMetrics.TOTAL_DURATION)
            }
        }
        val latencies=LongArray(50);var width=0;var height=0;var refresh=60f
        try{ActivityScenario.launch(MainActivity::class.java).use{s->
            SystemClock.sleep(900)
            s.onActivity{a->
                a.window.decorView.findViewWithTag<View>(Category.DOMESTIC).requestFocus()
                width=a.window.decorView.width;height=a.window.decorView.height
                @Suppress("DEPRECATION") val display=a.windowManager.defaultDisplay
                refresh=display.refreshRate
                a.window.addOnFrameMetricsAvailableListener(listener,Handler(thread.looper))
            }
            SystemClock.sleep(350)
            for(i in latencies.indices){
                val start=SystemClock.elapsedRealtimeNanos()
                instrumentation.sendKeyDownUpSync(if(i%2==0)KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT)
                s.onActivity{a->
                    latencies[i]=SystemClock.elapsedRealtimeNanos()-start
                    assertEquals(if(i%2==0)Category.NEWS else Category.DOMESTIC,a.currentFocus?.tag)
                }
                SystemClock.sleep(220) // Same settling interval for both 120 ms and 180 ms designs.
            }
            SystemClock.sleep(400)
            s.onActivity{it.window.removeOnFrameMetricsAvailableListener(listener)}
        }}finally{thread.quitSafely();thread.join(1500)}
        val values=frames.take(count.get().coerceAtMost(frames.size)).filter{it>0}.sorted()
        assertTrue("Window frame metrics unavailable",values.size>20)
        val sorted=latencies.sorted()
        fun percentile(list:List<Long>,fraction:Double)=list[((list.size-1)*fraction).toInt()]/1_000_000.0
        val result=JSONObject().put("api",Build.VERSION.SDK_INT).put("hardware",Build.HARDWARE)
            .put("physicalDevice",false).put("width",width).put("height",height).put("densityDpi",context.resources.displayMetrics.densityDpi)
            .put("refreshHz",refresh.toDouble()).put("theme","cinema").put("introDisabled",true).put("focusTransitions",latencies.size)
            .put("keyToFocusMedianMs",percentile(sorted,.5)).put("keyToFocusP90Ms",percentile(sorted,.9))
            .put("frameSamples",values.size).put("frameMedianMs",percentile(values,.5)).put("frameP95Ms",percentile(values,.95))
            .put("frameMaxMs",percentile(values,1.0)).put("framesOverRefreshBudget",values.count{it>1_000_000_000.0/refresh})
            .put("droppedMetricCallbacks",lost.get()).put("frameTimesNs",JSONArray(values))
        val dir=File(context.filesDir,"golden-checks").apply{mkdirs()}
        File(dir,"navigation.json").writeText(result.toString(2)+"\n")
        println("GOLDEN_BENCHMARK $result")
    }
}
