package com.minimal.tabletkeyboard

import android.content.Context
import android.content.res.Configuration
import android.hardware.input.InputManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.InputDevice

/**
 * Monitors USB and Bluetooth physical keyboards in real time using both
 * Configuration.keyboard and InputManager.InputDeviceListener.
 */
class HardwareKeyboardMonitor(
    private val context: Context,
    private val onStateChanged: (Boolean) -> Unit
) : InputManager.InputDeviceListener {

    private val inputManager = context.getSystemService(Context.INPUT_SERVICE) as InputManager
    private val handler = Handler(Looper.getMainLooper())
    private var isRegistered = false
    private var lastKnownConnected = false

    fun start() {
        if (!isRegistered) {
            inputManager.registerInputDeviceListener(this, handler)
            isRegistered = true
        }
        lastKnownConnected = isPhysicalKeyboardConnected(context.resources.configuration)
    }

    fun stop() {
        if (isRegistered) {
            inputManager.unregisterInputDeviceListener(this)
            isRegistered = false
        }
    }

    fun onConfigurationChanged(newConfig: Configuration) {
        notifyIfChanged(isPhysicalKeyboardConnected(newConfig))
    }

    override fun onInputDeviceAdded(deviceId: Int) {
        notifyIfChanged(isPhysicalKeyboardConnected(context.resources.configuration))
    }

    override fun onInputDeviceRemoved(deviceId: Int) {
        notifyIfChanged(isPhysicalKeyboardConnected(context.resources.configuration))
    }

    override fun onInputDeviceChanged(deviceId: Int) {
        notifyIfChanged(isPhysicalKeyboardConnected(context.resources.configuration))
    }

    private fun notifyIfChanged(connected: Boolean) {
        if (connected != lastKnownConnected) {
            lastKnownConnected = connected
            onStateChanged(connected)
        }
    }

    fun isPhysicalKeyboardConnected(config: Configuration = context.resources.configuration): Boolean {
        val configHasHardKeyboard =
            config.keyboard == Configuration.KEYBOARD_QWERTY ||
                config.keyboard == Configuration.KEYBOARD_12KEY

        val hasExternalKeyboardDevice = hasRealPhysicalKeyboardDevice()

        // Prefer real InputDevice inspection; fall back to Configuration.keyboard
        // when the system explicitly reports a hard keyboard and it is not hidden.
        if (hasExternalKeyboardDevice) {
            return true
        }
        return configHasHardKeyboard && config.hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO
    }

    private fun hasRealPhysicalKeyboardDevice(): Boolean {
        val deviceIds = InputDevice.getDeviceIds()
        for (id in deviceIds) {
            val device = InputDevice.getDevice(id) ?: continue
            if (device.isVirtual) continue

            val sources = device.sources
            val isKeyboardSource = (sources and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD
            if (!isKeyboardSource) continue

            val keyboardType = device.keyboardType
            if (keyboardType != InputDevice.KEYBOARD_TYPE_ALPHABETIC) continue

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                if (device.isExternal) return true
            } else {
                // Exclude typical built-in/dummy keypad devices on older API levels.
                val name = device.name.lowercase()
                val isDummy = name.contains("gpio") ||
                    name.contains("pmic") ||
                    name.contains("virtual") ||
                    name.contains("qwerty")
                if (!isDummy) return true
            }
        }
        return false
    }
}
