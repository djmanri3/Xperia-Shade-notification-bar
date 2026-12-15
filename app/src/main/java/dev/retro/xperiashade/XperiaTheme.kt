package dev.retro.xperiashade

/** Xperia-inspired accent palettes. Only enabled/selected controls use the theme color. */
enum class XperiaTheme(val key: String, val label: String, val color: Int, val preview: Int) {
    QUARTZ("quartz","Quartz",0xffd66a2c.toInt(),R.drawable.theme_quartz),
    AMBER("amber","Amber",0xffffb64a.toInt(),R.drawable.theme_amber),
    EMERALD("emerald","Emerald",0xff63c54a.toInt(),R.drawable.theme_emerald),
    SAPPHIRE("sapphire","Sapphire",0xff28c6cd.toInt(),R.drawable.theme_sapphire),
    SILK("silk","Silk",0xfff0eee8.toInt(),R.drawable.theme_silk),
    XPERIA("xperia","Blue",0xff258eea.toInt(),R.drawable.theme_xperia),
    AMETHYST("amethyst","Amethyst",0xffa646d1.toInt(),R.drawable.theme_amethyst),
    RUBY("ruby","Ruby",0xffe94b4b.toInt(),R.drawable.theme_ruby);

    companion object {
        fun fromKey(key: String?)=entries.firstOrNull { it.key==key } ?: SAPPHIRE
    }
}
