package com.example.overlay

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.ConsoleLogLine
import com.example.domain.model.LogStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class FloatingOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var rootView: FrameLayout? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var bubbleView: GlowingSgpBubbleView? = null
    private var panelView: LinearLayout? = null

    private var headerStatusDot: View? = null
    private var panelTitleText: TextView? = null
    private var panelToggleBtn: Button? = null
    private var terminalScrollView: ScrollView? = null
    private var terminalTextView: TextView? = null
    private var commandEditText: EditText? = null
    private var isExpanded = false
    private var lastWasSummary = false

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
            .setContentText("Floating SGP control active")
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
            x = dp(10)
            y = dp(240)
        }
        layoutParams = params

        val container = FrameLayout(this)

        // 1. Animated Glowing Rainbow Ring Bubble (matches A9X lighting icon in screenshot)
        val bubbleSize = dp(72)
        val bubble = GlowingSgpBubbleView(this).apply {
            layoutParams = FrameLayout.LayoutParams(bubbleSize, bubbleSize)
        }
        attachDragAndTap(bubble)
        bubbleView = bubble

        // 2. Expanded Floating Terminal Panel (matches Screenshot_2026-12-08-18-43-19)
        val panelWidth = (resources.displayMetrics.widthPixels * 0.88f).toInt().coerceAtMost(dp(345))
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(panelWidth, FrameLayout.LayoutParams.WRAP_CONTENT)
            setPadding(dp(10), dp(8), dp(10), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.parseColor("#F0060B14"))
                setStroke(dp(1) + 1, Color.parseColor("#1ED5FF"))
            }
            elevation = dp(12).toFloat()
        }

        // Top Bar: Grip + Dot + SAIFUL GLORY PRO • Running | OFF | — | ×
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(6) }
        }

        val gripTv = TextView(this).apply {
            text = "⋮⋮"
            setTextColor(Color.parseColor("#7889A6"))
            textSize = 13f
            setPadding(dp(2), 0, dp(6), 0)
        }

        val dot = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(8), dp(8)).apply { marginEnd = dp(6) }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#00F5A0"))
            }
        }
        headerStatusDot = dot

        val titleTv = TextView(this).apply {
            text = "SAIFUL GLORY PRO • Ready"
            setTextColor(Color.parseColor("#F1F5F9"))
            textSize = 11.5f
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        panelTitleText = titleTv

        val toggleBtn = Button(this).apply {
            text = "START"
            textSize = 10f
            isAllCaps = false
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(dp(10), 0, dp(10), 0)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(28)).apply {
                marginEnd = dp(5)
            }
            background = GradientDrawable().apply {
                cornerRadius = dp(14).toFloat()
                setColor(Color.parseColor("#0D6951"))
            }
            setOnClickListener {
                OverlayStateBridge.onToggleStartStop?.invoke()
            }
        }
        panelToggleBtn = toggleBtn

        val minBtn = Button(this).apply {
            text = "—"
            textSize = 12f
            setTextColor(Color.parseColor("#CBD5E1"))
            setPadding(0, 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(dp(28), dp(28)).apply { marginEnd = dp(5) }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#131D2E"))
                setStroke(1, Color.parseColor("#273854"))
            }
            setOnClickListener { toggleExpanded(false) }
        }

        val closeBtn = Button(this).apply {
            text = "×"
            textSize = 14f
            setTextColor(Color.parseColor("#CBD5E1"))
            setPadding(0, 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(dp(28), dp(28))
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#131D2E"))
                setStroke(1, Color.parseColor("#273854"))
            }
            setOnClickListener { stopSelf() }
        }

        headerRow.addView(gripTv)
        headerRow.addView(dot)
        headerRow.addView(titleTv)
        headerRow.addView(toggleBtn)
        headerRow.addView(minBtn)
        headerRow.addView(closeBtn)

        // Divider under header
        val divider = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                1
            ).apply { bottomMargin = dp(6) }
            setBackgroundColor(Color.parseColor("#1E2D45"))
        }

        // Scrollable ASCII Terminal Area
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(250)
            ).apply { bottomMargin = dp(8) }
            isVerticalScrollBarEnabled = true
        }
        val termTv = TextView(this).apply {
            text = "Terminal Ready — Tap START."
            setTextColor(Color.parseColor("#00F0FF"))
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setLineSpacing(dp(2).toFloat(), 1.0f)
        }
        scroll.addView(termTv)
        terminalScrollView = scroll
        terminalTextView = termTv

        // Bottom Command Input Row (> Enter command... [Send])
        val inputRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val promptSymbol = TextView(this).apply {
            text = ">"
            setTextColor(Color.parseColor("#00F0FF"))
            textSize = 14f
            typeface = Typeface.MONOSPACE
            setPadding(dp(2), 0, dp(6), 0)
        }

        val edit = EditText(this).apply {
            hint = "Enter command..."
            setHintTextColor(Color.parseColor("#64748B"))
            setTextColor(Color.WHITE)
            textSize = 12f
            isSingleLine = true
            imeOptions = EditorInfo.IME_ACTION_SEND
            setPadding(dp(10), dp(6), dp(10), dp(6))
            layoutParams = LinearLayout.LayoutParams(0, dp(38), 1f).apply { marginEnd = dp(6) }
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.parseColor("#0B111E"))
                setStroke(1, Color.parseColor("#24344F"))
            }
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEND) {
                    sendCurrentCommand()
                    true
                } else {
                    false
                }
            }
        }
        commandEditText = edit

        val sendBtn = Button(this).apply {
            text = "Send"
            isAllCaps = false
            textSize = 11.5f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#05080F"))
            layoutParams = LinearLayout.LayoutParams(dp(64), dp(38))
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#00F0FF"), Color.parseColor("#00F5A0"))
            ).apply {
                cornerRadius = dp(10).toFloat()
            }
            setOnClickListener { sendCurrentCommand() }
        }

        inputRow.addView(promptSymbol)
        inputRow.addView(edit)
        inputRow.addView(sendBtn)

        attachDragOnly(headerRow)
        panel.addView(headerRow)
        panel.addView(divider)
        panel.addView(scroll)
        panel.addView(inputRow)
        panelView = panel

        container.addView(bubble)
        container.addView(panel)
        rootView = container

        windowManager.addView(container, params)
    }

    private fun sendCurrentCommand() {
        val cmd = commandEditText?.text?.toString()?.trim().orEmpty()
        if (cmd.isNotEmpty()) {
            OverlayStateBridge.onCommandSubmitted?.invoke(cmd)
            commandEditText?.setText("")
        }
    }

    private fun renderSnapshot(snap: OverlaySnapshot) {
        bubbleView?.updateStatus(snap.isConnected, snap.isRunning)

        val dotColor = when {
            snap.isRunning && snap.isConnected -> Color.parseColor("#00F5A0")
            snap.isRunning -> Color.parseColor("#F5B731")
            else -> Color.parseColor("#FF3B6B")
        }
        (headerStatusDot?.background as? GradientDrawable)?.setColor(dotColor)

        val stateLabel = if (snap.isRunning) "Running" else if (snap.isConnected) "Online" else "Offline"
        panelTitleText?.text = "SAIFUL GLORY PRO • $stateLabel"

        panelToggleBtn?.text = if (snap.isRunning) "OFF" else "START"
        (panelToggleBtn?.background as? GradientDrawable)?.setColor(
            if (snap.isRunning) Color.parseColor("#D9264E") else Color.parseColor("#0D6951")
        )

        val lines = if (snap.isActiveSummary && snap.summaryLines.isNotEmpty()) {
            snap.summaryLines
        } else {
            snap.terminalLines
        }
        terminalTextView?.text = buildColoredTerminalText(lines)

        if (!snap.isActiveSummary || !lastWasSummary) {
            terminalScrollView?.post {
                if (snap.isActiveSummary) terminalScrollView?.fullScroll(View.FOCUS_UP)
                else terminalScrollView?.fullScroll(View.FOCUS_DOWN)
            }
        }
        lastWasSummary = snap.isActiveSummary
    }

    private fun buildColoredTerminalText(lines: List<ConsoleLogLine>): CharSequence {
        if (lines.isEmpty()) return "Terminal Ready — Tap START."
        val ssb = SpannableStringBuilder()
        lines.forEachIndexed { idx, line ->
            val start = ssb.length
            ssb.append(line.text)
            val color = when (line.style) {
                LogStyle.MUTED -> Color.parseColor("#64748B")
                LogStyle.INFO_CYAN -> Color.parseColor("#1AD6F5")
                LogStyle.SUCCESS_GREEN -> Color.parseColor("#00F5A0")
                LogStyle.WARNING_AMBER -> Color.parseColor("#F5B731")
                LogStyle.ERROR_ROSE -> Color.parseColor("#FF3B6B")
                LogStyle.PROMPT_BLUE -> Color.parseColor("#38BDF8")
                LogStyle.BOX_BORDER -> Color.parseColor("#F5B731")
                LogStyle.BOX_TITLE -> Color.parseColor("#00F0FF")
                LogStyle.BOX_OPTION_PRIMARY -> Color.parseColor("#00F5A0")
                LogStyle.BOX_OPTION_SECONDARY -> Color.parseColor("#A855F7")
                LogStyle.PLAIN -> Color.parseColor("#F1F5F9")
            }
            ssb.setSpan(ForegroundColorSpan(color), start, ssb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if (idx < lines.lastIndex) ssb.append('\n')
        }
        return ssb
    }

    private fun toggleExpanded(expand: Boolean) {
        isExpanded = expand
        bubbleView?.visibility = if (expand) View.GONE else View.VISIBLE
        bubbleView?.setAnimationActive(!expand)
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

    @SuppressLint("ClickableViewAccessibility")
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

    @SuppressLint("ClickableViewAccessibility")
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
        bubbleView?.setAnimationActive(false)
        OverlayStateBridge.setOverlayActive(false)
        serviceScope.cancel()
        rootView?.let { runCatching { windowManager.removeView(it) } }
        rootView = null
    }

    companion object {
        const val ACTION_STOP = "com.example.overlay.ACTION_STOP"
    }
}

