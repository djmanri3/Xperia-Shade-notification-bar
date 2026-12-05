package dev.retro.xperiashade

import android.app.*
import android.content.Intent
import android.os.Bundle

/** Debug-only, explicit local notification fixture; no contacts or network access. */
class DebugChatActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val manager=getSystemService(NotificationManager::class.java)
        if(intent.getBooleanExtra("clear",false)) manager.cancel(9901)
        else {
            manager.createNotificationChannel(NotificationChannel("local-reply-test","Prueba local de respuesta",NotificationManager.IMPORTANCE_DEFAULT))
            val pending=PendingIntent.getBroadcast(this,9901,Intent(this,DebugReplyReceiver::class.java),PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val action=Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this,R.drawable.ic_shade),"Responder",pending)
                .addRemoteInput(RemoteInput.Builder("message").setLabel("Respuesta local de prueba").build()).build()
            manager.notify(9901,Notification.Builder(this,"local-reply-test").setSmallIcon(R.drawable.ic_shade)
                .setContentTitle("Chat de prueba local").setContentText("Esta respuesta solo llega a Xperia Shade.").addAction(action).build())
        }
        finish()
    }
}
