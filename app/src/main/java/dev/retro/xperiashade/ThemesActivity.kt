package dev.retro.xperiashade

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.*

class ThemesActivity : Activity() {
    private fun dp(value: Int) = Style.dp(this, value)

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val prefs = Prefs(this)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = Style.gradient(0xff36393b.toInt(), 0xff1d2022.toInt()) }
        root.setOnApplyWindowInsetsListener { v, insets ->
            val safe = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            val extra = if (ShadeService.instance?.coveringSystemBar == false) Style.dp(this, if (prefs.showBar) 28 else 8) else 0
            v.setPadding(safe.left, safe.top + extra, safe.right, safe.bottom); insets
        }
        val header = Style.text(this, getString(R.string.themes_title), 20f).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(48)
            setPadding(dp(14), 0, dp(14), 0)
            background = Style.gradient(0xff505355.toInt(), 0xff3e4143.toInt())
            setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_themes, 0, 0, 0)
            compoundDrawablePadding = dp(6)
            contentDescription = getString(R.string.themes_title_desc)
            setOnClickListener { finish() }
            elevation = dp(2).toFloat()
        }
        root.addView(header, LinearLayout.LayoutParams(-1, -2))
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), 0, dp(14), dp(24))
        }
        root.addView(ScrollView(this).apply { addView(content) }, LinearLayout.LayoutParams(-1, 0, 1f))
        fun section(title: String) {
            content.addView(Style.gap(this, 18))
            content.addView(Style.text(this, title.uppercase(), 13f, Style.accent).apply {
                letterSpacing = .08f
                setPadding(Style.dp(this@ThemesActivity, 4), 0, Style.dp(this@ThemesActivity, 4), Style.dp(this@ThemesActivity, 8))
            })
        }
        val themes = choiceGroup()
        XperiaTheme.entries.forEach { theme ->
            val preview = checkNotNull(getDrawable(theme.preview))
            themes.addView(choice(theme.label, preview, theme == prefs.theme) {
                prefs.theme = theme
                ShadeService.instance?.rebuild()
                Events.changed()
            })
        }
        content.addView(themes)
        // «Fondo de la franja» avoids clashing with the home screen's real-transparency
        // toggle («Barra Xperia transparente», Shizuku): this only paints the strip
        // background, it cannot hide SystemUI icons.
        section(getString(R.string.section_strip_background))
        val bgCard = Style.card(this)
        val transparent = CheckBox(this).apply {
            id = View.generateViewId()
            text = getString(R.string.strip_background_transparent)
            textSize = 17f; setTextColor(Color.WHITE)
            typeface = Style.font(this@ThemesActivity)
            minHeight = Style.dp(this@ThemesActivity, 78)
            setPadding(Style.dp(this@ThemesActivity, 14), Style.dp(this@ThemesActivity, 8), Style.dp(this@ThemesActivity, 20), Style.dp(this@ThemesActivity, 8))
            isChecked = prefs.transparent
            contentDescription = getString(R.string.strip_background_transparent)
        }
        transparent.setOnCheckedChangeListener { _, isChecked ->
            prefs.transparent = isChecked
            ShadeService.instance?.rebuild()
            Events.changed()
        }
        bgCard.addView(transparent, LinearLayout.LayoutParams(-1, -2))
        bgCard.addView(Style.text(this, getString(R.string.strip_background_note), 12f, Style.muted).apply {
            setPadding(Style.dp(this@ThemesActivity, 14), 0, Style.dp(this@ThemesActivity, 14), Style.dp(this@ThemesActivity, 14))
        })
        content.addView(bgCard, LinearLayout.LayoutParams(-1, -2))
        section(getString(R.string.section_strip_background_color))
        val backgrounds = choiceGroup()
        backgroundColors.forEachIndexed { index, color ->
            val preview = GradientDrawable().apply {
                setColor(color)
                setStroke(dp(1), 0xff606466.toInt())
            }
            val hex = String.format("#%06x", color and 0xffffff)
            backgrounds.addView(choice(getString(R.string.theme_color_option, index, hex), preview, color == prefs.transparentBg, 16f) {
                prefs.transparentBg = color
                ShadeService.instance?.rebuild()
                Events.changed()
            })
        }
        content.addView(backgrounds)
        setContentView(root)
    }

    private fun choiceGroup() = RadioGroup(this).apply {
        orientation = LinearLayout.VERTICAL
        dividerDrawable = GradientDrawable().apply {
            setColor(0x779fa5a7)
            setSize(1, dp(1))
        }
        showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE
    }

    private fun choice(
        title: String,
        preview: android.graphics.drawable.Drawable,
        selected: Boolean,
        size: Float = 20f,
        onPick: () -> Unit
    ) = RadioButton(this).apply {
        id = View.generateViewId()
        layoutParams = RadioGroup.LayoutParams(-1, -2)
        buttonDrawable = null
        background = Style.rowBackground(context)
        setPadding(0, dp(8), dp(6), dp(8))
        gravity = Gravity.CENTER_VERTICAL
        text = title
        textSize = size
        setTextColor(Color.WHITE)
        typeface = Style.font(context, "Bold")
        val width = (resources.configuration.screenWidthDp / 5).coerceIn(72, 88)
        preview.setBounds(0, 0, dp(width), dp(width * 8 / 9))
        val indicator = checkNotNull(context.getDrawable(R.drawable.theme_radio))
        indicator.setBounds(0, 0, dp(22), dp(22))
        setCompoundDrawables(preview, null, indicator, null)
        compoundDrawablePadding = dp(8)
        isChecked = selected
        setOnClickListener { onPick() }
    }

    private companion object {
        val backgroundColors = listOf(0xff000000.toInt(), 0xff1a1c1d.toInt(), 0xff262829.toInt(), 0xff333536.toInt(), 0xff404243.toInt())
    }
}
