package dev.retro.xperiashade

import android.content.Context
import android.graphics.*
import android.view.View
import kotlin.math.*
import android.annotation.SuppressLint

/** Original vector drawings, matched to the thin monochrome Xperia Jelly Bean glyphs. */
@SuppressLint("ViewConstructor") // Created programmatically, never inflated from XML.
class GlyphView(c: Context, val tile: Tile) : View(c) {
    var lit = false
        set(value) { field = value; invalidate() }
    var accent = Style.accent
        set(value) { field = value; invalidate() }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val v = Path()
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.save()
        val scale = min(width, height) / 32f
        canvas.translate((width - 32 * scale) / 2, (height - 32 * scale) / 2)
        canvas.scale(scale, scale)
        p.color = if (lit) accent else 0xff888b8c.toInt()
        p.strokeWidth = 2f; p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.SQUARE
        fun line(x: Float, y: Float, x2: Float, y2: Float) = canvas.drawLine(x, y, x2, y2, p)
        fun path(vararg points: Float) {
            v.rewind(); v.moveTo(points[0], points[1]); var i = 2
            while (i < points.size) { v.lineTo(points[i], points[i+1]); i += 2 }; canvas.drawPath(v, p)
        }
        when (tile) {
            Tile.WIFI -> {
                for (r in listOf(11f, 16f, 21f)) canvas.drawArc(16-r, 27-r, 16+r, 27+r, 225f, 90f, false, p)
                p.style = Paint.Style.FILL; canvas.drawCircle(16f, 26f, 1.8f, p)
            }
            Tile.BLUETOOTH -> { path(12f, 8f, 23f, 21f, 16f, 27f, 16f, 5f, 23f, 11f, 12f, 24f) }
            Tile.DATA -> {
                for (y in listOf(8f, 16f, 24f)) line(6f,y,26f,y)
                line(12f,4f,12f,12f); line(21f,12f,21f,20f); line(14f,20f,14f,28f)
            }
            Tile.BRIGHTNESS -> {
                canvas.drawCircle(16f,16f,6f,p)
                for (i in 0..11) { val a=i*PI/6; line((16+10*cos(a)).toFloat(),(16+10*sin(a)).toFloat(),(16+13*cos(a)).toFloat(),(16+13*sin(a)).toFloat()) }
            }
            Tile.SOUND -> {
                canvas.save(); canvas.rotate(20f,16f,16f)
                canvas.drawRect(10f,6f,22f,26f,p); line(13f,23f,19f,23f)
                path(5f,9f,3f,13f,5f,17f,3f,21f); path(27f,9f,29f,13f,27f,17f,29f,21f)
                canvas.restore()
            }
            Tile.HOTSPOT -> {
                canvas.drawRect(5f,8f,27f,26f,p)
                canvas.drawArc(9f,9f,23f,23f,220f,100f,false,p)
                canvas.drawArc(12f,12f,20f,20f,220f,100f,false,p)
                p.style=Paint.Style.FILL; canvas.drawCircle(16f,21f,2f,p)
            }
            Tile.GPS -> {
                canvas.save(); canvas.rotate(-35f,16f,16f)
                canvas.drawRect(12f,11f,20f,21f,p); canvas.drawRect(3f,12f,8f,20f,p); canvas.drawRect(24f,12f,29f,20f,p)
                line(8f,16f,12f,16f); line(20f,16f,24f,16f)
                canvas.drawArc(9f,18f,23f,32f,215f,100f,false,p); canvas.restore()
            }
            Tile.AIRPLANE -> {
                p.style=Paint.Style.FILL
                val a=v; a.rewind(); a.moveTo(15f,3f); a.lineTo(18f,3f); a.lineTo(18f,13f); a.lineTo(29f,21f); a.lineTo(29f,24f); a.lineTo(18f,20f); a.lineTo(18f,27f); a.lineTo(22f,29f); a.lineTo(10f,29f); a.lineTo(14f,27f); a.lineTo(14f,20f); a.lineTo(3f,24f); a.lineTo(3f,21f); a.lineTo(14f,13f); a.close(); canvas.drawPath(a,p)
            }
            Tile.ROTATION -> {
                canvas.drawRect(10f,9f,22f,23f,p)
                path(6f,17f,6f,5f,19f,5f); path(15f,2f,19f,5f,15f,8f)
                path(26f,15f,26f,27f,13f,27f); path(17f,24f,13f,27f,17f,30f)
            }
            Tile.SETTINGS -> {
                p.strokeWidth=4f; line(7f,25f,22f,10f)
                p.strokeWidth=2f; path(21f,5f,21f,11f,27f,11f,28f,5f)
                line(6f,6f,26f,26f); line(4f,6f,8f,4f)
            }
        }
        canvas.restore()
    }
}
