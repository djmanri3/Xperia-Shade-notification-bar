package dev.retro.xperiashade

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Binder
import android.os.Bundle

/** Exported solely for the explicitly started ADB helper; DUMP is held by shell/system.
 * No notifications, screen content or arbitrary commands are exposed by this provider.
 */
class AdbBridgeProvider : ContentProvider() {
    override fun onCreate()=true
    override fun call(method: String,arg: String?,extras: Bundle?): Bundle {
        check(Binder.getCallingUid()==2000) { "Only adb shell may connect" }
        require(method=="connect")
        val binder=extras?.getBinder("bridge") ?: error("Missing bridge")
        return Bundle().apply { putBoolean("connected",AdbStatusBar.connect(binder)) }
    }
    override fun query(uri: Uri,projection: Array<out String>?,selection: String?,selectionArgs: Array<out String>?,sortOrder: String?): Cursor?=null
    override fun getType(uri: Uri): String?=null
    override fun insert(uri: Uri,values: ContentValues?): Uri?=null
    override fun delete(uri: Uri,selection: String?,selectionArgs: Array<out String>?)=0
    override fun update(uri: Uri,values: ContentValues?,selection: String?,selectionArgs: Array<out String>?)=0
}
