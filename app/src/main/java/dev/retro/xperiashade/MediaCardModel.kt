package dev.retro.xperiashade

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.media.MediaMetadata
import android.media.Rating
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.service.notification.StatusBarNotification
import java.util.Locale

enum class MediaCommand { PREVIOUS, PLAY_PAUSE, NEXT, FAVORITE }

/** A snapshot: displayed data and supported commands always come from the player. */
class MediaCardModel(private val c: Context, val controller: MediaController?, val notification: StatusBarNotification?) {
    val packageName=controller?.packageName ?: notification?.packageName.orEmpty()
    private val metadata=controller?.metadata
    private val playback=controller?.playbackState
    val playing=playback?.state in listOf(PlaybackState.STATE_PLAYING,PlaybackState.STATE_BUFFERING,PlaybackState.STATE_CONNECTING)
    val appName=try { c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(packageName,0)).toString() } catch (_: Exception) { c.getString(R.string.media_player) }
    val artist=metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
        ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.takeIf { it.isNotBlank() }
        ?: notification?.notification?.extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.takeIf { it.isNotBlank() }
        ?: appName
    val title=metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
        ?: metadata?.description?.title?.toString()?.takeIf { it.isNotBlank() }
        ?: notification?.notification?.extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
    private val rating=metadata?.getRating(MediaMetadata.METADATA_KEY_USER_RATING)
    val favorite=rating?.let { it.isRated && (it.ratingStyle==Rating.RATING_HEART && it.hasHeart() ||
        it.ratingStyle==Rating.RATING_THUMB_UP_DOWN && it.isThumbUp) } ?: false
    private fun flag(command: MediaCommand)=when(command) {
        MediaCommand.PREVIOUS -> PlaybackState.ACTION_SKIP_TO_PREVIOUS
        MediaCommand.NEXT -> PlaybackState.ACTION_SKIP_TO_NEXT
        MediaCommand.PLAY_PAUSE -> (if(playing) PlaybackState.ACTION_PAUSE else PlaybackState.ACTION_PLAY) or PlaybackState.ACTION_PLAY_PAUSE
        MediaCommand.FAVORITE -> PlaybackState.ACTION_SET_RATING
    }
    private fun words(command: MediaCommand)=when(command) {
        MediaCommand.PREVIOUS -> listOf("previous","anterior","prev")
        MediaCommand.NEXT -> listOf("next","siguiente")
        MediaCommand.PLAY_PAUSE -> if(playing) listOf("pause","pausa") else listOf("play","reproducir","reanudar")
        MediaCommand.FAVORITE -> listOf("favorite","favourite","favorit","heart","me gusta","like")
    }
    private fun matches(value: String, command: MediaCommand): Boolean {
        val text=value.lowercase(Locale.ROOT)
        return !text.contains("dislike") && words(command).any { text.contains(it) }
    }
    private fun action(command: MediaCommand)=notification?.notification?.actions?.firstOrNull {
        (command==MediaCommand.FAVORITE && it.semanticAction==Notification.Action.SEMANTIC_ACTION_THUMBS_UP) ||
            matches(it.title?.toString().orEmpty(),command)
    }
    private fun favoriteAction()=playback?.customActions?.firstOrNull { matches(it.action+" "+it.name,MediaCommand.FAVORITE) }
    private fun canRate()=controller?.ratingType in listOf(Rating.RATING_HEART,Rating.RATING_THUMB_UP_DOWN) &&
        (playback?.actions ?: 0L) and PlaybackState.ACTION_SET_RATING != 0L
    fun supported(command: MediaCommand): Boolean = if(command==MediaCommand.FAVORITE)
        canRate() || favoriteAction()!=null || action(command)!=null
        else controller!=null && (playback?.actions ?: 0L) and flag(command)!=0L || action(command)!=null
    fun execute(command: MediaCommand): Boolean {
        if(!supported(command)) return false
        try {
            val controls=controller?.transportControls
            if(command==MediaCommand.FAVORITE) {
                if(canRate() && controls!=null) {
                    controls.setRating(if(controller!!.ratingType==Rating.RATING_HEART) Rating.newHeartRating(!favorite) else Rating.newThumbRating(!favorite)); return true
                }
                val custom=favoriteAction()
                if(custom!=null && controls!=null) { controls.sendCustomAction(custom,custom.extras); return true }
            } else if(controls!=null && (playback?.actions ?: 0L) and flag(command)!=0L) {
                when(command) {
                    MediaCommand.PREVIOUS -> controls.skipToPrevious()
                    MediaCommand.NEXT -> controls.skipToNext()
                    MediaCommand.PLAY_PAUSE -> if(playing) controls.pause() else controls.play()
                    else -> { }
                }
                return true
            }
            return Launch.pending(c,action(command)?.actionIntent)
        } catch (_: RuntimeException) { Style.toast(c,c.getString(R.string.media_action_failed)); return false }
    }
    fun open(): Boolean {
        val pending=notification?.notification?.contentIntent ?: controller?.sessionActivity
        if(pending!=null) return Launch.pending(c,pending)
        val launch=c.packageManager.getLaunchIntentForPackage(packageName)
        if(launch!=null) try { c.startActivity(launch.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)); return true }
        catch (_: RuntimeException) { }
        Style.toast(c,c.getString(R.string.media_open_unavailable)); return false
    }
    fun matches(note: StatusBarNotification): Boolean {
        val token=MediaSessions.token(note.notification)
        return if(token!=null && controller!=null) token==controller.sessionToken
            else note.packageName==packageName && MediaSessions.isMedia(note.notification)
    }
    fun cover(): Drawable? {
        val bitmap=metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART) ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        if(bitmap!=null) {
            val max=Style.dp(c,96).coerceAtMost(384)
            val scale=max.toFloat()/maxOf(bitmap.width,bitmap.height).coerceAtLeast(1)
            val thumb=if(scale<1) Bitmap.createScaledBitmap(bitmap,(bitmap.width*scale).toInt().coerceAtLeast(1),(bitmap.height*scale).toInt().coerceAtLeast(1),true) else bitmap
            return android.graphics.drawable.BitmapDrawable(c.resources,thumb)
        }
        return try { notification?.notification?.getLargeIcon()?.loadDrawable(c) } catch (_: Exception) { null }
    }
    fun badge(): Drawable? = try {
        notification?.notification?.smallIcon?.loadDrawable(c)?.mutate()?.apply { setTint(android.graphics.Color.WHITE) }
            ?: c.packageManager.getApplicationIcon(packageName)
    } catch (_: Exception) { null }
}
