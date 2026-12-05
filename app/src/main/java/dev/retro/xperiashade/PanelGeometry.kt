package dev.retro.xperiashade

import android.graphics.Rect
import android.view.WindowInsets
import kotlin.math.max
import kotlin.math.roundToInt

/** Use stable navigation bounds: accessibility overlays may receive zero visible nav insets. */
object PanelGeometry {
    fun bottomClearance(insets: WindowInsets, density: Float): Int {
        val navigation=insets.getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars())
        val gestures=insets.getInsets(WindowInsets.Type.systemGestures() or WindowInsets.Type.mandatorySystemGestures())
        val fallback=if(navigation.bottom==0 && navigation.left==0 && navigation.right==0 && gestures.bottom==0)
            (24*density).roundToInt() else 0
        return max(max(navigation.bottom,gestures.bottom),fallback)+(8*density).roundToInt()
    }
    fun area(width: Int, height: Int, insets: WindowInsets, coversStatusBar: Boolean, density: Float): Rect {
        val navigation=insets.getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars())
        val cutout=insets.getInsetsIgnoringVisibility(WindowInsets.Type.displayCutout())
        val status=insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars())
        val left=max(navigation.left,cutout.left).coerceIn(0,(width-1).coerceAtLeast(0))
        val right=(width-max(navigation.right,cutout.right)).coerceIn(left+1,width.coerceAtLeast(left+1))
        val top=if(coversStatusBar) 0 else max(status.top,cutout.top).coerceAtMost((height-1).coerceAtLeast(0))
        val bottom=(height-bottomClearance(insets,density)).coerceIn(top+1,height.coerceAtLeast(top+1))
        return Rect(left,top,right,bottom)
    }
}
