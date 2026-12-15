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
        // Single scroll container: with two weighted scroll views each section only
        // got half of the screen, leaving most themes unreachable without scrolling.
        val content=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        root.addView(ScrollView(this).apply { addView(content) },LinearLayout.LayoutParams(-1,0,1f))
        content.addView(Style.text(this,"Color de los botones activos",14f,Style.muted).apply {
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
        content.addView(group)
        content.addView(Style.text(this,"Barra transparente",14f,Style.muted).apply {
            setPadding(Style.dp(this@ThemesActivity,18),Style.dp(this@ThemesActivity,12),Style.dp(this@ThemesActivity,18),Style.dp(this@ThemesActivity,8))
        })
        val transparent=CheckBox(this).apply {
            id=View.generateViewId()
            text="Activar barra transparente"
            textSize=17f; setTextColor(Color.WHITE)
            typeface=Style.font(this@ThemesActivity)
            minHeight=Style.dp(this@ThemesActivity,78)
            setPadding(Style.dp(this@ThemesActivity,14),Style.dp(this@ThemesActivity,8),Style.dp(this@ThemesActivity,20),Style.dp(this@ThemesActivity,8))
            isChecked=prefs.transparent
            contentDescription="Activar barra transparente"
        }
        transparent.setOnCheckedChangeListener { _,isChecked ->
            prefs.transparent=isChecked
            ShadeService.instance?.rebuild()
            Events.changed()
        }
        content.addView(transparent,LinearLayout.LayoutParams(-1,-2))
        content.addView(Style.line(this),LinearLayout.LayoutParams(-1,Style.dp(this,1)))
        content.addView(Style.text(this,"Color de fondo de la barra transparente",14f,Style.muted).apply {
            setPadding(Style.dp(this@ThemesActivity,18),Style.dp(this@ThemesActivity,12),Style.dp(this@ThemesActivity,18),Style.dp(this@ThemesActivity,8))
        })
        val group2=RadioGroup(this).apply { orientation=RadioGroup.VERTICAL }
        val choices2=mutableMapOf<Int,Int>()
        listOf(0xff000000.toInt(),0xff1a1c1d.toInt(),0xff262829.toInt(),0xff333536.toInt(),0xff404243.toInt()).forEachIndexed { index, color ->
            val radio=RadioButton(this).apply {
                id=View.generateViewId(); choices2[id]=color
                text="Color $index"; textSize=17f; setTextColor(Color.WHITE)
                typeface=Style.font(this@ThemesActivity)
                minHeight=Style.dp(this@ThemesActivity,78)
                setPadding(Style.dp(this@ThemesActivity,14),Style.dp(this@ThemesActivity,8),Style.dp(this@ThemesActivity,20),Style.dp(this@ThemesActivity,8))
                buttonTintList=ColorStateList(arrayOf(intArrayOf(android.R.attr.state_checked),intArrayOf()),intArrayOf(color,0xff85898b.toInt()))
                val swatch=GradientDrawable().apply { setColor(color); setSize(Style.dp(this@ThemesActivity,38),Style.dp(this@ThemesActivity,38)) }
                setCompoundDrawablesRelativeWithIntrinsicBounds(null,null,swatch,null)
                compoundDrawablePadding=Style.dp(this@ThemesActivity,14)
                contentDescription="Color de fondo $index"
            }
            group2.addView(radio,RadioGroup.LayoutParams(-1,-2))
            group2.addView(Style.line(this),RadioGroup.LayoutParams(-1,Style.dp(this,1)))
            if(prefs.transparent) group2.check(radio.id)
        }
        group2.setOnCheckedChangeListener { _,id ->
            val color=choices2[id] ?: return@setOnCheckedChangeListener
            prefs.transparentBg=color
            ShadeService.instance?.rebuild()
            Events.changed()
        }
        content.addView(Style.line(this),LinearLayout.LayoutParams(-1,Style.dp(this,1)))
        content.addView(Style.text(this,"Ocultar barra de estado del sistema",14f,Style.muted).apply {
            setPadding(Style.dp(this@ThemesActivity,18),Style.dp(this@ThemesActivity,12),Style.dp(this@ThemesActivity,18),Style.dp(this@ThemesActivity,8))
        })
        val hideStatusBar=CheckBox(this).apply {
            id=View.generateViewId()
            text="Ocultar barra de estado del sistema"
            textSize=17f; setTextColor(Color.WHITE)
            typeface=Style.font(this@ThemesActivity)
            minHeight=Style.dp(this@ThemesActivity,78)
            setPadding(Style.dp(this@ThemesActivity,14),Style.dp(this@ThemesActivity,8),Style.dp(this@ThemesActivity,20),Style.dp(this@ThemesActivity,8))
            isChecked=prefs.hideStatusBar
            contentDescription="Ocultar barra de estado del sistema"
        }
        hideStatusBar.setOnCheckedChangeListener { _,isChecked ->
            prefs.hideStatusBar=isChecked
            ShadeService.instance?.rebuild()
            Events.changed()
        }
        content.addView(hideStatusBar,LinearLayout.LayoutParams(-1,-2))
        content.addView(group2)
        setContentView(root)
    }
}
