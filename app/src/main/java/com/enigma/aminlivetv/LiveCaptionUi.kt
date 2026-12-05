package com.enigma.aminlivetv

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import java.util.concurrent.Executors

internal class LiveCaptionUi(private val activity: Activity, content: FrameLayout,
                             private val clock: () -> CaptionClock) : AutoCloseable {
    private val settings = CaptionSettings(activity)
    private var session: LiveCaptionSession? = null
    val enabled: Boolean get() = session != null
    internal val renderEvidence: JSONObject? get() = session?.renderEvidence
    private fun dp(value: Int) = (value * activity.resources.displayMetrics.density).toInt()
    private val overlay = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        isFocusable = false
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    private val caption = CinematicUi.text(activity, "", 24, Color.WHITE, false).apply {
        tag = "live-persian-caption"
        maxLines = 2
        gravity = Gravity.CENTER
        textDirection = View.TEXT_DIRECTION_RTL
        layoutDirection = View.LAYOUT_DIRECTION_RTL
        setBackgroundColor(0xD908090B.toInt())
        setPadding(dp(18), dp(7), dp(18), dp(7))
        visibility = View.GONE
    }
    private val status = CinematicUi.text(activity, "", 16, Color.WHITE, false).apply {
        tag = "live-caption-status"
        maxLines = 2
        gravity = Gravity.CENTER
        setBackgroundColor(0xBB08090B.toInt())
        setPadding(dp(12), dp(3), dp(12), dp(3))
        visibility = View.GONE
    }
    init {
        overlay.addView(caption, LinearLayout.LayoutParams(-2, -2))
        overlay.addView(status, LinearLayout.LayoutParams(-2, -2))
        content.addView(overlay, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply {
            bottomMargin = dp(108); leftMargin = dp(56); rightMargin = dp(56)
        })
    }
    fun supports(channel: Channel?) = BuildConfig.DEBUG && channel?.id in liveCaptionChannels && channel?.streams?.isNotEmpty() == true
    fun toggle(channel: Channel?) {
        if (!supports(channel)) return
        if (enabled) { reset(); return }
        val endpoint = settings.load()
        if (endpoint == null) {
            status.text = activity.getString(R.string.live_captions_setup_required)
            status.visibility = View.VISIBLE
            return
        }
        val snapshot = clock()
        val source = snapshot.source ?: return
        session = LiveCaptionSession(endpoint, channel!!.id, source, clock) { text, state, test ->
            if (state == "source_changed") session = null
            caption.text = text.orEmpty()
            caption.visibility = if (text.isNullOrEmpty()) View.GONE else View.VISIBLE
            val label = when {
                state == "off" -> null
                state == "starting" || state == "idle" -> R.string.live_captions_connecting
                state == "no_clock" -> R.string.live_captions_no_clock
                state == "unavailable" || state == "source_changed" -> R.string.live_captions_unavailable
                test -> R.string.live_captions_test_media
                else -> null
            }
            status.text = label?.let(activity::getString).orEmpty()
            status.visibility = if (label == null) View.GONE else View.VISIBLE
        }
    }
    fun label(): String = activity.getString(R.string.live_captions) + " · " + activity.getString(
        if (enabled) R.string.switch_on else R.string.switch_off)
    fun reset() { session?.close(); session = null; caption.visibility = View.GONE; status.visibility = View.GONE }
    override fun close() { reset(); (overlay.parent as? FrameLayout)?.removeView(overlay) }
}

/** One-time owner setup. The leaf fingerprint is verified out of band before entering the code. */
internal fun showCaptionPairing(activity: Activity) {
    val settings = CaptionSettings(activity)
    fun dp(value: Int) = (value * activity.resources.displayMetrics.density).toInt()
    val list = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(24), dp(8), dp(24), dp(8)) }
    fun input(label: Int, type: Int): EditText {
        list.addView(CinematicUi.text(activity, activity.getString(label), 18, AppTheme.current.ink, false))
        return EditText(activity).apply {
            textSize = 18f; setTextColor(Color.WHITE); inputType = type; isSingleLine = true
            layoutDirection = View.LAYOUT_DIRECTION_LTR; textDirection = View.TEXT_DIRECTION_LTR
            list.addView(this, LinearLayout.LayoutParams(-1, dp(48)))
        }
    }
    list.addView(CinematicUi.text(activity, activity.getString(R.string.live_captions_pair_hint), 18, AppTheme.current.ink, false))
    val address = input(R.string.live_captions_address, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI)
    val pin = input(R.string.live_captions_fingerprint, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS)
    val code = input(R.string.live_captions_code, InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD)
    val result = CinematicUi.text(activity, "", 18, AppTheme.current.ink, false)
    list.addView(result)
    val executor = Executors.newSingleThreadExecutor()
    var http: CaptionHttp? = null
    val dialog = AlertDialog.Builder(activity).setTitle(R.string.live_captions_pair)
        .setView(ScrollView(activity).apply { addView(list) })
        .setPositiveButton(R.string.live_captions_connect, null)
        .setNeutralButton(R.string.live_captions_disconnect) { _, _ -> settings.clear() }
        .setNegativeButton(R.string.search_back, null).create()
    dialog.setOnDismissListener { http?.close(); executor.shutdownNow() }
    dialog.setOnShowListener {
        dialog.window?.setBackgroundDrawable(CinematicUi.panel(activity))
        for (which in listOf(AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_NEUTRAL)) {
            dialog.getButton(which).apply {
                textSize = 18f; setTextColor(AppTheme.current.ink)
                background = CinematicUi.control(activity); CinematicUi.focus(this)
            }
        }
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val endpoint = runCatching { CaptionEndpoint(address.text.toString().trim(),
                pin.text.toString().replace(":", "").replace(" ", "").lowercase()) }.getOrNull()
            val pairingCode = code.text.toString()
            if (endpoint == null || !pairingCode.matches(Regex("[0-9]{6}"))) {
                result.setText(R.string.live_captions_pair_invalid); return@setOnClickListener
            }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = false
            result.setText(R.string.live_captions_connecting)
            executor.execute {
                val paired = runCatching {
                    CaptionHttp(endpoint).use { client ->
                        http = client
                        val response = client.request("/v1/pair", JSONObject().put("code", pairingCode))
                        require(response.getInt("version") == 1)
                        endpoint.copy(token = response.getString("token"))
                    }
                }.getOrNull()
                activity.runOnUiThread {
                    if (!dialog.isShowing || activity.isDestroyed) return@runOnUiThread
                    val saved = paired != null && runCatching { settings.save(paired) }.isSuccess
                    result.setText(if (saved) R.string.live_captions_paired else R.string.live_captions_pair_failed)
                    code.text.clear()
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = true
                }
            }
        }
    }
    dialog.show()
}
