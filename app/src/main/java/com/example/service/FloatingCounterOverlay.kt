package com.example.service

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import com.example.MainActivity
import com.example.domain.model.ContentCategory
import com.example.system.TimeUtils
import kotlin.math.abs

class FloatingCounterOverlay(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var containerView: LinearLayout? = null
    private var dotView: View? = null
    private var countText: TextView? = null
    private var labelText: TextView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var isShowing = false

    fun showOrUpdate(
        category: ContentCategory,
        count: Int,
        limit: Int,
        isLimitEnabled: Boolean,
        elapsedSeconds: Long
    ) {
        if (!Settings.canDrawOverlays(context)) {
            hide()
            return
        }

        mainHandler.post {
            runCatching {
                ensureViewCreated()
                val params = layoutParams ?: return@runCatching
                val view = containerView ?: return@runCatching

                val catColor = category.color.toArgb()
                dotView?.background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(catColor)
                }

                val limitReached = isLimitEnabled && limit > 0 && count >= limit
                val strokeColor = if (limitReached) Color.parseColor("#EF4444") else catColor
                view.background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(18).toFloat()
                    setColor(Color.parseColor("#E60B132B"))
                    setStroke(dp(1.5f), strokeColor)
                }

                countText?.text = if (isLimitEnabled && limit > 0) "$count/$limit" else "$count"
                countText?.setTextColor(if (limitReached) Color.parseColor("#FCA5A5") else Color.WHITE)

                val shortLabel = when (category.contentKind) {
                    com.example.domain.model.ContentKind.REELS -> "Reels"
                    com.example.domain.model.ContentKind.STORIES -> "Stories"
                    com.example.domain.model.ContentKind.VIDEOS -> "Videos"
                    com.example.domain.model.ContentKind.POSTS -> "Posts"
                }
                val timePart = if (elapsedSeconds >= 60L) {
                    " • ${TimeUtils.formatDurationMillis(elapsedSeconds * 1000L)}"
                } else ""
                labelText?.text = "$shortLabel$timePart"

                if (!isShowing) {
                    windowManager.addView(view, params)
                    isShowing = true
                } else {
                    windowManager.updateViewLayout(view, params)
                }
            }
        }
    }

    fun hide() {
        mainHandler.post {
            runCatching {
                if (isShowing && containerView != null) {
                    windowManager.removeViewImmediate(containerView)
                    isShowing = false
                }
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun ensureViewCreated() {
        if (containerView != null) return

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
            elevation = dp(8).toFloat()
        }

        val topRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val dot = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(8), dp(8)).apply {
                marginEnd = dp(6)
            }
        }

        val countTv = TextView(context).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = android.graphics.Typeface.MONOSPACE
            paint.isFakeBoldText = true
        }

        val labelTv = TextView(context).apply {
            setTextColor(Color.parseColor("#CBD5E1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
        }

        topRow.addView(dot)
        topRow.addView(countTv)
        root.addView(topRow)
        root.addView(labelTv)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            x = dp(6)
            y = -dp(60)
        }

        var initialY = 0
        var initialTouchY = 0f
        var moved = false

        root.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialY = params.y
                    initialTouchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (abs(dy) > 8) moved = true
                    params.y = initialY + dy
                    if (isShowing) {
                        runCatching { windowManager.updateViewLayout(root, params) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        val openIntent = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        }
                        runCatching { context.startActivity(openIntent) }
                    }
                    true
                }
                else -> false
            }
        }

        containerView = root
        dotView = dot
        countText = countTv
        labelText = labelTv
        layoutParams = params
    }

    private fun dp(value: Number): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics
        ).toInt()
    }
}
