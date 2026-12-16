package dev.retro.xperiashade

import android.app.Notification
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle

/**
 * Photos attached to chat notifications. BigPictureStyle photos reach a listener
 * only inside Notification.extras (the style object itself is never received), so
 * extraction mirrors AOSP BigPictureStyle.getPictureIcon(): raw bitmap first, then
 * the icon variants. WhatsApp instead references photos by content URI inside the
 * MessagingStyle messages; that provider is usually not exported, so for those the
 * photo is looked up in MediaStore, where every app stores its shared media under
 * Android/media/<package>/, matched by owning package and timestamp.
 */
object BigPicture {
    @Suppress("DEPRECATION")
    private fun <T : Any> Bundle.getParcelableCompat(key: String, type: Class<T>): T? =
        if (Build.VERSION.SDK_INT >= 33) getParcelable(key, type) else getParcelable(key)

    fun photo(n: Notification, c: Context): Drawable? = try {
        val bitmap = n.extras.getParcelableCompat(Notification.EXTRA_PICTURE, Bitmap::class.java)
        if (bitmap != null) {
            BitmapDrawable(c.resources, bitmap)
        } else {
            val icon = n.extras.getParcelableCompat(Notification.EXTRA_PICTURE_ICON, Icon::class.java)
                ?: n.extras.getParcelableCompat(Notification.EXTRA_LARGE_ICON_BIG, Icon::class.java)
            icon?.loadDrawable(c)
        }
    } catch (_: Exception) { null }

    /**
     * Best available image: embedded photo, message content URI, or the sending
     * app's shared media found in MediaStore. [pkg] and [postTimeMs] locate that
     * last source; without them the MediaStore lookup is skipped.
     */
    fun chatPhoto(n: Notification, c: Context, pkg: String? = null, postTimeMs: Long = 0): Drawable? = try {
        photo(n,c) ?: uriPhoto(n,c)
            ?: if(pkg!=null && imageMessages(n).isNotEmpty()) mediaStorePhoto(c,pkg,n,postTimeMs) else null
    } catch (_: Exception) { null }

    private fun messages(n: Notification): List<Bundle> =
        (n.extras.getParcelableArray(Notification.EXTRA_MESSAGES)
            ?: n.extras.getParcelableArray(Notification.EXTRA_HISTORIC_MESSAGES))
            ?.mapNotNull { it as? Bundle } ?: emptyList()

    /** Messages that reference an image, by type or by carrying a URI. */
    private fun imageMessages(n: Notification): List<Bundle> = messages(n).filter {
        it.getString("type")?.startsWith("image/")==true || uriOf(it)!=null
    }

    /** MessagingStyle stores message URIs as String or Parcelable Uri depending on the app. */
    private fun uriOf(b: Bundle): Uri? = when (val v = b.get("uri")) {
        is Uri -> v
        is String -> Uri.parse(v)
        else -> null
    }

    /** Apps that embed photos as content URIs inside the messages: read the image if allowed. */
    private fun uriPhoto(n: Notification, c: Context): Drawable? {
        for (b in imageMessages(n)) {
            val uri = uriOf(b) ?: continue
            try {
                decodeScaled(c) { c.contentResolver.openInputStream(uri) }?.let { return it }
            } catch (_: Exception) { /* provider locked or unreadable; try the next one */ }
        }
        return null
    }

    /**
     * Generic fallback for apps that save received media into shared storage:
     * MediaStore indexes every file together with its owning package under
     * Android/media/<package>/, so any chat app's photo can be located from the
     * notification's package and the photo message's own timestamp. The window is
     * anchored to the message time, not the notification post time: chat apps
     * re-post conversation notifications whenever a newer message arrives, so
     * postTime can be far later than the photo itself. Only an image saved around
     * the message time is accepted, so an unrelated photo never matches.
     * Note: non-privileged apps cannot filter by OWNER_PACKAGE_NAME (MediaProvider
     * hides that column in WHERE), hence the DATA path filter.
     */
    fun mediaStorePhoto(c: Context, pkg: String, n: Notification, postedMs: Long): Drawable? = try {
        val anchorMs = imageMessages(n).mapNotNull { (it.get("time") as? Number)?.toLong() }
            .firstOrNull { it > 0 }
            ?: if (postedMs > 0) postedMs else n.`when`
        c.contentResolver.query(
            android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            arrayOf(
                android.provider.MediaStore.Images.Media._ID,
                android.provider.MediaStore.Images.Media.DATE_ADDED,
            ),
            "${android.provider.MediaStore.Images.Media.DATA} LIKE ?", arrayOf("%/Android/media/$pkg/%"),
            "${android.provider.MediaStore.Images.Media.DATE_ADDED} DESC",
        )?.use { cur ->
            while (cur.moveToNext()) {
                val addedMs = cur.getLong(1) * 1000L
                if (addedMs > anchorMs + 2 * 60_000L) continue // saved after the photo message; try the previous one
                if (anchorMs - addedMs > 10 * 60_000L) return@use null // nothing recent enough
                val uri = Uri.withAppendedPath(
                    android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    cur.getLong(0).toString(),
                )
                return decodeScaled(c) { c.contentResolver.openInputStream(uri) }
            }
            null
        }
    } catch (_: Exception) { null }

    /** Decode an image downsampled to at most 1600px on its long edge. */
    private fun decodeScaled(c: Context, open: () -> java.io.InputStream?): Drawable? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 1600 || bounds.outHeight / (sample * 2) >= 1600) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return open()?.use { BitmapFactory.decodeStream(it, null, opts)?.let { bmp -> BitmapDrawable(c.resources, bmp) } }
    }
}