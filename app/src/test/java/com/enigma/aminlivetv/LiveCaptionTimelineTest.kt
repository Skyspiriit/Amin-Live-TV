package com.enigma.aminlivetv

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class LiveCaptionTimelineTest {
    private val source = "a".repeat(64)
    private val base = 1_800_000_000_000L
    private fun batch(epoch: String = "b".repeat(32), rows: JSONArray = JSONArray(), state: String = "ready") =
        JSONObject().put("version", 1).put("channel", "dw-english").put("sourceFingerprint", source)
            .put("epoch", epoch).put("state", state).put("serverMs", base + 6000).put("testMedia", true).put("cues", rows)
    private fun cue(seq: Long = 1, start: Long = base, text: String = "این یک آزمایش است") =
        JSONObject().put("seq", seq).put("startMs", start).put("endMs", start + 5000).put("text", text)
            .put("producedMs", base + 6000).put("expiresMs", start + 65_000)
    private fun clock(time: Long? = base + 1000, playing: Boolean = true, fingerprint: String = source) =
        CaptionClock("dw-english", fingerprint, time, playing)

    @Test fun followsProgrammeTimeAndNeverShowsLateHeadlines() {
        val t = LiveCaptionTimeline("dw-english", source)
        t.accept(batch(rows = JSONArray().put(cue())), 100)
        assertNull(t.text(clock(base - 1), 101))
        assertEquals("این یک آزمایش است", t.text(clock(), 102))
        assertNull(t.text(clock(base + 5501), 103))
        assertNull(t.text(clock(), 104)) // expired programme cue cannot reappear after seeking back
    }
    @Test fun pauseBufferingAndUnknownClockHideWithoutLosingFutureCue() {
        val t = LiveCaptionTimeline("dw-english", source)
        t.accept(batch(rows = JSONArray().put(cue())), 100)
        assertNull(t.text(clock(playing = false), 101))
        assertNull(t.text(clock(null), 102))
        assertNotNull(t.text(clock(), 103))
        assertNull(t.text(clock(), 60_100))
    }
    @Test fun duplicatesAndOutOfOrderNeverReplaceNewerCaption() {
        val t = LiveCaptionTimeline("dw-english", source)
        t.accept(batch(rows = JSONArray().put(cue(2, text = "دوم")).put(cue(1))), 100)
        assertEquals(2L, t.cursor)
        assertEquals("دوم", t.text(clock(), 101))
        t.accept(batch(rows = JSONArray().put(cue(1, text = "تکراری"))), 102)
        assertEquals("دوم", t.text(clock(), 103))
    }
    @Test fun producerRestartAndUnavailableClearOldText() {
        val t = LiveCaptionTimeline("dw-english", source)
        t.accept(batch(rows = JSONArray().put(cue())), 100)
        t.accept(batch(epoch = "c".repeat(32), rows = JSONArray().put(cue(text = "جدید"))), 101)
        assertEquals(1L, t.cursor)
        assertEquals("جدید", t.text(clock(), 102))
        t.accept(batch(epoch = "c".repeat(32), state = "unavailable"), 103)
        assertNull(t.text(clock(), 104))
    }
    @Test fun sourceMismatchClearsAndCannotReplayOldChannel() {
        val t = LiveCaptionTimeline("dw-english", source)
        t.accept(batch(rows = JSONArray().put(cue())), 100)
        assertNull(t.text(clock(fingerprint = "d".repeat(64)), 101))
        assertNull(t.text(clock(), 102))
    }
    @Test fun malformedTailDoesNotCommitPartialResponse() {
        val t = LiveCaptionTimeline("dw-english", source)
        assertThrows(IllegalArgumentException::class.java) {
            t.accept(batch(rows = JSONArray().put(cue()).put(cue(2, text = "x".repeat(181)))), 100)
        }
        assertEquals(0L, t.cursor)
        assertNull(t.text(clock(), 101))
        assertThrows(IllegalArgumentException::class.java) {
            t.accept(batch().put("sourceFingerprint", "e".repeat(64)), 100)
        }
    }
    @Test fun responseAndCaptionBoundsProtectMemoryAndDirection() {
        val t = LiveCaptionTimeline("dw-english", source)
        assertThrows(IllegalArgumentException::class.java) { t.accept(batch(rows = JSONArray().put(cue(text = "خبر\u202e"))), 0) }
        val rows = JSONArray(); repeat(33) { rows.put(cue(it.toLong() + 1)) }
        assertThrows(IllegalArgumentException::class.java) { t.accept(batch(rows = rows), 0) }
        assertEquals(64, captionFingerprint("https://example.org/a.m3u8").length)
        assertNotEquals(captionFingerprint("https://example.org/a.m3u8"), captionFingerprint("https://example.org/b.m3u8"))
    }
}
