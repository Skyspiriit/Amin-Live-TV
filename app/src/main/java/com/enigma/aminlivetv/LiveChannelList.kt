package com.enigma.aminlivetv

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ListView

/** A recycled native list over the original video rectangle; opening it never touches the player. */
internal class LiveChannelList(private val root: FrameLayout, private val select: (Channel) -> Unit,
                               private val controls: () -> Unit) {
    private val context = root.context
    val layer = object : LinearLayout(context) {
        override fun focusSearch(focused: View?, direction: Int): View? {
            val next = super.focusSearch(focused, direction) ?: return focused
            var ancestor: View? = next
            while (ancestor != null && ancestor !== this) ancestor = ancestor.parent as? View
            return if (ancestor === this) next else focused
        }
    }.apply {
        tag = "live-channel-list"
        orientation = LinearLayout.VERTICAL
        layoutDirection = View.LAYOUT_DIRECTION_RTL
        background = CinematicUi.panel(context)
        setPadding(dp(16), dp(12), dp(16), dp(12))
        visibility = View.GONE
    }
    private val list = ListView(context).apply {
        tag = "live-channel-rows"
        divider = null
        dividerHeight = dp(8)
        setPadding(dp(6), dp(6), dp(6), dp(6))
        isVerticalScrollBarEnabled = true
        selector = CinematicUi.selector()
        CinematicUi.selectionFocus(this)
        setOnItemClickListener { _, _, index, _ -> select(entries[index]) }
        onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>, item: View?, position: Int, id: Long) =
                CinematicUi.selection(parent, item)
            override fun onNothingSelected(parent: android.widget.AdapterView<*>) = Unit
        }
    }
    private var entries = emptyList<Channel>()
    val visible get() = layer.isShown
    init {
        layer.addView(CinematicUi.text(context, context.getString(R.string.live_channel_list), 24, strong = true),
            LinearLayout.LayoutParams(-1, dp(48)))
        layer.addView(list, LinearLayout.LayoutParams(-1, dp(280)))
        layer.addView(CinematicUi.text(context, context.getString(R.string.live_channel_hint), 14,
            AppTheme.current.muted).apply { maxLines = 1 }, LinearLayout.LayoutParams(-1, dp(32)))
        layer.addView(CinematicUi.text(context, context.getString(R.string.live_controls), 18, strong = true).apply {
            tag = "live-list-controls"
            isFocusable = true; isClickable = true
            background = CinematicUi.control(context)
            CinematicUi.focus(this, animate = false)
            setOnClickListener { controls() }
        }, LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(8) })
        root.addView(layer, FrameLayout.LayoutParams(dp(360), -2, Gravity.CENTER_VERTICAL or Gravity.START).apply {
            marginStart = dp(28)
        })
    }
    fun show(channels: List<Channel>, currentId: String) {
        if (channels.isEmpty()) return
        entries = channels
        list.adapter = object : BaseAdapter() {
            override fun getCount() = entries.size
            override fun getItem(position: Int) = entries[position]
            override fun getItemId(position: Int) = position.toLong()
            override fun getView(position: Int, recycled: View?, parent: ViewGroup): View =
                (recycled as? android.widget.TextView ?: CinematicUi.text(context, "", 20, strong = true).apply {
                    layoutParams = android.widget.AbsListView.LayoutParams(-1, dp(76))
                    maxLines = 2
                    setPadding(dp(12), 0, dp(12), 0)
                    background = CinematicUi.control(context)
                }).apply {
                    val channel = entries[position]
                    tag = "live-list-${channel.id}"
                    text = if (channel.id == currentId) "✓ ${channel.name}" else channel.name
                    contentDescription = channel.name + if (channel.id == currentId)
                        "، ${context.getString(R.string.live_now_playing)}" else ""
                }
        }
        val visibleRows = minOf(entries.size, 3)
        list.layoutParams.height = dp(visibleRows * 76 + (visibleRows - 1) * 8 + 12)
        layer.visibility = View.VISIBLE
        list.requestFocus()
        list.setSelection(entries.indexOfFirst { it.id == currentId }.coerceAtLeast(0))
    }
    fun hide() { layer.visibility = View.GONE; root.requestFocus() }
    fun close() { (layer.parent as? ViewGroup)?.removeView(layer); entries = emptyList() }
    private fun dp(value: Int) = CinematicUi.dp(context, value)
}
