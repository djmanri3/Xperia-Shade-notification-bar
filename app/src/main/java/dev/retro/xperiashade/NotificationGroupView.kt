package dev.retro.xperiashade

import android.annotation.SuppressLint
import android.app.Notification
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.service.notification.StatusBarNotification
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.ImageView
import android.widget.LinearLayout

@SuppressLint("ViewConstructor") // Created in code with an explicit notification factory.
class NotificationGroupView(c: Context, group: NotificationGroup, initiallyExpanded: Boolean,
    private val onExpanded: (Boolean) -> Unit, notification: (StatusBarNotification) -> View) : LinearLayout(c) {
    private val children=LinearLayout(c).apply { orientation=VERTICAL; visibility=GONE }
    private val arrow=Style.text(c,"",24f,Style.muted).apply { gravity=Gravity.CENTER; importantForAccessibility=IMPORTANT_FOR_ACCESSIBILITY_NO }
    private val header=LinearLayout(c).apply {
        gravity=Gravity.CENTER_VERTICAL; minimumHeight=Style.dp(c,64)
        setPadding(Style.dp(c,14),Style.dp(c,8),Style.dp(c,4),Style.dp(c,8))
        isFocusable=true
    }
    private var populated=false
    var expanded=false
        private set
    private val items=group.items
    private val appName=try {
        c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(items.first().packageName,0)).toString()
    } catch(_: Exception) { items.first().packageName }
    init {
        orientation=VERTICAL; setBackgroundColor(Color.BLACK)
        val first=items.first()
        val icon=ImageView(c)
        try { icon.setImageDrawable(first.notification.smallIcon?.loadDrawable(c)?.mutate()?.apply { setTint(Color.WHITE) }) }
        catch(_: Exception) { icon.setImageResource(android.R.drawable.ic_dialog_info) }
        header.addView(icon,LayoutParams(Style.dp(c,32),Style.dp(c,32)).apply { marginEnd=Style.dp(c,16) })
        val text=LinearLayout(c).apply { orientation=VERTICAL }
        text.addView(Style.text(c,appName,17f).apply { typeface=Style.font(c,"Bold"); maxLines=1; ellipsize=TextUtils.TruncateAt.END })
        val title=first.notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.take(512)
        text.addView(Style.text(c,if(title.isNullOrBlank()) c.resources.getQuantityString(R.plurals.group_count,items.size,items.size) else c.resources.getQuantityString(R.plurals.group_count_with_title,items.size,items.size,title),13f).apply {
            maxLines=2; ellipsize=TextUtils.TruncateAt.END
        })
        header.addView(text,LayoutParams(0,-2,1f))
        header.addView(arrow,LayoutParams(Style.dp(c,48),Style.dp(c,48)))
        val swipe=SwipeNotificationLayout(c,items.all { it.isClearable },{
            val bridge=NotificationBridge.instance
            var accepted=bridge!=null
            items.forEach { if(bridge?.dismiss(it)!=true) accepted=false }
            accepted
        },{ items.none { Notifications.entries.containsKey(it.key) } })
        swipe.addView(header,LayoutParams(-1,-2))
        addView(swipe,LayoutParams(-1,-2))
        addView(children,LayoutParams(-1,-2))
        addView(Style.line(c,0xff303030.toInt()))
        fun change(value: Boolean) {
            if(value && !populated) { items.forEach { children.addView(notification(it)) }; populated=true }
            if(!value) {
                children.findFocus()?.let { focus ->
                    c.getSystemService(android.view.inputmethod.InputMethodManager::class.java).hideSoftInputFromWindow(focus.windowToken,0)
                    focus.clearFocus(); header.requestFocus()
                }
            }
            expanded=value
            children.visibility=if(value) VISIBLE else GONE
            arrow.text=if(value) "▴" else "▾"
            header.contentDescription=c.resources.getQuantityString(if(value) R.plurals.group_collapse_desc else R.plurals.group_expand_desc,items.size,appName,items.size)
            header.stateDescription=c.getString(if(value) R.string.group_expanded_state else R.string.group_collapsed_state)
            onExpanded(value)
        }
        header.setOnClickListener { change(!expanded) }
        header.accessibilityDelegate=object: View.AccessibilityDelegate() {
            override fun onInitializeAccessibilityNodeInfo(host: View,info: AccessibilityNodeInfo) {
                super.onInitializeAccessibilityNodeInfo(host,info)
                info.className="android.widget.Button"
                info.addAction(if(expanded) AccessibilityNodeInfo.AccessibilityAction.ACTION_COLLAPSE else AccessibilityNodeInfo.AccessibilityAction.ACTION_EXPAND)
            }
            override fun performAccessibilityAction(host: View,action: Int,args: Bundle?): Boolean = when(action) {
                AccessibilityNodeInfo.ACTION_EXPAND -> { change(true); true }
                AccessibilityNodeInfo.ACTION_COLLAPSE -> { change(false); true }
                else -> super.performAccessibilityAction(host,action,args)
            }
        }
        change(initiallyExpanded)
    }
}
