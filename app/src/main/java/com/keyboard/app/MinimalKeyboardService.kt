package com.keyboard.app

import android.content.Context
import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View

/**
 * Minimalist InputMethodService for Android tablets.
 * Automatically hides itself completely when a physical USB/Bluetooth keyboard is connected.
 */
class MinimalKeyboardService : InputMethodService(), KeyboardLayoutView.KeyboardListener {

    private lateinit var hardwareMonitor: HardwareKeyboardMonitor
    private var keyboardView: KeyboardLayoutView? = null

    override fun onCreate() {
        super.onCreate()
        hardwareMonitor = HardwareKeyboardMonitor(this) { isConnected ->
            if (isAutoHideEnabled() && isConnected) {
                requestHideSelf(0)
            }
        }
        hardwareMonitor.start()
    }

    override fun onDestroy() {
        hardwareMonitor.stop()
        keyboardView?.listener = null
        keyboardView = null
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        val root = layoutInflater.inflate(R.layout.keyboard_view, null)
        val view = root.findViewById<KeyboardLayoutView>(R.id.keyboard_view)
        view.listener = this
        view.heightScale = getSavedHeightScale()
        view.bottomOffsetDp = getSavedBottomOffsetDp()
        view.isResizeLocked = getSavedResizeLocked()
        view.reloadWallpaper()
        keyboardView = view
        return root
    }

    override fun onStartInputView(info: android.view.inputmethod.EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        keyboardView?.heightScale = getSavedHeightScale()
        keyboardView?.bottomOffsetDp = getSavedBottomOffsetDp()
        keyboardView?.isResizeLocked = getSavedResizeLocked()
        keyboardView?.reloadWallpaper()
    }

    override fun onEvaluateFullscreenMode(): Boolean {
        // Never cover the entire tablet screen.
        return false
    }

    override fun onEvaluateInputViewShown(): Boolean {
        if (isAutoHideEnabled() && hardwareMonitor.isPhysicalKeyboardConnected(resources.configuration)) {
            return false
        }
        return super.onEvaluateInputViewShown()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        hardwareMonitor.onConfigurationChanged(newConfig)
        if (isAutoHideEnabled() && hardwareMonitor.isPhysicalKeyboardConnected(newConfig)) {
            requestHideSelf(0)
        }
    }

    override fun onText(text: String) {
        val ic = currentInputConnection ?: return
        ic.commitText(text, 1)
    }

    override fun onDelete() {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            ic.deleteSurroundingText(1, 0)
        }
    }

    override fun onKeyEvent(keyCode: Int) {
        val ic = currentInputConnection ?: return
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }

    override fun onResizeFinished(heightScale: Float, bottomOffsetDp: Float, resizeLocked: Boolean) {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val percent = (heightScale * 100f).toInt().coerceIn(MIN_HEIGHT_PERCENT, MAX_HEIGHT_PERCENT)
        prefs.edit()
            .putInt(KEY_HEIGHT_PERCENT, percent)
            .putFloat(KEY_BOTTOM_OFFSET_DP, bottomOffsetDp.coerceIn(
                KeyboardLayoutView.MIN_BOTTOM_OFFSET_DP,
                KeyboardLayoutView.MAX_BOTTOM_OFFSET_DP
            ))
            .putBoolean(KEY_RESIZE_LOCKED, resizeLocked)
            .apply()
    }

    private fun getSavedResizeLocked(): Boolean {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_RESIZE_LOCKED, false)
    }

    override fun onOpenSettings() {
        val intent = android.content.Intent(this, SettingsActivity::class.java).apply {
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    private fun isAutoHideEnabled(): Boolean {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_AUTO_HIDE, true)
    }

    private fun getSavedHeightScale(): Float {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val percent = prefs.getInt(KEY_HEIGHT_PERCENT, DEFAULT_HEIGHT_PERCENT)
        return (percent / 100f).coerceIn(
            KeyboardLayoutView.MIN_HEIGHT_SCALE,
            KeyboardLayoutView.MAX_HEIGHT_SCALE
        )
    }

    private fun getSavedBottomOffsetDp(): Float {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getFloat(KEY_BOTTOM_OFFSET_DP, 0f).coerceIn(
            KeyboardLayoutView.MIN_BOTTOM_OFFSET_DP,
            KeyboardLayoutView.MAX_BOTTOM_OFFSET_DP
        )
    }

    companion object {
        const val PREFS_NAME = "minimal_keyboard_prefs"
        const val KEY_AUTO_HIDE = "auto_hide_on_physical_keyboard"
        const val KEY_HEIGHT_PERCENT = "keyboard_height_percent"
        const val KEY_BOTTOM_OFFSET_DP = "keyboard_bottom_offset_dp"
        const val KEY_RESIZE_LOCKED = "keyboard_resize_locked"
        const val DEFAULT_HEIGHT_PERCENT = 100
        const val MIN_HEIGHT_PERCENT = 75
        const val MAX_HEIGHT_PERCENT = 145
    }
}
