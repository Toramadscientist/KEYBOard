# Minimal Tablet Keyboard

A lightweight, zero-bloat Android **Input Method Editor (IME)** designed specifically for **Android tablets** with automatic real-time hiding when a physical USB or Bluetooth keyboard is connected.

> Built & vibecoded with **Gemini**.

---

## Features

- **Zero Bloat & Privacy-First**
  - Pure Android framework APIs — no external dependencies, no AndroidX/Material bloat.
  - Zero unnecessary permissions (`INTERNET`, `READ_CONTACTS`, `RECORD_AUDIO`, `READ_EXTERNAL_STORAGE` are not requested).
  - No emoji picker, GIFs, stickers, telemetry, or cloud AI auto-correct.
- **Real-Time Physical Keyboard Auto-Hide**
  - Monitors both `Configuration.keyboard` and `InputManager.InputDeviceListener` (`onInputDeviceAdded` / `onInputDeviceRemoved`).
  - Automatically hides the virtual keyboard (`requestHideSelf(0)` and `onEvaluateInputViewShown() = false`) whenever a physical USB/Bluetooth keyboard is connected, with no leftover toolbar or empty strip.
  - Includes an emergency override toggle (`auto_hide_on_physical_keyboard`) in **Settings**.
- **Gboard-Like Minimalist UI**
  - Flat, rounded keys with subtle elevation shadows and a blue accent `ENTER` key.
  - Automatically follows system **Light / Dark Mode**.
  - Centered tablet-ergonomic layout so keys don't over-stretch on wide screens.
- **Special Keys & Symbol Layers**
  - Full QWERTY + number row (`1–0`), `TAB`, `SHIFT`, `DEL` (with safe key repeat), `ENTER`, `SPACE`, and `←` / `→` arrow keys.
  - `?123` layer: `@ # $ _ & - + ( ) / * " ' : ; ! ? \ = ~ ` | % ^ < > [ ]`
  - `=\<` layer: `€ £ ¥ ¢ ° ÷ × § • √ { } [ ] © ® ™ ✓ π — – « » ¿ ¡ ± ≠ ≈`
- **Resizable Height**
  - Adjustable keyboard height slider (**75% – 145%**) in **Settings**.

---

## Project Structure

```text
app/src/main/
├── AndroidManifest.xml
├── res/
│   ├── xml/method.xml                  # IME metadata
│   ├── layout/keyboard_view.xml        # Keyboard wrapper layout
│   ├── layout/activity_settings.xml    # Minimal settings screen
│   ├── values/colors.xml               # Light mode palette
│   ├── values-night/colors.xml         # Dark mode palette
│   ├── values/strings.xml
│   └── values/styles.xml
└── java/com/minimal/tabletkeyboard/
    ├── MinimalKeyboardService.kt       # Core InputMethodService
    ├── HardwareKeyboardMonitor.kt      # Real-time USB/BT keyboard monitor
    ├── KeyboardLayoutView.kt           # Native Canvas rendering & touch handler
    └── SettingsActivity.kt             # Auto-hide toggle & height resize slider
```

---

## Build

### GitHub Actions (Recommended)
Every push to `main` automatically builds a debug APK via `.github/workflows/build.yml`. Download it from the **Actions** tab → latest run → **Artifacts** (`minimal-tablet-keyboard-debug-apk`).

### Local Build
```bash
./gradlew assembleDebug
```

---

## Manual Setup via ADB

```bash
adb shell ime enable com.minimal.tabletkeyboard/.MinimalKeyboardService
adb shell ime set com.minimal.tabletkeyboard/.MinimalKeyboardService
```

---

*Vibecoded with Gemini.*
