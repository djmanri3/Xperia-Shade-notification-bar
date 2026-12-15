package dev.retro.xperiashade

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.*
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import kotlin.math.*

@SuppressLint("ViewConstructor")
class MediaCardView(c: Context, model: MediaCardModel?, private val close: () -> Unit) : LinearLayout(c) {
    init {
        orientation=VERTICAL; setBackgroundColor(Color.BLACK)
        contentDescription=c.getString(R.string.media_card_desc,model?.artist ?: c.getString(R.string.media_artist_fallback),model?.title ?: c.getString(R.string.media_title_fallback))
        val header=LinearLayout(c).apply { gravity=Gravity.CENTER_VERTICAL; isFocusable=true }
        val cover=ImageView(c).apply {
            scaleType=ImageView.ScaleType.CENTER_CROP
            val art=model?.cover()
            if(art!=null) setImageDrawable(art)
            else { setImageResource(android.R.drawable.ic_media_play); scaleType=ImageView.ScaleType.CENTER_INSIDE; setBackgroundColor(0xff202020.toInt()) }
            contentDescription=c.getString(R.string.media_cover_desc)
            importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        header.addView(cover,LayoutParams(Style.dp(c,64),Style.dp(c,64)))
        val text=LinearLayout(c).apply { orientation=VERTICAL; gravity=Gravity.CENTER_VERTICAL; setPadding(Style.dp(c,8),0,Style.dp(c,8),0) }
        text.addView(Style.text(c,model?.artist ?: c.getString(R.string.media_artist_display),20f).apply {
            typeface=Style.font(c,"Bold"); maxLines=1; ellipsize=TextUtils.TruncateAt.END
        })
        text.addView(Style.text(c,model?.title ?: c.getString(R.string.media_title_fallback),16f).apply { maxLines=1; ellipsize=TextUtils.TruncateAt.END })
        header.addView(text,LayoutParams(0,-1,1f))
        header.addView(ImageView(c).apply {
            val badge=model?.badge()
            if(badge!=null) setImageDrawable(badge) else setImageResource(android.R.drawable.ic_media_play)
            scaleType=ImageView.ScaleType.FIT_CENTER
            contentDescription=model?.appName ?: c.getString(R.string.media_example)
        },LayoutParams(Style.dp(c,24),Style.dp(c,24)).apply { marginEnd=Style.dp(c,12) })
        header.contentDescription=c.getString(R.string.media_open_desc,model?.appName ?: c.getString(R.string.media_player_lower),model?.artist.orEmpty(),model?.title.orEmpty())
        if(model!=null) header.setOnClickListener { if(model.open()) close() }
        addView(header,LayoutParams(-1,Style.dp(c,64)))
        val controls=LinearLayout(c).apply { gravity=Gravity.CENTER_VERTICAL }
        fun button(command: MediaCommand, weighted: Boolean=false) {
            val control=MediaControlButton(c,command).apply {
                playing=model?.playing==true; favorite=model?.favorite==true
                isEnabled=model?.supported(command)==true; alpha=if(isEnabled) 1f else .35f
                contentDescription=c.getString(when(command) {
                    MediaCommand.PREVIOUS -> R.string.media_prev_desc
                    MediaCommand.PLAY_PAUSE -> if(playing) R.string.media_pause_desc else R.string.media_play_desc
                    MediaCommand.NEXT -> R.string.media_next_desc
                    MediaCommand.FAVORITE -> if(favorite) R.string.media_unfavorite_desc else R.string.media_favorite_desc
                }) + if(!isEnabled) c.getString(R.string.media_unavailable_suffix) else ""
                setOnClickListener { model?.execute(command) }
            }
            controls.addView(control,if(weighted) LayoutParams(0,Style.dp(c,64),1f) else LayoutParams(Style.dp(c,64),Style.dp(c,64)))
        }
        button(MediaCommand.FAVORITE)
        controls.addView(View(c).apply { setBackgroundColor(0xff777777.toInt()) },LayoutParams(Style.dp(c,1),Style.dp(c,42)))
        button(MediaCommand.PREVIOUS,true); button(MediaCommand.PLAY_PAUSE,true); button(MediaCommand.NEXT,true)
        addView(controls,LayoutParams(-1,Style.dp(c,64)))
        addView(Style.line(c,0xff303030.toInt()))
    }
}

@SuppressLint("ViewConstructor")
class MediaControlButton(c: Context, private val command: MediaCommand) : View(c) {
    var playing=false
    var favorite=false
    private val p=Paint(Paint.ANTI_ALIAS_FLAG)
    private val path=Path()
    private val accent=Prefs(c).theme.color
    init {
        isFocusable=true
        background=android.graphics.drawable.StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed),android.graphics.drawable.ColorDrawable(0xff292929.toInt()))
            addState(intArrayOf(),android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        }
    }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.save(); canvas.translate(width/2f,height/2f)
        val scale=resources.displayMetrics.density
        canvas.scale(scale,scale)
        p.color=if(command==MediaCommand.FAVORITE && favorite) accent else Color.WHITE
        if(command!=MediaCommand.FAVORITE) {
            p.style=Paint.Style.STROKE; p.strokeWidth=1.6f
            canvas.drawCircle(0f,0f,if(command==MediaCommand.PLAY_PAUSE) 18f else 14.5f,p)
        }
        p.style=Paint.Style.FILL
        fun triangle(x: Float, direction: Float) {
            path.rewind(); path.moveTo(x+direction*4f,0f); path.lineTo(x-direction*3f,-5f); path.lineTo(x-direction*3f,5f); path.close(); canvas.drawPath(path,p)
        }
        when(command) {
            MediaCommand.PLAY_PAUSE -> if(playing) {
                canvas.drawRect(-6f,-7f,-2f,7f,p); canvas.drawRect(2f,-7f,6f,7f,p)
            } else triangle(0f,1.4f)
            MediaCommand.PREVIOUS -> {
                canvas.drawRect(-8f,-5f,-6f,5f,p); triangle(-1f,-1f); triangle(5f,-1f)
            }
            MediaCommand.NEXT -> {
                triangle(-5f,1f); triangle(1f,1f); canvas.drawRect(6f,-5f,8f,5f,p)
            }
            MediaCommand.FAVORITE -> {
                path.rewind()
                for(i in 0..9) {
                    val a=-PI/2+i*PI/5; val r=if(i%2==0) 14 else 6
                    val x=(cos(a)*r).toFloat(); val y=(sin(a)*r).toFloat()
                    if(i==0) path.moveTo(x,y) else path.lineTo(x,y)
                }
                path.close(); canvas.drawPath(path,p)
            }
        }
        canvas.restore()
    }
    override fun performClick(): Boolean { super.performClick(); return true }
}
