package dev.retro.xperiashade

import android.content.Context
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import kotlin.math.abs

/** Owns horizontal gestures before ScrollView can steal a slightly diagonal swipe. */
class SwipeNotificationLayout(c: Context, private val clearable: Boolean,
    private val dismiss: () -> Boolean, private val removed: () -> Boolean) : LinearLayout(c) {
    private var startX=0f
    private var startY=0f
    private var horizontal=false
    private var vertical=false
    private var editing=false
    private var pending=false
    private val slop=ViewConfiguration.get(c).scaledTouchSlop
    private val verify=Runnable {
        if(!removed()) { reset(); Style.toast(context,"Android no ha permitido descartar esta notificación") }
    }
    init { orientation=VERTICAL }
    private fun editorAt(view: View, x: Float, y: Float): Boolean {
        if(view is EditText) return true
        if(view is ViewGroup) for(i in 0 until view.childCount) {
            val child=view.getChildAt(i)
            if(child.visibility==VISIBLE && x>=child.left && x<child.right && y>=child.top && y<child.bottom &&
                editorAt(child,x-child.left+child.scrollX,y-child.top+child.scrollY)) return true
        }
        return false
    }
    override fun onInterceptTouchEvent(e: MotionEvent): Boolean {
        when(e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX=e.rawX; startY=e.rawY; horizontal=false; vertical=false
                editing=editorAt(this,e.x,e.y)
                if(!editing && !pending) parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE -> if(!editing && !pending && !vertical) {
                val dx=abs(e.rawX-startX); val dy=abs(e.rawY-startY)
                if(dx>slop && dx>dy*1.25f) { horizontal=true; return true }
                if(dy>slop && dy>dx) { vertical=true; parent?.requestDisallowInterceptTouchEvent(false) }
            }
            MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL -> parent?.requestDisallowInterceptTouchEvent(false)
        }
        return horizontal
    }
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if(!horizontal) return super.onTouchEvent(e)
        val dx=e.rawX-startX
        when(e.actionMasked) {
            MotionEvent.ACTION_MOVE -> translationX=if(clearable) dx else dx*.15f
            MotionEvent.ACTION_UP -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                if(abs(dx)>width*.25f && clearable) {
                    pending=true
                    animate().translationX(if(dx>0) width.toFloat() else -width.toFloat()).alpha(0f).setDuration(150).withEndAction {
                        if(dismiss()) postDelayed(verify,1400) else reset()
                    }.start()
                } else {
                    reset()
                    if(!clearable && abs(dx)>width*.25f) Style.toast(context,"Android no permite descartar esta notificación permanente")
                }
            }
            MotionEvent.ACTION_CANCEL -> { parent?.requestDisallowInterceptTouchEvent(false); reset() }
        }
        return true
    }
    private fun reset() { pending=false; animate().cancel(); animate().translationX(0f).alpha(1f).setDuration(150).start() }
    override fun onDetachedFromWindow() { removeCallbacks(verify); animate().cancel(); super.onDetachedFromWindow() }
}
