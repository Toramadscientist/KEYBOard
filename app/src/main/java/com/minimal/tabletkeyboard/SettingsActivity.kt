package com.minimal.tabletkeyboard

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

/**
 * Minimal settings screen with an emergency override toggle for physical keyboard
 * auto-hide and a keyboard height resize slider.
 */
class SettingsActivity : Activity() {

    private lateinit var hardwareMonitor: HardwareKeyboardMonitor
    private lateinit var statusView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val prefs = getSharedPreferences(MinimalKeyboardService.PREFS_NAME, Context.MODE_PRIVATE)
        val autoHideSwitch = findViewById<Switch>(R.id.switch_auto_hide)
        val heightSeekBar = findViewById<SeekBar>(R.id.seekbar_height)
        val heightValueView = findViewById<TextView>(R.id.tv_height_value)
        statusView = findViewById(R.id.tv_hardware_status)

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

        hardwareMonitor = HardwareKeyboardMonitor(this) { connected ->
            updateStatusText(connected)
        }
        hardwareMonitor.start()
        updateStatusText(hardwareMonitor.isPhysicalKeyboardConnected())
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
}
