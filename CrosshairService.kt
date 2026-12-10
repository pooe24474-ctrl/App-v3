package com.example.crosshair

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import kotlin.math.cos
import kotlin.math.sin

class CrosshairService : Service() {

    companion object {
        var isRunning = false
    }

    private lateinit var windowManager: WindowManager
    private lateinit var crosshairView: CrosshairView
    private var isAdded = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        startForegroundNotification()

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        crosshairView = CrosshairView(this)

        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            240,
            240,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        windowManager.addView(crosshairView, params)
        isAdded = true
    }

    override fun onDestroy() {
        isRunning = false
        if (::crosshairView.isInitialized && isAdded) {
            try {
                windowManager.removeView(crosshairView)
            } catch (_: Exception) {
            }
            isAdded = false
        }
        super.onDestroy()
    }

    private fun startForegroundNotification() {
        val channelId = "crosshair_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "조준선 실행 중",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("조준선 오버레이 작동 중")
            .setContentText("앱에서 십자가를 끌 수 있습니다.")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .build()

        startForeground(1, notification)
    }

    inner class CrosshairView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 10f
            strokeCap = Paint.Cap.ROUND
        }
        private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }

        private val colors = intArrayOf(
            Color.parseColor("#FF0000"), // 빨
            Color.parseColor("#FF8C00"), // 주
            Color.parseColor("#00FF00"), // 초
            Color.parseColor("#0080FF")  // 파
        )

        private var angle = 0f
        private val innerGap = 16f
        private val lineLength = 45f

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f

            for (i in 0 until 4) {
                val rad = Math.toRadians((angle + i * 90).toDouble())
                val x1 = cx + cos(rad).toFloat() * innerGap
                val y1 = cy + sin(rad).toFloat() * innerGap
                val x2 = cx + cos(rad).toFloat() * (innerGap + lineLength)
                val y2 = cy + sin(rad).toFloat() * (innerGap + lineLength)

                paint.color = colors[i]
                canvas.drawLine(x1, y1, x2, y2, paint)
            }

            canvas.drawCircle(cx, cy, 5f, dotPaint)

            angle = (angle + 5f) % 360f
            postInvalidateDelayed(16)
        }
    }
}
