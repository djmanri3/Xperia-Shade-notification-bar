package dev.retro.xperiashade

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import android.annotation.SuppressLint
import kotlin.math.min

/** Miniature preview of the glyph the strip draws for each icon setting, in a 20 × 20 viewport. */
@SuppressLint("ViewConstructor") // Created programmatically, never inflated from XML.
class StripPreview(c: Context, private val kind: Kind) : View(c) {
    enum class Kind { CLOCK, BATTERY, CELLULAR, WIFI, BLUETOOTH, AIRPLANE, SILENT, GPS, SAVER, APPS }
    /** Lit white while the icon is enabled, dimmed gray while it is disabled. */
    var on = true
        set(value) { field = value; invalidate() }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val rect = RectF()
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val scale = min(width, height) / 20f
        canvas.save()
        canvas.translate((width - 20 * scale) / 2, (height - 20 * scale) / 2)
        canvas.scale(scale, scale)
        val ink = if (on) Color.WHITE else 0xff888b8c.toInt()
        p.color = ink
        when (kind) {
            Kind.CLOCK -> {
                p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f; p.strokeCap = Paint.Cap.ROUND
                canvas.drawCircle(10f, 10f, 7.2f, p)
                canvas.drawLine(10f, 10f, 10f, 5.4f, p)
                canvas.drawLine(10f, 10f, 13.4f, 10f, p)
            }
            Kind.BATTERY -> {
                p.style = Paint.Style.STROKE; p.strokeWidth = 1.4f
                path.rewind(); rect.set(3f, 6.4f, 18.4f, 13.6f); path.addRoundRect(rect, 1.4f, 1.4f, Path.Direction.CW)
                canvas.drawPath(path, p)
                p.style = Paint.Style.FILL
                canvas.drawRect(0.8f, 8f, 2.6f, 12f, p)
                p.color = if (on) 0xff75b642.toInt() else 0xff888b8c.toInt()
                canvas.drawRect(4.4f, 7.8f, 4.4f + 12.6f * .8f, 12.2f, p)
            }
            Kind.CELLULAR -> StatusGlyphs.cellular(canvas, p, 3, true)
            Kind.WIFI -> StatusGlyphs.wifi(canvas, p, path)
            Kind.BLUETOOTH -> StatusGlyphs.bluetooth(canvas, p, path)
            Kind.AIRPLANE -> StatusGlyphs.airplane(canvas, p, path)
            Kind.SILENT -> StatusGlyphs.silent(canvas, p, path)
            Kind.GPS -> StatusGlyphs.gps(canvas, p, path)
            Kind.SAVER -> StatusGlyphs.batterySaver(canvas, p, path)
            Kind.APPS -> {
                p.style = Paint.Style.FILL
                path.rewind(); rect.set(1.6f, 5f, 9.2f, 12.6f); path.addRoundRect(rect, 2f, 2f, Path.Direction.CW); canvas.drawPath(path, p)
                path.rewind(); rect.set(10.8f, 7.4f, 18.4f, 15f); path.addRoundRect(rect, 2f, 2f, Path.Direction.CW); canvas.drawPath(path, p)
            }
        }
        canvas.restore()
    }
}