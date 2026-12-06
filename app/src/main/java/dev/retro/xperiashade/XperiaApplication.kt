package dev.retro.xperiashade

class XperiaApplication : android.app.Application() {
    override fun onCreate() { super.onCreate(); ShizukuAccess.initialize(this) }
}
