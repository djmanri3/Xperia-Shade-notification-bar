package dev.retro.xperiashade

/** Xperia-inspired accent palettes. Only enabled/selected controls use the theme color. */
enum class XperiaTheme(val key: String, val label: String, val color: Int, val description: String) {
    QUARTZ("quartz","Quartz",0xffd66a2c.toInt(),"Naranja oscuro"),
    AMBER("amber","Amber",0xffffb64a.toInt(),"Naranja claro"),
    EMERALD("emerald","Emerald",0xff63c54a.toInt(),"Verde"),
    SAPPHIRE("sapphire","Sapphire",0xff28c6cd.toInt(),"Cian"),
    XPERIA("xperia","Xperia",0xff258eea.toInt(),"Azul"),
    AMETHYST("amethyst","Amethyst",0xffa646d1.toInt(),"Morado intenso"),
    RUBY("ruby","Ruby",0xffe94b4b.toInt(),"Rojo");

    companion object {
        fun fromKey(key: String?)=entries.firstOrNull { it.key==key } ?: SAPPHIRE
    }
}
