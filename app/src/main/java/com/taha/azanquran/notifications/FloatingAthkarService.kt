package com.taha.azanquran.notifications

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import androidx.core.content.edit
import androidx.core.net.toUri
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import com.taha.azanquran.R
import kotlin.math.abs

/**
 * Optional floating Athkar overlay bubble triggered explicitly by user opt-in.
 * Inflates `R.layout.layout_floating_athkar`, allows smooth dragging across the screen,
 * provides Next & Close controls, and cycles through authentic Athkar every 45 seconds.
 *
 * Strictly checks `Settings.canDrawOverlays(this)` before adding any window so it never crashes.
 */
class FloatingAthkarService : Service() {

  private var windowManager: WindowManager? = null
  private var floatingView: View? = null
  private var dhikrTextView: TextView? = null
  private var currentIndex: Int = 0
  private val handler = Handler(Looper.getMainLooper())

  private val athkarList = listOf(
    "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
    "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
    "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَىٰ نَبِيِّنَا مُحَمَّدٍ ﷺ",
    "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ",
    "سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَلَا إِلَٰهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ",
    "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ الْعَلِيِّ الْعَظِيمِ",
    "حَسْبِيَ اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ",
    "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ",
  )

  private val autoRotateRunnable = object : Runnable {
    override fun run() {
      showNextDhikr()
      handler.postDelayed(this, AUTO_ROTATE_INTERVAL_MS)
    }
  }

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_STOP) {
      setUserOptIn(this, false)
      stopSelf()
      return START_NOT_STICKY
    }

    if (!isUserOptedIn(this) || !canDrawOverlays(this)) {
      stopSelf()
      return START_NOT_STICKY
    }

    val customText = intent?.getStringExtra(EXTRA_INITIAL_DHIKR)?.takeIf { it.isNotBlank() }
    if (floatingView == null) {
      attachOverlayView(customText)
      handler.removeCallbacks(autoRotateRunnable)
      handler.postDelayed(autoRotateRunnable, AUTO_ROTATE_INTERVAL_MS)
    } else if (customText != null) {
      dhikrTextView?.text = customText
    }
    isRunning = true
    return START_NOT_STICKY
  }

  private fun attachOverlayView(initialText: String?) {
    val wm = getSystemService(WINDOW_SERVICE) as WindowManager
    windowManager = wm

    val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
    } else {
      @Suppress("DEPRECATION")
      WindowManager.LayoutParams.TYPE_PHONE
    }

    val params = WindowManager.LayoutParams(
      WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.WRAP_CONTENT,
      layoutFlag,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
      PixelFormat.TRANSLUCENT,
    ).apply {
      gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
      x = 0
      y = dpToPx(84)
    }

    val view = LayoutInflater.from(this).inflate(
      R.layout.layout_floating_athkar,
      FrameLayout(this),
      false,
    )
    val tvDhikr = view.findViewById<TextView>(R.id.tv_floating_dhikr)
    val btnNext = view.findViewById<View>(R.id.btn_floating_next)
    val btnClose = view.findViewById<View>(R.id.btn_floating_close)

    tvDhikr.text = initialText ?: athkarList[currentIndex]
    dhikrTextView = tvDhikr

    btnNext.setOnClickListener { showNextDhikr() }
    tvDhikr.setOnClickListener { showNextDhikr() }
    btnClose.setOnClickListener {
      setUserOptIn(this, false)
      stopSelf()
    }

    // Smooth drag repositioning across screen
    var initialX = 0
    var initialY = 0
    var initialTouchX = 0f
    var initialTouchY = 0f
    view.setOnTouchListener { v, event ->
      when (event.action) {
        MotionEvent.ACTION_DOWN -> {
          initialX = params.x
          initialY = params.y
          initialTouchX = event.rawX
          initialTouchY = event.rawY
          true
        }
        MotionEvent.ACTION_MOVE -> {
          params.x = initialX + (event.rawX - initialTouchX).toInt()
          params.y = initialY + (event.rawY - initialTouchY).toInt()
          runCatching { wm.updateViewLayout(view, params) }
          true
        }
        MotionEvent.ACTION_UP -> {
          if (abs(event.rawX - initialTouchX) < 10 && abs(event.rawY - initialTouchY) < 10) {
            v.performClick()
          }
          true
        }
        else -> false
      }
    }

    runCatching {
      wm.addView(view, params)
      floatingView = view
    }.onFailure {
      stopSelf()
    }
  }

  private fun showNextDhikr() {
    currentIndex = (currentIndex + 1) % athkarList.size
    dhikrTextView?.text = athkarList[currentIndex]
  }

  override fun onDestroy() {
    super.onDestroy()
    handler.removeCallbacks(autoRotateRunnable)
    floatingView?.let { view ->
      runCatching { windowManager?.removeView(view) }
    }
    floatingView = null
    dhikrTextView = null
    isRunning = false
  }

  private fun dpToPx(dp: Int): Int =
    TypedValue.applyDimension(
      TypedValue.COMPLEX_UNIT_DIP,
      dp.toFloat(),
      resources.displayMetrics,
    ).toInt()

  companion object {
    const val ACTION_START = "com.taha.azanquran.action.START_FLOATING_ATHKAR"
    const val ACTION_STOP = "com.taha.azanquran.action.STOP_FLOATING_ATHKAR"
    const val EXTRA_INITIAL_DHIKR = "extra_initial_dhikr"
    private const val AUTO_ROTATE_INTERVAL_MS = 45_000L
    private const val PREFS_NAME = "floating_athkar_opt_in_prefs"
    private const val KEY_USER_OPT_IN = "floating_athkar_user_opt_in"

    @Volatile
    var isRunning: Boolean = false
      private set

    fun isUserOptedIn(context: Context): Boolean =
      context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getBoolean(KEY_USER_OPT_IN, false)

    fun setUserOptIn(context: Context, enabled: Boolean) {
      context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit {
          putBoolean(KEY_USER_OPT_IN, enabled)
        }
    }

    fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun openOverlayPermissionSettings(context: Context) {
      val intent = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        "package:${context.packageName}".toUri(),
      ).apply {
        if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      runCatching { context.startActivity(intent) }
    }

    fun start(context: Context, initialDhikr: String? = null): Boolean {
      if (!canDrawOverlays(context)) return false
      setUserOptIn(context, true)
      val intent = Intent(context, FloatingAthkarService::class.java).apply {
        action = ACTION_START
        if (!initialDhikr.isNullOrBlank()) putExtra(EXTRA_INITIAL_DHIKR, initialDhikr)
      }
      return runCatching {
        context.startService(intent)
        true
      }.onFailure { err ->
        if (err is IllegalStateException) {
          isRunning = false
        }
      }.getOrDefault(false)
    }

    fun stop(context: Context) {
      setUserOptIn(context, false)
      runCatching {
        context.stopService(Intent(context, FloatingAthkarService::class.java))
      }
      isRunning = false
    }
  }
}
