package com.enigma.aminlivetv

import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/** Controls overlay the video; they never participate in measuring its available rectangle. */
internal class PlaybackOverlay(private val root: FrameLayout, title: String, actionsAtTop: Boolean = false) {
    private val ui = Handler(Looper.getMainLooper())
    private val context = root.context
    val titleView = CinematicUi.playerTitle(context, title)
    val layer = FrameLayout(context).apply { tag = "playback-overlay" }
    val actions = LinearLayout(context).apply {
        gravity = Gravity.CENTER
        layoutDirection = View.LAYOUT_DIRECTION_RTL
        background = CinematicUi.panel(context)
        setPadding(dp(10), dp(10), dp(10), dp(10))
    }
    private var pinned = false
    private var revealingKey: Int? = null
    private val dismiss = Runnable { hide() }
    val visible get() = layer.visibility == View.VISIBLE

    init {
        root.isFocusableInTouchMode = true
        layer.addView(titleView, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START).apply {
            marginStart = dp(28); topMargin = dp(22)
        })
        layer.addView(actions, FrameLayout.LayoutParams(-1, -2, if (actionsAtTop) Gravity.TOP else Gravity.BOTTOM).apply {
            leftMargin = dp(28); rightMargin = dp(28)
            if (actionsAtTop) topMargin = dp(82) else bottomMargin = dp(22)
        })
        root.addView(layer, FrameLayout.LayoutParams(-1, -1))
        layer.visibility = View.GONE
    }

    fun action(label: String, tag: String, run: () -> Unit): TextView =
        CinematicUi.text(context, label, 17, strong = true).apply {
            this.tag = tag
            maxLines = 2
            isFocusable = true
            isClickable = true
            background = CinematicUi.control(context)
            CinematicUi.focus(this)
            setOnClickListener { touch(); run() }
            actions.addView(this, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                setMargins(dp(4), 0, dp(4), 0)
            })
        }

    fun show(focus: View? = null, keepVisible: Boolean = false) {
        pinned = keepVisible
        layer.visibility = View.VISIBLE
        (focus ?: (0 until actions.childCount).map(actions::getChildAt).firstOrNull { it.visibility == View.VISIBLE })?.requestFocus()
        touch()
    }

    fun touch() {
        ui.removeCallbacks(dismiss)
        if (visible && !pinned) ui.postDelayed(dismiss, HIDE_MS)
    }

    fun hide() {
        ui.removeCallbacks(dismiss)
        layer.visibility = View.GONE
        root.requestFocus()
    }

    /** Consume both halves of the revealing OK so it cannot also click Pause. */
    fun dispatch(event: KeyEvent): Boolean {
        val ok = event.keyCode in intArrayOf(KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER)
        if (event.keyCode == revealingKey) {
            if (event.action == KeyEvent.ACTION_UP) revealingKey = null
            return true
        }
        if (ok && !visible) {
            if (event.action == KeyEvent.ACTION_DOWN) { revealingKey = event.keyCode; show() }
            return true
        }
        if (visible && event.action == KeyEvent.ACTION_DOWN && event.keyCode != KeyEvent.KEYCODE_BACK) touch()
        return false
    }

    fun close() { ui.removeCallbacksAndMessages(null) }
    private fun dp(value: Int) = CinematicUi.dp(context, value)
    companion object { const val HIDE_MS = 3000L }
}
