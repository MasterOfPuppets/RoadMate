package com.masterofpuppets.roadmate.service

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.masterofpuppets.roadmate.MainActivity
import com.masterofpuppets.roadmate.core.Constants
import com.masterofpuppets.roadmate.domain.model.OverlayShape
import com.masterofpuppets.roadmate.domain.model.UserSettings
import com.masterofpuppets.roadmate.domain.statemachine.StateMachineState
import com.masterofpuppets.roadmate.ui.overlay.FloatingOverlayFatigueWidget
import com.masterofpuppets.roadmate.ui.overlay.OverlayLifecycleOwner
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

class FloatingOverlayManager(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private var overlayView: ComposeView? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private var lastState: StateMachineState? = null
    private var lastSettings: UserSettings? = null
    private var isTrackingRunning: Boolean = false

    // Drag and drop tracking coordinates
    private var initialX: Int = 0
    private var initialY: Int = 0
    private var initialTouchX: Float = 0f
    private var initialTouchY: Float = 0f
    private var isDragging: Boolean = false

    fun updateState(state: StateMachineState) {
        lastState = state
        syncOverlay()
    }

    fun updateSettings(settings: UserSettings) {
        lastSettings = settings
        syncOverlay()
    }

    fun updateTrackingRunning(isRunning: Boolean) {
        isTrackingRunning = isRunning
        syncOverlay()
    }

    private fun canShowOverlay(): Boolean {
        val hasPermission = Settings.canDrawOverlays(context)
        val scale = lastSettings?.overlaySizeScale ?: Constants.DEFAULT_OVERLAY_SIZE_SCALE
        return hasPermission && scale > 0 && isTrackingRunning
    }

    private fun syncOverlay() {
        if (!canShowOverlay()) {
            removeOverlay()
            return
        }

        if (overlayView == null) {
            createAndAddOverlay()
        } else {
            updateOverlayLayoutAndContent()
        }
    }

    private fun calculateDimensions(scale: Int, shape: OverlayShape): Pair<Int, Int> {
        val displayMetrics = context.resources.displayMetrics
        val screenWidth = displayMetrics.widthPixels
        val minTouchSizePx = (48 * displayMetrics.density).roundToInt()

        // scale is 1..10, 10 corresponds to MAX_OVERLAY_SCREEN_WIDTH_FRACTION (20%)
        val fraction = (scale.coerceIn(1, 10) / 10f) * Constants.MAX_OVERLAY_SCREEN_WIDTH_FRACTION
        val baseDimPx = max(minTouchSizePx, (screenWidth * fraction).roundToInt())

        return when (shape) {
            OverlayShape.CIRCLE -> Pair(baseDimPx, baseDimPx)
            OverlayShape.BAR -> {
                // VU-meter bar is taller than wide (width = baseDimPx * 0.6, height = baseDimPx * 1.5)
                val width = max(minTouchSizePx, (baseDimPx * 0.6f).roundToInt())
                val height = max(minTouchSizePx, (baseDimPx * 1.5f).roundToInt())
                Pair(width, height)
            }
        }
    }

    private fun createAndAddOverlay() {
        try {
            val settings = lastSettings ?: UserSettings()
            val (widthPx, heightPx) = calculateDimensions(settings.overlaySizeScale, settings.overlayShape)

            val params = WindowManager.LayoutParams(
                widthPx,
                heightPx,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = 100
                y = 200
            }
            layoutParams = params

            val owner = OverlayLifecycleOwner()
            lifecycleOwner = owner

            val view = ComposeView(context).apply {
                setViewTreeLifecycleOwner(owner)
                setViewTreeViewModelStoreOwner(owner)
                setViewTreeSavedStateRegistryOwner(owner)

                setOnTouchListener { v, event ->
                    if (event.action == MotionEvent.ACTION_UP && !isDragging) {
                        v.performClick()
                    }
                    handleTouchEvent(event)
                }

                setContent {
                    val state = lastState ?: StateMachineState()
                    val userSettings = lastSettings ?: UserSettings()
                    val totalFatigueBudgetSec = userSettings.fatigueWarningMinutes * 60f
                    val percentage = if (totalFatigueBudgetSec > 0) {
                        state.fatigueRemainingSeconds.toFloat() / totalFatigueBudgetSec
                    } else 0f

                    FloatingOverlayFatigueWidget(
                        fatiguePercentage = percentage,
                        isSnoozed = state.isSnoozed,
                        shape = userSettings.overlayShape
                    )
                }
            }

            overlayView = view
            windowManager.addView(view, params)
            Log.d(TAG, "Floating overlay added successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error adding overlay view", e)
        }
    }

    private fun updateOverlayLayoutAndContent() {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        val settings = lastSettings ?: UserSettings()

        val (newWidth, newHeight) = calculateDimensions(settings.overlaySizeScale, settings.overlayShape)
        if (params.width != newWidth || params.height != newHeight) {
            params.width = newWidth
            params.height = newHeight
            windowManager.updateViewLayout(view, params)
        }

        view.setContent {
            val state = lastState ?: StateMachineState()
            val totalFatigueBudgetSec = settings.fatigueWarningMinutes * 60f
            val percentage = if (totalFatigueBudgetSec > 0) {
                state.fatigueRemainingSeconds.toFloat() / totalFatigueBudgetSec
            } else 0f

            FloatingOverlayFatigueWidget(
                fatiguePercentage = percentage,
                isSnoozed = state.isSnoozed,
                shape = settings.overlayShape
            )
        }
    }

    private fun handleTouchEvent(event: MotionEvent): Boolean {
        val params = layoutParams ?: return false
        val view = overlayView ?: return false

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                initialX = params.x
                initialY = params.y
                initialTouchX = event.rawX
                initialTouchY = event.rawY
                isDragging = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = (event.rawX - initialTouchX).toInt()
                val dy = (event.rawY - initialTouchY).toInt()

                if (!isDragging && hypot(dx.toFloat(), dy.toFloat()) > touchSlop) {
                    isDragging = true
                }

                if (isDragging) {
                    params.x = initialX + dx
                    params.y = initialY + dy
                    windowManager.updateViewLayout(view, params)
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (!isDragging) {
                    val distance = hypot(event.rawX - initialTouchX, event.rawY - initialTouchY)
                    if (distance < touchSlop) {
                        openApp()
                    }
                }
                isDragging = false
                return true
            }
        }
        return false
    }

    private fun openApp() {
        try {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Error opening MainActivity from overlay tap", e)
        }
    }

    fun removeOverlay() {
        overlayView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (e: Exception) {
                Log.e(TAG, "Error removing overlay view", e)
            }
        }
        overlayView = null
        layoutParams = null
        lifecycleOwner?.destroy()
        lifecycleOwner = null
    }

    companion object {
        private const val TAG = "FloatingOverlayMgr"
    }
}
