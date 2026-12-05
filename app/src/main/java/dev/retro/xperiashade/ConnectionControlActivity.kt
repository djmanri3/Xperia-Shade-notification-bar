package dev.retro.xperiashade

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings

/** Delegates the user's Bluetooth change to the OS consent UI. Never auto-confirms it. */
class ConnectionControlActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        if(state!=null) return
        if(checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT),1)
        else requestChange()
    }
    override fun onRequestPermissionsResult(code: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code,permissions,results)
        if(code==1 && results.firstOrNull()==PackageManager.PERMISSION_GRANTED) requestChange() else finish()
    }
    @Suppress("DEPRECATION")
    private fun requestChange() {
        try {
            val adapter=getSystemService(BluetoothManager::class.java)?.adapter
            if(adapter==null) { Style.toast(this,"Este dispositivo no tiene Bluetooth"); finish(); return }
            val enabled=adapter.isEnabled
            if(Build.VERSION.SDK_INT<=32) {
                val changed=if(enabled) adapter.disable() else adapter.enable()
                if(changed) { Events.changed(); finish(); return }
            }
            // AOSP also exposes a system confirmation for disabling. OEMs may omit this intent.
            val action=if(enabled) "android.bluetooth.adapter.action.REQUEST_DISABLE" else BluetoothAdapter.ACTION_REQUEST_ENABLE
            try { startActivityForResult(Intent(action),2) }
            catch (_: ActivityNotFoundException) { fallback() }
            catch (_: SecurityException) { fallback() }
        } catch (_: SecurityException) { fallback() }
    }
    private fun fallback() { Launch.settings(this,Settings.ACTION_BLUETOOTH_SETTINGS); finish() }
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if(requestCode==2) { Events.changed(); finish() }
    }
}
