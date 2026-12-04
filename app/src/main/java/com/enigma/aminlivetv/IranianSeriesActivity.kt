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
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import java.util.concurrent.Executors

class IranianSeriesActivity : Activity() {
    private lateinit var catalogue: Catalogue
    private lateinit var progress: SeriesProgress
    private val ui = Handler(Looper.getMainLooper())
    private val updates = Executors.newSingleThreadExecutor()
    private val thumbnails = Logos()
    private var series: IranianSeries? = null
    private var episode: Episode? = null
    private var player: YouTubePlayer? = null
    private var lastSample: EpisodePlayback? = null
    private var lastSaved: EpisodePlayback? = null
    private var savedAt = 0L
    private var resumeSeconds = 0.0
    private var reachedStart = false
    private var active = false
    private var finished = false
    private var unavailable = false
    private var leavingEpisode = false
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

    private data class Choice(
        val label: String,
        val thumbnail: String? = null,
        val status: Int? = null,
        val action: () -> Unit
    )

    private fun showLibrary(focusId: String? = null) {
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
        val resume = continuation(title)?.let { (episode) ->
            Choice(getString(R.string.series_continue, episodeLabel(title, episode))) { play(title, episode) }
        }
        val choices = listOfNotNull(resume) + title.episodes.map { entry ->
            Choice(episodeLabel(title, entry)) { play(title, entry) }
        }
        val focus = title.episodes.indexOfFirst { it.id == focusId }
            .let { if (it < 0) 0 else it + if (resume == null) 0 else 1 }
        showList(title.title, choices, focus, statusLabel(title))
    }

    private fun statusLabel(title: IranianSeries): Int? = when (title.availability) {
        SeriesAvailability.COMPLETE -> null
        SeriesAvailability.PARTIAL -> R.string.series_partial
        SeriesAvailability.ONGOING -> R.string.series_ongoing
    }

    private fun showList(title: String, choices: List<Choice>, selected: Int, status: Int? = null) {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val content = column(dp(28)).apply { tag = "series-detail" }
        content.addView(label(title, 26).apply { gravity = Gravity.START }, LinearLayout.LayoutParams(-1, dp(48)))
        status?.let { content.addView(label(getString(it), 16).apply { setTextColor(AppTheme.current.muted); gravity = Gravity.START }, LinearLayout.LayoutParams(-1, dp(28))) }
        if (choices.isEmpty()) {
            content.addView(label(getString(R.string.series_empty), 24), LinearLayout.LayoutParams(-1, -1))
        } else {
            val list = ListView(this).apply {
                choiceMode = ListView.CHOICE_MODE_NONE
                dividerHeight = dp(8)
                setPadding(dp(18), dp(6), dp(18), dp(8))
                CinematicUi.selectionFocus(this)
                onItemSelectedListener = decoSelectionListener()
                setDrawSelectorOnTop(true)
                selector = CinematicUi.selector()
                adapter = object : ArrayAdapter<Choice>(this@IranianSeriesActivity, 0, choices) {
                    override fun getView(position: Int, recycled: View?, parent: ViewGroup): View {
                        val row = recycled as? ChoiceRow ?: ChoiceRow()
                        getItem(position)?.let(row::bind)
                        return row
                    }
                }
                setOnItemClickListener { _, _, position, _ -> choices[position].action() }
            }
            content.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
            display(content)
            list.requestFocus()
            // Explicit inset keeps the first/restored row's scaled focus below the heading.
            list.setSelectionFromTop(selected, dp(6))
            return
        }
        display(content)
    }

