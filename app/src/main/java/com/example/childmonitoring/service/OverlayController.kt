package com.example.childmonitoring.service

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import com.example.childmonitoring.R

class OverlayController(private val context: Context) {

    private var overlayView: View? = null
    private val windowManager by lazy {
        context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    }
    private val autoHideHandler = Handler(Looper.getMainLooper())
    private var autoHideRunnable: Runnable? = null

    fun canDrawOverlay(): Boolean {
        return Settings.canDrawOverlays(context)
    }

    fun show(message: String, autoHideAfterMs: Long = 5000L) {
        if (!canDrawOverlay()) {
            android.util.Log.e("OVERLAY_DEBUG", "Overlay dont allow, doesnt show")
            return
        }

        autoHideRunnable?.let { autoHideHandler.removeCallbacks(it) }

        if (overlayView != null) {
            updateMessage(message)
        } else {
            val inflater = LayoutInflater.from(context)
            val view = inflater.inflate(R.layout.overlay_time_limit_reached, null)
            view.findViewById<TextView>(R.id.tv_overlay_message).text = message

            val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_SYSTEM_ALERT
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                layoutFlag,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            )

            try {
                windowManager.addView(view, params)
                overlayView = view
                android.util.Log.d("OVERLAY_DEBUG", "Overlay Succes")
            } catch (e: Exception) {
                android.util.Log.e("OVERLAY_DEBUG", "Overlay doesnt add: ${e.message}")
                return
            }
        }

        val runnable = Runnable { hide() }
        autoHideRunnable = runnable
        autoHideHandler.postDelayed(runnable, autoHideAfterMs)
    }

    fun hide() {
        autoHideRunnable?.let { autoHideHandler.removeCallbacks(it) }
        autoHideRunnable = null

        overlayView?.let {
            try {
                windowManager.removeView(it)
            } catch (e: Exception) {

            }
            overlayView = null
        }
    }

    private fun updateMessage(message: String) {
        overlayView?.findViewById<TextView>(R.id.tv_overlay_message)?.text = message
        android.util.Log.d("OVERLAY_DEBUG", "Just message update")
    }

    fun isShowing(): Boolean = overlayView != null
}