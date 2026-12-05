package com.enigma.aminlivetv

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.Drawable

/** Small, static theatre illustrations. No downloaded hero art, bitmap decoding or animation. */
internal class CinemaCardArt(private val category: Category) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private var wash: Shader? = null
    private var shade: Shader? = null
    private val color = when (category) {
        Category.DOMESTIC -> Color.rgb(91, 73, 48)
        Category.NEWS -> Color.rgb(30, 66, 83)
        Category.SPORTS, Category.CHESS -> Color.rgb(28, 72, 60)
        Category.DOCUMENTARY, Category.WILDLIFE, Category.NATURE -> Color.rgb(45, 70, 53)
        Category.SCIENCE -> Color.rgb(53, 49, 89)
        Category.SERIES -> Color.rgb(91, 58, 42)
        Category.GAMES -> Color.rgb(52, 48, 71)
        else -> Color.rgb(77, 42, 40)
    }
    private val gold = Color.rgb(223, 184, 116)
    override fun onBoundsChange(bounds: Rect) {
        wash = LinearGradient(0f, 0f, bounds.width().toFloat(), bounds.height().toFloat(),
            intArrayOf(DecoDrawable.blend(color, Color.BLACK, .45f), color), null, Shader.TileMode.CLAMP)
        shade = LinearGradient(0f, 0f, 0f, bounds.height().toFloat(),
            intArrayOf(0x00000000, 0x20000000, 0xee09090c.toInt()), floatArrayOf(0f, .4f, 1f), Shader.TileMode.CLAMP)
    }
    override fun draw(canvas: Canvas) {
        paint.shader = wash; paint.style = Paint.Style.FILL; paint.alpha = 255
        canvas.drawRect(bounds, paint); paint.shader = null
        canvas.save()
        canvas.scale(bounds.width() / 300f, bounds.height() / 170f)
        // A wide illustration sits to the left of the RTL title, like Player's backdrop heroes.
        when (category) {
            Category.DOMESTIC -> television(canvas)
            Category.NEWS -> globe(canvas)
            Category.SPORTS, Category.CHESS -> stadium(canvas)
            Category.DOCUMENTARY, Category.WILDLIFE, Category.NATURE -> landscape(canvas)
            Category.SCIENCE -> cosmos(canvas)
            Category.SERIES -> city(canvas)
            Category.GAMES -> tickets(canvas)
            else -> cinema(canvas)
        }
        canvas.restore()
        paint.shader = shade; paint.alpha = 255; paint.style = Paint.Style.FILL
        canvas.drawRect(bounds, paint); paint.shader = null
    }
    private fun fill(color: Int, alpha: Int = 255) { paint.color = color; paint.alpha = alpha; paint.style = Paint.Style.FILL }
    private fun line(color: Int = gold, width: Float = 1.5f, alpha: Int = 180) {
        paint.color = color; paint.alpha = alpha; paint.style = Paint.Style.STROKE; paint.strokeWidth = width
    }
    private fun television(c: Canvas) {
        fill(Color.BLACK, 65); c.drawRoundRect(23f, 25f, 159f, 117f, 9f, 9f, paint)
        line(width = 2f); c.drawRoundRect(27f, 29f, 155f, 113f, 8f, 8f, paint)
        line(alpha = 90); c.drawRoundRect(35f, 36f, 132f, 104f, 5f, 5f, paint)
        c.drawLine(65f, 14f, 87f, 29f, paint); c.drawLine(108f, 13f, 87f, 29f, paint)
        c.drawLine(47f, 113f, 41f, 122f, paint); c.drawLine(131f, 113f, 137f, 122f, paint)
        c.drawCircle(143f, 50f, 3f, paint); c.drawCircle(143f, 63f, 3f, paint)
        fill(gold, 28); c.drawRoundRect(39f, 40f, 128f, 99f, 4f, 4f, paint)
    }
    private fun globe(c: Canvas) {
        line(alpha = 145); c.drawCircle(82f, 69f, 48f, paint)
        c.drawOval(59f, 21f, 105f, 117f, paint); c.drawOval(35f, 48f, 130f, 90f, paint)
        c.drawLine(34f, 69f, 130f, 69f, paint); c.drawLine(82f, 21f, 82f, 117f, paint)
        line(width = 5f, alpha = 90); c.drawArc(22f, 30f, 146f, 108f, 20f, 126f, false, paint)
        fill(gold, 190); c.drawCircle(118f, 38f, 4f, paint)
    }
    private fun stadium(c: Canvas) {
        line(alpha = 135); c.drawOval(17f, 37f, 177f, 116f, paint)
        c.drawOval(26f, 45f, 168f, 107f, paint)
        c.drawRect(57f, 58f, 139f, 93f, paint); c.drawLine(98f, 58f, 98f, 93f, paint)
        c.drawCircle(98f, 75f, 10f, paint)
        for (x in intArrayOf(28, 166)) {
            c.drawLine(x.toFloat(), 18f, x.toFloat(), 66f, paint)
            fill(gold, 160); c.drawRoundRect(x - 9f, 15f, x + 9f, 21f, 2f, 2f, paint)
            line(alpha = 135)
        }
    }
    private fun landscape(c: Canvas) {
        fill(gold, 115); c.drawCircle(113f, 37f, 19f, paint)
        fill(0xff597664.toInt(), 165)
        path.reset(); path.moveTo(0f, 115f); path.lineTo(66f, 33f); path.lineTo(135f, 115f)
        path.lineTo(185f, 75f); path.lineTo(220f, 145f); path.lineTo(0f, 145f); path.close(); c.drawPath(path, paint)
        fill(0xff243e35.toInt())
        for (i in 0..5) {
            val x = 14f + i * 27
            path.reset(); path.moveTo(x, 58f + (i % 3) * 10); path.lineTo(x - 22f, 129f)
            path.lineTo(x + 22f, 129f); path.close(); c.drawPath(path, paint)
        }
    }
    private fun cosmos(c: Canvas) {
        fill(gold, 105); c.drawCircle(81f, 66f, 32f, paint)
        c.save(); c.rotate(-22f, 81f, 66f)
        line(alpha = 160); c.drawOval(17f, 49f, 145f, 85f, paint); c.restore()
        fill(gold, 150)
        for (i in 0..10) c.drawCircle(17f + (i * 43 % 175), 15f + (i * 23 % 92), if (i % 3 == 0) 2f else 1f, paint)
    }
    private fun city(c: Canvas) {
        fill(gold, 100); c.drawCircle(48f, 35f, 19f, paint)
        for (i in 0..4) {
            val x = 25f + 32f * i; val top = 56f - (i % 3) * 12
            fill(0xff291f1b.toInt()); c.drawRect(x, top, x + 26f, 135f, paint)
            line(alpha = 145); c.drawRect(x, top, x + 26f, 135f, paint)
            for (j in 0..2) { c.drawLine(x + 7f, top + 14 + j * 16, x + 19f, top + 14 + j * 16, paint) }
        }
    }
    private fun tickets(c: Canvas) {
        c.save(); c.rotate(-13f, 85f, 70f)
        line(alpha = 170); c.drawRoundRect(24f, 28f, 151f, 108f, 8f, 8f, paint)
        c.drawLine(120f, 30f, 120f, 106f, paint)
        c.drawCircle(69f, 67f, 18f, paint); c.drawLine(59f, 67f, 79f, 67f, paint)
        c.drawLine(69f, 57f, 69f, 77f, paint); c.restore()
    }
    private fun cinema(c: Canvas) {
        fill(Color.BLACK, 90); c.drawCircle(81f, 66f, 50f, paint)
        line(alpha = 150); c.drawCircle(81f, 66f, 49f, paint); c.drawCircle(81f, 66f, 7f, paint)
        fill(gold, 115)
        c.drawCircle(61f, 43f, 13f, paint); c.drawCircle(107f, 48f, 13f, paint)
        c.drawCircle(59f, 88f, 13f, paint); c.drawCircle(105f, 90f, 13f, paint)
        line(alpha = 105); c.drawLine(116f, 102f, 175f, 123f, paint)
        c.drawLine(120f, 92f, 181f, 112f, paint)
    }
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    @Deprecated("Deprecated in Android") override fun getOpacity() = PixelFormat.OPAQUE
}
