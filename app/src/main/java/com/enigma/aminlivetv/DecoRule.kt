package com.enigma.aminlivetv

import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable

/** A short left-side fan and keyline leave the Persian heading at the right unobstructed. */
internal class DecoRule(context: Context) : Drawable() {
    private val unit = context.resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AppTheme.current.accent; alpha = 115; style = Paint.Style.STROKE; strokeWidth = unit * .7f
    }
    private val path = Path()
    override fun onBoundsChange(bounds: Rect) {
        val x = bounds.left + 5f * unit; val y = bounds.exactCenterY(); val d = 3f * unit
        path.reset(); path.moveTo(x, y); path.lineTo(x + d, y - d); path.lineTo(x + 2*d, y)
        path.lineTo(x + d, y + d); path.close()
        path.moveTo(x + 4*d, y); path.lineTo(bounds.left + bounds.width() * .52f, y)
        path.moveTo(x + 4*d, y - 2*unit); path.lineTo(x + 16*d, y - 2*unit)
        path.moveTo(x + 4*d, y + 2*unit); path.lineTo(x + 16*d, y + 2*unit)
    }
    override fun draw(canvas: Canvas) = canvas.drawPath(path, paint)
    override fun setAlpha(alpha: Int) { paint.alpha = alpha; invalidateSelf() }
    override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter; invalidateSelf() }
    @Deprecated("Deprecated in Android") override fun getOpacity() = PixelFormat.TRANSLUCENT
}
