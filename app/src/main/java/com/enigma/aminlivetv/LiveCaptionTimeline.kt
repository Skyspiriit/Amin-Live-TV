package com.enigma.aminlivetv

import org.json.JSONObject
import java.security.MessageDigest

internal val liveCaptionChannels = setOf("dw-english", "france24-english")
internal fun captionFingerprint(url: String): String = MessageDigest.getInstance("SHA-256")
    .digest(url.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

internal data class CaptionClock(val channel: String?, val source: String?, val mediaMs: Long?, val playing: Boolean)
internal data class LiveCaptionCue(val seq: Long, val start: Long, val end: Long, val text: String, val deadline: Long, val produced: Long)

/** Content time follows Media3's HLS programme clock; expiry follows elapsed time, not TV wall clock. */
internal class LiveCaptionTimeline(private val channel: String, private val source: String) {
    var epoch: String = ""; private set
    var cursor: Long = 0; private set
    var state = "starting"; private set
    var testMedia = false; private set
    private val cues = ArrayList<LiveCaptionCue>(32)

    fun clear(status: String = "unavailable") { cues.clear(); state = status }

    fun accept(document: JSONObject, elapsed: Long) {
        require(document.getInt("version") == 1 && document.getString("channel") == channel)
        require(document.getString("sourceFingerprint") == source)
        val nextEpoch = document.getString("epoch")
        require(nextEpoch.matches(Regex("[a-f0-9]{32}")))
        val nextState = document.getString("state")
        require(nextState in setOf("starting", "ready", "idle", "unavailable"))
        val server = document.getLong("serverMs")
        val rows = document.getJSONArray("cues")
        require(rows.length() <= 32)
        // Validate the entire batch before changing state. A malformed tail cannot partially commit.
        val parsed = (0 until rows.length()).map { i ->
            val row = rows.getJSONObject(i)
            val seq = row.getLong("seq")
            val start = row.getLong("startMs")
            val end = row.getLong("endMs")
            val text = row.getString("text")
            val produced = row.getLong("producedMs")
            val expires = row.getLong("expiresMs")
            require(seq in 1..9_007_199_254_740_992L && start > 0 && end - start in 1..12_000L)
            require(text.isNotBlank() && text.length <= 180 && text.none {
                it.code < 32 || it.code == 127 || it.code in 0x202a..0x202e || it.code in 0x2066..0x2069
            })
            require(produced <= server + 2_000 && produced >= start - 2_000 && expires <= end + 60_000)
            LiveCaptionCue(seq, start, end, text, elapsed + (expires - server).coerceIn(0, 60_000), produced)
        }
        if (nextEpoch != epoch) { cues.clear(); cursor = 0; epoch = nextEpoch }
        state = nextState
        testMedia = document.optBoolean("testMedia", false)
        if (state != "ready") cues.clear()
        for (cue in parsed.sortedBy { it.seq }) {
            if (cue.seq <= cursor) continue
            cursor = cue.seq
            if (state == "ready" && cue.deadline > elapsed) cues.add(cue)
        }
        while (cues.size > 32) cues.removeAt(0)
    }

    fun text(clock: CaptionClock, elapsed: Long): String? = current(clock, elapsed)?.text

    fun current(clock: CaptionClock, elapsed: Long): LiveCaptionCue? {
        val media = clock.mediaMs
        if (clock.channel != channel || clock.source != source) { clear(); return null }
        cues.removeAll { it.deadline <= elapsed || (media != null && it.end + 500 < media) }
        if (!clock.playing || media == null || state != "ready") return null
        // No stale last headline, no text on an unknown timeline, no arbitrary video delay.
        return cues.lastOrNull { media >= it.start && media <= it.end + 500 }
    }
}
