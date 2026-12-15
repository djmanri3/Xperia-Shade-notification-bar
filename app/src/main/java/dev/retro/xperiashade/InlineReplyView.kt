package dev.retro.xperiashade

import android.app.Notification
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.LinearLayout

object NotificationReply {
    fun inputs(action: Notification.Action): Array<RemoteInput> = action.remoteInputs.orEmpty()
        .filter { it.allowFreeFormInput || !it.choices.isNullOrEmpty() }.toTypedArray()
    fun intent(inputs: Array<RemoteInput>, values: Map<String,CharSequence>): Intent {
        val results=Bundle()
        inputs.forEach { input -> values[input.resultKey]?.takeIf { it.isNotBlank() }?.let { results.putCharSequence(input.resultKey,it) } }
        return Intent().also {
            RemoteInput.addResultsToIntent(inputs,it,results)
            RemoteInput.setResultsSource(it,if(inputs.all { input -> !input.allowFreeFormInput }) RemoteInput.SOURCE_CHOICE else RemoteInput.SOURCE_FREE_FORM_INPUT)
        }
    }
}

/** A single editor per notification action. Merely choosing a suggestion never sends it. */
class InlineReplyView(c: Context, private val action: Notification.Action) : LinearLayout(c) {
    private val inputs=NotificationReply.inputs(action)
    private val editors=linkedMapOf<String,EditText>()
    init {
        orientation=VERTICAL
        inputs.forEach { input ->
            val editor=EditText(c).apply {
                hint=input.label ?: c.getString(R.string.reply_hint); setTextColor(Color.WHITE); setHintTextColor(0xffcccccc.toInt())
                maxLines=5; minLines=1; typeface=Style.font(c,"Regular")
                inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
                if(!input.allowFreeFormInput) { isFocusable=false; isCursorVisible=false; keyListener=null }
            }
            editors[input.resultKey]=editor; addView(editor)
            input.choices?.forEach { choice -> addView(Style.actionButton(c,choice.toString()) { editor.setText(choice) }) }
        }
        addView(Style.actionButton(c,c.getString(R.string.action_send)) {
            val values=editors.mapValues { it.value.text.toString() }
            if(values.values.all { it.isBlank() }) return@actionButton
            if(Launch.pending(c,action.actionIntent,NotificationReply.intent(inputs,values))) {
                c.getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(windowToken,0)
                editors.values.forEach { it.setText(""); it.clearFocus() }
                visibility=GONE
                (rootView as? android.view.ViewGroup)?.requestFocus()
                Style.toast(c,c.getString(R.string.reply_sent))
                Events.changed()
            }
        })
        addView(Style.actionButton(c,c.getString(R.string.action_cancel)) {
            c.getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(windowToken,0)
            editors.values.forEach { it.clearFocus() }; visibility=GONE; rootView.requestFocus(); Events.changed()
        })
    }
    fun open() {
        visibility=VISIBLE
        val editor=editors.values.firstOrNull { it.isFocusable } ?: return
        editor.requestFocus()
        editor.post { context.getSystemService(InputMethodManager::class.java).showSoftInput(editor,InputMethodManager.SHOW_IMPLICIT) }
    }
}
