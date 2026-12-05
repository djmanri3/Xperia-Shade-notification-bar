package dev.retro.xperiashade

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.*

/** Classic Holo list with color swatches, using the original theme names. */
class ThemesActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val prefs=Prefs(this)
        val root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setBackgroundColor(Style.main) }
        root.setOnApplyWindowInsetsListener { v,insets ->
            val safe=insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            val extra=if(ShadeService.instance?.coveringSystemBar==false) Style.dp(this,if(prefs.showBar) 28 else 8) else 0
            v.setPadding(safe.left,safe.top+extra,safe.right,safe.bottom); insets
        }
        val header=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL; setBackgroundColor(0xff282a2b.toInt()) }
        header.addView(Style.button(this,"‹") { finish() }.apply {
            contentDescription="Volver"; textSize=30f; setBackgroundColor(Color.TRANSPARENT)
        },LinearLayout.LayoutParams(Style.dp(this,56),Style.dp(this,56)))
        header.addView(Style.text(this,"Temas",25f))
        root.addView(header,LinearLayout.LayoutParams(-1,-2))
        root.addView(Style.text(this,"Color de los botones activos",14f,Style.muted).apply {
            setPadding(Style.dp(this@ThemesActivity,18),Style.dp(this@ThemesActivity,12),Style.dp(this@ThemesActivity,18),Style.dp(this@ThemesActivity,8))
        })
        val group=RadioGroup(this).apply { orientation=RadioGroup.VERTICAL }
        val choices=mutableMapOf<Int,XperiaTheme>()
        XperiaTheme.entries.forEach { theme ->
            val radio=RadioButton(this).apply {
                id=View.generateViewId(); choices[id]=theme
                text="${theme.label}\n${theme.description}"; textSize=17f; setTextColor(Color.WHITE)
                typeface=Style.font(this@ThemesActivity)
                minHeight=Style.dp(this@ThemesActivity,78)
                setPadding(Style.dp(this@ThemesActivity,14),Style.dp(this@ThemesActivity,8),Style.dp(this@ThemesActivity,20),Style.dp(this@ThemesActivity,8))
                buttonTintList=ColorStateList(arrayOf(intArrayOf(android.R.attr.state_checked),intArrayOf()),intArrayOf(theme.color,0xff85898b.toInt()))
                val swatch=GradientDrawable().apply { setColor(theme.color); setSize(Style.dp(this@ThemesActivity,38),Style.dp(this@ThemesActivity,38)) }
                setCompoundDrawablesRelativeWithIntrinsicBounds(null,null,swatch,null)
                compoundDrawablePadding=Style.dp(this@ThemesActivity,14)
                contentDescription="${theme.label}, ${theme.description}"
            }
            group.addView(radio,RadioGroup.LayoutParams(-1,-2))
            group.addView(Style.line(this),RadioGroup.LayoutParams(-1,Style.dp(this,1)))
            if(theme==prefs.theme) group.check(radio.id)
        }
        group.setOnCheckedChangeListener { _,id ->
            val theme=choices[id] ?: return@setOnCheckedChangeListener
            prefs.theme=theme
            ShadeService.instance?.rebuild()
            Events.changed()
        }
        root.addView(ScrollView(this).apply { addView(group) },LinearLayout.LayoutParams(-1,0,1f))
        setContentView(root)
    }
}
