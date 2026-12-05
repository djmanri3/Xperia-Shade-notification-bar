package dev.retro.xperiashade

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path

/** Glyph geometry is fully contained in a 20 × 20 viewport, including stroke and Wi-Fi's dot. */
object StatusGlyphs {
    fun wifi(canvas: Canvas, paint: Paint, path: Path) {
        paint.style=Paint.Style.STROKE; paint.strokeWidth=1.6f; paint.strokeCap=Paint.Cap.ROUND
        path.rewind(); path.moveTo(1.5f,7f); path.quadTo(10f,-.5f,18.5f,7f)
        path.moveTo(4.5f,10f); path.quadTo(10f,4.8f,15.5f,10f)
        path.moveTo(7.5f,13f); path.quadTo(10f,10.4f,12.5f,13f)
        canvas.drawPath(path,paint)
        paint.style=Paint.Style.FILL; canvas.drawCircle(10f,16.5f,1.3f,paint)
    }
    fun bluetooth(canvas: Canvas, paint: Paint, path: Path) {
        paint.style=Paint.Style.STROKE; paint.strokeWidth=1.6f; paint.strokeCap=Paint.Cap.ROUND
        path.rewind(); path.moveTo(6f,5f); path.lineTo(14f,13f); path.lineTo(10f,17f)
        path.lineTo(10f,3f); path.lineTo(14f,7f); path.lineTo(6f,15f); canvas.drawPath(path,paint)
    }
    fun cellular(canvas: Canvas, paint: Paint, level: Int?, inService: Boolean?) {
        val foreground=paint.color
        paint.style=Paint.Style.FILL
        for(i in 0..3) {
            paint.color=if(inService!=false && level!=null && i<level) foreground else 0xff55585a.toInt()
            canvas.drawRect(2f+i*4f,17f-(i+1)*3.5f,4.5f+i*4f,17f,paint)
        }
        paint.color=foreground
        if(inService==false || level==null) {
            paint.style=Paint.Style.STROKE; paint.strokeWidth=1.3f
            canvas.drawLine(1.5f,3f,6f,7.5f,paint); canvas.drawLine(6f,3f,1.5f,7.5f,paint)
        }
    }
}