/**
 * Custom Canvas view replicating the animated RGB/neon glowing circular ring
 * with orbital lighting points, dark inner core, "SGP" title, and live status dot.
 */
private class GlowingSgpBubbleView(context: Context) : View(context) {

    private val density = resources.displayMetrics.density
    private var sweepAngle = 0f
    private var isConnected = false
    private var isRunning = false
    private val shaderMatrix = Matrix()
    private var sweepShader: SweepGradient? = null
    private var glowShader: RadialGradient? = null

    private val logoBitmapRaw: Bitmap? = runCatching {
        BitmapFactory.decodeResource(resources, R.drawable.ic_ff_ops_logo)
    }.getOrNull()
    private var logoBitmapScaled: Bitmap? = null
    private val logoClipPath = Path()
    private val logoDestRect = RectF()
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#FF000000")
    }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 4.2f * density
        maskFilter = BlurMaskFilter(3.5f * density, BlurMaskFilter.Blur.SOLID)
    }
    private val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val dotBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#FF05080F")
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#FF3B6B")
    }

    private val ringColors = intArrayOf(
        Color.parseColor("#00F0FF"),
        Color.parseColor("#A855F7"),
        Color.parseColor("#E040FB"),
        Color.parseColor("#F5B731"),
        Color.parseColor("#00F5A0"),
        Color.parseColor("#00F0FF")
    )

    private val animator = ValueAnimator.ofFloat(0f, 360f).apply {
        duration = 2500L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener { anim ->
            sweepAngle = anim.animatedValue as Float
            invalidate()
        }
    }

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        animator.start()
    }

    fun updateStatus(connected: Boolean, running: Boolean) {
        isConnected = connected
        isRunning = running
        dotPaint.color = when {
            connected && running -> Color.parseColor("#00F5A0")
            connected -> Color.parseColor("#00F0FF")
            else -> Color.parseColor("#FF3B6B")
        }
        invalidate()
    }

    fun setAnimationActive(active: Boolean) {
        if (active && !animator.isRunning) animator.start()
        else if (!active && animator.isRunning) animator.cancel()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val cx = w / 2f
        val cy = h / 2f
        val radius = minOf(w, h) / 2f
        sweepShader = SweepGradient(cx, cy, ringColors, null)
        glowShader = RadialGradient(
            cx,
            cy,
            radius,
            intArrayOf(
                Color.parseColor("#6600F0FF"),
                Color.parseColor("#44E040FB"),
                Color.TRANSPARENT
            ),
            floatArrayOf(0.55f, 0.78f, 1.0f),
            Shader.TileMode.CLAMP
        )
        glowPaint.shader = glowShader

        val ringR = radius - 8f * density
        val innerR = (ringR - 2.2f * density).coerceAtLeast(8f)
        logoClipPath.reset()
        logoClipPath.addCircle(cx, cy, innerR, Path.Direction.CW)
        logoDestRect.set(cx - innerR, cy - innerR, cx + innerR, cy + innerR)

        val targetPx = (innerR * 2f).toInt().coerceAtLeast(1)
        logoBitmapRaw?.let { raw ->
            logoBitmapScaled = Bitmap.createScaledBitmap(raw, targetPx, targetPx, true)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val outerR = minOf(width, height) / 2f
        val ringR = outerR - 8f * density
        val innerR = ringR - 2.2f * density

        // Soft neon aura
        canvas.drawCircle(cx, cy, outerR, glowPaint)

        // Dark inner circle background
        canvas.drawCircle(cx, cy, innerR, innerPaint)

        // Circular FF-OPS Logo inside glowing ring
        logoBitmapScaled?.let { bmp ->
            canvas.save()
            canvas.clipPath(logoClipPath)
            canvas.drawBitmap(bmp, null, logoDestRect, bitmapPaint)
            canvas.restore()
        }

        // Rotating RGB neon lighting ring
        sweepShader?.let { shader ->
            shaderMatrix.setRotate(sweepAngle, cx, cy)
            shader.setLocalMatrix(shaderMatrix)
            ringPaint.shader = shader
            canvas.drawCircle(cx, cy, ringR, ringPaint)
        }

        // Orbiting bright sparks along ring
        val rad1 = Math.toRadians(sweepAngle.toDouble())
        val rad2 = Math.toRadians((sweepAngle + 180f).toDouble())
        sparkPaint.color = Color.WHITE
        canvas.drawCircle(
            cx + (ringR * cos(rad1)).toFloat(),
            cy + (ringR * sin(rad1)).toFloat(),
            2.6f * density,
            sparkPaint
        )
        sparkPaint.color = Color.parseColor("#00F0FF")
        canvas.drawCircle(
            cx + (ringR * cos(rad2)).toFloat(),
            cy + (ringR * sin(rad2)).toFloat(),
            2.6f * density,
            sparkPaint
        )

        // Crisp status dot at bottom inner rim
        val dotY = cy + innerR - 3.5f * density
        canvas.drawCircle(cx, dotY, 4.8f * density, dotBorderPaint)
        canvas.drawCircle(cx, dotY, 3.3f * density, dotPaint)
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }
}
