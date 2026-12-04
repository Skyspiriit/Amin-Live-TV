package com.enigma.aminlivetv

import android.os.Build
import android.os.SystemClock
import android.util.Base64
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.security.MessageDigest
import java.time.Instant
import java.util.concurrent.atomic.AtomicInteger

/** Opt-in, bounded, real Media3 A/V measurements. A failing source is a report result, not a pass. */
@OptIn(UnstableApi::class)
@RunWith(AndroidJUnit4::class)
class P1aLiveAuditTest {
    @Test fun collectIndependentPortugalPlaybackEvidence() {
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        val context=instrumentation.targetContext
        val args=InstrumentationRegistry.getArguments()
        val encoded=args.getString("auditSources")
        assumeTrue("Explicit audit source batch required",encoded!=null)
        assertEquals("com.enigma.aminlivetv.captions.qa",context.packageName)
        assertTrue(BuildConfig.DEBUG)
        val physical=Build.HARDWARE !in setOf("ranchu","goldfish")
        assertFalse("Golden task permits emulator testing only", physical)
        val sources=JSONArray(String(Base64.decode(encoded,Base64.DEFAULT),Charsets.UTF_8))
        require(sources.length() in 1..10)
        val country=runCatching {
            val c=URI("https://ipapi.co/country/").toURL().openConnection() as HttpURLConnection
            try{c.connectTimeout=6000;c.readTimeout=6000;c.inputStream.use{it.readLimited(16).toString(Charsets.UTF_8).trim()}}finally{c.disconnect()}
        }.getOrNull()?.takeIf{it.matches(Regex("[A-Z]{2}"))} ?: runCatching {
            val c=URI("https://www.cloudflare.com/cdn-cgi/trace").toURL().openConnection() as HttpURLConnection
            try{c.connectTimeout=6000;c.readTimeout=6000;c.inputStream.use{it.readLimited(4096).toString(Charsets.UTF_8)}.lineSequence().firstOrNull{it.startsWith("loc=")}?.removePrefix("loc=")}
            finally{c.disconnect()}
        }.getOrNull()
        val report=JSONArray()
        val directory=File(context.filesDir,"p1a-checks").apply{mkdirs()}
        for(index in 0 until sources.length()){
            val source=sources.getJSONObject(index)
            val url=source.getString("url")
            val uri=URI(url)
            require(uri.scheme=="https"&&uri.userInfo==null&&uri.rawQuery==null)
            require(listOf("telewebion.ir","persiana.live","trt.com.tr","getaj.net","presstv.ir").any{uri.host==it||uri.host.endsWith(".$it")} ||
                uri.host in setOf("dwamdstream102.akamaized.net", "static.france24.com", "f24hls-i.akamaihd.net"))
            val id=source.getString("id");require(id.matches(Regex("[a-z0-9_-]{1,60}")))
            val result=JSONObject().put("id",id).put("urlSha256",MessageDigest.getInstance("SHA-256").digest(url.toByteArray()).joinToString(""){"%02x".format(it)})
                .put("player","Amin TV LivePlayer / Media3 1.8.0").put("region",if(country=="PT")"Portugal" else JSONObject.NULL)
                .put("egressCountry",country?:JSONObject.NULL).put("regionCheck","ipapi country; Cloudflare trace loc fallback; no IP stored")
                .put("physicalDevice",physical).put("device",if(physical)"Xiaomi MiTV-AFKR0" else "Android TV emulator")
                .put("androidApi",Build.VERSION.SDK_INT).put("abi",Build.SUPPORTED_ABIS.first()).put("startedAt",Instant.now().toString())
            val channel=Channel("audit-$id",source.getString("name"),setOf(Category.NEWS),null,listOf(Stream(url,"hls",1)),Origin.SATELLITE,"unverified",0)
            val failure=AtomicInteger(0);var evidence=PlaybackEvidence(null,0,0,0,false,false);var playingMs=0L;var initialPosition:Long?=null
            var initialProgramme: Long? = null; var programme: Long? = null
            ActivityScenario.launch(P1aProbeActivity::class.java).use { scenario ->
                var player:LivePlayer?=null
                scenario.onActivity {player=LivePlayer(it,it.playerView,ChannelHistory(context,ScanTimings(false)),{label,_->failure.set(label?:0)},{});player!!.select(channel)}
                val end=SystemClock.elapsedRealtime()+50000;var previous=SystemClock.elapsedRealtime()
                try{
                    while(SystemClock.elapsedRealtime()<end){
                        SystemClock.sleep(250)
                        scenario.onActivity{evidence=player!!.playbackEvidence(); programme=player!!.captionClock().mediaMs}
                        val now=SystemClock.elapsedRealtime()
                        if(evidence.confirmed&&evidence.playing){playingMs+=(now-previous).coerceAtMost(600);if(initialPosition==null){initialPosition=evidence.positionMs;initialProgramme=programme}}
                        previous=now
                        if(playingMs>=20000&&evidence.videoFrames>=30&&evidence.audioBuffers>=10)break
                        if(failure.get() in setOf(R.string.all_sources_failed,R.string.no_source,R.string.source_failed))break
                    }
                    result.put("videoFrames",evidence.videoFrames).put("audioBuffers",evidence.audioBuffers).put("playedMs",playingMs)
                        .put("positionAdvanceMs",initialPosition?.let{evidence.positionMs-it}?:0)
                        .put("programmeAdvanceMs", initialProgramme?.let { first -> programme?.minus(first) } ?: JSONObject.NULL)
                        .put("error",if(playingMs>=20000&&evidence.videoFrames>=30&&evidence.audioBuffers>=10)JSONObject.NULL else evidence.errorCode ?: "A/V decode threshold not met")
                }finally{scenario.onActivity{player?.close()}}
            }
            result.put("completedAt",Instant.now().toString());report.put(result)
            File(directory,"playback-evidence.json").writeText(report.toString(2)+"\n")
            println("P1A_AUDIT $result")
        }
        assertEquals(sources.length(),report.length())
    }
}
