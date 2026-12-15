package dev.retro.xperiashade

import android.app.Notification
import android.app.Person
import android.content.Context
import android.os.Bundle
import android.os.Parcelable
import android.text.format.DateFormat
import java.util.Date

/**
 * Conversations inside messaging-style notifications. WhatsApp and other chat
 * apps collapse several messages of the same chat into a single notification:
 * the history only lives in EXTRA_MESSAGES (plus the older
 * EXTRA_HISTORIC_MESSAGES), so without parsing it just the latest message
 * would be visible.
 */
object Conversations {
    data class Message(val sender: String?, val text: String, val time: Long)

    private const val MAX_SHOWN = 50

    /** Conversation messages in chronological order; empty for ordinary notifications. */
    fun messages(n: Notification): List<Message> {
        val all = parseArray(n.extras.getParcelableArray(Notification.EXTRA_HISTORIC_MESSAGES)) +
            parseArray(n.extras.getParcelableArray(Notification.EXTRA_MESSAGES))
        return if (all.size > MAX_SHOWN) all.takeLast(MAX_SHOWN) else all
    }

    private fun parseArray(array: Array<Parcelable>?): List<Message> =
        array?.mapNotNull { parse(it) } ?: emptyList()

    private fun parse(item: Any?): Message? {
        val bundle = item as? Bundle ?: return null
        val text = bundle.getCharSequence("text")?.toString()?.take(2000) ?: return null
        val sender = (bundle.get("sender_person") as? Person)?.name?.toString()
            ?: bundle.getCharSequence("sender")?.toString()
        return Message(sender?.take(200), text, bundle.getLong("time", 0L))
    }

    /** One conversation line: "14:02 · Juan: Hola". */
    fun line(c: Context, m: Message): String {
        val stamp = if (m.time > 0) DateFormat.getTimeFormat(c).format(Date(m.time)) else null
        val sender = m.sender
        return when {
            sender == null && stamp == null -> m.text
            sender == null -> "$stamp · ${m.text}"
            stamp == null -> "$sender: ${m.text}"
            else -> "$stamp · $sender: ${m.text}"
        }
    }
}