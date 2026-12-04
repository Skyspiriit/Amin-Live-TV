package com.enigma.aminlivetv

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager
import androidx.media3.ui.PlayerView

/** Local test harness only; absent from release APKs. Hosts the unmodified Media3 playback path. */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class P1aProbeActivity : Activity() {
    lateinit var playerView: PlayerView
        private set
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        playerView = PlayerView(this).apply { useController = false }
        setContentView(playerView)
    }
}
