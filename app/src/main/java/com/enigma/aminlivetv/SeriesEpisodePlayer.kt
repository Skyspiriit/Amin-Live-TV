package com.enigma.aminlivetv

import android.view.View

/** Official YouTube in production; permits licensed, offline A/V lifecycle tests in debug only. */
internal interface SeriesEpisodePlayer {
    val view: View
    fun playEpisode(selected: Episode, seconds: Double, captions: Boolean)
    fun togglePause()
    fun resumePlayback()
    fun seekBy(seconds: Int)
    fun pauseEpisode()
    fun sampleEpisode(callback: (EpisodePlayback?) -> Unit)
    fun hostResume()
    fun hostPause()
    fun close()
}
