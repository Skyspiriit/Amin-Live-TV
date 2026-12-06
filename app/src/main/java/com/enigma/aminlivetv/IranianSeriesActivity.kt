package com.enigma.aminlivetv

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.FrameLayout
import android.widget.GridView
import java.util.concurrent.Executors

open class IranianSeriesActivity : Activity() {
    private lateinit var catalogue: Catalogue
    private lateinit var progress: SeriesProgress
    private val ui = Handler(Looper.getMainLooper())
    private val updates = Executors.newSingleThreadExecutor()
    private val thumbnails = Logos()
    private var series: IranianSeries? = null
    private var episode: Episode? = null
    private var player: SeriesEpisodePlayer? = null
    private var playbackGeneration = 0
    private var autoplay: Runnable? = null
    private var lastSample: EpisodePlayback? = null
    private var lastSaved: EpisodePlayback? = null
    private var savedAt = 0L
    private var resumeSeconds = 0.0
    private var reachedStart = false
    private var active = false
    private var finished = false
    private var unavailable = false
    private var leavingEpisode = false
    private var episodeGrid = false
    private var chrome: PlaybackOverlay? = null
    private lateinit var nextButton: TextView
    private val library: List<IranianSeries> get() = catalogue.iranianSeries
    private val sampleTick = object : Runnable {
        override fun run() {
            val current = player ?: return
            if (!active || finished || unavailable) return
            current.sampleEpisode { value ->
                if (player === current && active && !unavailable) {
                    if (value != null) recordSample(value)
                    ui.removeCallbacks(this)
                    if (!finished) ui.postDelayed(this, SAMPLE_INTERVAL)
                }
            }
        }
    }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        AppTheme.load(this)
        val store = CatalogueStore(this)
        catalogue = store.load()
        progress = SeriesProgress(this)
        showLibrary()
        // «ادامهٔ تماشا» on the home screen opens the latest saved episode directly.
        if (state == null && intent.getBooleanExtra(EXTRA_RESUME, false)) {
            progress.latest(library)?.let { (title, selected) -> play(title, selected) }
        }
        val current = catalogue
        updates.execute {
            val latest = store.refresh(current) ?: return@execute
            ui.post {
                if (!isDestroyed && !isFinishing) {
                    catalogue = latest
                    if (player == null) showEpisodesOrLibrary(series?.id, episode?.id)
                }
            }
        }
    }

    private fun showEpisodesOrLibrary(seriesId: String?, episodeId: String? = null) {
        val title = library.find { it.id == seriesId }
        if (title != null) showEpisodes(title, episodeId) else showLibrary(seriesId)
    }

    private fun showLibrary(focusId: String? = null) {
        episodeGrid = false
        series = null
        episode = null
        val titles = library
        val latest = titles.mapNotNull { title ->
            continuation(title)?.let { (episode, position) -> Triple(title, episode, position) }
        }.maxByOrNull { it.third.updated }
        val content = column(dp(28)).apply { tag = "series-library" }
        val heading = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        heading.addView(label(getString(R.string.iranian_series), 26).apply { gravity = Gravity.START }, LinearLayout.LayoutParams(0, dp(42), 1f))
        heading.addView(label(getString(R.string.series_count, persianNumber(titles.size)), 15).apply { setTextColor(AppTheme.current.muted) })
        content.addView(heading)
        if (latest != null) {
            val (title, selected) = latest
            content.addView(label(getString(R.string.series_continue_title, title.title, episodeLabel(title, selected)), 18).apply {
                tag = "series-library-resume"
                background = CinematicUi.control(this@IranianSeriesActivity, highlighted = true)
                isFocusable = true
                isClickable = true
                maxLines = 2
                setPadding(dp(12), 0, dp(12), 0)
                setOnClickListener { play(title, selected) }
                CinematicUi.focus(this)
            }, LinearLayout.LayoutParams(-1, dp(46)).apply { bottomMargin = dp(12) })
        }
        if (titles.isEmpty()) {
            content.addView(label(getString(R.string.series_empty), 22), LinearLayout.LayoutParams(-1, -1))
            display(content)
            return
        }
        val grid = android.widget.GridView(this).apply {
            tag = "series-poster-grid"
            numColumns = android.widget.GridView.AUTO_FIT
            columnWidth = dp(148)
            stretchMode = android.widget.GridView.STRETCH_COLUMN_WIDTH
            horizontalSpacing = dp(12)
            verticalSpacing = dp(12)
            setPadding(dp(6), dp(6), dp(6), dp(8))
            CinematicUi.selectionFocus(this)
            isVerticalScrollBarEnabled = false
            setDrawSelectorOnTop(true)
            selector = CinematicUi.selector()
            adapter = object : android.widget.BaseAdapter() {
                override fun getCount() = titles.size
                override fun getItem(position: Int) = titles[position]
                override fun getItemId(position: Int) = position.toLong()
                override fun getView(position: Int, recycled: View?, parent: ViewGroup): View {
                    val card = recycled as? SeriesPoster ?: SeriesPoster()
                    card.bind(titles[position])
                    return card
                }
            }
            onItemSelectedListener = decoSelectionListener()
            setOnItemClickListener { _, _, position, _ -> showEpisodes(titles[position]) }
        }
        content.addView(grid, LinearLayout.LayoutParams(-1, 0, 1f))
        display(content)
        grid.requestFocus()
        grid.setSelection(titles.indexOfFirst { it.id == focusId }.coerceAtLeast(0))
    }

    private inner class SeriesPoster : LinearLayout(this@IranianSeriesActivity) {
        private val artwork = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = outline(AppTheme.current.background)
            clipToOutline = true
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        private val name = label("", 19).apply { maxLines = 2; gravity = Gravity.CENTER }
        private val status = label("", 12).apply { maxLines = 1; setTextColor(AppTheme.current.muted) }
        init {
            orientation = VERTICAL
            layoutParams = android.widget.AbsListView.LayoutParams(-1, dp(224))
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = CinematicUi.control(this@IranianSeriesActivity)
            addView(artwork, LayoutParams(-1, dp(120)))
            addView(name, LayoutParams(-1, 0, 1f).apply { topMargin = dp(3) })
            addView(status, LayoutParams(-1, dp(22)))
        }
        fun bind(title: IranianSeries) {
            tag = "series-${title.id}"
            name.text = title.title
            val availability = statusLabel(title)
            status.text = availability?.let { getString(it) } ?: getString(R.string.series_episode_count, persianNumber(title.episodes.size))
            contentDescription = "${title.title}، ${status.text}"
            thumbnails.load(title.thumbnail, artwork)
        }
    }


    private fun decoSelectionListener() = object : android.widget.AdapterView.OnItemSelectedListener {
        override fun onItemSelected(parent: android.widget.AdapterView<*>, item: View?, position: Int, id: Long) = CinematicUi.selection(parent, item)
        override fun onNothingSelected(parent: android.widget.AdapterView<*>) = Unit
    }

    private fun continuation(title: IranianSeries): Pair<Episode, EpisodePosition>? = progress.resumable(title)

    private fun showEpisodes(title: IranianSeries, focusId: String? = null) {
        series = title
        episode = null
        episodeGrid = false
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val content = column(dp(32)).apply { tag = "series-detail" }
        content.addView(label(title.title, 32).apply { gravity = Gravity.START; maxLines = 1 },
            LinearLayout.LayoutParams(-1, dp(64)))
        val metadata = getString(R.string.series_episode_count, persianNumber(title.episodes.size)) +
            (statusLabel(title)?.let { " · ${getString(it)}" } ?: "")
        content.addView(label(metadata, 18).apply { gravity = Gravity.START; setTextColor(AppTheme.current.muted) },
            LinearLayout.LayoutParams(-1, dp(36)))
        val target = continuation(title)?.first ?: progress.continuation(title)?.first ?: title.episodes.first()
        val position = progress.position(title, target)
        val stage = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val card = LinearLayout(this).apply {
            tag = "series-featured-episode"
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(24), dp(16), dp(24), dp(16))
            background = CinematicUi.control(this@IranianSeriesActivity, highlighted = true)
            isFocusable = true; isClickable = true
            addView(label(getString(if (position != null && !position.completed) R.string.series_continue_watching
                else R.string.series_your_evening), 18).apply { gravity = Gravity.START; setTextColor(AppTheme.current.accent) },
                LinearLayout.LayoutParams(-1, dp(36)))
            addView(label(episodeLabel(title, target), if (title.multipleSeasons) 26 else 32).apply { gravity = Gravity.START; maxLines = 1 },
                LinearLayout.LayoutParams(-1, 0, 1f))
            val hint = if (position != null && !position.completed) getString(R.string.series_resume_at, positionLabel(position.seconds))
                else getString(R.string.series_start_watching)
            addView(label(hint, 20).apply { gravity = Gravity.START; maxLines = 1; setTextColor(AppTheme.current.muted) },
                LinearLayout.LayoutParams(-1, dp(40)))
            contentDescription = "${title.title}، ${episodeLabel(title, target)}، $hint"
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
            setOnClickListener { play(title, target) }
            CinematicUi.focus(this, animate = false)
        }
        stage.addView(card, LinearLayout.LayoutParams(0, -1, 1f))
        stage.addView(FrameLayout(this).apply {
            tag = "series-landscape-art"
            background = CinematicUi.panel(this@IranianSeriesActivity)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            addView(ImageView(this@IranianSeriesActivity).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                thumbnails.load(title.thumbnail, this)
            }, FrameLayout.LayoutParams(-1, -1))
        }, LinearLayout.LayoutParams(0, -1, 1f).apply { marginStart = dp(24) })
        content.addView(stage, LinearLayout.LayoutParams(-1, dp(176)).apply { topMargin = dp(20) })
        val all = label(getString(R.string.series_all_episodes), 20).apply {
            tag = "series-all-episodes"
            background = CinematicUi.control(this@IranianSeriesActivity)
            isFocusable = true; isClickable = true
            setOnClickListener { showEpisodeGrid(title, focusId ?: target.id) }
            CinematicUi.focus(this, animate = false)
        }
        content.addView(all, LinearLayout.LayoutParams(dp(300), dp(52)).apply { topMargin = dp(20) })
        content.addView(label(getString(R.string.series_remote_hint), 16).apply {
            gravity = Gravity.START; setTextColor(AppTheme.current.muted)
        }, LinearLayout.LayoutParams(-1, dp(36)).apply { topMargin = dp(12) })
        display(content)
        card.requestFocus()
    }

    private fun positionLabel(seconds: Double): String =
        "${persianNumber(seconds.toInt() / 60)}:${persianNumber(seconds.toInt() % 60).padStart(2, '۰')}"

    private fun showEpisodeGrid(title: IranianSeries, focusId: String? = null) {
        series = title; episode = null; episodeGrid = true
        val content = column(dp(28)).apply { tag = "series-episodes" }
        content.addView(label("${title.title} · ${getString(R.string.series_all_episodes)}", 24).apply {
            gravity = Gravity.START; maxLines = 1
        }, LinearLayout.LayoutParams(-1, dp(50)))
        val grid = GridView(this).apply {
            tag = "episode-grid"
            numColumns = if (resources.configuration.screenWidthDp >= 800) 6 else 4
            columnWidth = dp(128)
            stretchMode = GridView.STRETCH_COLUMN_WIDTH
            horizontalSpacing = dp(12); verticalSpacing = dp(12)
            setPadding(dp(8), dp(8), dp(8), dp(12))
            isVerticalScrollBarEnabled = false
            selector = CinematicUi.selector()
            CinematicUi.selectionFocus(this)
            onItemSelectedListener = decoSelectionListener()
            adapter = object : android.widget.BaseAdapter() {
                override fun getCount() = title.episodes.size
                override fun getItem(position: Int) = title.episodes[position]
                override fun getItemId(position: Int) = position.toLong()
                override fun getView(position: Int, recycled: View?, parent: ViewGroup): View {
                    val entry = getItem(position)
                    return (recycled as? EpisodeCard ?: EpisodeCard()).apply { bind(title, entry) }
                }
            }
            setOnItemClickListener { _, _, index, _ -> play(title, title.episodes[index]) }
        }
        content.addView(grid, LinearLayout.LayoutParams(-1, 0, 1f))
        display(content)
        grid.requestFocus()
        grid.setSelection(title.episodes.indexOfFirst { it.id == focusId }.coerceAtLeast(0))
    }

    /** Recycled chapter tickets: no per-episode images or new progress schema. */
    private inner class EpisodeCard : LinearLayout(this@IranianSeriesActivity) {
        private val number = label("", 24).apply { includeFontPadding = false; setTextColor(AppTheme.current.accent) }
        private val name = label("", 17).apply { includeFontPadding = false; maxLines = 1 }
        private val state = label("", 15).apply { includeFontPadding = false; maxLines = 1; setTextColor(AppTheme.current.muted) }
        init {
            orientation = VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            layoutParams = android.widget.AbsListView.LayoutParams(-1, dp(92))
            background = CinematicUi.control(this@IranianSeriesActivity)
            addView(LinearLayout(context).apply {
                gravity = Gravity.CENTER
                addView(name, LayoutParams(0, -1, 1f))
                addView(number, LayoutParams(dp(54), -1))
            }, LayoutParams(-1, dp(48)))
            addView(state, LayoutParams(-1, dp(28)))
        }
        fun bind(title: IranianSeries, entry: Episode) {
            tag = "episode-${entry.id}"
            number.text = persianNumber(entry.number).padStart(2, '۰')
            name.text = if (title.multipleSeasons) getString(R.string.series_season, persianNumber(entry.season))
                else getString(R.string.series_episode_label)
            val saved = progress.position(title, entry)
            state.text = when {
                saved?.completed == true -> "✓ ${getString(R.string.series_watched)}"
                saved != null -> getString(R.string.series_resume_at, positionLabel(saved.seconds))
                else -> getString(R.string.series_not_watched)
            }
            contentDescription = "${episodeLabel(title, entry)}، ${state.text}"
        }
    }

    private fun statusLabel(title: IranianSeries): Int? = when (title.availability) {
        SeriesAvailability.COMPLETE -> null
        SeriesAvailability.PARTIAL -> R.string.series_partial
        SeriesAvailability.ONGOING -> R.string.series_ongoing
    }

    private fun play(title: IranianSeries, selected: Episode, restart: Boolean = false, captions: Boolean = false) {
        closePlayer()
        if (restart) progress.clear(title, selected)
        series = title
        episode = selected
        lastSample = null
        lastSaved = null
        finished = false
        unavailable = false
        savedAt = SystemClock.elapsedRealtime()
        resumeSeconds = progress.position(title, selected)?.takeUnless { it.completed }?.seconds ?: 0.0
        reachedStart = resumeSeconds == 0.0
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val content = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK); tag = "series-playback"
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val status = label("", 18).apply {
            visibility = View.GONE
            background = CinematicUi.panel(this@IranianSeriesActivity)
            setPadding(dp(18), dp(12), dp(18), dp(12))
        }
        // Add the full-size player first, then independent overlays above it.
        val overlayHost = FrameLayout(this)
        val overlay = PlaybackOverlay(overlayHost, "${title.title} · ${episodeLabel(title, selected)}", actionsAtTop = true)
        chrome = overlay
        fun action(label: Int, tag: String, run: () -> Unit) = overlay.action(getString(label), tag, run)
        val pause = action(R.string.series_play_pause, "series-pause") { player?.togglePause() }
        val restartButton = action(R.string.series_restart, "series-restart") { play(title, selected, restart = true) }
        val episodesButton = action(R.string.series_all_episodes, "series-player-episodes") {
            leaveEpisode { showEpisodeGrid(title, selected.id) }
        }
        val captionsLabel = if (captions) R.string.series_captions_on else R.string.series_captions_off
        val captionsButton = action(captionsLabel, "series-captions") {
            leaveEpisode { play(title, selected, captions = !captions) }
        }
        val nextLabel = if (title.availability == SeriesAvailability.PARTIAL) R.string.series_next_available
            else R.string.series_next_episode
        nextButton = action(nextLabel, "series-next") {
            title.after(selected)?.let { next -> leaveEpisode { play(title, next) } }
        }.apply { visibility = if (title.after(selected) == null) View.GONE else View.VISIBLE }
        val outside = action(R.string.series_open_youtube, "series-outside") {
            if (openYouTube(selected.watchUrl)) {
                showEpisodesOrLibrary(title.id, selected.id)
            } else {
                status.setText(R.string.series_youtube_missing)
            }
        }.apply { visibility = View.GONE }
        val embed = createEpisodePlayer { message ->
            status.visibility = if (message == null) View.GONE else View.VISIBLE
            if (message != null) status.setText(message)
            val blocked = message == R.string.series_embed_blocked
            unavailable = blocked || message == R.string.programme_unavailable
            outside.visibility = if (blocked) View.VISIBLE else View.GONE
            pause.visibility = if (unavailable) View.GONE else View.VISIBLE
            captionsButton.visibility = if (unavailable) View.GONE else View.VISIBLE
            restartButton.visibility = if (blocked) View.GONE else View.VISIBLE
            if (unavailable) overlay.show(if (blocked) outside else episodesButton, keepVisible = true)
        }
        player = embed
        content.addView(embed.view, FrameLayout.LayoutParams(-1, -1))
        content.addView(status, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))
        content.addView(overlayHost, FrameLayout.LayoutParams(-1, -1))
        // Overlay focus returns to the real fullscreen root when controls disappear.
        overlayHost.isFocusableInTouchMode = true
        display(content)
        overlay.show(pause)
        val subtitles = SubtitlePolicy.forEpisode(captions)
        embed.playEpisode(selected, resumeSeconds, captions = subtitles != SubtitleMode.OFF)
        if (BuildConfig.DEBUG) Log.i("AminSeries", "Open ${title.id}/${selected.id} at $resumeSeconds")
        ui.post(sampleTick)
    }

    // Debug fixtures override only this seam; production always uses the official IFrame player.
    internal open fun createEpisodePlayer(onStatus: (Int?) -> Unit): SeriesEpisodePlayer =
        YouTubePlayer(this, onStatus, ::openYouTube)

    private fun recordSample(value: EpisodePlayback, leaving: Boolean = false) {
        val selected = episode ?: return
        val hasPosition = value.state in setOf(ENDED, PLAYING, PAUSED) ||
            (leaving && value.state == BUFFERING && lastSample != null)
        if (value.videoId != selected.videoId || !hasPosition ||
            !value.seconds.isFinite() || !value.duration.isFinite() ||
            value.duration <= 0 || value.seconds <= 0 || value.seconds > value.duration + 1) return
        if (!reachedStart && value.seconds < resumeSeconds - SEEK_TOLERANCE) return
        reachedStart = true
        val ended = value.state == ENDED && value.seconds >= value.duration - SEEK_TOLERANCE
        lastSample = value
        if (BuildConfig.DEBUG) Log.i("AminSeries", "Position ${selected.id} ${value.seconds} state=${value.state}")
        if (ended || value.state != lastSaved?.state || SystemClock.elapsedRealtime() - savedAt >= SAVE_INTERVAL) {
            saveProgress(ended)
        }
        if (ended && !finished) {
            finished = true
            val title = series ?: return
            val next = title.after(selected)
            if (next != null && active && !leavingEpisode && !leaving) {
                val generation = playbackGeneration
                val current = player
                val advance = Runnable {
                    autoplay = null
                    if (generation == playbackGeneration && player === current && active &&
                        !leavingEpisode && episode == selected && !isFinishing && !isDestroyed) play(title, next)
                }
                autoplay = advance
                ui.post(advance)
            } else if (next == null && active && !leavingEpisode) {
                chrome?.show(window.decorView.findViewWithTag("series-player-episodes"), keepVisible = true)
            }
        }
    }

    private fun saveProgress(completed: Boolean = finished) {
        val title = series ?: return
        val selected = episode ?: return
        val sample = lastSample ?: return
        if (sample == lastSaved) return
        progress.save(title, selected, sample.seconds, completed)
        lastSaved = sample
        savedAt = SystemClock.elapsedRealtime()
    }

    private fun closePlayer() {
        cancelAutoplay()
        chrome?.close()
        chrome = null
        ui.removeCallbacks(sampleTick)
        leavingEpisode = false
        saveProgress()
        player?.let {
            (it.view.parent as? ViewGroup)?.removeView(it.view)
            it.close()
        }
        player = null
    }

    private fun returnToEpisodes() {
        val titleId = series?.id
        val episodeId = episode?.id
        leaveEpisode { showEpisodesOrLibrary(titleId, episodeId) }
    }

    private fun leaveEpisode(after: () -> Unit) {
        cancelAutoplay()
        val current = player ?: return
        if (leavingEpisode) return
        leavingEpisode = true
        val finish = Runnable {
            if (player === current && leavingEpisode) {
                closePlayer()
                after()
            }
        }
        if (unavailable || finished) {
            finish.run()
            return
        }
        ui.postDelayed(finish, 350)
        current.sampleEpisode { sample ->
            ui.removeCallbacks(finish)
            if (player === current && leavingEpisode) {
                if (sample != null) recordSample(sample, leaving = true)
                finish.run()
            }
        }
    }

    private fun cancelAutoplay() {
        playbackGeneration++
        autoplay?.let(ui::removeCallbacks)
        autoplay = null
    }

    private fun openYouTube(url: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage("com.google.android.youtube.tv")
        return try {
            startActivity(intent)
            closePlayer()
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    @Deprecated("Back button on Android TV")
    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        val title = series
        val selected = episode
        when {
            selected != null -> returnToEpisodes()
            title != null && episodeGrid -> {
                showEpisodes(title)
                window.decorView.findViewWithTag<View>("series-all-episodes")?.requestFocus()
            }
            title != null -> showLibrary(title.id)
            else -> super.onBackPressed()
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (player != null) {
            if (event.keyCode == KeyEvent.KEYCODE_MEDIA_STOP) {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) returnToEpisodes()
                return true
            }
            if (chrome?.dispatch(event) == true) return true
            val seek = when (event.keyCode) {
                KeyEvent.KEYCODE_MEDIA_REWIND -> -10
                KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> 10
                KeyEvent.KEYCODE_DPAD_LEFT -> if (chrome?.visible != true) -10 else 0
                KeyEvent.KEYCODE_DPAD_RIGHT -> if (chrome?.visible != true) 10 else 0
                else -> 0
            }
            if (seek != 0) {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) player?.seekBy(seek)
                return true
            }
            if (event.keyCode in intArrayOf(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_MEDIA_PAUSE,
                    KeyEvent.KEYCODE_MEDIA_PLAY)) {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    when (event.keyCode) {
                        KeyEvent.KEYCODE_MEDIA_PAUSE -> player?.pauseEpisode()
                        KeyEvent.KEYCODE_MEDIA_PLAY -> player?.resumePlayback()
                        else -> player?.togglePause()
                    }
                }
                return true
            }
            if (event.keyCode == KeyEvent.KEYCODE_MEDIA_NEXT) {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    val title = series; val next = episode?.let { title?.after(it) }
                    if (title != null && next != null) leaveEpisode { play(title, next) }
                }
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onResume() {
        super.onResume()
        active = true
        player?.hostResume()
        ui.post(sampleTick)
    }

    override fun onPause() {
        chrome?.hide()
        active = false
        cancelAutoplay()
        ui.removeCallbacks(sampleTick)
        saveProgress()
        player?.pauseEpisode()
        player?.hostPause()
        super.onPause()
    }

    override fun onDestroy() {
        closePlayer()
        ui.removeCallbacksAndMessages(null)
        updates.shutdownNow()
        thumbnails.close()
        super.onDestroy()
    }

    private fun episodeLabel(title: IranianSeries, episode: Episode): String =
        if (title.multipleSeasons) getString(R.string.series_season_episode, persianNumber(episode.season), persianNumber(episode.number))
        else getString(R.string.series_episode, persianNumber(episode.number))

    private fun column(padding: Int) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        layoutDirection = View.LAYOUT_DIRECTION_RTL
        setBackgroundColor(BACKGROUND)
        setPadding(padding, padding, padding, padding)
    }

    private fun label(text: String, size: Int) = CinematicUi.text(this, text, size, strong = true)

    private fun outline(fill: Int, border: Int = fill) = CinematicUi.surface(this, fill,
        border.takeUnless { it == fill }, strokeWidth = if (border == ACCENT) 2 else 1)

    @Suppress("DEPRECATION")
    private fun display(content: View) {
        if (player == null) content.background = CinematicUi.backdrop()
        setContentView(content)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    private companion object {
        val BACKGROUND get() = AppTheme.current.background
        val TILE get() = AppTheme.current.surface
        val ACCENT get() = AppTheme.current.accent
        const val SAMPLE_INTERVAL = 1000L
        const val SAVE_INTERVAL = 5000L
        const val SEEK_TOLERANCE = 6.0
        const val ENDED = 0
        const val PLAYING = 1
        const val PAUSED = 2
        const val BUFFERING = 3
    }
}
