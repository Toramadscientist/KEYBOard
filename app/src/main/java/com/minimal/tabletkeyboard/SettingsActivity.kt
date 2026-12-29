package com.minimal.tabletkeyboard

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.widget.Switch
import android.widget.TextView

/**
 * Minimal settings screen with an emergency override toggle for physical keyboard auto-hide.
 */
class SettingsActivity : Activity() {

    private lateinit var hardwareMonitor: HardwareKeyboardMonitor
    private lateinit var statusView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val prefs = getSharedPreferences(MinimalKeyboardService.PREFS_NAME, Context.MODE_PRIVATE)
        val autoHideSwitch = findViewById<Switch>(R.id.switch_auto_hide)
        statusView = findViewById(R.id.tv_hardware_status)

        autoHideSwitch.isChecked = prefs.getBoolean(MinimalKeyboardService.KEY_AUTO_HIDE, true)
        autoHideSwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(MinimalKeyboardService.KEY_AUTO_HIDE, isChecked).apply()
        }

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
