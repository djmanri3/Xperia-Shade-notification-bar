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
        val content=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setPadding(Style.dp(this@ThemesActivity,16),Style.dp(this@ThemesActivity,4),Style.dp(this@ThemesActivity,16),Style.dp(this@ThemesActivity,24))
        }
        root.addView(ScrollView(this).apply { addView(content) },LinearLayout.LayoutParams(-1,0,1f))
        fun section(title: String) {
            content.addView(Style.gap(this,18))
            content.addView(Style.text(this,title.uppercase(),13f,Style.accent).apply {
                letterSpacing=.08f
                setPadding(Style.dp(this@ThemesActivity,4),0,Style.dp(this@ThemesActivity,4),Style.dp(this@ThemesActivity,8))
            })
        }
        section("Color de los botones activos")
        val themeCard=Style.card(this)
        val group=RadioGroup(this).apply { orientation=RadioGroup.VERTICAL }
        val choices=mutableMapOf<Int,XperiaTheme>()
        XperiaTheme.entries.forEachIndexed { index, theme ->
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
            if(index<XperiaTheme.entries.lastIndex) group.addView(Style.line(this),RadioGroup.LayoutParams(-1,Style.dp(this,1)))
            if(theme==prefs.theme) group.check(radio.id)
        }
        group.setOnCheckedChangeListener { _,id ->
            val theme=choices[id] ?: return@setOnCheckedChangeListener
            prefs.theme=theme
            ShadeService.instance?.rebuild()
            Events.changed()
        }
        themeCard.addView(group,RadioGroup.LayoutParams(-1,-2))
        content.addView(themeCard,LinearLayout.LayoutParams(-1,-2))
        // «Fondo de la franja» avoids clashing with the home screen's real-transparency
        // toggle («Barra Xperia transparente», Shizuku): this only paints the strip
        // background, it cannot hide SystemUI icons.
        section("Fondo de la franja")
        val bgCard=Style.card(this)
        val transparent=CheckBox(this).apply {
            id=View.generateViewId()
            text="Fondo completamente transparente"
            textSize=17f; setTextColor(Color.WHITE)
            typeface=Style.font(this@ThemesActivity)
            minHeight=Style.dp(this@ThemesActivity,78)
            setPadding(Style.dp(this@ThemesActivity,14),Style.dp(this@ThemesActivity,8),Style.dp(this@ThemesActivity,20),Style.dp(this@ThemesActivity,8))
            isChecked=prefs.transparent
            contentDescription="Fondo completamente transparente"
        }
        transparent.setOnCheckedChangeListener { _,isChecked ->
            prefs.transparent=isChecked
            ShadeService.instance?.rebuild()
            Events.changed()
        }
        bgCard.addView(transparent,LinearLayout.LayoutParams(-1,-2))
        bgCard.addView(Style.text(this,"Los iconos quedan sobre el contenido que hay detrás. Para ocultar los iconos reales del sistema está «Barra Xperia transparente» (Shizuku) en la pantalla principal.",12f,Style.muted).apply {
            setPadding(Style.dp(this@ThemesActivity,14),0,Style.dp(this@ThemesActivity,14),Style.dp(this@ThemesActivity,14))
        })
        content.addView(bgCard,LinearLayout.LayoutParams(-1,-2))
        section("Color de fondo de la franja")
        val colorCard=Style.card(this)
        val group2=RadioGroup(this).apply { orientation=RadioGroup.VERTICAL }
        val choices2=mutableMapOf<Int,Int>()
        val backgroundColors=listOf(0xff000000.toInt(),0xff1a1c1d.toInt(),0xff262829.toInt(),0xff333536.toInt(),0xff404243.toInt())
        backgroundColors.forEachIndexed { index, color ->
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
            if(index<backgroundColors.lastIndex) group2.addView(Style.line(this),RadioGroup.LayoutParams(-1,Style.dp(this,1)))
            // Preselect the stored background color; the previous check keyed on
            // prefs.transparent, which marked the wrong swatch when that was on.
            if(color==prefs.transparentBg) group2.check(radio.id)
        }
        group2.setOnCheckedChangeListener { _,id ->
            val color=choices2[id] ?: return@setOnCheckedChangeListener
            prefs.transparentBg=color
            ShadeService.instance?.rebuild()
            Events.changed()
        }
        colorCard.addView(group2,RadioGroup.LayoutParams(-1,-2))
        content.addView(colorCard,LinearLayout.LayoutParams(-1,-2))
        setContentView(root)
    }
}
