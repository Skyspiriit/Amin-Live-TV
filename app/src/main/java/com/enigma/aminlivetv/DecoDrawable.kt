package com.enigma.aminlivetv

import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable

/** Native, static Art Deco metalwork. Geometry/shaders are cached at layout, never in draw(). */
internal class DecoDrawable(context: Context, private val palette: Palette = AppTheme.current,
                            private val highlighted: Boolean = false,
                            private val panel: Boolean = false) : Drawable() {
    private val unit = context.resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val outer = Path()
    private val engraving = Path()
    private var normal: Shader? = null
    private var focused: Shader? = null
    private var pressed: Shader? = null
    private var active = false
    private var down = false
    private var chosen = highlighted
    private var enabled = true
    private var opacity = 255
    internal val illuminated get() = active

    override fun isStateful() = true
    override fun onStateChange(state: IntArray): Boolean {
        val nextActive = android.R.attr.state_focused in state || android.R.attr.state_activated in state
        val nextDown = android.R.attr.state_pressed in state
        val nextChosen = highlighted || android.R.attr.state_selected in state
        val nextEnabled = panel || android.R.attr.state_enabled in state
        if (active == nextActive && down == nextDown && chosen == nextChosen && enabled == nextEnabled) return false
        active = nextActive; down = nextDown; chosen = nextChosen; enabled = nextEnabled
        invalidateSelf()
        return true
    }

    override fun onBoundsChange(bounds: Rect) {
        val l = bounds.left + 3f * unit; val t = bounds.top + 3f * unit
        val r = bounds.right - 3f * unit; val b = bounds.bottom - 3f * unit
        if (r <= l || b <= t) return
        val cut = minOf(9f * unit, (b - t) / 5f)
        chamfer(outer, l, t, r, b, cut)
        chamfer(engraving, l + 3f * unit, t + 3f * unit, r - 3f * unit, b - 3f * unit, cut * .72f)
        val surface = if (panel) palette.surface else palette.tileStart
        val glint = (1.5f * unit / (b - t)).coerceAtMost(.08f)
        // Bake the upper glint/lower bevel into one fill; no separate highlight/shadow passes.
        normal = LinearGradient(0f, t, 0f, b, intArrayOf(blend(surface, palette.ink, .25f),
            blend(surface, palette.accent, .11f), surface, blend(palette.background, palette.surface, .4f)),
            floatArrayOf(0f, glint, .43f, 1f), Shader.TileMode.CLAMP)
        focused = LinearGradient(0f, t, 0f, b, intArrayOf(blend(palette.selected, palette.focus, .6f),
            blend(palette.selected, palette.accent, .20f), palette.selected, palette.surface),
            floatArrayOf(0f, glint, .46f, 1f), Shader.TileMode.CLAMP)
        pressed = LinearGradient(0f, t, 0f, b, palette.background, palette.selected, Shader.TileMode.CLAMP)
        // Stepped returns echo classic theatre door frames; no bitmap or blurred shadow layer.
        val n = 7f * unit; val y = minOf(17f * unit, (b - t) * .32f)
        // Inner border and corner returns share one engraved-metal pass.
        engraving.moveTo(l + n, t + y); engraving.lineTo(l + n, t + n); engraving.lineTo(l + y, t + n)
        engraving.moveTo(r - y, t + n); engraving.lineTo(r - n, t + n); engraving.lineTo(r - n, t + y)
        engraving.moveTo(l + n, b - y); engraving.lineTo(l + n, b - n); engraving.lineTo(l + y, b - n)
        engraving.moveTo(r - y, b - n); engraving.lineTo(r - n, b - n); engraving.lineTo(r - n, b - y)
    }

    override fun draw(canvas: Canvas) {
        paint.alpha = if (enabled) opacity else opacity / 2
        paint.style = Paint.Style.FILL
        paint.shader = if (down) pressed else if (active || chosen) focused else normal
        canvas.drawPath(outer, paint)
        paint.shader = null
        paint.style = Paint.Style.STROKE
        // Concentric translucent keylines make a restrained glow, entirely inside drawable bounds.
        if (active) {
            stroke(canvas, outer, palette.focus, 6f, 24)
            stroke(canvas, outer, palette.focus, 3.5f, 52)
        }
        stroke(canvas, outer, if (active) palette.focus else if (chosen) palette.accent else palette.line,
            if (active) 1.65f else 1f, 255)
        stroke(canvas, engraving, if (active) palette.focus else palette.accent, .7f, if (active) 190 else 105)
    }

    private fun stroke(canvas: Canvas, path: Path, color: Int, width: Float, alpha: Int) {
        paint.color = color; paint.alpha = alpha * opacity / 255 * (if (enabled) 2 else 1) / 2
        paint.strokeWidth = width * unit
        canvas.drawPath(path, paint)
    }
    override fun getOutline(outline: Outline) { if (!outer.isEmpty) outline.setConvexPath(outer) }
    override fun setAlpha(alpha: Int) { opacity = alpha; invalidateSelf() }
    override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter; invalidateSelf() }
    @Deprecated("Deprecated in Android") override fun getOpacity() = PixelFormat.TRANSLUCENT

    companion object {
        private fun chamfer(p: Path, l: Float, t: Float, r: Float, b: Float, c: Float) {
            p.reset(); p.moveTo(l + c, t); p.lineTo(r - c, t); p.lineTo(r, t + c)
            p.lineTo(r, b - c); p.lineTo(r - c, b); p.lineTo(l + c, b)
            p.lineTo(l, b - c); p.lineTo(l, t + c); p.close()
        }
        internal fun blend(a: Int, b: Int, fraction: Float): Int = Color.rgb(
            (Color.red(a) + (Color.red(b) - Color.red(a)) * fraction).toInt(),
            (Color.green(a) + (Color.green(b) - Color.green(a)) * fraction).toInt(),
            (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * fraction).toInt())
    }
}