    private inner class ChoiceRow : LinearLayout(this@IranianSeriesActivity) {
        private val thumbnail = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        private val title = label("", 21).apply { maxLines = 2 }
        private val status = label("", 15)

        init {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(50)
            background = CinematicUi.control(this@IranianSeriesActivity)
            setPadding(dp(12), dp(5), dp(12), dp(5))
            addView(thumbnail, LayoutParams(dp(144), dp(81)).apply { marginEnd = dp(14) })
            addView(LinearLayout(context).apply {
                orientation = VERTICAL
                addView(title, LayoutParams(-1, -2))
                addView(status, LayoutParams(-1, -2))
            }, LayoutParams(0, -2, 1f))
        }

        fun bind(choice: Choice) {
            title.text = choice.label
            title.gravity = if (choice.thumbnail == null) Gravity.CENTER else Gravity.START
            status.gravity = title.gravity
            status.visibility = if (choice.status == null) View.GONE else View.VISIBLE
            choice.status?.let(status::setText)
            thumbnail.visibility = if (choice.thumbnail == null) View.GONE else View.VISIBLE
            thumbnails.load(choice.thumbnail, thumbnail)
        }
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
        val content = column(dp(12)).apply { setBackgroundColor(Color.BLACK); tag = "series-playback" }
        content.addView(CinematicUi.playerTitle(this, "${title.title} · ${episodeLabel(title, selected)}"),
            LinearLayout.LayoutParams(-1, dp(44)))
        val status = label("", 18).apply { visibility = View.GONE }
        val controls = LinearLayout(this).apply { gravity = Gravity.CENTER }
        val pause = controls.action(R.string.series_play_pause) { player?.togglePause() }
        val restartButton = controls.action(R.string.series_restart) { play(title, selected, restart = true) }
        val episodesButton = controls.action(R.string.series_episode_list) { returnToEpisodes() }
        val captionsLabel = if (captions) R.string.series_captions_on else R.string.series_captions_off
        val captionsButton = controls.action(captionsLabel) {
            leaveEpisode { play(title, selected, captions = !captions) }
        }
        val nextLabel = if (title.availability == SeriesAvailability.PARTIAL) R.string.series_next_available
            else R.string.series_next_episode
        nextButton = controls.action(nextLabel) {
            title.after(selected)?.let { play(title, it) }
        }.apply { visibility = View.GONE }
        val outside = controls.action(R.string.series_open_youtube) {
            if (openYouTube(selected.watchUrl)) {
                showEpisodesOrLibrary(title.id, selected.id)
            } else {
                status.setText(R.string.series_youtube_missing)
            }
        }.apply { visibility = View.GONE }
        val embed = YouTubePlayer(this, { message ->
            status.visibility = if (message == null) View.GONE else View.VISIBLE
            if (message != null) status.setText(message)
            val blocked = message == R.string.series_embed_blocked
            unavailable = blocked || message == R.string.programme_unavailable
            outside.visibility = if (blocked) View.VISIBLE else View.GONE
            pause.visibility = if (unavailable) View.GONE else View.VISIBLE
            captionsButton.visibility = if (unavailable) View.GONE else View.VISIBLE
            restartButton.visibility = if (blocked) View.GONE else View.VISIBLE
            if (blocked) outside.requestFocus()
            if (unavailable && !blocked) episodesButton.requestFocus()
        }, ::openYouTube)
        player = embed
        content.addView(embed.view, LinearLayout.LayoutParams(-1, 0, 1f))
        content.addView(status, LinearLayout.LayoutParams(-1, -2))
        content.addView(controls, LinearLayout.LayoutParams(-1, dp(56)))
        display(content)
        pause.requestFocus()
        val subtitles = SubtitlePolicy.forEpisode(captions)
        embed.playEpisode(selected, resumeSeconds, captions = subtitles != SubtitleMode.OFF)
        if (BuildConfig.DEBUG) Log.i("AminSeries", "Open ${title.id}/${selected.id} at $resumeSeconds")
        ui.post(sampleTick)
    }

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
        if (ended) {
            finished = true
            if (series?.after(selected) != null) {
                nextButton.visibility = View.VISIBLE
                nextButton.requestFocus()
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
            title != null -> showLibrary(title.id)
            else -> super.onBackPressed()
        }
    }

    override fun onResume() {
        super.onResume()
        active = true
        player?.view?.onResume()
        ui.post(sampleTick)
    }

    override fun onPause() {
        active = false
        ui.removeCallbacks(sampleTick)
        saveProgress()
        player?.pauseEpisode()
        player?.view?.onPause()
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

    private fun LinearLayout.action(text: Int, run: () -> Unit) = label(getString(text), 17).apply { maxLines = 2 }.also {
        it.background = CinematicUi.control(this@IranianSeriesActivity)
        it.isFocusable = true
        CinematicUi.focus(it)
        it.setOnClickListener { run() }
        addView(it, LinearLayout.LayoutParams(0, dp(49), 1f).apply { setMargins(dp(5), 0, dp(5), 0) })
    }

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
