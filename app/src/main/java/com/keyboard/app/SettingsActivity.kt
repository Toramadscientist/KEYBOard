package com.keyboard.app

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import java.io.File

/**
 * Minimal settings screen with physical keyboard auto-hide override,
 * height slider, and zero-permission custom wallpaper picker.
 */
class SettingsActivity : Activity() {

    private lateinit var hardwareMonitor: HardwareKeyboardMonitor
    private lateinit var statusView: TextView
    private lateinit var imeStatusView: TextView
    private lateinit var setDefaultImeBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val prefs = getSharedPreferences(MinimalKeyboardService.PREFS_NAME, Context.MODE_PRIVATE)
        val autoHideSwitch = findViewById<Switch>(R.id.switch_auto_hide)
        val heightSeekBar = findViewById<SeekBar>(R.id.seekbar_height)
        val heightValueView = findViewById<TextView>(R.id.tv_height_value)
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
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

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
        }

        hardwareMonitor = HardwareKeyboardMonitor(this) { connected ->
            updateStatusText(connected)
        }
        hardwareMonitor.start()
        updateStatusText(hardwareMonitor.isPhysicalKeyboardConnected())
        updateImeStatus()
    }

    override fun onResume() {
        super.onResume()
        updateImeStatus()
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
