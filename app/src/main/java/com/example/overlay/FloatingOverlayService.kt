package com.example.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.abs

class FloatingOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var rootView: FrameLayout? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var bubbleView: LinearLayout? = null
    private var panelView: LinearLayout? = null

    private var bubbleDot: View? = null
    private var panelTitleText: TextView? = null
    private var panelSummaryText: TextView? = null
    private var panelToggleBtn: Button? = null
    private var panelProgressBar: ProgressBar? = null
    private var commandEditText: EditText? = null
    private var isExpanded = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        startOverlayForeground()
        buildOverlayViews()
        OverlayStateBridge.setOverlayActive(true)

        serviceScope.launch {
            OverlayStateBridge.snapshot.collect { snap ->
                renderSnapshot(snap)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    private fun startOverlayForeground() {
        val channelId = "saiful_overlay_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Saiful Floating Control",
                NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("SAIFUL GLORY PRO Overlay")
            .setContentText("Floating SGP control bubble active")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .build()

        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
        ServiceCompat.startForeground(this, 2001, notification, fgsType)
    }

    private fun buildOverlayViews() {
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(12)
            y = dp(240)
        }
        layoutParams = params

        val container = FrameLayout(this)

        // 1. Collapsed Circular SGP Bubble (like A9X bubble)
        val bubbleSize = dp(60)
        val bubble = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(bubbleSize, bubbleSize)
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.parseColor("#0B111C"),
                    Color.parseColor("#111A2B")
                )
            ).apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(2), Color.parseColor("#22E8FF"))
            }
            elevation = dp(8).toFloat()
        }

        val sgpLabel = TextView(this).apply {
            text = "SGP"
            setTextColor(Color.parseColor("#F1F5FF"))
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        val dot = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(7), dp(7)).apply { topMargin = dp(3) }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#FF4B7A"))
            }
        }
        bubbleDot = dot
        bubble.addView(sgpLabel)
        bubble.addView(dot)
        attachDragAndTap(bubble)
        bubbleView = bubble

        // 2. Expanded Compact Panel
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(dp(310), FrameLayout.LayoutParams.WRAP_CONTENT)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(Color.parseColor("#EA0A101B"))
                setStroke(dp(2), Color.parseColor("#22E8FF"))
            }
            elevation = dp(12).toFloat()
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val titleTv = TextView(this).apply {
            text = "SAIFUL GLORY PRO • Offline"
            setTextColor(Color.parseColor("#22E8FF"))
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        panelTitleText = titleTv

        val toggleBtn = Button(this).apply {
            text = "START"
            textSize = 10f
            setTextColor(Color.parseColor("#060A12"))
            setPadding(dp(8), 0, dp(8), 0)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(30)).apply {
                marginEnd = dp(6)
            }
            background = GradientDrawable().apply {
                cornerRadius = dp(14).toFloat()
                setColor(Color.parseColor("#18F28B"))
            }
            setOnClickListener {
                OverlayStateBridge.onToggleStartStop?.invoke()
            }
        }
        panelToggleBtn = toggleBtn

        val minBtn = Button(this).apply {
            text = "-"
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(dp(28), dp(28)).apply { marginEnd = dp(4) }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#192234"))
            }
            setOnClickListener { toggleExpanded(false) }
        }
        val closeBtn = Button(this).apply {
            text = "×"
            textSize = 13f
            setTextColor(Color.parseColor("#FF4B7A"))
            setPadding(0, 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(dp(28), dp(28))
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#192234"))
            }
            setOnClickListener { stopSelf() }
        }

        headerRow.addView(titleTv)
        headerRow.addView(toggleBtn)
        headerRow.addView(minBtn)
        headerRow.addView(closeBtn)

        val summaryTv = TextView(this).apply {
            text = "Waiting for telemetry..."
            setTextColor(Color.parseColor("#D8E4FF"))
            textSize = 11.5f
            typeface = Typeface.MONOSPACE
            setPadding(0, dp(8), 0, dp(6))
        }
        panelSummaryText = summaryTv

        val progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(8)
            ).apply { bottomMargin = dp(6) }
        }
        panelProgressBar = progressBar

        val inputRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val edit = EditText(this).apply {
            hint = "Enter command..."
            setHintTextColor(Color.parseColor("#6B7FA6"))
            setTextColor(Color.WHITE)
            textSize = 12f
            isSingleLine = true
            setPadding(dp(10), dp(6), dp(10), dp(6))
            layoutParams = LinearLayout.LayoutParams(0, dp(38), 1f).apply { marginEnd = dp(6) }
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.parseColor("#0D1524"))
                setStroke(1, Color.parseColor("#2A3B5C"))
            }
        }
        commandEditText = edit

        val sendBtn = Button(this).apply {
            text = "Send"
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#060A12"))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(38))
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.parseColor("#22E8FF"))
            }
            setOnClickListener {
                val cmd = commandEditText?.text?.toString()?.trim().orEmpty()
                if (cmd.isNotEmpty()) {
                    OverlayStateBridge.onCommandSubmitted?.invoke(cmd)
                    commandEditText?.setText("")
                }
            }
        }
        inputRow.addView(edit)
        inputRow.addView(sendBtn)

        attachDragOnly(headerRow)
        panel.addView(headerRow)
        panel.addView(summaryTv)
        panel.addView(progressBar)
        panel.addView(inputRow)
        panelView = panel

        container.addView(bubble)
        container.addView(panel)
        rootView = container

        windowManager.addView(container, params)
    }

    private fun renderSnapshot(snap: OverlaySnapshot) {
        val dotColor = if (snap.isConnected) Color.parseColor("#18F28B") else Color.parseColor("#FF4B7A")
        (bubbleDot?.background as? GradientDrawable)?.setColor(dotColor)

        val stateLabel = if (snap.isConnected) "ONLINE" else "OFFLINE"
        panelTitleText?.text = "SAIFUL GLORY PRO • $stateLabel"
        panelTitleText?.setTextColor(dotColor)

        panelToggleBtn?.text = if (snap.isRunning) "STOP" else "START"
        (panelToggleBtn?.background as? GradientDrawable)?.setColor(
            if (snap.isRunning) Color.parseColor("#FF4B7A") else Color.parseColor("#18F28B")
        )

        val pct = snap.creationPercent
        if (pct != null) {
            panelProgressBar?.visibility = View.VISIBLE
            panelProgressBar?.progress = pct.coerceIn(0, 100)
        } else {
            panelProgressBar?.visibility = View.GONE
        }

        val promptSuffix = if (snap.stagePrompt.isNotBlank()) "\n> ${snap.stagePrompt}" else ""
        panelSummaryText?.text = buildString {
            append("Region : ${snap.regionCode}  | Guild: ${snap.guildUid.ifBlank { "None" }}\n")
            append("Bots   : ${snap.onlineBots}/${snap.totalBots} | Matches: ${snap.totalMatches}\n")
            append("Glory  : ${snap.totalGlory} (${snap.statusText})")
            append(promptSuffix)
        }
    }

    private fun toggleExpanded(expand: Boolean) {
        isExpanded = expand
        bubbleView?.visibility = if (expand) View.GONE else View.VISIBLE
        panelView?.visibility = if (expand) View.VISIBLE else View.GONE

        val params = layoutParams ?: return
        val rv = rootView ?: return
        params.flags = if (expand) {
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        } else {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        runCatching { windowManager.updateViewLayout(rv, params) }
    }

    private fun attachDragAndTap(target: View) {
        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        target.setOnTouchListener { _, event ->
            val params = layoutParams ?: return@setOnTouchListener false
            val rv = rootView ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - touchX).toInt()
                    params.y = initialY + (event.rawY - touchY).toInt()
                    runCatching { windowManager.updateViewLayout(rv, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (abs(event.rawX - touchX) < 14 && abs(event.rawY - touchY) < 14) {
                        toggleExpanded(true)
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun attachDragOnly(target: View) {
        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        target.setOnTouchListener { _, event ->
            val params = layoutParams ?: return@setOnTouchListener false
            val rv = rootView ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - touchX).toInt()
                    params.y = initialY + (event.rawY - touchY).toInt()
                    runCatching { windowManager.updateViewLayout(rv, params) }
                    true
                }
                else -> false
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        super.onDestroy()
        OverlayStateBridge.setOverlayActive(false)
        serviceScope.cancel()
        rootView?.let { runCatching { windowManager.removeView(it) } }
        rootView = null
    }

    companion object {
        const val ACTION_STOP = "com.example.overlay.ACTION_STOP"
    }
}
