package dev.retro.xperiashade

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.*

/**
 * Theme picker restyled after the reference screen: a flat gallery on a black
 * background where every entry shows a colour preview on the left, its name and
 * description on the right, and a ring marks the active one.
 */
class ThemesActivity : Activity() {
    /** Rows of each selectable group, in the same order as the stored options. */
    private val themeRows = mutableListOf<LinearLayout>()
    private val bgRows = mutableListOf<LinearLayout>()

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val prefs = Prefs(this)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(0xff000000.toInt()) }
        root.setOnApplyWindowInsetsListener { v, insets ->
            val safe = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            val extra = if (ShadeService.instance?.coveringSystemBar == false) Style.dp(this, if (prefs.showBar) 28 else 8) else 0
            v.setPadding(safe.left, safe.top + extra, safe.right, safe.bottom); insets
        }
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(Style.button(this, "‹") { finish() }.apply {
            contentDescription = "Volver"; textSize = 30f; setBackgroundColor(Color.TRANSPARENT)
        }, LinearLayout.LayoutParams(Style.dp(this, 56), Style.dp(this, 56)))
        header.addView(Style.text(this, "Temas", 25f))
        root.addView(header, LinearLayout.LayoutParams(-1, -2))
        // Single scroll container: with two weighted scroll views each section only
        // got half of the screen, leaving most themes unreachable without scrolling.
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(Style.dp(this@ThemesActivity, 16), Style.dp(this@ThemesActivity, 4), Style.dp(this@ThemesActivity, 16), Style.dp(this@ThemesActivity, 24))
        }
        root.addView(ScrollView(this).apply { addView(content) }, LinearLayout.LayoutParams(-1, 0, 1f))
        fun section(title: String) {
            content.addView(Style.gap(this, 18))
            content.addView(Style.text(this, title.uppercase(), 13f, Style.accent).apply {
                letterSpacing = .08f
                setPadding(Style.dp(this@ThemesActivity, 4), 0, Style.dp(this@ThemesActivity, 4), Style.dp(this@ThemesActivity, 8))
            })
        }
        /**
         * One gallery row: preview on the left, name + description in the middle and
         * an empty ring on the right that [paintRow] fills when the row is picked.
         */
        fun pickRow(preview: View, title: String, subtitle: String, onPick: () -> Unit): LinearLayout {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                isClickable = true
                background = GradientDrawable().apply { cornerRadius = Style.dp(this@ThemesActivity, 12).toFloat() }
                setPadding(Style.dp(this@ThemesActivity, 8), Style.dp(this@ThemesActivity, 9), Style.dp(this@ThemesActivity, 12), Style.dp(this@ThemesActivity, 9))
                setOnClickListener { onPick() }
                tag = title to subtitle
            }
            row.addView(preview, LinearLayout.LayoutParams(Style.dp(this, 72), Style.dp(this, 64)))
            val labels = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(Style.dp(this@ThemesActivity, 16), 0, 0, 0)
            }
            labels.addView(Style.text(this, title, 16f).apply { typeface = Style.font(this@ThemesActivity, "Bold") })
            labels.addView(Style.text(this, subtitle, 13f, Style.muted).apply { setPadding(0, Style.dp(this@ThemesActivity, 2), 0, 0) })
            row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(View(this), LinearLayout.LayoutParams(Style.dp(this, 26), Style.dp(this, 26)))
            return row
        }
        /** Highlights `row` when picked: panel background, coloured ring, a11y label. */
        fun paintRow(row: LinearLayout, accent: Int, picked: Boolean) {
            (row.background as GradientDrawable).setColor(if (picked) 0xff191b1c.toInt() else Color.TRANSPARENT)
            val ring = row.getChildAt(row.childCount - 1)
            ring.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.TRANSPARENT)
                setStroke(Style.dp(this@ThemesActivity, 3), if (picked) accent else Color.TRANSPARENT)
            }
            val (title, subtitle) = row.tag as Pair<String, String>
            row.contentDescription = "$title, $subtitle" + if (picked) ", seleccionado" else ""
        }
        fun refreshThemeRows() {
            themeRows.forEachIndexed { index, row -> paintRow(row, XperiaTheme.entries[index].color, XperiaTheme.entries[index] == prefs.theme) }
        }
        fun refreshBgRows() {
            backgroundColors.forEachIndexed { index, color -> paintRow(bgRows[index], Color.WHITE, color == prefs.transparentBg) }
        }
        section("Color de los botones activos")
        XperiaTheme.entries.forEach { theme ->
            val preview = View(this).apply {
                background = GradientDrawable().apply {
                    orientation = GradientDrawable.Orientation.TOP_BOTTOM
                    colors = intArrayOf(theme.color, darker(theme.color))
                    cornerRadius = Style.dp(this@ThemesActivity, 14).toFloat()
                }
            }
            val row = pickRow(preview, theme.label, theme.description) {
                prefs.theme = theme
                ShadeService.instance?.rebuild()
                Events.changed()
                refreshThemeRows()
            }
            themeRows.add(row)
            content.addView(row, LinearLayout.LayoutParams(-1, -2))
        }
        // «Fondo de la franja» avoids clashing with the home screen's real-transparency
        // toggle («Barra Xperia transparente», Shizuku): this only paints the strip
        // background, it cannot hide SystemUI icons.
        section("Fondo de la franja")
        val bgCard = Style.card(this)
        val transparent = CheckBox(this).apply {
            id = View.generateViewId()
            text = "Fondo completamente transparente"
            textSize = 17f; setTextColor(Color.WHITE)
            typeface = Style.font(this@ThemesActivity)
            minHeight = Style.dp(this@ThemesActivity, 78)
            setPadding(Style.dp(this@ThemesActivity, 14), Style.dp(this@ThemesActivity, 8), Style.dp(this@ThemesActivity, 20), Style.dp(this@ThemesActivity, 8))
            isChecked = prefs.transparent
            contentDescription = "Fondo completamente transparente"
        }
        transparent.setOnCheckedChangeListener { _, isChecked ->
            prefs.transparent = isChecked
            ShadeService.instance?.rebuild()
            Events.changed()
        }
        bgCard.addView(transparent, LinearLayout.LayoutParams(-1, -2))
        bgCard.addView(Style.text(this, "Los iconos quedan sobre el contenido que hay detrás. Para ocultar los iconos reales del sistema está «Barra Xperia transparente» (Shizuku) en la pantalla principal.", 12f, Style.muted).apply {
            setPadding(Style.dp(this@ThemesActivity, 14), 0, Style.dp(this@ThemesActivity, 14), Style.dp(this@ThemesActivity, 14))
        })
        content.addView(bgCard, LinearLayout.LayoutParams(-1, -2))
        section("Color de fondo de la franja")
        backgroundColors.forEachIndexed { index, color ->
            val preview = View(this).apply {
                background = GradientDrawable().apply {
                    setColor(color)
                    cornerRadius = Style.dp(this@ThemesActivity, 14).toFloat()
                    setStroke(Style.dp(this@ThemesActivity, 1), 0xff4a4c4d.toInt())
                }
            }
            val hex = String.format("#%06x", color and 0xffffff)
            val row = pickRow(preview, "Color $index", hex) {
                prefs.transparentBg = color
                ShadeService.instance?.rebuild()
                Events.changed()
                refreshBgRows()
            }
            bgRows.add(row)
            content.addView(row, LinearLayout.LayoutParams(-1, -2))
        }
        // Paint both groups once at startup so the rings show the stored selection.
        refreshThemeRows()
        refreshBgRows()
        setContentView(root)
    }

    private fun darker(color: Int, factor: Float = 0.5f) = Color.rgb(
        (Color.red(color) * factor).toInt(),
        (Color.green(color) * factor).toInt(),
        (Color.blue(color) * factor).toInt(),
    )

    private companion object {
        val backgroundColors = listOf(0xff000000.toInt(), 0xff1a1c1d.toInt(), 0xff262829.toInt(), 0xff333536.toInt(), 0xff404243.toInt())
    }
}