package com.enigma.aminlivetv

/** Stable catalogue priority is internal; the viewer sees only a simple ordinal. */
internal data class SourceChoice(val priority: Int, val number: Int, val attempted: Boolean) {
    companion object {
        fun alternatives(streams: List<Stream>, current: Int?, attempted: Set<Int>): List<SourceChoice> {
            val distinct = streams.distinctBy(Stream::key)
            if (distinct.size < 2) return emptyList()
            return distinct.mapIndexedNotNull { index, stream ->
                if (stream.priority == current) null else SourceChoice(stream.priority, index + 1, stream.priority in attempted)
            }
        }
    }
}

internal data class PlaybackEvidence(
    val sourcePriority: Int?, val videoFrames: Int, val audioBuffers: Int,
    val positionMs: Long, val playing: Boolean, val confirmed: Boolean, val errorCode: String? = null
)
