package com.keyboard.app

import android.content.Context
import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View

/**
 * Minimalist InputMethodService for Android tablets.
 * Automatically hides itself completely when a physical USB/Bluetooth keyboard is connected.
 */
class MinimalKeyboardService : InputMethodService(), KeyboardLayoutView.KeyboardListener {

    private lateinit var hardwareMonitor: HardwareKeyboardMonitor
    private var keyboardRoot: View? = null
    private var keyboardView: KeyboardLayoutView? = null
    private var dragHandle: View? = null
    private var currentImeOptions: Int = 0
    private var dragStartRawY: Float = 0f
    private var dragStartHeightPx: Int = 0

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
        dragHandle?.setOnTouchListener(null)
        dragHandle = null
        keyboardView?.listener = null
        keyboardView = null
        keyboardRoot = null
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        val root = layoutInflater.inflate(R.layout.keyboard_view, null)
        val view = root.findViewById<KeyboardLayoutView>(R.id.keyboard_view)
        val handle = root.findViewById<View>(R.id.resize_drag_handle)
        view.listener = this
        keyboardRoot = root
        keyboardView = view
        dragHandle = handle
        applySavedPreferences(view)
        setupDragHandle(handle, view)
        return root
    }

    private fun setupDragHandle(handle: View, view: KeyboardLayoutView) {
        val density = resources.displayMetrics.density
        val minHeightPx = (180f * density).toInt()
        val maxHeightPx = (resources.displayMetrics.heightPixels * 0.65f).toInt()
            .coerceAtLeast((360f * density).toInt())

        handle.setOnTouchListener { _, event ->
            val lp = view.layoutParams ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    dragStartRawY = event.rawY
                    dragStartHeightPx = if (view.height > 0) view.height else lp.height
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dy = event.rawY - dragStartRawY
                    val newHeight = (dragStartHeightPx - dy).toInt().coerceIn(minHeightPx, maxHeightPx)
                    if (lp.height != newHeight) {
                        lp.height = newHeight
                        view.layoutParams = lp
                        view.requestLayout()
                    }
                    true
                }
                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL -> {
                    val finalHeight = lp.height.coerceIn(minHeightPx, maxHeightPx)
                    getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        .edit()
                        .putInt(KEY_CUSTOM_HEIGHT_PX, finalHeight)
                        .apply()
                    view.requestLayout()
                    true
                }
                else -> false
            }
        }
    }

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        val root = keyboardRoot ?: return
        val location = IntArray(2)
        root.getLocationInWindow(location)
        val top = location[1].coerceAtLeast(0)
        val width = root.width.coerceAtLeast(resources.displayMetrics.widthPixels)
        val bottom = (top + root.height).coerceAtLeast(top)

        outInsets.contentTopInsets = top
        outInsets.visibleTopInsets = top
        outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_REGION
        outInsets.touchableRegion.set(0, top, width, bottom)
    }

    override fun onStartInputView(info: android.view.inputmethod.EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        val view = keyboardView ?: return
        view.exitResizeMode()
        applySavedPreferences(view)
        currentImeOptions = info?.imeOptions ?: 0
        view.setEditorInfo(info?.inputType ?: 0, currentImeOptions)
        // Commit any Speech-to-Text result returned by VoiceInputActivity
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val pendingVoice = prefs.getString(KEY_PENDING_VOICE_TEXT, null)
        if (!pendingVoice.isNullOrEmpty()) {
            prefs.edit().remove(KEY_PENDING_VOICE_TEXT).apply()
            currentInputConnection?.commitText("$pendingVoice ", 1)
        }
    }

    private fun applySavedPreferences(view: KeyboardLayoutView) {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        view.heightScale = getSavedHeightScale()
        val savedHeightPx = prefs.getInt(KEY_CUSTOM_HEIGHT_PX, 0)
        if (savedHeightPx > 0) {
            val density = resources.displayMetrics.density
            val minHeightPx = (180f * density).toInt()
            val maxHeightPx = (resources.displayMetrics.heightPixels * 0.65f).toInt()
                .coerceAtLeast((360f * density).toInt())
            val lp = view.layoutParams
            if (lp != null) {
                lp.height = savedHeightPx.coerceIn(minHeightPx, maxHeightPx)
                view.layoutParams = lp
            }
        }
        view.widthScale = getSavedWidthScale()
        view.bottomOffsetDp = getSavedBottomOffsetDp()
        view.showNumberRow = prefs.getBoolean(KEY_NUMBER_ROW, false)
        view.hapticEnabled = prefs.getBoolean(KEY_HAPTIC, false)
        view.keyPreviewEnabled = prefs.getBoolean(KEY_KEY_PREVIEW, true)
        view.spaceGlideEnabled = prefs.getBoolean(KEY_SPACE_GLIDE, true)
        view.fontScale = (prefs.getInt(KEY_FONT_PERCENT, 100) / 100f).coerceIn(0.8f, 1.35f)
        view.wallpaperDim = prefs.getInt(KEY_WALLPAPER_DIM, 35)
        view.wallpaperCrop = prefs.getBoolean(KEY_WALLPAPER_CROP, true)
        view.oneHandedMode = prefs.getInt(KEY_ONE_HANDED, 0)
        view.topBarHeightDp = prefs.getInt(KEY_TOP_BAR_DP, 38).toFloat()
        view.soundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, false)
        view.soundStyleId = prefs.getInt(KEY_SOUND_STYLE, 0)
        view.soundVolume = prefs.getInt(KEY_SOUND_VOLUME, 50)
        view.vibStrengthId = prefs.getInt(KEY_VIB_STRENGTH, 1)
        view.reloadCustomSound()
        view.showFnKeysRow = prefs.getBoolean(KEY_FN_ROW_ENABLED, false)
        val langCode = prefs.getString(KEY_KEYBOARD_LANG, LanguageLayouts.KeyboardLang.EN.code)
        view.setKeyboardLanguage(
            LanguageLayouts.KeyboardLang.values().firstOrNull { it.code == langCode }
                ?: LanguageLayouts.KeyboardLang.EN
        )
        view.reloadWallpaper()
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
        onKeyEventWithMeta(keyCode, 0)
    }

    override fun onEnterAction(forceNewline: Boolean) {
        val ic = currentInputConnection ?: return
        if (forceNewline) {
            onKeyEvent(KeyEvent.KEYCODE_ENTER)
            return
        }
        val noEnterAction = (currentImeOptions and android.view.inputmethod.EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        val action = currentImeOptions and android.view.inputmethod.EditorInfo.IME_MASK_ACTION
        if (!noEnterAction && action != android.view.inputmethod.EditorInfo.IME_ACTION_NONE &&
            action != android.view.inputmethod.EditorInfo.IME_ACTION_UNSPECIFIED
        ) {
            ic.performEditorAction(action)
        } else {
            onKeyEvent(KeyEvent.KEYCODE_ENTER)
        }
    }

    override fun onKeyEventWithMeta(keyCode: Int, metaState: Int) {
        val ic = currentInputConnection ?: return
        val now = android.os.SystemClock.uptimeMillis()
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, metaState))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, metaState))
    }

    override fun onContextAction(actionId: Int) {
        val ic = currentInputConnection ?: return
        ic.performContextMenuAction(actionId)
    }

    override fun onCommitReplace(deleteCount: Int, text: String) {
        val ic = currentInputConnection ?: return
        if (deleteCount > 0) {
            ic.deleteSurroundingText(deleteCount, 0)
        }
        ic.commitText(text, 1)
    }

    override fun onResizeFinished(heightScale: Float, widthScale: Float, bottomOffsetDp: Float) {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hPercent = (heightScale * 100f).toInt().coerceIn(MIN_HEIGHT_PERCENT, MAX_HEIGHT_PERCENT)
        val wPercent = (widthScale * 100f).toInt().coerceIn(MIN_WIDTH_PERCENT, MAX_WIDTH_PERCENT)
        prefs.edit()
            .putInt(KEY_HEIGHT_PERCENT, hPercent)
            .putInt(KEY_WIDTH_PERCENT, wPercent)
            .putFloat(KEY_BOTTOM_OFFSET_DP, bottomOffsetDp.coerceIn(
                KeyboardLayoutView.MIN_BOTTOM_OFFSET_DP,
                KeyboardLayoutView.MAX_BOTTOM_OFFSET_DP
            ))
            .apply()
    }

    override fun getActiveFieldText(): String {
        val ic = currentInputConnection ?: return ""
        val selected = ic.getSelectedText(0)?.toString()
        if (!selected.isNullOrBlank()) return selected
        return ic.getTextBeforeCursor(500, 0)?.toString().orEmpty()
    }

    override fun replaceActiveFieldText(newText: String) {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText(newText, 1)
        } else {
            val before = ic.getTextBeforeCursor(500, 0)
            if (!before.isNullOrEmpty()) {
                ic.deleteSurroundingText(before.length, 0)
            }
            ic.commitText(newText, 1)
        }
    }

    override fun onStartVoiceInput(lang: LanguageLayouts.KeyboardLang) {
        val intent = android.content.Intent(this, VoiceInputActivity::class.java).apply {
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(VoiceInputActivity.EXTRA_LANG_CODE, VoiceInputActivity.localeFor(lang))
        }
        startActivity(intent)
    }

    override fun onShowSystemImePicker() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        imm.showInputMethodPicker()
    }

    override fun onSettingStringChanged(key: String, value: String) {
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(key, value).apply()
    }

    override fun onSettingToggled(key: String, value: Boolean) {
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(key, value).apply()
    }

    override fun onSettingIntChanged(key: String, value: Int) {
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putInt(key, value).apply()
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

    private fun getSavedWidthScale(): Float {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val percent = prefs.getInt(KEY_WIDTH_PERCENT, 100)
        return (percent / 100f).coerceIn(
            KeyboardLayoutView.MIN_WIDTH_SCALE,
            KeyboardLayoutView.MAX_WIDTH_SCALE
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
        const val KEY_CUSTOM_HEIGHT_PX = "keyboard_custom_height_px"
        const val KEY_WIDTH_PERCENT = "keyboard_width_percent"
        const val KEY_BOTTOM_OFFSET_DP = "keyboard_bottom_offset_dp"
        const val MIN_WIDTH_PERCENT = 70
        const val MAX_WIDTH_PERCENT = 100
        const val KEY_NUMBER_ROW = "show_number_row"
        const val KEY_HAPTIC = "haptic_feedback_enabled"
        const val KEY_KEY_PREVIEW = "key_press_preview_enabled"
        const val KEY_SPACE_GLIDE = "space_cursor_glide_enabled"
        const val KEY_FONT_PERCENT = "keyboard_font_percent"
        const val KEY_WALLPAPER_DIM = "wallpaper_dim_percent"
        const val KEY_WALLPAPER_CROP = "wallpaper_crop_mode"
        const val KEY_ONE_HANDED = "one_handed_mode"
        const val KEY_KEYBOARD_LANG = "keyboard_language_code"
        const val KEY_PENDING_VOICE_TEXT = "pending_voice_text"
        const val KEY_TOP_BAR_DP = "top_bar_height_dp"
        const val KEY_SOUND_ENABLED = "key_sound_enabled"
        const val KEY_SOUND_STYLE = "key_sound_style"
        const val KEY_SOUND_VOLUME = "key_sound_volume"
        const val KEY_VIB_STRENGTH = "key_vib_strength"
        const val KEY_FN_ROW_ENABLED = "accessibility_fn_row_enabled"
        const val DEFAULT_HEIGHT_PERCENT = 100
        const val MIN_HEIGHT_PERCENT = 65
        const val MAX_HEIGHT_PERCENT = 160
    }
}
