package com.vunguyencuong.fullbateryalarm.services

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Point
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Vibrator
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.View.OnTouchListener
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.ImageView
import android.widget.OverScroller
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import com.vunguyencuong.fullbateryalarm.R
import com.vunguyencuong.fullbateryalarm.utils.Constant
import com.vunguyencuong.fullbateryalarm.utils.SpManager
import com.vunguyencuong.fullbateryalarm.utils.TemperatureConverter
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot

@AndroidEntryPoint
class ChatHeadService : Service() {

    @Inject
    lateinit var spManager: SpManager

    private var windowManager: WindowManager? = null
    private var chatHeadView: RelativeLayout? = null
    private var removeView: RelativeLayout? = null
    private var chatHeadImg: ImageView? = null
    private var chatHeadImg2: ImageView? = null
    private var removeImg: ImageView? = null
    private var temperatureTextView: TextView? = null
    private var xInitCord = 0
    private var yInitCord = 0
    private var xInitMargin = 0
    private var yInitMargin = 0
    private var magneticAreaMultiplierFromTop = 2.3
    private var magneticAreaMultiplierForHorizontal = 1.7
    private val szWindow = Point()
    private var isLeft = true
    private var vibrator: Vibrator? = null
    private var velocityTracker: VelocityTracker? = null
    private var scroller: OverScroller? = null
    private var flingHandler: Handler? = null
    private var flingRunnable: Runnable? = null
    private var lastTemperature: Float? = null
    private val handler = Handler(Looper.getMainLooper())
    private val temperatureCheckInterval = 5000L // 5 seconds
    private var temperatureCheckRunnable: Runnable? = null
    private val TAG = "ChatHeadService"


    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val temperature = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10.0f
            Log.d(TAG, "BatteryReceiver: Received temperature $temperature°C")
            lastTemperature = temperature
            updateTemperatureDisplay(temperature)
        }
    }

    private val sharedPreferenceListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        Log.d(TAG, "SharedPreference changed: $key")
        when (key) {
            Constant.KEY_FLOATING_WIDGET -> {
                val isFloatingWidgetEnabled = spManager.getBoolean(Constant.KEY_FLOATING_WIDGET, false)
                if (!isFloatingWidgetEnabled) {
                    Log.d(TAG, "Floating widget disabled, stopping service")
                    stopSelf()
                }
            }
            Constant.KEY_TEMPERATURE_UNIT -> {
                Log.d(TAG, "Temperature unit changed, updating display")
                lastTemperature?.let { temperature ->
                    updateTemperatureDisplay(temperature)
                } ?: run {
                    // Fetch the latest battery temperature
                    fetchBatteryTemperature()
                }
            }
        }
    }

    private fun fetchBatteryTemperature() {
        val intent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        intent?.let {
            val temperature = it.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10.0f
            Log.d(TAG, "Fetched temperature: $temperature°C")
            lastTemperature = temperature
            updateTemperatureDisplay(temperature)
        } ?: Log.e(TAG, "Failed to fetch battery temperature")
    }

    private fun updateTemperatureDisplay(temperature: Float) {
        if (chatHeadView?.isAttachedToWindow == true) {
            temperatureTextView?.text = TemperatureConverter.formatTemperature(
                context = this,
                spManager = spManager,
                temperatureCelsius = temperature
            )
            updateChatHeadImage(temperature)
            Log.d(TAG, "Updated temperature display: $temperature°C")
        } else {
            Log.w(TAG, "ChatHeadView not attached, skipping update for temperature $temperature°C")
        }
    }

    private fun updateChatHeadImage(temperature: Float) {
        val drawableId = when {
            temperature <= Constant.FLOATING_TEMPERATURE_HIGH -> R.drawable.bg_floating_green
            temperature in Constant.FLOATING_TEMPERATURE_HIGH.toFloat()..Constant.FLOATING_TEMPERATURE_VERY_HIGH.toFloat() -> R.drawable.bg_floating_orange
            else -> R.drawable.bg_floating_red
        }
        chatHeadImg?.setImageResource(drawableId)
        val backgroundId = when {
            temperature <= Constant.FLOATING_TEMPERATURE_HIGH -> R.drawable.bg_floating_transparent_green
            temperature in Constant.FLOATING_TEMPERATURE_HIGH.toFloat()..Constant.FLOATING_TEMPERATURE_VERY_HIGH.toFloat() -> R.drawable.bg_floating_transparent_orange
            else -> R.drawable.bg_floating_transparent_red
        }
        chatHeadImg2?.setImageResource(backgroundId)
        Log.d(TAG, "Updated chat head image for temperature: $temperature°C")
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun createNotificationChannel(channelId: String, channelName: String): String {
        val chan = NotificationChannel(
            channelId,
            channelName,
            NotificationManager.IMPORTANCE_NONE
        )
        chan.lightColor = Color.BLUE
        chan.lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        val service = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        service.createNotificationChannel(chan)
        return channelId
    }


    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Service created")
        scroller = OverScroller(this, AccelerateDecelerateInterpolator())
        flingHandler = Handler(Looper.getMainLooper())

        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(
                this,
                createNotificationChannel("ChatHeadService", "ChatHead")
            )
                .setContentTitle(getString(R.string.app_name))
                .setContentText("SmartDetection Running")
                .setAutoCancel(true)
                .build()
        } else {
            NotificationCompat.Builder(this, "ChatHeadService")
                .setContentTitle(getString(R.string.app_name))
                .setContentText("SmartDetection Running")
                .setAutoCancel(true)
                .build()
        }

        try {
            startForeground(1, notification)
            Log.d(TAG, "Foreground service started")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start foreground service: ${e.message}", e)
            stopSelf()
        }

        // Register battery receiver
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                registerReceiver(batteryReceiver, filter, RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(batteryReceiver, filter)
            }
            Log.d(TAG, "Battery receiver registered")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to register battery receiver: ${e.message}", e)
            stopSelf()
        }

        // Register SharedPreferences listener
        spManager.getSharedPreferences().registerOnSharedPreferenceChangeListener(sharedPreferenceListener)

        // Fetch initial temperature
        fetchBatteryTemperature()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun handleStart() {
        // Check for SYSTEM_ALERT_WINDOW permission
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Log.e(TAG, "SYSTEM_ALERT_WINDOW permission not granted")
            stopSelf() // Cannot proceed without permission
            // Optionally, notify user to grant permission via an activity
            return
        }

        if (chatHeadView != null) {
            Log.d(TAG, "ChatHeadView already initialized, skipping handleStart")
            return
        }

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        vibrator = getSystemService(VIBRATOR_SERVICE) as Vibrator
        val inflater = getSystemService(LAYOUT_INFLATER_SERVICE) as LayoutInflater
        removeView = inflater.inflate(R.layout.remove, null) as RelativeLayout

        val flag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val paramRemove = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            flag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        paramRemove.gravity = Gravity.TOP or Gravity.LEFT
        removeView?.visibility = View.GONE
        removeImg = removeView?.findViewById<View>(R.id.remove_img) as ImageView
        try {
            windowManager?.addView(removeView, paramRemove)
            Log.d(TAG, "RemoveView added to window")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to add RemoveView: ${e.message}", e)
            stopSelf()
            return
        }

        chatHeadView = inflater.inflate(R.layout.chathead, null) as RelativeLayout
        chatHeadImg = chatHeadView?.findViewById<View>(R.id.chathead_img) as ImageView
        chatHeadImg2 = chatHeadView?.findViewById<View>(R.id.chathead_img2) as ImageView
        temperatureTextView = chatHeadView?.findViewById<View>(R.id.temperatureValue) as TextView
        windowManager?.defaultDisplay?.getSize(szWindow)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            flag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.LEFT
        params.x = 0
        params.y = 100
        try {
            windowManager?.addView(chatHeadView, params)
            Log.d(TAG, "ChatHeadView added to window")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to add ChatHeadView: ${e.message}", e)
            stopSelf()
        }

        chatHeadView?.setOnTouchListener(chatHeadViewTouchListener)

        // Start polling
        startTemperaturePolling()
    }

    private val chatHeadViewTouchListener = object : OnTouchListener {
        var timeStart: Long = 0
        var timeEnd: Long = 0
        var isLongClick = false
        var inBounded = false
        var isVibrated = false
        var removeImgWidth = 0
        var removeImgHeight = 0
        var handlerLongClick = Handler(Looper.getMainLooper())
        var runnableLongClick = Runnable {
            isLongClick = true
            removeView?.visibility = View.VISIBLE
            chatHeadLongClick()
        }

        override fun onTouch(v: View, event: MotionEvent): Boolean {
            val layoutParams = chatHeadView!!.layoutParams as WindowManager.LayoutParams
            val xCord = event.rawX.toInt()
            val yCord = event.rawY.toInt()
            val xCordDestination: Int
            var yCordDestination: Int
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    velocityTracker = VelocityTracker.obtain()
                    velocityTracker?.addMovement(event)
                    timeStart = System.currentTimeMillis()
                    handlerLongClick.postDelayed(runnableLongClick, 600)
                    removeImgWidth = removeImg!!.layoutParams.width
                    removeImgHeight = removeImg!!.layoutParams.height
                    xInitCord = xCord
                    yInitCord = yCord
                    xInitMargin = layoutParams.x
                    yInitMargin = layoutParams.y
                }

                MotionEvent.ACTION_MOVE -> {
                    velocityTracker?.addMovement(event)
                    val xDiffMove = xCord - xInitCord
                    val yDiffMove = yCord - yInitCord
                    xCordDestination = xInitMargin + xDiffMove
                    yCordDestination = yInitMargin + yDiffMove
                    if (isLongClick) {
                        val xBoundLeft = szWindow.x / 2 - (removeImgWidth * magneticAreaMultiplierForHorizontal).toInt()
                        val xBoundRight = szWindow.x / 2 + (removeImgWidth * magneticAreaMultiplierForHorizontal).toInt()
                        val yBoundTop = szWindow.y - (removeImgHeight * magneticAreaMultiplierFromTop).toInt()
                        inBounded = if (xCord >= xBoundLeft && xCord <= xBoundRight && yCord >= yBoundTop) {
                            val xCordRemove = ((szWindow.x - removeImgHeight * 1.5) / 2).toInt()
                            val yCordRemove = (szWindow.y - (removeImgWidth * 1.5 + statusBarHeight)).toInt()
                            Log.i(TAG, "onTouch: XCord $xCord xCordRemove $xCordRemove yCord $yCord YCordRemove $yCordRemove")
                            if (removeImg?.layoutParams?.height == removeImgHeight) {
                                removeImg?.layoutParams?.height = (removeImgHeight * 1.5).toInt()
                                removeImg?.layoutParams?.width = (removeImgWidth * 1.5).toInt()
                                val paramRemove = removeView!!.layoutParams as WindowManager.LayoutParams
                                paramRemove.x = xCordRemove
                                paramRemove.y = yCordRemove
                                windowManager?.updateViewLayout(removeView, paramRemove)
                            }
                            val targetX = xCordRemove + abs(removeView!!.width - chatHeadView!!.width) / 2
                            val targetY = yCordRemove + abs(removeView!!.height - chatHeadView!!.height) / 2
                            val currentParams = chatHeadView!!.layoutParams as WindowManager.LayoutParams
                            windowManager?.animateViewTo(
                                chatHeadView,
                                currentParams.x,
                                currentParams.y,
                                targetX,
                                targetY,
                                currentParams
                            )
                            if (!isVibrated) vibrator?.vibrate(50)
                            isVibrated = true
                            true
                        } else {
                            isVibrated = false
                            removeImg?.layoutParams?.height = removeImgHeight
                            removeImg?.layoutParams?.width = removeImgWidth
                            val paramRemove = removeView!!.layoutParams as WindowManager.LayoutParams
                            val xCordRemove = (szWindow.x - removeView!!.width) / 2
                            val yCordRemove = szWindow.y - (removeView!!.height + statusBarHeight)
                            paramRemove.x = xCordRemove
                            paramRemove.y = yCordRemove
                            windowManager?.updateViewLayout(removeView, paramRemove)
                            if (inBounded) {
                                val currentParams = chatHeadView!!.layoutParams as WindowManager.LayoutParams
                                windowManager?.animateViewTo(
                                    chatHeadView,
                                    currentParams.x,
                                    currentParams.y,
                                    xCordDestination,
                                    yCordDestination,
                                    currentParams
                                )
                            }
                            false
                        }
                    }
                    if (!inBounded) {
                        layoutParams.x = xCordDestination
                        layoutParams.y = yCordDestination
                        windowManager?.updateViewLayout(chatHeadView, layoutParams)
                    }
                }

                MotionEvent.ACTION_UP -> {
                    isLongClick = false
                    removeView?.visibility = View.GONE
                    removeImg?.layoutParams?.height = removeImgHeight
                    removeImg?.layoutParams?.width = removeImgWidth
                    handlerLongClick.removeCallbacks(runnableLongClick)
                    if (inBounded) {
                        stopSelf()
                        inBounded = false
                    }
                    val xDiff = xCord - xInitCord
                    val yDiff = yCord - yInitCord
                    if (abs(xDiff) < 5 && abs(yDiff) < 5) {
                        timeEnd = System.currentTimeMillis()
                        if (timeEnd - timeStart < 300) {
                            chatHeadClick()
                        }
                    }
                    yCordDestination = yInitMargin + yDiff
                    val barHeight = statusBarHeight
                    if (yCordDestination < 0) {
                        yCordDestination = 0
                    } else if (yCordDestination + (chatHeadView!!.height + barHeight) > szWindow.y) {
                        yCordDestination = szWindow.y - (chatHeadView!!.height + barHeight)
                    }
                    layoutParams.y = yCordDestination
                    inBounded = false
                    velocityTracker?.addMovement(event)
                    velocityTracker?.computeCurrentVelocity(1000)
                    val velocityX = velocityTracker?.xVelocity ?: 0f
                    val velocityY = velocityTracker?.yVelocity ?: 0f
                    velocityTracker?.recycle()
                    velocityTracker = null
                    val velocity = hypot(velocityX, velocityY)
                    if (velocity > 1000) {
                        flingChatHead(layoutParams, velocityX, velocityY)
                    } else {
                        resetPosition(xCord)
                    }
                }
                else -> {}
            }
            return true
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (windowManager == null) return
        windowManager?.defaultDisplay?.getSize(szWindow)
        val layoutParams = chatHeadView?.layoutParams as? WindowManager.LayoutParams ?: return
        if (newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            if (layoutParams.y + (chatHeadView!!.height + statusBarHeight) > szWindow.y) {
                layoutParams.y = szWindow.y - (chatHeadView!!.height + statusBarHeight)
                windowManager?.updateViewLayout(chatHeadView, layoutParams)
            }
            if (layoutParams.x != 0 && layoutParams.x < szWindow.x) {
                resetPosition(szWindow.x)
            }
        } else if (newConfig.orientation == Configuration.ORIENTATION_PORTRAIT) {
            if (layoutParams.x > szWindow.x) {
                resetPosition(szWindow.x)
            }
        }
    }

    private fun resetPosition(x_cord_now: Int) {
        isLeft = (x_cord_now - 50) <= szWindow.x / 2
        val endPos = if (isLeft) 0 else szWindow.x - (chatHeadView?.width ?: 0)
        moveTo(endPos)
    }

    private fun flingChatHead(
        layoutParams: WindowManager.LayoutParams,
        velocityX: Float,
        velocityY: Float
    ) {
        val startX = layoutParams.x
        val startY = layoutParams.y
        val minX = 0
        val maxX = szWindow.x - (chatHeadView?.width ?: 0)
        val minY = 0
        val margin = 50
        val maxY = szWindow.y - (chatHeadView?.height ?: 0) - margin
        scroller?.fling(
            startX,
            startY,
            velocityX.toInt(),
            velocityY.toInt(),
            minX,
            maxX,
            minY,
            maxY
        )
        flingRunnable = object : Runnable {
            override fun run() {
                if (scroller?.computeScrollOffset() == true && chatHeadView?.isAttachedToWindow == true) {
                    layoutParams.x = scroller!!.currX
                    layoutParams.y = scroller!!.currY
                    windowManager?.updateViewLayout(chatHeadView, layoutParams)
                    flingHandler?.post(this)
                }
            }
        }
        flingHandler?.post(flingRunnable!!)
    }

    private val statusBarHeight: Int
        get() = ceil(25 * applicationContext.resources.displayMetrics.density).toInt()

    private fun chatHeadClick() {
        // Handle click if needed
    }

    private fun chatHeadLongClick() {
        val param_remove = removeView!!.layoutParams as WindowManager.LayoutParams
        val x_cord_remove = (szWindow.x - removeView!!.width) / 2
        val y_cord_remove = szWindow.y - (removeView!!.height + statusBarHeight)
        param_remove.x = x_cord_remove
        param_remove.y = y_cord_remove
        if (removeView?.windowToken != null)
            windowManager?.updateViewLayout(removeView, param_remove)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "onStartCommand: startId=$startId")
        handleStart()
        return START_STICKY
    }

    private fun moveTo(endPos: Int) {
        val mParams = chatHeadView?.layoutParams as? WindowManager.LayoutParams ?: return
        val startX = mParams.x
        val endX = endPos
        ValueAnimator.ofInt(startX, endX).apply {
            duration = 200L
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { animator ->
                if (chatHeadView?.isAttachedToWindow != true) return@addUpdateListener
                mParams.x = animator.animatedValue as Int
                windowManager?.updateViewLayout(chatHeadView, mParams)
            }
            start()
        }
    }

    private fun startTemperaturePolling() {
        if (temperatureCheckRunnable != null) {
            Log.d(TAG, "Temperature polling already running")
            return
        }
        temperatureCheckRunnable = object : Runnable {
            override fun run() {
                fetchBatteryTemperature()
                handler.postDelayed(this, temperatureCheckInterval)
            }
        }
        handler.post(temperatureCheckRunnable!!)
        Log.d(TAG, "Started temperature polling")
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "Service destroyed")
        temperatureCheckRunnable?.let { handler.removeCallbacks(it) }
        temperatureCheckRunnable = null
        flingRunnable?.let { flingHandler?.removeCallbacks(it) }
        flingHandler = null
        flingRunnable = null
        chatHeadView?.let {
            if (it.isAttachedToWindow) {
                windowManager?.removeView(it)
            }
        }
        removeView?.let {
            if (it.isAttachedToWindow) {
                windowManager?.removeView(it)
            }
        }
        chatHeadView = null
        removeView = null
        try {
            unregisterReceiver(batteryReceiver)
            Log.d(TAG, "Battery receiver unregistered")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to unregister battery receiver: ${e.message}", e)
        }
        spManager.getSharedPreferences().unregisterOnSharedPreferenceChangeListener(sharedPreferenceListener)
    }

    override fun onBind(p0: Intent?): IBinder? {
        return null
    }

    private fun WindowManager.animateViewTo(
        view: View?,
        startX: Int,
        startY: Int,
        endX: Int,
        endY: Int,
        params: WindowManager.LayoutParams
    ) {
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 200L
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { animator ->
                if (view?.isAttachedToWindow != true) return@addUpdateListener
                val fraction = animator.animatedValue as Float
                params.x = (startX + (endX - startX) * fraction).toInt()
                params.y = (startY + (endY - startY) * fraction).toInt()
                try {
                    updateViewLayout(view, params)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to update view layout during animation: ${e.message}", e)
                }
            }
            start()
        }
    }

}