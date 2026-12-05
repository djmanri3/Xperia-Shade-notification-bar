package dev.retro.xperiashade

import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Local test endpoint, excluded from release. Never forwards messages. */
class DebugReplyReceiver : BroadcastReceiver() {
    companion object { var results: android.os.Bundle?=null }
    override fun onReceive(context: Context, intent: Intent) { results=RemoteInput.getResultsFromIntent(intent); context.getSystemService(android.app.NotificationManager::class.java).cancel(9901); android.util.Log.i("XperiaLocalReplyTest","Local reply received") }
}
