package com.example.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.core.OrbStatus
import com.example.core.TelemetryState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.File

class FloatingOrbService : Service() {
    private var windowManager: WindowManager? = null
    private var containerView: LinearLayout? = null
    private var ringFrame: FrameLayout? = null
    private var avatarView: ImageView? = null
    private var bubbleView: TextView? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        startAsForeground()
        attachOrbView()
        observeTelemetry()
    }

    private fun startAsForeground() {
        val channelId = "lilith_orb_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(NotificationManager::class.java)
            mgr.createNotificationChannel(
                NotificationChannel(
                    channelId,
                    getString(R.string.orb_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply { description = getString(R.string.orb_channel_desc) }
            )
        }
        val pi = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notif: Notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("LILITH Status Orb")
            .setContentText("Tap orb to restore workspace")
            .setContentIntent(pi)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(1001, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1001, notif)
        }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    private fun attachOrbView() {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm
        val orbSize = dp(56)
        val ringDrawable = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.BLACK)
            setStroke(dp(3), Color.parseColor("#FF3B5C"))
        }

        val ring = FrameLayout(this).apply {
            background = ringDrawable
            layoutParams = LinearLayout.LayoutParams(orbSize, orbSize)
        }
        val img = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            layoutParams = FrameLayout.LayoutParams(orbSize - dp(8), orbSize - dp(8), Gravity.CENTER)
            clipToOutline = true
        }
        loadAvatarInto(img)
        ring.addView(img)

        val bubble = TextView(this).apply {
            setTextColor(Color.parseColor("#F3F6FA"))
            textSize = 11f
            maxWidth = dp(200)
            maxLines = 3
            setPadding(dp(10), dp(6), dp(10), dp(6))
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.parseColor("#D90A0C10"))
                setStroke(dp(1), Color.parseColor("#00FF66"))
            }
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(8) }
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(ring)
            addView(bubble)
        }

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(18)
            y = dp(180)
        }

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        root.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (kotlin.math.abs(dx) > 8 || kotlin.math.abs(dy) > 8) moved = true
                    params.x = initialX + dx
                    params.y = initialY + dy
                    wm.updateViewLayout(root, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        val reopen = Intent(this, MainActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        startActivity(reopen)
                        stopSelf()
                    }
                    true
                }
                else -> false
            }
        }

        wm.addView(root, params)
        containerView = root
        ringFrame = ring
        avatarView = img
        bubbleView = bubble
    }

    private fun loadAvatarInto(img: ImageView) {
        val custom = File(filesDir, "avatar_orb.png")
        if (custom.exists()) {
            BitmapFactory.decodeFile(custom.absolutePath)?.let {
                img.setImageBitmap(it)
                return
            }
        }
        img.setImageResource(R.drawable.img_lilith_orb_clean)
    }

    private fun observeTelemetry() {
        var lastAvatarVer = -1L
        serviceScope.launch {
            TelemetryState.state.collectLatest { snap ->
                val ringColor = when (snap.status) {
                    OrbStatus.SPEAKING -> Color.parseColor("#00FF66")
                    OrbStatus.WORKING -> Color.parseColor("#00F0FF")
                    OrbStatus.IDLE -> Color.parseColor("#FF3B5C")
                }
                (ringFrame?.background as? GradientDrawable)?.setStroke(dp(3), ringColor)
                if (snap.avatarVersion != lastAvatarVer) {
                    lastAvatarVer = snap.avatarVersion
                    avatarView?.let { loadAvatarInto(it) }
                }
                val showBubble = snap.status == OrbStatus.SPEAKING && !snap.ttsEnabled && snap.speechBubbleText.isNotBlank()
                bubbleView?.visibility = if (showBubble) View.VISIBLE else View.GONE
                if (showBubble) {
                    bubbleView?.text = snap.speechBubbleText
                }
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        containerView?.let { runCatching { windowManager?.removeView(it) } }
        containerView = null
        super.onDestroy()
    }
}
