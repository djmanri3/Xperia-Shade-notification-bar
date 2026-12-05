package dev.retro.xperiashade

import android.Manifest
import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.content.*
import android.content.pm.PackageManager
import android.location.LocationManager
import android.media.AudioManager
import android.net.*
import android.net.wifi.WifiManager
import android.provider.Settings

enum class Tile(val label: String) {
    WIFI("Wi-Fi"), BLUETOOTH("Bluetooth"), DATA("Mobile data"), BRIGHTNESS("Backlight"), SOUND("Sound"),
    HOTSPOT("Hotspot"), GPS("GPS"), AIRPLANE("Airplane"), ROTATION("Auto-rotate"), SETTINGS("Settings")
}
object QuickSettings {
    fun active(c: Context, tile: Tile): Boolean = try {
        when (tile) {
            Tile.WIFI -> c.applicationContext.getSystemService(WifiManager::class.java).isWifiEnabled
            Tile.BLUETOOTH -> c.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED &&
                c.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled == true
            Tile.DATA -> c.getSystemService(ConnectivityManager::class.java).let { cm ->
                cm.getNetworkCapabilities(cm.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true }
            Tile.BRIGHTNESS -> Settings.System.getInt(c.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, 0) == 1
            Tile.SOUND -> c.getSystemService(AudioManager::class.java).ringerMode == AudioManager.RINGER_MODE_NORMAL
            Tile.GPS -> c.getSystemService(LocationManager::class.java).isLocationEnabled
            Tile.AIRPLANE -> Settings.Global.getInt(c.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
            Tile.ROTATION -> Settings.System.getInt(c.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) != 0
            Tile.HOTSPOT, Tile.SETTINGS -> false // No public, permission-free tethering state API.
        }
    } catch (_: Exception) { false }
    fun tap(c: Context, tile: Tile, brightness: () -> Unit) {
        try {
            when (tile) {
                Tile.WIFI -> Launch.settings(c, Settings.Panel.ACTION_WIFI)
                Tile.BLUETOOTH -> {
                    ShadeService.instance?.closePanel(false)
                    c.startActivity(Intent(c,ConnectionControlActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
                Tile.DATA -> Launch.settings(c, Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                Tile.BRIGHTNESS -> brightness()
                Tile.HOTSPOT -> Launch.settings(c, Settings.ACTION_WIRELESS_SETTINGS)
                Tile.GPS -> Launch.settings(c, Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                Tile.AIRPLANE -> Launch.settings(c, Settings.ACTION_AIRPLANE_MODE_SETTINGS)
                Tile.SETTINGS -> Launch.settings(c, Settings.ACTION_SETTINGS)
                Tile.ROTATION -> if (Settings.System.canWrite(c)) {
                    Settings.System.putInt(c.contentResolver, Settings.System.ACCELEROMETER_ROTATION, if (active(c, tile)) 0 else 1)
                    Events.changed()
                } else Launch.settings(c, Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${c.packageName}"))
                Tile.SOUND -> {
                    val audio = c.getSystemService(AudioManager::class.java)
                    if(android.os.Build.VERSION.SDK_INT>=37 && c !is android.app.Activity) {
                        // Android 17 hardens audio changes from background/overlay contexts.
                        Launch.settings(c,Settings.ACTION_SOUND_SETTINGS); return
                    }
                    // Normal <-> vibrate avoids silently switching Do Not Disturb.
                    if (audio.ringerMode == AudioManager.RINGER_MODE_SILENT) Launch.settings(c, Settings.ACTION_SOUND_SETTINGS)
                    else {
                        val desired=if(audio.ringerMode==AudioManager.RINGER_MODE_NORMAL) AudioManager.RINGER_MODE_VIBRATE else AudioManager.RINGER_MODE_NORMAL
                        audio.ringerMode=desired
                        if(audio.ringerMode!=desired) Launch.settings(c,Settings.ACTION_SOUND_SETTINGS)
                        Events.changed()
                    }
                }
            }
        } catch (_: SecurityException) { Launch.settings(c, Settings.ACTION_SETTINGS) }
    }
    fun hold(c: Context, tile: Tile) {
        val action=when(tile) {
            Tile.WIFI -> Settings.ACTION_WIFI_SETTINGS
            Tile.BLUETOOTH -> Settings.ACTION_BLUETOOTH_SETTINGS
            Tile.DATA -> Settings.ACTION_DATA_ROAMING_SETTINGS
            Tile.BRIGHTNESS -> Settings.ACTION_DISPLAY_SETTINGS
            Tile.SOUND -> Settings.ACTION_SOUND_SETTINGS
            Tile.HOTSPOT -> Settings.ACTION_WIRELESS_SETTINGS
            Tile.GPS -> Settings.ACTION_LOCATION_SOURCE_SETTINGS
            Tile.AIRPLANE -> Settings.ACTION_AIRPLANE_MODE_SETTINGS
            Tile.ROTATION -> Settings.ACTION_DISPLAY_SETTINGS
            Tile.SETTINGS -> Settings.ACTION_SETTINGS
        }
        Launch.settings(c,action)
    }
    fun brightness(c: Context, value: Int) {
        if (!Settings.System.canWrite(c)) {
            Launch.settings(c, Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${c.packageName}")); return
        }
        Settings.System.putInt(c.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, 0)
        Settings.System.putInt(c.contentResolver, Settings.System.SCREEN_BRIGHTNESS, value.coerceIn(10, 255))
    }
}
