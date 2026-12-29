package com.keyboard.app

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.io.File

/**
 * Categorized settings screen with live keyboard preview, IME setup,
 * hardware auto-hide, wallpaper image controls, layout sizing, and typing gestures.
 */
class SettingsActivity : Activity() {

    private lateinit var hardwareMonitor: HardwareKeyboardMonitor
    private lateinit var statusView: TextView
    private lateinit var imeStatusView: TextView
    private lateinit var setDefaultImeBtn: Button
    private lateinit var previewView: KeyboardLayoutView
    private lateinit var onboardingCard: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val prefs = getSharedPreferences(MinimalKeyboardService.PREFS_NAME, Context.MODE_PRIVATE)
        previewView = findViewById(R.id.preview_keyboard_view)
        onboardingCard = findViewById(R.id.card_setup_onboarding)
        val autoHideSwitch = findViewById<Switch>(R.id.switch_auto_hide)
        val heightSeekBar = findViewById<SeekBar>(R.id.seekbar_height)
        val heightValueView = findViewById<TextView>(R.id.tv_height_value)
        val fontSeekBar = findViewById<SeekBar>(R.id.seekbar_font_size)
        val fontValueView = findViewById<TextView>(R.id.tv_font_value)
        val openResizePreviewBtn = findViewById<Button>(R.id.btn_open_resize_preview)
        val cornerSeekBar = findViewById<SeekBar>(R.id.seekbar_corner_radius)
        val cornerValueView = findViewById<TextView>(R.id.tv_corner_value)
        val keyBorderSwitch = findViewById<Switch>(R.id.switch_key_border)
        val snippetInput = findViewById<EditText>(R.id.et_addon_snippet)
        val addSnippetBtn = findViewById<Button>(R.id.btn_add_snippet)
        val resetSnippetsBtn = findViewById<Button>(R.id.btn_reset_snippets)
        val numberRowSwitch = findViewById<Switch>(R.id.switch_number_row)
        val spaceGlideSwitch = findViewById<Switch>(R.id.switch_space_glide)
        val keyPreviewSwitch = findViewById<Switch>(R.id.switch_key_preview)
        val hapticSwitch = findViewById<Switch>(R.id.switch_haptic)
        val dimSeekBar = findViewById<SeekBar>(R.id.seekbar_wallpaper_dim)
        val dimValueView = findViewById<TextView>(R.id.tv_wallpaper_dim_value)
        val cropSwitch = findViewById<Switch>(R.id.switch_wallpaper_crop)
        val pickWallpaperBtn = findViewById<Button>(R.id.btn_pick_wallpaper)
        val clearWallpaperBtn = findViewById<Button>(R.id.btn_clear_wallpaper)
        val enableImeBtn = findViewById<Button>(R.id.btn_enable_ime)
        setDefaultImeBtn = findViewById(R.id.btn_set_default_ime)
        imeStatusView = findViewById(R.id.tv_ime_status)
        statusView = findViewById(R.id.tv_hardware_status)

        enableImeBtn.setOnClickListener {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }

        setDefaultImeBtn.setOnClickListener {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }

