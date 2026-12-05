package com.enigma.aminlivetv

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.LinearGradient
import android.graphics.Path
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.ColorDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.animation.DecelerateInterpolator
import android.widget.AdapterView
import android.widget.AbsListView
import android.widget.TextView

/** Shared native presentation only. Catalogue, player and preference formats do not depend on it. */
internal object CinematicUi {
    private var regular: Typeface? = null
    private var bold: Typeface? = null
    internal const val FOCUS_SCALE = 1.035f
    internal const val FOCUS_DURATION = 180L
    private val easing = DecelerateInterpolator(1.3f)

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

    fun control(context: Context, highlighted: Boolean = false, palette: Palette = AppTheme.current): Drawable =
        DecoDrawable(context, palette, highlighted)

    fun panel(context: Context): Drawable = DecoDrawable(context, panel = true)
    // The activated child owns the complete frame, avoiding two overlaid focus borders.
    fun selector(): Drawable = ColorDrawable(Color.TRANSPARENT)

    fun focus(view: View, animate: Boolean = true) {
        val previous = view.onFocusChangeListener
        view.setOnFocusChangeListener { target, focused ->
            previous?.onFocusChange(target, focused)
            illuminate(target, focused, animate)
        }
    }

    private fun illuminate(target: View, focused: Boolean, animate: Boolean = true) {
        target.animate().cancel()
        target.isActivated = focused
        val scale = if (focused) FOCUS_SCALE else 1f
        if (animate && ValueAnimator.areAnimatorsEnabled()) {
            // Cache only this small control during its transition, not the whole TV surface.
            // Android restores the original layer on completion/cancellation; reduced motion
            // never creates a layer. Avoid replaying decorative paths on every scaled frame.
            target.animate().scaleX(scale).scaleY(scale).setDuration(FOCUS_DURATION).setInterpolator(easing).withLayer().start()
        } else { target.scaleX = scale; target.scaleY = scale }
        // Convex-path cast shadows are costly on software/older GPUs. The shaded bevel and
        // concentric warm edge provide depth without a blurred shadow mask.
        target.elevation = 0f
    }

    /** Adapter items are selected, not individually focusable. Preserve the adapter's key handling. */
    fun selection(parent: AdapterView<*>, item: View?) {
        val previous = parent.getTag(R.id.deco_selected_item) as? View
        if (previous !== item) previous?.let { illuminate(it, false) }
        parent.setTag(R.id.deco_selected_item, item)
        item?.let { illuminate(it, parent.hasFocus()) }
    }

    fun selectionFocus(parent: AbsListView) {
        parent.clipToPadding = false
        parent.clipChildren = false
        val previous = parent.onFocusChangeListener
        parent.setOnFocusChangeListener { v, focused ->
            previous?.onFocusChange(v, focused)
            selection(parent, parent.selectedView)
        }
        // AbsListView can reset child activation while binding/layout. Reconcile after that pass,
        // including the initial selection and recycled rows, without replacing key/selection logic.
        val reconcile = ViewTreeObserver.OnGlobalLayoutListener {
            val item = parent.selectedView
            val active = parent.hasFocus()
            for (index in 0 until parent.childCount) {
                val child = parent.getChildAt(index)
                val shouldGlow = active && child === item
                if (child.isActivated != shouldGlow) illuminate(child, shouldGlow)
            }
            parent.setTag(R.id.deco_selected_item, item)
        }
        var observer: ViewTreeObserver? = null
        // A ViewTreeObserver belongs to the window after attachment. Remove our listener when
        // leaving a screen so old grids cannot retain activities or perform background layout work.
        parent.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) {
                observer = parent.viewTreeObserver.also { it.addOnGlobalLayoutListener(reconcile) }
            }
            override fun onViewDetachedFromWindow(view: View) {
                observer?.takeIf { it.isAlive }?.removeOnGlobalLayoutListener(reconcile)
                observer = null
            }
        })
    }

    fun playerTitle(context: Context, label: String) = text(context, label, 20, strong = true).apply {
        gravity = Gravity.START or Gravity.CENTER_VERTICAL
        maxLines = 2
        maxWidth = dp(context, 620)
        background = panel(context)
        setPadding(dp(context, 18), dp(context, 8), dp(context, 18), dp(context, 8))
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    /** One static stage wash and thin architectural lines; no continuous redraw or bitmap. */
    fun backdrop(): Drawable = object : Drawable() {
        val p = AppTheme.current
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var wash: Shader? = null
        private val architecture = Path()
        override fun onBoundsChange(bounds: Rect) {
            val w = bounds.width().toFloat().coerceAtLeast(1f)
            val h = bounds.height().toFloat().coerceAtLeast(1f)
            wash = LinearGradient(0f, 0f, w, h,
                intArrayOf(DecoDrawable.blend(p.background, p.accent, .065f), p.background,
                    DecoDrawable.blend(p.background, p.tileStart, .6f)), floatArrayOf(0f, .52f, 1f), Shader.TileMode.CLAMP)
            architecture.reset()
            val inset = w * .014f
            architecture.moveTo(inset, h * .38f); architecture.lineTo(inset, h * .08f)
            architecture.lineTo(w * .045f, h * .025f); architecture.lineTo(w * .22f, h * .025f)
            architecture.moveTo(w - inset, h * .62f); architecture.lineTo(w - inset, h * .92f)
            architecture.lineTo(w * .955f, h * .975f); architecture.lineTo(w * .78f, h * .975f)
            for (i in 0..2) {
                val x = inset + i * w * .006f
                architecture.moveTo(x, h * .82f); architecture.lineTo(x, h * .94f - i * h * .012f)
                architecture.lineTo(w * .13f, h * .94f - i * h * .012f)
                architecture.moveTo(w - x, h * .18f); architecture.lineTo(w - x, h * .06f + i * h * .012f)
                architecture.lineTo(w * .87f, h * .06f + i * h * .012f)
            }
        }
        override fun draw(canvas: Canvas) {
            paint.style = Paint.Style.FILL; paint.alpha = 255; paint.shader = wash
            canvas.drawRect(bounds, paint)
            paint.shader = null; paint.style = Paint.Style.STROKE; paint.strokeWidth = 1f
            paint.color = p.accent; paint.alpha = 68
            canvas.drawPath(architecture, paint)
        }
        override fun setAlpha(alpha: Int) = Unit
        override fun setColorFilter(colorFilter: ColorFilter?) = Unit
        @Deprecated("Deprecated in Android") override fun getOpacity() = PixelFormat.OPAQUE
    }
}
