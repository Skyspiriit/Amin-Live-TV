package com.enigma.aminlivetv

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.TextView

/** Shared native presentation only. Catalogue, player and preference formats do not depend on it. */
internal object CinematicUi {
    private var regular: Typeface? = null
    private var bold: Typeface? = null

    fun dp(context: Context, value: Int) = (value * context.resources.displayMetrics.density + .5f).toInt()

    fun text(context: Context, label: String, size: Int, color: Int = AppTheme.current.ink,
             strong: Boolean = false) = TextView(context).apply {
        text = label
        textSize = size.toFloat()
        gravity = Gravity.CENTER
        textDirection = View.TEXT_DIRECTION_FIRST_STRONG_RTL
        setTextColor(color)
        if (regular == null) regular = context.resources.getFont(R.font.vazirmatn_regular)
        if (bold == null) bold = context.resources.getFont(R.font.vazirmatn_bold)
        typeface = if (strong) bold else regular
        ellipsize = TextUtils.TruncateAt.END
    }

    fun surface(context: Context, fill: Int, stroke: Int? = null, radius: Int = 9,
                strokeWidth: Int = 1) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(context, radius).toFloat()
        if (stroke != null) setStroke(dp(context, strokeWidth), stroke)
    }

    fun control(context: Context, highlighted: Boolean = false) = StateListDrawable().apply {
        val p = AppTheme.current
        addState(intArrayOf(android.R.attr.state_focused), surface(context, p.selected, p.focus, strokeWidth = 2))
        addState(intArrayOf(), surface(context, if (highlighted) p.tileStart else p.surface, p.line))
    }

    fun focus(view: View) {
        view.setOnFocusChangeListener { target, focused ->
            target.animate().cancel()
            val scale = if (focused) 1.018f else 1f
            if (ValueAnimator.areAnimatorsEnabled()) {
                target.animate().scaleX(scale).scaleY(scale).setDuration(120).start()
            } else { target.scaleX = scale; target.scaleY = scale }
            target.elevation = dp(view.context, if (focused) 4 else 0).toFloat()
        }
    }

    fun playerTitle(context: Context, label: String) = text(context, label, 20, strong = true).apply {
        gravity = Gravity.START or Gravity.CENTER_VERTICAL
        maxLines = 2
        maxWidth = dp(context, 620)
        background = surface(context, (AppTheme.current.background and 0x00ffffff) or 0xDD000000.toInt())
        setPadding(dp(context, 18), dp(context, 8), dp(context, 18), dp(context, 8))
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    /** Static two-light wash from the reference CSS; no artwork, blur, bitmap or animation layer. */
    fun backdrop(): Drawable = object : Drawable() {
        val p = AppTheme.current
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var topLight: Shader? = null
        private var bottomLight: Shader? = null
        override fun onBoundsChange(bounds: Rect) {
            val w = bounds.width().toFloat().coerceAtLeast(1f)
            val h = bounds.height().toFloat().coerceAtLeast(1f)
            topLight = RadialGradient(w * .88f, -h * .12f, w * .75f,
                p.lightTop, Color.TRANSPARENT, Shader.TileMode.CLAMP)
            bottomLight = RadialGradient(0f, h * 1.12f, w * .6f,
                p.lightBottom, Color.TRANSPARENT, Shader.TileMode.CLAMP)
        }
        override fun draw(canvas: Canvas) {
            canvas.drawColor(p.background)
            paint.shader = topLight
            canvas.drawRect(bounds, paint)
            paint.shader = bottomLight
            canvas.drawRect(bounds, paint)
        }
        override fun setAlpha(alpha: Int) = Unit
        override fun setColorFilter(colorFilter: ColorFilter?) = Unit
        @Deprecated("Deprecated in Android") override fun getOpacity() = PixelFormat.OPAQUE
    }
}