        autoHideSwitch.isChecked = prefs.getBoolean(MinimalKeyboardService.KEY_AUTO_HIDE, true)
        autoHideSwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(MinimalKeyboardService.KEY_AUTO_HIDE, isChecked).apply()
        }

        // Height slider
        val minPercent = MinimalKeyboardService.MIN_HEIGHT_PERCENT
        val maxPercent = MinimalKeyboardService.MAX_HEIGHT_PERCENT
        val savedPercent = prefs.getInt(
            MinimalKeyboardService.KEY_HEIGHT_PERCENT,
            MinimalKeyboardService.DEFAULT_HEIGHT_PERCENT
        ).coerceIn(minPercent, maxPercent)
        heightSeekBar.max = maxPercent - minPercent
        heightSeekBar.progress = savedPercent - minPercent
        heightValueView.text = getString(R.string.pref_height_value, savedPercent)
        heightSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val percent = minPercent + progress
                heightValueView.text = getString(R.string.pref_height_value, percent)
                if (fromUser) {
                    prefs.edit().putInt(MinimalKeyboardService.KEY_HEIGHT_PERCENT, percent).apply()
                    previewView.heightScale = percent / 100f
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // Font size slider (80% - 135%)
        val minFont = 80
        val maxFont = 135
        val savedFont = prefs.getInt(MinimalKeyboardService.KEY_FONT_PERCENT, 100).coerceIn(minFont, maxFont)
        fontSeekBar.max = maxFont - minFont
        fontSeekBar.progress = savedFont - minFont
        fontValueView.text = getString(R.string.pref_height_value, savedFont)
        fontSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val percent = minFont + progress
                fontValueView.text = getString(R.string.pref_height_value, percent)
                if (fromUser) {
                    prefs.edit().putInt(MinimalKeyboardService.KEY_FONT_PERCENT, percent).apply()
                    previewView.fontScale = percent / 100f
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // Wallpaper dim slider (0% - 85%)
        val savedDim = prefs.getInt(MinimalKeyboardService.KEY_WALLPAPER_DIM, 35).coerceIn(0, 85)
        dimSeekBar.max = 85
        dimSeekBar.progress = savedDim
        dimValueView.text = getString(R.string.pref_height_value, savedDim)
        dimSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                dimValueView.text = getString(R.string.pref_height_value, progress)
                if (fromUser) {
                    prefs.edit().putInt(MinimalKeyboardService.KEY_WALLPAPER_DIM, progress).apply()
                    previewView.wallpaperDim = progress
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        cropSwitch.isChecked = prefs.getBoolean(MinimalKeyboardService.KEY_WALLPAPER_CROP, true)
        cropSwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(MinimalKeyboardService.KEY_WALLPAPER_CROP, isChecked).apply()
            previewView.wallpaperCrop = isChecked
        }

        numberRowSwitch.isChecked = prefs.getBoolean(MinimalKeyboardService.KEY_NUMBER_ROW, false)
        numberRowSwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(MinimalKeyboardService.KEY_NUMBER_ROW, isChecked).apply()
            previewView.showNumberRow = isChecked
        }

        spaceGlideSwitch.isChecked = prefs.getBoolean(MinimalKeyboardService.KEY_SPACE_GLIDE, true)
        spaceGlideSwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(MinimalKeyboardService.KEY_SPACE_GLIDE, isChecked).apply()
            previewView.spaceGlideEnabled = isChecked
        }

        keyPreviewSwitch.isChecked = prefs.getBoolean(MinimalKeyboardService.KEY_KEY_PREVIEW, true)
        keyPreviewSwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(MinimalKeyboardService.KEY_KEY_PREVIEW, isChecked).apply()
            previewView.keyPreviewEnabled = isChecked
        }

        hapticSwitch.isChecked = prefs.getBoolean(MinimalKeyboardService.KEY_HAPTIC, false)
        hapticSwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(MinimalKeyboardService.KEY_HAPTIC, isChecked).apply()
            previewView.hapticEnabled = isChecked
        }

        openResizePreviewBtn.setOnClickListener {
            previewView.enterResizeMode()
        }

        // Add-ons: Corner Radius & Key Border & Custom Snippets
        val savedCorner = AddonsManager.getCornerRadiusDp(this)
        cornerSeekBar.max = 16 // 2..18 dp
        cornerSeekBar.progress = savedCorner - 2
        cornerValueView.text = "${savedCorner}dp"
        cornerSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val dp = 2 + progress
                cornerValueView.text = "${dp}dp"
                if (fromUser) {
                    AddonsManager.setCornerRadiusDp(this@SettingsActivity, dp)
                    previewView.keyCornerRadiusDp = dp.toFloat()
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        keyBorderSwitch.isChecked = AddonsManager.isKeyBorderEnabled(this)
        keyBorderSwitch.setOnCheckedChangeListener { _, isChecked ->
            AddonsManager.setKeyBorderEnabled(this, isChecked)
            previewView.keyBorderEnabled = isChecked
        }

        addSnippetBtn.setOnClickListener {
            val text = snippetInput.text?.toString().orEmpty().trim()
            if (text.isNotEmpty()) {
                AddonsManager.addSnippet(this, text)
                snippetInput.setText("")
                Toast.makeText(this, "Add-on snippet added", Toast.LENGTH_SHORT).show()
            }
        }

        resetSnippetsBtn.setOnClickListener {
            AddonsManager.resetSnippets(this)
            Toast.makeText(this, "Add-ons reset to default", Toast.LENGTH_SHORT).show()
        }

        // Zero-permission gallery picker via Storage Access Framework
        pickWallpaperBtn.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "image/*"
            }
            startActivityForResult(intent, REQUEST_PICK_WALLPAPER)
        }

        clearWallpaperBtn.setOnClickListener {
            val file = File(filesDir, KeyboardLayoutView.WALLPAPER_FILE_NAME)
            if (file.exists()) {
                file.delete()
            }
            previewView.reloadWallpaper()
        }

        hardwareMonitor = HardwareKeyboardMonitor(this) { connected ->
            updateStatusText(connected)
        }
        hardwareMonitor.start()
        updateStatusText(hardwareMonitor.isPhysicalKeyboardConnected())
        updateImeStatus()
        syncPreview()
    }

    private fun syncPreview() {
        val prefs = getSharedPreferences(MinimalKeyboardService.PREFS_NAME, Context.MODE_PRIVATE)
        val percent = prefs.getInt(
            MinimalKeyboardService.KEY_HEIGHT_PERCENT,
            MinimalKeyboardService.DEFAULT_HEIGHT_PERCENT
        ).coerceIn(MinimalKeyboardService.MIN_HEIGHT_PERCENT, MinimalKeyboardService.MAX_HEIGHT_PERCENT)
        previewView.heightScale = percent / 100f
        previewView.fontScale = prefs.getInt(MinimalKeyboardService.KEY_FONT_PERCENT, 100) / 100f
        previewView.showNumberRow = prefs.getBoolean(MinimalKeyboardService.KEY_NUMBER_ROW, false)
        previewView.wallpaperDim = prefs.getInt(MinimalKeyboardService.KEY_WALLPAPER_DIM, 35)
        previewView.wallpaperCrop = prefs.getBoolean(MinimalKeyboardService.KEY_WALLPAPER_CROP, true)
        previewView.keyPreviewEnabled = prefs.getBoolean(MinimalKeyboardService.KEY_KEY_PREVIEW, true)
        previewView.spaceGlideEnabled = prefs.getBoolean(MinimalKeyboardService.KEY_SPACE_GLIDE, true)
        previewView.hapticEnabled = prefs.getBoolean(MinimalKeyboardService.KEY_HAPTIC, false)
        previewView.keyCornerRadiusDp = AddonsManager.getCornerRadiusDp(this).toFloat()
        previewView.keyBorderEnabled = AddonsManager.isKeyBorderEnabled(this)
        previewView.reloadWallpaper()
    }

    override fun onResume() {
        super.onResume()
        updateImeStatus()
        syncPreview()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            updateImeStatus()
        }
    }

    private fun updateImeStatus() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val expectedId = ComponentName(this, MinimalKeyboardService::class.java).flattenToShortString()
        val isEnabled = imm.enabledInputMethodList.any {
            it.id == expectedId || it.packageName == packageName
        }
        val defaultIme = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        val isDefault = defaultIme == expectedId || defaultIme?.startsWith("$packageName/") == true

        imeStatusView.setText(
            when {
                isDefault -> R.string.ime_status_active
                isEnabled -> R.string.ime_status_enabled
                else -> R.string.ime_status_disabled
            }
        )
        setDefaultImeBtn.isEnabled = isEnabled
        onboardingCard.visibility = if (isDefault) View.GONE else View.VISIBLE
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_PICK_WALLPAPER && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            try {
                contentResolver.openInputStream(uri)?.use { input ->
                    val dest = File(filesDir, KeyboardLayoutView.WALLPAPER_FILE_NAME)
                    dest.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                previewView.reloadWallpaper()
            } catch (_: Exception) {
                // Ignore unreadable image streams gracefully
            }
        }
    }

    override fun onDestroy() {
        hardwareMonitor.stop()
        super.onDestroy()
    }

    private fun updateStatusText(connected: Boolean) {
        statusView.setText(
            if (connected) R.string.status_connected else R.string.status_disconnected
        )
    }

    companion object {
        private const val REQUEST_PICK_WALLPAPER = 1001
    }
}
