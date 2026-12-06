package com.enigma.aminlivetv

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.animation.ValueAnimator
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import java.util.concurrent.Executors

@OptIn(UnstableApi::class)
class MainActivity : Activity() {
    private enum class Screen { HOME, GRID, SEARCH, PLAYER, YOUTUBE }

    // Related categories that share one home tile. Their grid shows a tab for each one with content.
    private enum class Hub(val key: String, val title: Int, val members: List<Category>) {
        DOCUMENTARIES("documentaries", R.string.home_documentaries,
            listOf(Category.DOCUMENTARY, Category.WILDLIFE, Category.NATURE)),
        OTHER_TOPICS("other-topics", R.string.home_other_topics,
            listOf(Category.GAMES, Category.CINEMA, Category.MOTORING, Category.CHESS, Category.DEVOTIONAL));

        companion object {
            fun of(category: Category): Hub? = entries.firstOrNull { category in it.members }
        }
    }

    private lateinit var store: CatalogueStore
    private lateinit var catalogue: Catalogue
    private lateinit var logos: Logos
    private lateinit var history: ChannelHistory
    private lateinit var monitor: ChannelMonitor
    private lateinit var playerView: PlayerView
    private lateinit var message: TextView
    private lateinit var channelName: TextView
    private val ui = Handler(Looper.getMainLooper())
    private val updates = Executors.newSingleThreadExecutor()
    private val preferences by lazy { getSharedPreferences("viewing", MODE_PRIVATE) }
    private val fetchUpdates = Runnable { refreshUpdates() }

