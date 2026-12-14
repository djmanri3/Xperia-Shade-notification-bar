package dev.retro.xperiashade

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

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
    fun airplane(canvas: Canvas, paint: Paint, path: Path) {
        paint.style=Paint.Style.FILL
        path.rewind()
        path.moveTo(10f,2f); path.lineTo(11.4f,8.2f); path.lineTo(18.2f,12f); path.lineTo(18.2f,13.4f)
        path.lineTo(11.7f,12.4f); path.lineTo(11.3f,15.4f); path.lineTo(15f,17.4f); path.lineTo(15f,18.6f)
        path.lineTo(10.7f,17.6f); path.lineTo(9.3f,17.6f); path.lineTo(5f,18.6f); path.lineTo(5f,17.4f)
        path.lineTo(8.7f,15.4f); path.lineTo(8.3f,12.4f); path.lineTo(1.8f,13.4f); path.lineTo(1.8f,12f)
        path.lineTo(8.6f,8.2f); path.close()
        canvas.drawPath(path,paint)
    }
    /** Bell with a slash: the ringer is silent. */
    fun silent(canvas: Canvas, paint: Paint, path: Path) {
        paint.style=Paint.Style.FILL
        path.rewind()
        path.moveTo(5.8f,12f)
        path.cubicTo(5.8f,4.6f,7.4f,3.2f,10f,3.2f)
        path.cubicTo(12.6f,3.2f,14.2f,4.6f,14.2f,12f)
        path.close()
        canvas.drawPath(path,paint)
        path.rewind()
        path.moveTo(4.6f,14.2f); path.lineTo(6.2f,12.6f); path.lineTo(13.8f,12.6f); path.lineTo(15.4f,14.2f); path.close()
        canvas.drawPath(path,paint)
        canvas.drawCircle(10f,16.4f,1.3f,paint)
        paint.style=Paint.Style.STROKE; paint.strokeWidth=1.5f; paint.strokeCap=Paint.Cap.ROUND
        path.rewind(); path.moveTo(4.6f,16.6f); path.lineTo(15.4f,5.4f)
        canvas.drawPath(path,paint)
    }
    /** Phone with vibration waves: the ringer vibrates. */
    fun vibrate(canvas: Canvas, paint: Paint, path: Path) {
        paint.style=Paint.Style.STROKE; paint.strokeWidth=1.5f; paint.strokeCap=Paint.Cap.ROUND; paint.strokeJoin=Paint.Join.ROUND
        path.rewind(); path.addRoundRect(RectF(7.4f,3f,12.6f,17f),2f,2f,Path.Direction.CW)
        canvas.drawPath(path,paint)
        path.rewind()
        path.moveTo(5f,7.5f); path.quadTo(3.6f,10f,5f,12.5f)
        path.moveTo(15f,7.5f); path.quadTo(16.4f,10f,15f,12.5f)
        canvas.drawPath(path,paint)
    }
    /** Navigation arrow: the GPS provider is enabled. */
    fun gps(canvas: Canvas, paint: Paint, path: Path) {
        paint.style=Paint.Style.FILL
        path.rewind()
        path.moveTo(10f,2.5f); path.lineTo(16.6f,17.6f); path.lineTo(10f,13.6f); path.lineTo(3.4f,17.6f); path.close()
        canvas.drawPath(path,paint)
    }
    /** Battery outline with a bolt: power save is active. */
    fun batterySaver(canvas: Canvas, paint: Paint, path: Path) {
        paint.style=Paint.Style.STROKE; paint.strokeWidth=1.4f
        path.rewind(); path.addRoundRect(RectF(2.6f,6.6f,15.4f,13.4f),1.6f,1.6f,Path.Direction.CW)
        canvas.drawPath(path,paint)
        paint.style=Paint.Style.FILL
        canvas.drawRect(16.2f,8.8f,17.8f,11.2f,paint)
        path.rewind()
        path.moveTo(10f,7.4f); path.lineTo(7.6f,10.4f); path.lineTo(9.1f,10.4f); path.lineTo(8.3f,12.6f)
        path.lineTo(11.2f,9.4f); path.lineTo(9.7f,9.4f); path.close()
        canvas.drawPath(path,paint)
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
