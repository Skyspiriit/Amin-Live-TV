package com.enigma.aminlivetv

import android.os.Build
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

/** Debug-only, non-exported, emulator-only licensed A/V fixture. Never a YouTube fallback. */
class P3aSeriesFixtureActivity : IranianSeriesActivity() {
    internal val fixtures = mutableListOf<FixtureEpisodePlayer>()
    internal override fun createEpisodePlayer(onStatus: (Int?) -> Unit): SeriesEpisodePlayer {
        check(BuildConfig.DEBUG && packageName.endsWith(".qa") && Build.HARDWARE in setOf("ranchu", "goldfish"))
        val url = Uri.parse(intent.getStringExtra("fixtureUrl") ?: error("Fixture URL required"))
        require(url.scheme == "http" && url.host == "127.0.0.1" && url.port > 0 && url.path == "/ok.mp4")
        return FixtureEpisodePlayer(this, url.toString()).also { fixtures.add(it) }
    }
}

@OptIn(UnstableApi::class)
internal class FixtureEpisodePlayer(context: android.content.Context, private val url: String) : SeriesEpisodePlayer {
    val engine = ExoPlayer.Builder(context).build()
    override val view = PlayerView(context).apply {
        player = engine; useController = false; isFocusable = false
        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
    }
    lateinit var selected: Episode
        private set
    var startedAt = 0.0
        private set
    var captionsRequested = false
        private set
    override fun playEpisode(selected: Episode, seconds: Double, captions: Boolean) {
        this.selected = selected; startedAt = seconds; captionsRequested = captions
        engine.setMediaItem(MediaItem.fromUri(url), (seconds * 1000).toLong())
        engine.prepare(); engine.play()
    }
    override fun togglePause() { engine.playWhenReady = !engine.playWhenReady }
    override fun resumePlayback() { engine.play() }
    override fun pauseEpisode() { engine.pause() }
    override fun seekBy(seconds: Int) { engine.seekTo((engine.currentPosition + seconds * 1000L).coerceAtLeast(0)) }
    override fun sampleEpisode(callback: (EpisodePlayback?) -> Unit) {
        callback(EpisodePlayback(selected.videoId, when {
            engine.playbackState == Player.STATE_ENDED -> 0
            engine.playbackState == Player.STATE_BUFFERING -> 3
            engine.isPlaying -> 1
            else -> 2
        }, engine.currentPosition / 1000.0, engine.duration / 1000.0))
    }
    override fun hostResume() = Unit
    override fun hostPause() = Unit
    override fun close() { view.player = null; engine.release() }
}