    private var screen = Screen.HOME
    private var category = Category.DOMESTIC
    private var currentList = emptyList<Channel>()
    private var currentIndex = 0
    private var livePlayer: LivePlayer? = null
    private var liveCaptions: LiveCaptionUi? = null
    private var youTubePlayer: YouTubePlayer? = null
    private var playerChrome: PlaybackOverlay? = null
    private var liveChannelList: LiveChannelList? = null
    private var explicitPlaybackControls = false
    private var listOpeningKey: Int? = null
    private var documentaryMode = false
    private var documentaryNext: View? = null
    private var failureActions: LinearLayout? = null
    private var alternativeAction: View? = null
    private var sourceDialog: AlertDialog? = null
    private var searchReturnScreen = Screen.HOME
    private var searchReturnCategory = Category.DOMESTIC
    private var searchQuery = ""
    private var searchFocusId: String? = null
    private var searchGrid: GridView? = null
    private var searchEmpty: TextView? = null
    private var searchCount: TextView? = null
    private var searchInput: EditText? = null
    private var searchKeyboardRequested = false
    private var playbackFromSearch = false
    private var pendingCatalogue: Catalogue? = null
    private var latestRelease: String? = null
    private lateinit var appUpdate: AppUpdate
    private var readyUpdate: java.io.File? = null
    private var downloadingRelease: String? = null
    private var nextCatalogueCheck = 0L
    private var nextReleaseCheck = 0L
    private var foreground = false
    private var homeStale = false
    private var intro: IntroView? = null
    private var introEnding = false
    private var homeFocus: View? = null
    private val seriesProgress by lazy { SeriesProgress(this) }
    private val watching get() = screen == Screen.PLAYER || screen == Screen.YOUTUBE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppTheme.load(this)
        immersive()
        store = CatalogueStore(this)
        logos = Logos()
        appUpdate = AppUpdate(this) { runOnUiThread { latestRelease?.let(::showUpdateFailed) } }
        val timings = ScanTimings(BuildConfig.TEST_CATALOG)
        history = ChannelHistory(this, timings)
        monitor = ChannelMonitor(this, history, timings, ::onVisibilityChanged)
        catalogue = store.load()
        category = savedCategory("category") ?: Category.DOMESTIC
        showHome(RESUME_TAG)
        // The intro plays once per fresh launch, never when Android recreates the screen.
        if (savedInstanceState == null && AppTheme.introAnimation(this)) startIntro()
        appUpdate.handle(intent)
        if (BuildConfig.TEST_CATALOG) Log.i("AminMonitor", "Local home rendered")
    }

    // Amin Player's startup intro over the home screen, which is already built underneath. It sits on
    // the window's decor, so screens drawn meanwhile (a catalogue refresh) stay below it.
    private fun startIntro() {
        val mark = runCatching { BitmapFactory.decodeResource(resources, R.drawable.intro_mark) }.getOrNull() ?: return
        val reducedMotion = !ValueAnimator.areAnimatorsEnabled()
        val strike = if (!reducedMotion && AppTheme.introSound(this)) IntroView.pcm(this, R.raw.intro_forge) else null
        val view = IntroView(this, mark, strike, reducedMotion, INTRO_VOLUME, onFormed = { endIntro() })
        intro = view
        (window.decorView as ViewGroup).addView(view, ViewGroup.LayoutParams(-1, -1))
    }

    // Fades the intro into the home screen; a key press or leaving the app ends it early.
    private fun endIntro(immediate: Boolean = false) {
        val view = intro ?: return
        if (introEnding && !immediate) return
        introEnding = true
        val finish: () -> Unit = {
            view.cancel()
            (window.decorView as ViewGroup).removeView(view)
            if (intro === view) { intro = null; introEnding = false }
            if (foreground && screen == Screen.HOME) homeFocus?.requestFocus()
        }
        if (immediate) finish() else view.fadeOut(finish)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        appUpdate.handle(intent)
    }

    private fun scheduleUpdates() {
        ui.removeCallbacks(fetchUpdates)
        if (foreground && !watching) {
            val next = minOf(nextCatalogueCheck, nextReleaseCheck)
            ui.postDelayed(fetchUpdates, (next - SystemClock.elapsedRealtime()).coerceAtLeast(700L))
        }
    }

    private fun refreshUpdates() {
        if (!foreground || watching) return
        val elapsed = SystemClock.elapsedRealtime()
        if (elapsed >= nextCatalogueCheck) {
            nextCatalogueCheck = elapsed + CATALOGUE_INTERVAL
            val current = pendingCatalogue ?: catalogue
            updates.execute {
                val result = store.refresh(current)
                if (result != null) runOnUiThread {
                    if (isDestroyed) return@runOnUiThread
                    pendingCatalogue = result
                    if (foreground) showPendingCatalogue()
                }
            }
        }
        if (elapsed >= nextReleaseCheck) {
            nextReleaseCheck = elapsed + RELEASE_INTERVAL
            updates.execute {
                ReleaseCheck.latest().onSuccess { tag ->
                    runOnUiThread {
                        if (isDestroyed || latestRelease == tag) return@runOnUiThread
                        latestRelease = tag
                        if (tag != null) downloadRelease(tag)
                        if (screen == Screen.HOME) showHome(currentFocus?.tag)
                    }
                }.onFailure {
                    ui.post {
                        if (isDestroyed) return@post
                        nextReleaseCheck = SystemClock.elapsedRealtime() + CATALOGUE_INTERVAL
                        scheduleUpdates()
                    }
                }
            }
        }
        scheduleUpdates()
    }

    private fun showPendingCatalogue() {
        if (pendingCatalogue == null) return
        when (screen) {
            Screen.HOME -> showHome(currentFocus?.tag)
            Screen.GRID -> showGrid(savedPosition())
            Screen.SEARCH -> { applyPendingCatalogue(); refreshSearchResults() }
            Screen.PLAYER, Screen.YOUTUBE -> Unit
        }
    }

    private fun applyPendingCatalogue() {
        pendingCatalogue?.let { catalogue = it }
        pendingCatalogue = null
        monitor.setCatalogue(catalogue)
    }

    private fun onVisibilityChanged(channel: Channel) {
        when (screen) {
            Screen.HOME -> {
                if (channel.id == preferences.getString("watched-channel", null)) showHome(currentFocus?.tag)
            }
            Screen.GRID -> if (channel.belongsTo(category)) showGrid(savedPosition())
            Screen.SEARCH -> refreshSearchResults()
            Screen.PLAYER, Screen.YOUTUBE -> Unit
        }
    }

    private fun savedCategory(key: String): Category? =
        Category.entries.firstOrNull { it.key == preferences.getString(key, null) }

    // Home: header, «ادامهٔ تماشا», then three sections in a fixed order: live TV, films and
    // documentaries, series. Related categories share one tile; their grid shows tabs.
    private fun showHome(restoreFocus: Any? = null) {
        screen = Screen.HOME
        homeStale = false
        applyPendingCatalogue()
        monitor.setEnabled(foreground)
        scheduleUpdates()
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val root = column().apply { tag = "cinematic-home" }
        val content = column().apply {
            setPadding(dp(32), dp(2), dp(32), dp(20))
            clipChildren = false
            clipToPadding = false
        }
        val sectionStarts = HashMap<Int, Pair<View, View>>()
        val scroll = android.widget.ScrollView(this)
        val header = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            clipChildren = false
            setPadding(dp(32), dp(8), dp(32), dp(8))
        }
        header.addView(ImageView(this).apply {
            setImageResource(R.drawable.intro_mark)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }, LinearLayout.LayoutParams(dp(34), dp(34)))
        header.addView(text(getString(R.string.title_fa), 20, bold = true).apply {
            gravity = Gravity.START
            maxLines = 1
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(8) })
        val tiles = LinkedHashMap<Any, View>()
        for ((heading, icon) in listOf(R.string.home_live to Category.DOMESTIC,
                R.string.home_films_docs to Category.MOVIES, R.string.home_series to Category.SERIES)) {
            header.addView(menuButton(getString(heading), decoIcon(when (icon) { Category.DOMESTIC -> R.drawable.deco_live; Category.MOVIES -> R.drawable.deco_films; else -> R.drawable.deco_series })).apply {
                tag = "menu-$heading"
                tiles[tag] = this
                setOnClickListener {
                    val (title, first) = sectionStarts[heading] ?: return@setOnClickListener
                    first.requestFocus()
                    scroll.post { scroll.smoothScrollTo(0, (title.top - dp(4)).coerceAtLeast(0)) }
                }
            }, LinearLayout.LayoutParams(-2, dp(40)).apply { marginEnd = dp(6) })
        }
        val themeButton = menuButton(getString(R.string.settings), decoIcon(R.drawable.deco_settings)).apply {
            tag = THEME_TAG
            setOnClickListener { showThemePicker() }
        }
        val searchButton = menuButton(getString(R.string.search_short), decoIcon(R.drawable.deco_search)).apply {
            tag = "live-search"
            setOnClickListener { openSearch() }
        }
        header.addView(searchButton, LinearLayout.LayoutParams(-2, dp(40)).apply { marginEnd = dp(6) })
        header.addView(themeButton, LinearLayout.LayoutParams(-2, dp(40)).apply { marginEnd = dp(16) })
        val clock = column().apply { gravity = Gravity.END or Gravity.CENTER_VERTICAL }
        clockTime = text("", 20, bold = true).apply { gravity = Gravity.END }
        clockDate = text("", 12, MUTED).apply { gravity = Gravity.END }
        clock.addView(clockTime)
        clock.addView(clockDate)
        header.addView(clock, LinearLayout.LayoutParams(-2, -2))
        root.addView(header, LinearLayout.LayoutParams(-1, dp(64)))
        root.addView(View(this).apply { setBackgroundColor(AppTheme.current.line) }, LinearLayout.LayoutParams(-1, dp(1)))
        tickClock()

        val lastCategory = savedCategory("watched-category")
        val lastId = preferences.getString("watched-channel", null)
        val now = System.currentTimeMillis()
        val last = catalogue.channels.find { it.id == lastId && it.listedInApp && history.isVisible(it, now) }
        val resume = last?.let { channel ->
            resumeCard(channel.name, getString(R.string.home_live), channel.logo).apply {
                tag = RESUME_TAG
                setOnClickListener {
                    val target = lastCategory?.takeIf(channel::belongsTo) ?: channel.categories.first(channel::belongsTo)
                    selectCategory(target)
                    currentList = visibleChannels()
                    val index = currentList.indexOfFirst { it.id == channel.id }
                    if (index >= 0) beginPlayback(index) else showGrid(null)
                }
            }
        }
        val resumeSeries = seriesProgress.latest(catalogue.iranianSeries)?.let { (title, episode) ->
            resumeCard(title.title, getString(R.string.series_episode, persianNumber(episode.number)), title.thumbnail).apply {
                tag = RESUME_SERIES_TAG
                setOnClickListener { openSeries(resume = true) }
            }
        }
        if (resume != null || resumeSeries != null) {
            content.addView(text(getString(R.string.continue_watching), 20, bold = true).apply {
                gravity = Gravity.START
            }, LinearLayout.LayoutParams(-1, dp(30)).apply { topMargin = dp(6) })
            val row = LinearLayout(this).apply { clipChildren = false; clipToPadding = false }
            listOfNotNull(resume, resumeSeries).forEachIndexed { index, card ->
                row.addView(card, LinearLayout.LayoutParams(dp(280), dp(92)).apply { if (index > 0) marginStart = dp(12) })
            }
            content.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        } else {
            content.addView(text(getString(R.string.home_discover), 24, bold = true).apply {
                gravity = Gravity.START
            }, LinearLayout.LayoutParams(-1, dp(46)).apply { topMargin = dp(8) })
        }

        val byCategory = HashMap<Category, View>()
        fun section(heading: Int, entries: List<HomeTile>) {
            if (entries.isEmpty()) return
            val title = text(getString(heading), 20, bold = true).apply {
                gravity = Gravity.START; background = DecoRule(this@MainActivity)
            }
            content.addView(title, LinearLayout.LayoutParams(-1, dp(28)).apply { topMargin = dp(10) })
            val row = LinearLayout(this).apply { clipChildren = false; clipToPadding = false }
            val slots = if (heading == R.string.home_series) 2 else 4
            val height = when (heading) {
                R.string.home_films_docs -> 142
                R.string.home_series -> 114
                else -> 116
            }
            for (index in 0 until slots) {
                val entry = entries.getOrNull(index)
                val tile = if (entry != null) homeTile(entry) else View(this)
                if (entry != null) {
                    tiles[entry.tag] = tile
                    entry.covers.forEach { byCategory[it] = tile }
                    if (index == 0) sectionStarts[heading] = title to tile
                }
                row.addView(tile, LinearLayout.LayoutParams(0, dp(height), 1f).apply {
                    if (index < slots - 1) marginEnd = dp(14)
                })
            }
            content.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        }
        section(R.string.home_live, LIVE.filter(::hasContent).map(::categoryTile))
        section(R.string.home_films_docs, listOfNotNull(
            categoryTile(Category.MOVIES).takeIf { hasContent(Category.MOVIES) },
            hubTile(Hub.DOCUMENTARIES, Category.DOCUMENTARY),
            categoryTile(Category.SCIENCE).takeIf { hasContent(Category.SCIENCE) },
            hubTile(Hub.OTHER_TOPICS, Category.GAMES)))
        section(R.string.home_series, listOfNotNull(
            HomeTile(IRANIAN_SERIES_TAG, R.string.iranian_series, Category.SERIES) { openSeries() }
                .takeIf { catalogue.iranianSeries.isNotEmpty() },
            HomeTile(Category.SERIES, R.string.series, Category.CINEMA, listOf(Category.SERIES)) { openCategory(Category.SERIES) }
                .takeIf { hasContent(Category.SERIES) }))

        val update = latestRelease?.let { tag ->
            val ready = readyUpdate
            val label = when {
                ready != null -> getString(R.string.update_ready, tag)
                downloadingRelease == tag -> getString(R.string.update_downloading, tag)
                else -> getString(R.string.update_available, tag)
            }
            actionButton(label, 18, highlighted = ready != null).apply {
                this.tag = UPDATE_TAG
                setOnClickListener {
                    when {
                        ready != null -> installUpdate(ready)
                        downloadingRelease == null -> downloadRelease(tag)
                    }
                }
                content.addView(this, 0, LinearLayout.LayoutParams(-1, dp(44)).apply { bottomMargin = dp(8) })
            }
        }
        scroll.apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            addView(content)
        }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        install(root)
        val restored = when (restoreFocus) {
            RESUME_TAG -> resume ?: resumeSeries
            RESUME_SERIES_TAG -> resumeSeries
            UPDATE_TAG -> update
            THEME_TAG -> themeButton
            "live-search" -> searchButton
            is Category -> byCategory[restoreFocus]
            null -> byCategory[category]
            else -> restoreFocus.let(tiles::get)
        }
        homeFocus = restored ?: byCategory[category] ?: tiles.values.firstOrNull() ?: themeButton
        homeFocus?.requestFocus()
    }

    private fun resumeCard(title: String, subtitle: String, imageUrl: String?) = FrameLayout(this).apply {
        isFocusable = true
        isClickable = true
        contentDescription = "$title، $subtitle، ${getString(R.string.continue_watching)}"
        background = CinematicUi.control(this@MainActivity)
        val row = LinearLayout(this@MainActivity).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(14), dp(8))
        }
        row.addView(ImageView(this@MainActivity).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = surface(AppTheme.current.background)
            clipToOutline = true
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            logos.load(imageUrl, this)
        }, LinearLayout.LayoutParams(dp(96), dp(66)).apply { marginEnd = dp(12) })
        row.addView(column().apply {
            addView(text(subtitle, 13, ACCENT).apply { gravity = Gravity.START; maxLines = 1 })
            addView(text(title, 19, bold = true).apply { gravity = Gravity.START; maxLines = 2 }, LinearLayout.LayoutParams(-1, -2))
        }, LinearLayout.LayoutParams(0, -2, 1f))
        addView(row, frame(-1, -1))
        CinematicUi.focus(this)
    }


    // One home tile: its tag restores focus, `covers` lists the categories it leads to.
    private class HomeTile(
        val tag: Any,
        val label: Int,
        val icon: Category,
        val covers: List<Category> = emptyList(),
        val open: () -> Unit
    )

    private fun categoryTile(item: Category) = HomeTile(item, item.title, item, listOf(item)) { openCategory(item) }

    private fun hubTile(hub: Hub, icon: Category): HomeTile? {
        if (hub.members.none(::hasContent)) return null
        return HomeTile(hub, hub.title, icon, hub.members) { openHub(hub) }
    }

    private fun homeTile(entry: HomeTile) = FrameLayout(this).apply {
        setPadding(dp(3), dp(3), dp(3), dp(3))
        background = cardSurface()
        isFocusable = true
        isClickable = true
        tag = entry.tag
        contentDescription = getString(entry.label)
        addView(View(this@MainActivity).apply {
            background = CinemaCardArt(entry.icon)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }, frame(-1, -1))
        val count = if (entry.tag == IRANIAN_SERIES_TAG) catalogue.iranianSeries.size
            else entry.covers.sumOf { visibleIn(it).size }
        addView(text(if (entry.tag == IRANIAN_SERIES_TAG) getString(R.string.home_iranian_archive)
            else getString(R.string.home_collection_count, persianNumber(count)), 12, AppTheme.current.muted).apply {
            gravity = Gravity.START
            maxLines = 1
        }, frame(-1, dp(24), Gravity.TOP).apply { topMargin = dp(8); marginStart = dp(14); marginEnd = dp(12) })
        addView(text(getString(entry.label), 21, bold = true).apply {
            gravity = Gravity.START or Gravity.BOTTOM
            maxLines = 2
            setShadowLayer(2f, 0f, 1f, Color.BLACK)
            setPadding(dp(14), dp(2), dp(14), dp(10))
        }, frame(-1, -2, Gravity.BOTTOM))
        setOnClickListener { entry.open() }
        // Large illustrated cards keep an immediate gold focus/scale instead of animating
        // a full card texture for 180ms on the older TV box.
        CinematicUi.focus(this, animate = false)
    }

    // A category is shown only when it has something to play, so no tile opens an empty screen.
    private fun hasContent(item: Category): Boolean = visibleIn(item).isNotEmpty()

    // Opens the group's last-used category that has content, else its first.
    private fun openHub(hub: Hub) {
        val saved = savedCategory("hub-${hub.key}")?.takeIf { it in hub.members && hasContent(it) }
        openCategory(saved ?: hub.members.firstOrNull(::hasContent) ?: return)
    }

    private fun openSeries(resume: Boolean = false) {
        startActivity(Intent(this, IranianSeriesActivity::class.java).putExtra(EXTRA_RESUME, resume))
    }

    // A top-menu button: icon and label, with the theme's focus outline.
    private fun menuButton(label: String, icon: View) = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(10), 0, dp(10), 0)
        isFocusable = true
        isClickable = true
        contentDescription = label
        background = CinematicUi.control(this@MainActivity)
        addView(icon, LinearLayout.LayoutParams(dp(20), dp(20)))
        addView(text(label, 16, bold = true).apply { maxLines = 1 }, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(8) })
        liftOnFocus()
    }

    private fun actionButton(label: String, size: Int, highlighted: Boolean = false) = text(label, size, bold = true).apply {
        isFocusable = true
        isClickable = true
        background = CinematicUi.control(this@MainActivity, highlighted)
        liftOnFocus()
    }

    private fun View.liftOnFocus() = CinematicUi.focus(this)
    private fun cardSurface() = CinematicUi.control(this)

    private val clockTick = Runnable { tickClock() }
    private var clockTime: TextView? = null
    private var clockDate: TextView? = null

    // Time and Persian (solar hijri) date, refreshed while the home screen is showing. Fixed
    // patterns on purpose: always Persian digits and month names, whatever the TV's language.
    @android.annotation.SuppressLint("SimpleDateFormat")
    private fun tickClock() {
        ui.removeCallbacks(clockTick)
        if (screen != Screen.HOME) return
        val locale = android.icu.util.ULocale("fa_IR@calendar=persian")
        val now = java.util.Date()
        clockTime?.text = android.icu.text.SimpleDateFormat("HH:mm", locale).format(now)
        clockDate?.text = android.icu.text.SimpleDateFormat("EEEE d MMMM", locale).format(now)
        ui.postDelayed(clockTick, 20_000)
    }

    // Lets the viewer pick one of the colour themes; the home screen redraws in the new colours.
    private fun showThemePicker() {
        val dialog = android.app.Dialog(this, android.R.style.Theme_Translucent_NoTitleBar_Fullscreen)
        val dim = FrameLayout(this).apply { setBackgroundColor(0xDD080709.toInt()); layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val panel = column().apply {
            tag = "cinematic-settings"
            setPadding(dp(24), dp(20), dp(24), dp(20))
            background = CinematicUi.panel(this@MainActivity)
            clipChildren = false
            clipToPadding = false
        }
        panel.addView(text(getString(R.string.settings), 25, bold = true).apply { gravity = Gravity.START })
        panel.addView(text(getString(R.string.app_version,
            android.text.BidiFormatter.getInstance(true).unicodeWrap(BuildConfig.VERSION_NAME, android.text.TextDirectionHeuristics.LTR)), 14, MUTED).apply { gravity = Gravity.START },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(2) })
        panel.addView(text(getString(R.string.theme_hint), 16, MUTED).apply { gravity = Gravity.START },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })
        val themes = LinearLayout(this).apply { clipChildren = false; clipToPadding = false }
        var focus: View? = null
        AppTheme.palettes.forEachIndexed { index, palette ->
            val selected = palette == AppTheme.current
            val swatch = column().apply {
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(10), dp(10), dp(8))
                tag = "theme-${palette.key}"
                isFocusable = true
                isClickable = true
                contentDescription = palette.name + if (selected) "، ${getString(R.string.theme_selected)}" else ""
                background = CinematicUi.control(this@MainActivity, highlighted = selected, palette = palette)
                addView(object : View(this@MainActivity) {
                    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                    override fun onDraw(canvas: Canvas) {
                        val w = width.toFloat(); val h = height.toFloat()
                        paint.color = palette.background
                        canvas.drawRoundRect(0f, 0f, w, h, dp(5).toFloat(), dp(5).toFloat(), paint)
                        paint.color = palette.accent
                        canvas.drawRoundRect(w * .68f, h * .12f, w * .94f, h * .19f, 2f, 2f, paint)
                        for (i in 0 until 4) {
                            val x = w * (.06f + i * .225f)
                            paint.color = if (i == 3) palette.selected else palette.surface
                            canvas.drawRoundRect(x, h * .32f, x + w * .2f, h * .86f, 4f, 4f, paint)
                        }
                    }
                }.apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }, LinearLayout.LayoutParams(-1, dp(56)))
                addView(text(palette.name, 18, palette.ink, bold = true).apply { maxLines = 1 },
                    LinearLayout.LayoutParams(-1, dp(36)).apply { topMargin = dp(4) })
                setOnClickListener {
                    AppTheme.select(this@MainActivity, palette)
                    dialog.dismiss()
                    showHome(THEME_TAG)
                }
                liftOnFocus()
            }
            if (selected) focus = swatch
            themes.addView(swatch, LinearLayout.LayoutParams(0, -2, 1f).apply { if (index > 0) marginStart = dp(12) })
        }
        panel.addView(themes, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        var animation = AppTheme.introAnimation(this)
        var sound = AppTheme.introSound(this)
        fun state(on: Boolean) = getString(if (on) R.string.switch_on else R.string.switch_off)
        val animationButton = actionButton("", 18).apply { tag = "intro-animation"; gravity = Gravity.START or Gravity.CENTER_VERTICAL; setPadding(dp(16), 0, dp(16), 0) }
        val soundButton = actionButton("", 18).apply { tag = "intro-sound"; gravity = Gravity.START or Gravity.CENTER_VERTICAL; setPadding(dp(16), 0, dp(16), 0) }
        fun refresh() {
            animationButton.text = getString(R.string.intro_animation, state(animation))
            soundButton.text = getString(R.string.intro_sound, state(sound))
        }
        refresh()
        animationButton.setOnClickListener { animation = !animation; AppTheme.setIntro(this, animation, sound); refresh() }
        soundButton.setOnClickListener { sound = !sound; AppTheme.setIntro(this, animation, sound); refresh() }
        panel.addView(animationButton, LinearLayout.LayoutParams(-1, dp(46)).apply { topMargin = dp(18) })
        panel.addView(soundButton, LinearLayout.LayoutParams(-1, dp(46)).apply { topMargin = dp(8) })
        if (BuildConfig.DEBUG) panel.addView(actionButton(getString(R.string.live_captions_pair), 18).apply {
            tag = "live-captions-pair"
            setOnClickListener { dialog.dismiss(); showCaptionPairing(this@MainActivity) }
        }, LinearLayout.LayoutParams(-1, dp(46)).apply { topMargin = dp(8) })
        panel.addView(actionButton(getString(R.string.close_settings), 18).apply { setOnClickListener { dialog.dismiss() } },
            LinearLayout.LayoutParams(dp(120), dp(42)).apply { topMargin = dp(16) })
        dim.addView(panel, frame(dp(minOf(800, resources.configuration.screenWidthDp - 64)), -2))
        dialog.setContentView(dim)
        dialog.setOnDismissListener {
            if (screen == Screen.HOME) window.decorView.findViewWithTag<View>(THEME_TAG)?.requestFocus()
        }
        dialog.show()
        focus?.requestFocus()
    }


    // Downloads and checks a newer release in the background; the home button then installs it.
    private fun downloadRelease(tag: String) {
        if (downloadingRelease != null || readyUpdate?.name == "Amin-Live-TV-$tag.apk") return
        downloadingRelease = tag
        readyUpdate = null
        updates.execute {
            val apk = appUpdate.download(tag)
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                downloadingRelease = null
                readyUpdate = apk
                if (screen == Screen.HOME) showHome(currentFocus?.tag)
            }
        }
        if (screen == Screen.HOME) showHome(currentFocus?.tag)
    }

    // Installs a verified update, first asking for this copy's install permission if needed.
    private fun installUpdate(apk: java.io.File) {
        if (appUpdate.canInstall()) appUpdate.install(apk)
        else if (!appUpdate.requestPermission(apk, ::startActivity)) latestRelease?.let(::showUpdateFailed)
    }

    // Continues an update after the viewer returns from the install-permission page.
    private fun resumeUpdate() {
        val (apk, allowed) = appUpdate.takePending() ?: return
        if (allowed) appUpdate.install(apk)
        else AlertDialog.Builder(this).setMessage(R.string.update_permission_off)
            .setPositiveButton(android.R.string.ok, null).show()
    }

    private fun showUpdateFailed(tag: String) = openRelease(tag, getString(R.string.update_available, tag))

    private fun openRelease(tag: String, label: String) {
        val page = ReleaseCheck.page(tag)
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(page)))
        } catch (_: ActivityNotFoundException) {
            AlertDialog.Builder(this).setTitle(label)
                .setMessage(getString(R.string.update_release_link, page))
                .setPositiveButton(android.R.string.ok, null)
                .show()
        }
    }

    private fun selectCategory(selected: Category) {
        category = selected
        val edit = preferences.edit().putString("category", category.key)
        Hub.of(selected)?.let { edit.putString("hub-${it.key}", selected.key) }
        edit.apply()
    }

    private fun visibleChannels(): List<Channel> = visibleIn(category)

    private fun visibleIn(item: Category): List<Channel> {
        val now = System.currentTimeMillis()
        return catalogue.inCategory(item).filter {
            it.youtube != null || it.officialLiveUrl != null || history.isVisible(it, now)
        }
    }

    private fun savedPosition(): String? = preferences.getString("position-${category.key}", null)

    private fun openSearch() {
        if (screen == Screen.SEARCH || watching) return
        searchReturnScreen = screen
        searchReturnCategory = category
        searchQuery = ""
        searchFocusId = null
        showSearch()
    }

    private fun showSearch() {
        screen = Screen.SEARCH
        applyPendingCatalogue()
        monitor.setEnabled(foreground)
        scheduleUpdates()
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val content = column().apply { tag = "live-search-screen"; setPadding(dp(32), dp(18), dp(32), dp(18)) }
        content.addView(text(getString(R.string.search_channels), 26, bold = true), LinearLayout.LayoutParams(-1, -2))
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val input = object : EditText(this) {
            @Deprecated("TV keyboard Back must return focus to results")
            override fun onKeyPreIme(keyCode: Int, event: KeyEvent): Boolean {
                if (keyCode == KeyEvent.KEYCODE_BACK && searchKeyboardRequested) {
                    if (event.action == KeyEvent.ACTION_UP) {
                        hideSearchKeyboard()
                        focusSearchResults()
                    }
                    return true
                }
                return super.onKeyPreIme(keyCode, event)
            }
        }.apply {
            tag = "live-search-input"
            id = View.generateViewId()
            textSize = 22f
            typeface = text("", 22).typeface
            setTextColor(INK)
            setHintTextColor(MUTED)
            hint = getString(R.string.search_hint)
            background = focusSurface()
            setPadding(dp(14), dp(6), dp(14), dp(6))
            isSingleLine = true
            showSoftInputOnFocus = false
            textDirection = View.TEXT_DIRECTION_FIRST_STRONG_RTL
            inputType = InputType.TYPE_CLASS_TEXT
            imeOptions = EditorInfo.IME_ACTION_SEARCH or EditorInfo.IME_FLAG_NO_EXTRACT_UI
            filters = arrayOf(InputFilter.LengthFilter(LiveChannelSearch.MAX_QUERY))
            nextFocusDownId = GRID_ID
            setText(searchQuery)
            setSelection(length())
            setOnEditorActionListener { _, _, _ -> hideSearchKeyboard(); focusSearchResults(); true }
            onFocusChangeListener = View.OnFocusChangeListener { _, focused ->
                if (!focused) hideSearchKeyboard()
            }
            setOnKeyListener { _, code, event ->
                if (code in setOf(KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER)) {
                    if (event.action == KeyEvent.ACTION_UP) {
                        searchKeyboardRequested = true
                        getSystemService(InputMethodManager::class.java).showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)
                    }
                    true
                } else false
            }
            setOnClickListener {
                searchKeyboardRequested = true
                getSystemService(InputMethodManager::class.java).showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)
            }
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    searchQuery = s?.toString().orEmpty()
                    searchFocusId = null
                    refreshSearchResults()
                }
                override fun afterTextChanged(s: Editable?) = Unit
            })
        }
        CinematicUi.focus(input)
        searchInput = input
        row.addView(input, LinearLayout.LayoutParams(0, dp(52), 1f))
        row.addView(actionButton(getString(R.string.search_clear), 18).apply {
            tag = "live-search-clear"
            setOnClickListener { input.setText(""); input.requestFocus() }
            setPadding(dp(16), 0, dp(16), 0)
        }, LinearLayout.LayoutParams(-2, dp(48)).apply { marginStart = dp(12) })
        row.addView(actionButton(getString(R.string.search_back), 18).apply {
            tag = "live-search-back"
            setOnClickListener { leaveSearch() }
            setPadding(dp(16), 0, dp(16), 0)
        }, LinearLayout.LayoutParams(-2, dp(48)).apply { marginStart = dp(12) })
        content.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        searchCount = text("", 16, MUTED)
        content.addView(searchCount, LinearLayout.LayoutParams(-1, dp(30)))
        searchEmpty = text(getString(R.string.search_empty), 24, MUTED)
        content.addView(searchEmpty, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(20) })
        val grid = GridView(this).apply {
            tag = "live-search-results"
            id = GRID_ID
            nextFocusUpId = input.id
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            numColumns = GridView.AUTO_FIT
            columnWidth = dp(132)
            stretchMode = GridView.STRETCH_COLUMN_WIDTH
            horizontalSpacing = dp(12)
            verticalSpacing = dp(12)
            setPadding(dp(6), dp(6), dp(6), dp(8))
            CinematicUi.selectionFocus(this)
            selector = CinematicUi.selector()
            setDrawSelectorOnTop(true)
            adapter = ChannelAdapter(this@MainActivity)
            setOnItemClickListener { _, _, position, _ -> playSearchResult(currentList[position]) }
            onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: android.widget.AdapterView<*>, item: View?, position: Int, id: Long) {
                    CinematicUi.selection(parent, item)
                    searchFocusId = currentList.getOrNull(position)?.id
                }
                override fun onNothingSelected(parent: android.widget.AdapterView<*>) = Unit
            }
        }
        searchGrid = grid
        content.addView(grid, LinearLayout.LayoutParams(-1, 0, 1f))
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        install(content)
        refreshSearchResults()
        if (searchFocusId != null && currentList.isNotEmpty()) grid.requestFocus() else input.requestFocus()
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
    }

    private fun refreshSearchResults() {
        if (screen != Screen.SEARCH) return
        val selected = searchFocusId
        val now = System.currentTimeMillis()
        currentList = LiveChannelSearch.find(catalogue.channels, searchQuery) {
            it.youtube != null || it.officialLiveUrl != null || history.isVisible(it, now)
        }
        (searchGrid?.adapter as? BaseAdapter)?.notifyDataSetChanged()
        searchEmpty?.visibility = if (currentList.isEmpty()) View.VISIBLE else View.GONE
        searchCount?.text = getString(R.string.search_count, persianNumber(currentList.size))
        val index = currentList.indexOfFirst { it.id == selected }
        if (index >= 0) searchGrid?.setSelection(index)
        if (currentList.isEmpty() && searchGrid?.hasFocus() == true) searchInput?.requestFocus()
    }

    private fun hideSearchKeyboard() {
        searchKeyboardRequested = false
        getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(searchInput?.windowToken, 0)
    }

    private fun focusSearchResults() {
        if (currentList.isNotEmpty()) searchGrid?.requestFocus()
        else window.decorView.findViewWithTag<View>("live-search-clear")?.requestFocus()
    }

    private fun leaveSearch() {
        hideSearchKeyboard()
        playbackFromSearch = false
        searchGrid = null
        searchInput = null
        selectCategory(searchReturnCategory)
        if (searchReturnScreen == Screen.GRID) showGrid(savedPosition()) else showHome("live-search")
    }

    private fun playSearchResult(channel: Channel) {
        hideSearchKeyboard()
        searchFocusId = channel.id
        if (channel.officialLiveUrl != null && channel.youtube == null && channel.streams.isEmpty()) {
            openOfficialLive(channel)
            return
        }
        val selectedCategory = channel.categories.firstOrNull { it.main } ?: return
        selectCategory(selectedCategory)
        currentList = visibleChannels()
        val index = currentList.indexOfFirst { it.id == channel.id }
        if (index < 0) { showSearch(); return }
        playbackFromSearch = true
        if (channel.youtube != null) playYouTube(index) else beginPlayback(index)
    }

    private fun returnFromPlayback(focusId: String) {
        if (playbackFromSearch) {
            playbackFromSearch = false
            searchFocusId = focusId
            showSearch()
        } else showGrid(focusId)
    }

    private fun persianNumber(value: Int): String = value.toString().map { "۰۱۲۳۴۵۶۷۸۹"[it - '0'] }.joinToString("")

    private fun openCategory(selected: Category) {
        selectCategory(selected)
        showGrid(savedPosition())
    }

    private fun showGrid(focusId: String?) {
        val previousPosition = currentList.indexOfFirst { it.id == focusId }
        screen = Screen.GRID
        applyPendingCatalogue()
        currentList = visibleChannels()
        monitor.setEnabled(foreground)
        scheduleUpdates()
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val content = column().apply { tag = "cinematic-grid"; setPadding(dp(32), dp(20), dp(32), dp(18)) }
        val hub = Hub.of(category)
        val heading = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        heading.addView(text(getString(hub?.title ?: category.title), 26, bold = true), LinearLayout.LayoutParams(0, -2, 1f))
        val searchButton = actionButton(getString(R.string.search_channels), 18).apply {
            id = View.generateViewId()
            tag = "live-search"
            setPadding(dp(18), 0, dp(18), 0)
            nextFocusDownId = GRID_ID
            setOnClickListener { openSearch() }
        }
        heading.addView(searchButton, LinearLayout.LayoutParams(-2, dp(44)))
        content.addView(heading, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(10)
        })
        // Tabs for the other categories of the same home tile. Up from the grid reaches them.
        val tabs = hub?.members?.filter { it == category || hasContent(it) }.orEmpty()
        var currentTab = View.NO_ID
        if (tabs.size > 1) {
            val row = LinearLayout(this).apply { clipChildren = false; clipToPadding = false }
            for ((index, tab) in tabs.withIndex()) {
                row.addView(actionButton(getString(tab.title), 18, highlighted = tab == category).apply {
                    this.tag = tab
                    setPadding(dp(22), 0, dp(22), 0)
                    id = View.generateViewId()
                    nextFocusDownId = GRID_ID
                    if (tab == category) currentTab = id
                    setOnClickListener { if (tab != category) openCategory(tab) }
                }, LinearLayout.LayoutParams(-2, dp(44)).apply { if (index > 0) marginStart = dp(12) })
            }
            content.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(16) })
        }
        if (currentList.isEmpty()) {
            content.addView(
                text(getString(R.string.no_channels), 23, MUTED),
                LinearLayout.LayoutParams(-1, 0, 1f)
            )
            install(content)
            return
        }
        val grid = GridView(this).apply {
            id = GRID_ID
            // Up from the top row goes to the tab that is showing, not the nearest one.
            nextFocusUpId = if (currentTab != View.NO_ID) currentTab else searchButton.id
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            numColumns = GridView.AUTO_FIT
            columnWidth = dp(if (category == Category.SERIES) 148 else 132)
            stretchMode = GridView.STRETCH_COLUMN_WIDTH
            horizontalSpacing = dp(12)
            verticalSpacing = dp(12)
            setPadding(dp(6), dp(6), dp(6), dp(8))
            CinematicUi.selectionFocus(this)
            isVerticalScrollBarEnabled = false
            setDrawSelectorOnTop(true)
            selector = CinematicUi.selector()
            adapter = ChannelAdapter(this@MainActivity)
            setOnItemClickListener { _, _, position, _ ->
                val channel = currentList[position]
                when {
                    channel.youtube != null -> playYouTube(position)
                    channel.officialLiveUrl != null -> openOfficialLive(channel)
                    else -> beginPlayback(position)
                }
            }
            onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: android.widget.AdapterView<*>, item: View?, position: Int, id: Long) {
                    CinematicUi.selection(parent, item)
                    currentList.getOrNull(position)?.let(::rememberPosition)
                }

                override fun onNothingSelected(parent: android.widget.AdapterView<*>) = Unit
            }
        }
        content.addView(grid, LinearLayout.LayoutParams(-1, 0, 1f))
        install(content)
        grid.requestFocus()
        val selected = currentList.indexOfFirst { it.id == focusId }
        grid.setSelection(if (selected >= 0) selected else previousPosition.coerceIn(currentList.indices))
    }

    private fun openOfficialLive(channel: Channel) {
        val url = channel.officialLiveUrl ?: return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE)
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            AlertDialog.Builder(this)
                .setMessage(R.string.official_live_no_browser)
                .setPositiveButton(android.R.string.ok, null)
                .show()
        }
    }

    private inner class ChannelAdapter(private val context: Context) : BaseAdapter() {
        override fun getCount(): Int = currentList.size
        override fun getItem(position: Int): Channel = currentList[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, recycled: View?, parent: ViewGroup): View {
            val poster = screen == Screen.GRID && category == Category.SERIES
            val tile = recycled as? LinearLayout ?: column().apply {
                // Reserve two real Vazirmatn lines even when an official-source label is visible.
                layoutParams = android.widget.AbsListView.LayoutParams(-1, dp(if (poster) 248 else 160))
                gravity = Gravity.CENTER
                background = CinematicUi.control(this@MainActivity)
                setPadding(dp(10), dp(10), dp(10), dp(8))
                addView(ImageView(context).apply {
                    scaleType = if (poster) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    background = surface(AppTheme.current.background)
                    clipToOutline = true
                }, LinearLayout.LayoutParams(-1, dp(if (poster) 142 else 56)))
                addView(text("", 18, bold = true).apply { maxLines = 2 }, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(4) })
                addView(text("", 12, MUTED).apply { maxLines = 1 }, LinearLayout.LayoutParams(-1, -2))
            }
            val channel = getItem(position)
            logos.load(channel.logo, tile.getChildAt(0) as ImageView)
            val source = when {
                channel.youtube != null -> getString(R.string.source_youtube)
                channel.officialLiveUrl != null -> getString(R.string.source_official_site)
                else -> null
            }
            (tile.getChildAt(1) as TextView).text = channel.name
            (tile.getChildAt(2) as TextView).apply { text = source; visibility = if (source == null) View.GONE else View.VISIBLE }
            tile.contentDescription = listOfNotNull(channel.name, source).joinToString("، ")
            return tile
        }
    }


    private fun beginPlayback(index: Int) {
        if (index !in currentList.indices) return
        screen = Screen.PLAYER
        monitor.setEnabled(false)
        scheduleUpdates()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val content = FrameLayout(this).apply { tag = "native-player"; setBackgroundColor(Color.BLACK) }
        playerView = PlayerView(this).apply {
            useController = false
            resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
            isFocusable = false
            isClickable = false
            setShutterBackgroundColor(Color.BLACK)
        }
        content.addView(playerView, frame(-1, -1))
        message = text("", 22).apply {
            background = CinematicUi.panel(this@MainActivity)
            setPadding(dp(24), dp(13), dp(24), dp(13))
            visibility = View.GONE
        }
        val status = column().apply { gravity = Gravity.CENTER }
        status.addView(message, LinearLayout.LayoutParams(-2, -2))
        failureActions = LinearLayout(this).apply {
            tag = "player-failure-actions"
            gravity = Gravity.CENTER
            visibility = View.GONE
            addView(actionButton(getString(R.string.retry), 20).apply {
                tag = "retry-source"
                setOnClickListener { livePlayer?.retry() }
            }, LinearLayout.LayoutParams(dp(160), dp(48)).apply { marginEnd = dp(12) })
            alternativeAction = actionButton(getString(R.string.alternative_source), 20).apply {
                tag = "alternative-source"
                setOnClickListener { showSourcePicker() }
            }
            addView(alternativeAction, LinearLayout.LayoutParams(dp(160), dp(48)))
        }
        status.addView(failureActions, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(12) })
        content.addView(status, frame(-2, -2, Gravity.CENTER))
        val chrome = PlaybackOverlay(content, "")
        playerChrome = chrome
        channelName = chrome.titleView
        chrome.action(getString(R.string.series_play_pause), "native-pause") { livePlayer?.togglePause() }
        chrome.action(getString(R.string.previous_channel), "native-previous") { stepChannel(-1) }
        chrome.action(getString(R.string.next_channel), "native-next") { stepChannel(1) }
        chrome.action(getString(R.string.alternative_source), "native-source") { showSourcePicker() }.apply {
            visibility = if (currentList[index].streams.size > 1) View.VISIBLE else View.GONE
        }
        attachLiveChannelList(content)
        install(content)
        content.isFocusableInTouchMode = true
        content.requestFocus()
        tune(index)
    }

    // Official embedded playback. OK reveals temporary controls; Back returns to the grid.
    private fun playYouTube(index: Int) {
        val selected = currentList.getOrNull(index) ?: return
        val youtube = selected.youtube ?: return
        closePlayer()
        screen = Screen.YOUTUBE
        currentIndex = index
        rememberPosition(selected)
        monitor.setEnabled(false)
        scheduleUpdates()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val content = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        documentaryMode = false
        val player = YouTubePlayer(this, { label ->
            message.visibility = if (label == null) View.GONE else View.VISIBLE
            if (label != null) message.setText(label)
        }, ::openYouTubeApp) {
            documentaryMode = true
            if (liveChannelList?.visible == true) liveChannelList?.hide()
            documentaryNext?.visibility = View.VISIBLE
        }
        youTubePlayer = player
        content.addView(player.view, frame(-1, -1))
        message = text("", 22).apply {
            background = CinematicUi.panel(this@MainActivity)
            setPadding(dp(24), dp(13), dp(24), dp(13))
            visibility = View.GONE
        }
        content.addView(message, frame(-2, -2, Gravity.CENTER))
        val chrome = PlaybackOverlay(content, selected.name, actionsAtTop = true)
        playerChrome = chrome
        channelName = chrome.titleView
        chrome.action(getString(R.string.series_play_pause), "documentary-pause") { youTubePlayer?.togglePause() }
        documentaryNext = chrome.action(getString(R.string.next_documentary), "documentary-next") {
            youTubePlayer?.skipDocumentary(continuePlaying = true)
        }.apply { visibility = View.GONE }
        attachLiveChannelList(content)
        install(content)
        content.isFocusableInTouchMode = true
        content.requestFocus()
        chrome.show()
        val documentary = if (category in DOCUMENTARY_GROUPS) {
            youtube.playlist?.let { DocumentaryQueue(this, selected.id, it) }
        } else null
        val subtitles = SubtitlePolicy.forChannel(selected, PlayerKind.YOUTUBE)
        player.play(youtube, persianSubtitles = subtitles == SubtitleMode.PERSIAN_WHEN_AVAILABLE, queue = documentary)
    }

    // Opens one specific broadcast or playlist in the official YouTube TV app. Back there returns here.
    private fun openYouTubeApp(url: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage(YOUTUBE_TV)
        Log.i("AminYouTube", "Opening $url in the YouTube app")
        if (intent.resolveActivity(packageManager) == null) return false
        // Coming back from YouTube lands on the grid, not on a player that would hand off again.
        closePlayer()
        returnFromPlayback(currentList[currentIndex].id)
        startActivity(intent)
        return true
    }

    private fun stepYouTube(offset: Int) {
        val playable = currentList.indices.filter { currentList[it].youtube != null }
        val position = playable.indexOf(currentIndex)
        if (playable.size < 2 || position < 0) return
        playYouTube(playable[(position + offset).mod(playable.size)])
    }

    private fun tune(index: Int) {
        liveCaptions?.reset()
        currentIndex = index
        val selected = currentList[index]
        rememberPosition(selected)
        channelName.text = selected.name
        playerChrome?.layer?.findViewWithTag<View>("native-source")?.visibility =
            if (selected.streams.size > 1) View.VISIBLE else View.GONE
        if (livePlayer == null) {
            livePlayer = LivePlayer(this, playerView, history, ::showPlayerStatus, ::onPlaybackStarted)
        }
        if (liveCaptions == null) liveCaptions = LiveCaptionUi(this, playerView.parent as FrameLayout) {
            livePlayer?.captionClock() ?: CaptionClock(null, null, null, false)
        }
        livePlayer?.select(selected)
    }

    private fun showSourcePicker() {
        val player = livePlayer ?: return
        val channel = currentList.getOrNull(currentIndex) ?: return
        val choices = player.alternativeSources()
        val captionsAvailable = liveCaptions?.supports(channel) == true
        if ((!captionsAvailable && choices.isEmpty()) || sourceDialog?.isShowing == true) return
        // The modal owns focus until dismissal; don't leave a visible but unfocused control bar.
        playerChrome?.hide()
        val list = column().apply { tag = "source-picker"; setPadding(dp(20), dp(8), dp(20), dp(12)) }
        val title = if (captionsAvailable) getString(R.string.live_player_options) else getString(R.string.alternative_source_title, channel.name)
        val dialog = AlertDialog.Builder(this).setCustomTitle(text(title, 22, bold = true).apply {
            maxLines = 2; setPadding(dp(24), dp(20), dp(24), dp(8)); gravity = Gravity.START
        })
            .setView(android.widget.ScrollView(this).apply { addView(list) })
            .setNegativeButton(R.string.search_back, null).create()
        if (captionsAvailable) {
            list.addView(actionButton(liveCaptions!!.label(), 22).apply {
                tag = "live-captions-toggle"
                setOnClickListener {
                    if (livePlayer === player && currentList.getOrNull(currentIndex)?.id == channel.id) liveCaptions?.toggle(channel)
                    dialog.dismiss()
                }
            }, LinearLayout.LayoutParams(-1, dp(52)).apply { bottomMargin = dp(8) })
        }
        for (choice in choices) {
            val label = getString(if (choice.attempted) R.string.source_attempted else R.string.source_number, persianNumber(choice.number))
            list.addView(actionButton(label, 22).apply {
                tag = "source-choice-${choice.priority}"
                setOnClickListener {
                    if (livePlayer === player && currentList.getOrNull(currentIndex)?.id == channel.id) {
                        liveCaptions?.reset()
                        player.selectSource(choice.priority)
                    }
                    dialog.dismiss()
                }
            }, LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(8) })
        }
        sourceDialog = dialog
        dialog.setOnDismissListener {
            sourceDialog = null
            if (failureActions?.isShown == true) failureActions?.getChildAt(0)?.requestFocus()
            else (playerView.parent as? View)?.requestFocus()
        }
        dialog.show()
        dialog.window?.setBackgroundDrawable(CinematicUi.panel(this))
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.apply {
            typeface = text("", 18).typeface; textSize = 18f; setTextColor(INK)
            background = CinematicUi.control(this@MainActivity); CinematicUi.focus(this)
            setPadding(dp(14), 0, dp(14), 0)
            minHeight = dp(48)
        }
        list.getChildAt(0)?.requestFocus()
    }

    private fun showPlayerStatus(label: Int?, retry: Boolean) {
        if (retry && liveChannelList?.visible != true) playerChrome?.hide()
        message.visibility = if (label == null) View.GONE else View.VISIBLE
        if (label != null) message.setText(label)
        failureActions?.visibility = if (retry) View.VISIBLE else View.GONE
        alternativeAction?.visibility = if (livePlayer?.alternativeSources()?.isNotEmpty() == true) View.VISIBLE else View.GONE
        if (liveChannelList?.visible != true) {
            if (retry) failureActions?.getChildAt(0)?.requestFocus()
            else if (screen == Screen.PLAYER) (playerView.parent as? View)?.requestFocus()
        }
    }

    private fun onPlaybackStarted(channel: Channel) {
        preferences.edit()
            .putString("watched-channel", channel.id)
            .putString("watched-category", category.key)
            .apply()
        if (liveChannelList?.visible != true) playerChrome?.show()
    }

    private fun attachLiveChannelList(root: FrameLayout) {
        liveChannelList?.close()
        explicitPlaybackControls = false
        liveChannelList = LiveChannelList(root, { channel ->
            liveChannelList?.hide()
            val index = currentList.indexOfFirst { it.id == channel.id }
            if (index >= 0 && index != currentIndex && history.isVisible(channel, System.currentTimeMillis())) {
                when {
                    channel.youtube != null -> playYouTube(index)
                    channel.officialLiveUrl != null -> openOfficialLive(channel)
                    screen == Screen.PLAYER -> tune(index)
                    else -> { closePlayer(); beginPlayback(index) }
                }
            }
        }, ::showPlaybackControls)
    }

    private fun isLivePlayback(): Boolean = currentList.getOrNull(currentIndex)?.let {
        !it.isProgramme && (screen == Screen.PLAYER ||
            (screen == Screen.YOUTUBE && it.youtube?.channel != null && !documentaryMode))
    } == true

    private fun showChannelList() {
        val channels = visiblePlaybackIndices().map(currentList::get).filter {
            it.listedInApp && !it.isProgramme &&
                (it.streams.isNotEmpty() || it.youtube?.channel != null || it.officialLiveUrl != null)
        }
        if (channels.isEmpty()) return
        explicitPlaybackControls = false
        playerChrome?.hide()
        liveChannelList?.show(channels, currentList[currentIndex].id)
    }

    private fun showPlaybackControls() {
        liveChannelList?.hide()
        explicitPlaybackControls = true
        playerChrome?.show()
    }

    private fun rememberPosition(channel: Channel) {
        preferences.edit().putString("position-${category.key}", channel.id).apply()
    }

    private fun visiblePlaybackIndices(): List<Int> {
        val now = System.currentTimeMillis()
        return currentList.indices.filter { history.isVisible(currentList[it], now) }
    }

    private fun stepChannel(offset: Int) {
        val visible = visiblePlaybackIndices()
        val target = if (offset < 0) visible.lastOrNull { it < currentIndex } ?: visible.lastOrNull()
            else visible.firstOrNull { it > currentIndex } ?: visible.firstOrNull()
        if (target != null && target != currentIndex) tune(target)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (intro != null) {
            if (event.action == KeyEvent.ACTION_UP) endIntro()
            return true
        }
        val isOk = event.keyCode in setOf(KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER)
        if (event.keyCode == listOpeningKey) {
            if (event.action == KeyEvent.ACTION_UP) listOpeningKey = null
            return true
        }
        if (watching && liveChannelList?.visible == true) {
            if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                if (event.action == KeyEvent.ACTION_UP) liveChannelList?.hide()
                return true
            }
            if (event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                if (event.action == KeyEvent.ACTION_UP) showPlaybackControls()
                return true
            }
            if (event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) return true
            // Let the native list own UP/DOWN/OK; browsing cannot tune the underlying channel.
            if (event.keyCode != KeyEvent.KEYCODE_MENU) return super.dispatchKeyEvent(event)
            liveChannelList?.hide()
        }
        if (event.keyCode == KeyEvent.KEYCODE_SEARCH && !watching) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) openSearch()
            return true
        }
        if (screen == Screen.PLAYER && event.keyCode == KeyEvent.KEYCODE_CAPTIONS &&
            liveCaptions?.supports(currentList.getOrNull(currentIndex)) == true) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) liveCaptions?.toggle(currentList.getOrNull(currentIndex))
            return true
        }
        if (screen == Screen.PLAYER && event.keyCode == KeyEvent.KEYCODE_MENU &&
            (livePlayer?.alternativeSources()?.isNotEmpty() == true || liveCaptions?.supports(currentList.getOrNull(currentIndex)) == true)) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) showSourcePicker()
            return true
        }
        if (screen == Screen.PLAYER && failureActions?.isShown == true &&
            (isOk || event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT || event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT)) {
            return super.dispatchKeyEvent(event)
        }
        if (!watching) return super.dispatchKeyEvent(event)
        if (isLivePlayback()) {
            if (playerChrome?.visible != true) explicitPlaybackControls = false
            if (isOk && !explicitPlaybackControls) {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    listOpeningKey = event.keyCode
                    showChannelList()
                }
                return true
            }
            if (!explicitPlaybackControls && event.keyCode in intArrayOf(KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT)) {
                if (event.action == KeyEvent.ACTION_UP) showPlaybackControls()
                return true
            }
        }
        if (event.keyCode in intArrayOf(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_MEDIA_PLAY,
                KeyEvent.KEYCODE_MEDIA_PAUSE, KeyEvent.KEYCODE_MEDIA_NEXT)) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                if (screen == Screen.YOUTUBE) when (event.keyCode) {
                    KeyEvent.KEYCODE_MEDIA_NEXT -> youTubePlayer?.skipDocumentary(continuePlaying = true)
                    KeyEvent.KEYCODE_MEDIA_PLAY -> youTubePlayer?.resumePlayback()
                    KeyEvent.KEYCODE_MEDIA_PAUSE -> youTubePlayer?.pauseEpisode()
                    else -> youTubePlayer?.togglePause()
                } else when (event.keyCode) {
                    KeyEvent.KEYCODE_MEDIA_NEXT -> stepChannel(1)
                    KeyEvent.KEYCODE_MEDIA_PLAY -> livePlayer?.setPlaying(true)
                    KeyEvent.KEYCODE_MEDIA_PAUSE -> livePlayer?.setPlaying(false)
                    else -> livePlayer?.togglePause()
                }
            }
            return true
        }
        if (playerChrome?.dispatch(event) == true) return true
        if (playerChrome?.visible == true && event.keyCode !in intArrayOf(KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN))
            return super.dispatchKeyEvent(event)
        val offset = when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> -1
            KeyEvent.KEYCODE_DPAD_DOWN -> 1
            else -> return super.dispatchKeyEvent(event)
        }
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            if (screen == Screen.YOUTUBE) stepYouTube(offset) else stepChannel(offset)
        }
        return true
    }

    @Deprecated("Used for the Android TV Back key on API 26 and later")
    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (liveChannelList?.visible == true) { liveChannelList?.hide(); return }
        when (screen) {
            Screen.PLAYER, Screen.YOUTUBE -> {
                youTubePlayer?.skipDocumentary(continuePlaying = false)
                closePlayer()
                returnFromPlayback(currentList[currentIndex].id)
            }
            Screen.GRID -> showHome()
            Screen.SEARCH -> leaveSearch()
            Screen.HOME -> super.onBackPressed()
        }
    }

    override fun onStart() {
        super.onStart()
        foreground = true
        // Back from the series screens: «ادامهٔ تماشا» may now name a different episode.
        if (homeStale && pendingCatalogue == null && screen == Screen.HOME) showHome(currentFocus?.tag)
        showPendingCatalogue()
        monitor.setEnabled(!watching)
        scheduleUpdates()
        if (screen == Screen.PLAYER && livePlayer == null) beginPlayback(currentIndex)
        if (screen == Screen.YOUTUBE && youTubePlayer == null) playYouTube(currentIndex)
        resumeUpdate()
    }

    override fun onStop() {
        foreground = false
        homeStale = true
        endIntro(immediate = true)
        ui.removeCallbacks(fetchUpdates)
        monitor.setEnabled(false)
        closePlayer()
        super.onStop()
    }

    override fun onDestroy() {
        endIntro(immediate = true)
        ui.removeCallbacks(clockTick)
        updates.shutdownNow()
        monitor.close()
        logos.close()
        super.onDestroy()
    }

    private fun closePlayer() {
        liveChannelList?.close()
        liveChannelList = null
        listOpeningKey = null
        explicitPlaybackControls = false
        documentaryMode = false
        playerChrome?.close()
        playerChrome = null
        documentaryNext = null
        liveCaptions?.close()
        liveCaptions = null
        livePlayer?.close()
        livePlayer = null
        youTubePlayer?.close()
        youTubePlayer = null
        sourceDialog?.dismiss()
        sourceDialog = null
        failureActions = null
        alternativeAction = null
    }

    @Suppress("DEPRECATION")
    private fun immersive() {
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
    }

    private fun install(content: View) {
        content.layoutDirection = View.LAYOUT_DIRECTION_RTL
        if (watching) content.setBackgroundColor(Color.BLACK)
        else content.background = CinematicUi.backdrop()
        setContentView(content)
        immersive()
    }

    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    private fun frame(width: Int, height: Int, gravity: Int = Gravity.CENTER) =
        FrameLayout.LayoutParams(width, height, gravity)

    private fun text(label: String, size: Int, color: Int = INK, bold: Boolean = false) =
        CinematicUi.text(this, label, size, color, bold)

    private fun button(label: String, size: Int) = text(label, size, bold = true).apply {
        isFocusable = true
        isClickable = true
        background = focusSurface()
        liftOnFocus()
    }

    private fun focusSurface() = CinematicUi.control(this)

    private fun surface(fill: Int, stroke: Int? = null) =
        CinematicUi.surface(this, fill, stroke, strokeWidth = if (stroke == ACCENT) 2 else 1)

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun decoIcon(resource: Int) = ImageView(this).apply {
        setImageResource(resource); imageTintList = android.content.res.ColorStateList.valueOf(ACCENT)
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    private class SearchIcon(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ACCENT; style = Paint.Style.STROKE; strokeWidth = 2 * resources.displayMetrics.density }
        override fun onDraw(canvas: Canvas) {
            val unit = minOf(width, height).toFloat()
            canvas.drawCircle(unit * .42f, unit * .42f, unit * .27f, paint)
            canvas.drawLine(unit * .62f, unit * .62f, unit * .88f, unit * .88f, paint)
        }
    }

    private class CategoryIcon(context: Context, private val category: Category, tint: Int = ACCENT) : View(context) {
        private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tint
            style = Paint.Style.STROKE
            strokeWidth = 1.65f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            canvas.save()
            canvas.scale(width / 32f, height / 32f)
            when (category) {
                Category.DOMESTIC -> {
                    canvas.drawRoundRect(4f, 7f, 28f, 23f, 3f, 3f, pen)
                    canvas.drawLine(11f, 27f, 21f, 27f, pen)
                    canvas.drawLine(16f, 23f, 16f, 27f, pen)
                }
                Category.NEWS -> {
                    canvas.drawRoundRect(6f, 6f, 26f, 26f, 2f, 2f, pen)
                    canvas.drawRect(10f, 10f, 15f, 16f, pen)
                    canvas.drawLine(19f, 11f, 22f, 11f, pen)
                    canvas.drawLine(19f, 15f, 22f, 15f, pen)
                    canvas.drawLine(10f, 21f, 22f, 21f, pen)
                }
                Category.SPORTS -> {
                    canvas.drawCircle(16f, 16f, 10.5f, pen)
                    canvas.drawLine(9f, 9f, 23f, 23f, pen)
                    canvas.drawLine(9f, 23f, 23f, 9f, pen)
                    canvas.drawOval(12f, 5.5f, 20f, 26.5f, pen)
                }
                Category.FILM, Category.CINEMA -> {
                    canvas.drawRoundRect(5f, 11f, 27f, 26f, 2f, 2f, pen)
                    canvas.drawLine(6f, 11f, 24f, 5f, pen)
                    canvas.drawLine(13f, 9f, 11f, 7f, pen)
                    canvas.drawLine(20f, 7f, 18f, 5f, pen)
                    canvas.drawLine(5f, 16f, 27f, 16f, pen)
                }
                Category.DOCUMENTARY -> {
                    canvas.drawRoundRect(4f, 7f, 28f, 25f, 3f, 3f, pen)
                    canvas.drawLine(13f, 11.5f, 13f, 20.5f, pen)
                    canvas.drawLine(13f, 11.5f, 21f, 16f, pen)
                    canvas.drawLine(13f, 20.5f, 21f, 16f, pen)
                }
                Category.WILDLIFE -> {
                    canvas.drawOval(10f, 15f, 22f, 26f, pen)
                    canvas.drawCircle(7f, 12f, 2.5f, pen)
                    canvas.drawCircle(12.5f, 7f, 2.5f, pen)
                    canvas.drawCircle(19.5f, 7f, 2.5f, pen)
                    canvas.drawCircle(25f, 12f, 2.5f, pen)
                }
                Category.NATURE -> {
                    canvas.drawLine(16f, 4f, 7f, 20f, pen)
                    canvas.drawLine(16f, 4f, 25f, 20f, pen)
                    canvas.drawLine(7f, 20f, 25f, 20f, pen)
                    canvas.drawLine(16f, 20f, 16f, 28f, pen)
                }
                Category.SCIENCE -> {
                    canvas.drawCircle(16f, 16f, 6.5f, pen)
                    canvas.drawOval(3f, 12f, 29f, 20f, pen)
                    canvas.drawCircle(25f, 6f, 1.2f, pen)
                }
                Category.MOVIES -> {
                    canvas.drawRoundRect(5f, 6f, 27f, 26f, 2f, 2f, pen)
                    canvas.drawLine(10f, 6f, 10f, 26f, pen)
                    canvas.drawLine(22f, 6f, 22f, 26f, pen)
                    canvas.drawLine(5f, 16f, 10f, 16f, pen)
                    canvas.drawLine(22f, 16f, 27f, 16f, pen)
                }
                Category.GAMES -> {
                    canvas.drawRoundRect(5f, 6f, 27f, 26f, 4f, 4f, pen)
                    canvas.drawCircle(11f, 12f, 1f, pen)
                    canvas.drawCircle(21f, 20f, 1f, pen)
                    canvas.drawCircle(16f, 16f, 1f, pen)
                }
                Category.MOTORING -> {
                    canvas.drawRoundRect(4f, 14f, 28f, 24f, 3f, 3f, pen)
                    canvas.drawLine(7f, 14f, 11f, 7f, pen)
                    canvas.drawLine(11f, 7f, 22f, 7f, pen)
                    canvas.drawLine(22f, 7f, 26f, 14f, pen)
                    canvas.drawCircle(9f, 25f, 2f, pen)
                    canvas.drawCircle(23f, 25f, 2f, pen)
                }
                Category.CHESS -> {
                    canvas.drawCircle(16f, 8f, 4f, pen)
                    canvas.drawLine(12f, 12f, 12f, 18f, pen)
                    canvas.drawLine(20f, 12f, 20f, 18f, pen)
                    canvas.drawLine(12f, 18f, 8f, 26f, pen)
                    canvas.drawLine(20f, 18f, 24f, 26f, pen)
                    canvas.drawLine(8f, 26f, 24f, 26f, pen)
                }
                Category.DEVOTIONAL -> {
                    canvas.drawArc(10f, 5f, 27f, 24f, 70f, 270f, false, pen)
                    canvas.drawLine(6f, 19f, 6f, 27f, pen)
                    canvas.drawLine(4f, 24f, 9f, 24f, pen)
                }
                Category.SERIES -> {
                    canvas.drawRoundRect(4f, 10f, 24f, 26f, 2f, 2f, pen)
                    canvas.drawLine(8f, 6f, 28f, 6f, pen)
                    canvas.drawLine(28f, 6f, 28f, 22f, pen)
                    canvas.drawLine(11.5f, 14f, 11.5f, 22f, pen)
                    canvas.drawLine(11.5f, 14f, 17.5f, 18f, pen)
                    canvas.drawLine(11.5f, 22f, 17.5f, 18f, pen)
                }
            }
            canvas.restore()
        }
    }

    // Painter's palette: the «تنظیمات» button's icon.
    private class PaletteIcon(context: Context) : View(context) {
        private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
        }
        private val dot = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            canvas.save()
            canvas.scale(width / 32f, height / 32f)
            canvas.drawCircle(16f, 16f, 12.5f, pen)
            canvas.drawCircle(16f, 16f, 4f, pen)
            for (angle in 0 until 8) {
                canvas.save()
                canvas.rotate(angle * 45f, 16f, 16f)
                canvas.drawLine(16f, 1f, 16f, 5f, pen)
                canvas.restore()
            }
            canvas.restore()
        }
    }

    private companion object {
        val DOCUMENTARY_GROUPS = setOf(Category.DOCUMENTARY, Category.WILDLIFE, Category.NATURE)
        const val RESUME_TAG = "resume"
        const val IRANIAN_SERIES_TAG = "iranian-series"
        val GRID_ID = View.generateViewId()
        const val RESUME_SERIES_TAG = "resume-series"
        val LIVE = listOf(Category.DOMESTIC, Category.NEWS, Category.SPORTS, Category.FILM)
        const val YOUTUBE_TV = "com.google.android.youtube.tv"
        const val UPDATE_TAG = "release"
        const val CATALOGUE_INTERVAL = 15 * 60_000L
        const val RELEASE_INTERVAL = 6 * 60 * 60_000L
        const val THEME_TAG = "theme"
        const val INTRO_VOLUME = 0.7f
        // Colours come from the theme the viewer picked (AppTheme).
        val BACKGROUND get() = AppTheme.current.background
        val SURFACE get() = AppTheme.current.surface
        val SELECTED get() = AppTheme.current.selected
        val PANEL get() = (AppTheme.current.backgroundDeep and 0x00FFFFFF) or (221 shl 24)
        val INK get() = AppTheme.current.ink
        val MUTED get() = AppTheme.current.muted
        val ACCENT get() = AppTheme.current.accent
    }
}
