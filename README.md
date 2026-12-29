<p align="center">
  <img src="icon-android-keyboard.svg" alt="KEYBOard Logo" width="128" height="128" />
</p>

# KEYBOard

A lightweight, zero-bloat, open-source Android **Input Method Editor (IME)** designed for tablets and phones with automatic physical keyboard detection, multilingual layouts, and rich built-in productivity tools.

---

## Features

- **Zero Bloat & Privacy-First**
  - Pure Android framework APIs — no external libraries, no telemetry, no cloud AI.
  - Zero sensitive permissions (`INTERNET`, `READ_CONTACTS`, `RECORD_AUDIO`, `READ_EXTERNAL_STORAGE` are not requested).
  - System Light / Dark Mode support with optional custom wallpaper (Crop-to-Fill or Fit Center + adjustable dim overlay & dynamic palette extraction).

- **Physical Keyboard Auto-Hide**
  - Real-time detection of USB OTG and Bluetooth keyboards via `InputManager.InputDeviceListener` and `Configuration.keyboard`.
  - Automatically hides the virtual keyboard when a physical keyboard is connected (can be overridden in Settings).

- **Multilingual Layouts & Spacebar Language Menu**
  - Supports **English (EN)**, **Indonesian (ID)**, **Japanese Romaji → Hiragana (JA)**, **Arabic (AR)**, and **Russian (RU)**.
  - **Long-press the Spacebar** to open the quick Language Switcher menu (including System IME picker).

- **Offline Open-Source Quick Translator (TL)**
  - Live Translate bar above the keyboard supporting **Auto → EN, ID, JA, AR, ES, FR, DE, KO, ZH, JV, SU** 100% offline.
  - Automatically reads text already typed in the active comment/input box so you can translate and replace it in one tap.

- **Categorized Unicode Emoji Picker**
  - 1,500+ Unicode emojis filtered dynamically via `Paint.hasGlyph()` (no missing-glyph boxes).
  - Bottom SVG-style category tabs (Recent, Smileys, People, Nature, Food, Travel, Activities, Objects, Symbols, Flags) with smooth fling scrolling.

- **Smart Input & Productivity Tools**
  - **Number-Only (Numpad):** Automatically switches to Numpad on numeric/phone fields, or open manually from the Menu Grid.
  - **Long-Press Popups:** Hold keys for digits (`1–0`), superscripts/fractions (`¹ ½ ①`), unique Unicode symbols (`★ ✦ ♥ ♪`), and Latin diacritics (`á é ñ ç`).
  - **Speech-to-Text (STT):** Zero-permission voice typing via Android's built-in `RecognizerIntent`.
  - **Text Editing D-Pad:** Circular cursor D-pad with `Select All`, `Copy`, `Paste`, `Delete`, plus optional Spacebar cursor glide (gesture-safe).
  - **Smooth Interactive Resize:** Drag top/bottom/center handles without WindowManager stutter, or test Resize directly inside Settings.
  - **Custom Sound & Vibration:** Choose from 4 click sound styles (`System Click`, `Soft Pop`, `Typewriter`, `Mechanical`), adjustable volume, and 3 vibration strengths.

---

## Project Structure

```text
app/src/main/
├── AndroidManifest.xml
├── res/
│   ├── xml/method.xml                  # IME metadata
│   ├── layout/keyboard_view.xml        # Keyboard wrapper layout
│   ├── layout/activity_settings.xml    # Categorized settings + live preview
│   └── values(-night)/                 # Light & Dark palettes, strings, styles
└── java/com/keyboard/app/
    ├── MinimalKeyboardService.kt       # Core InputMethodService
    ├── HardwareKeyboardMonitor.kt      # Real-time USB/BT keyboard monitor
    ├── KeyboardLayoutView.kt           # Native Canvas rendering & touch handler
    ├── KeyboardIcons.kt                # Pure Canvas SVG-style vector icons
    ├── EmojiData.kt                    # Categorized Unicode emoji dataset
    ├── KeyPopupData.kt                 # Diacritics, digits & unique symbols
    ├── LanguageLayouts.kt              # EN/ID/JA(Romaji)/AR/RU layouts
    ├── TranslateData.kt                # Offline open-source multilingual TL
    ├── SoundFeedback.kt                # Custom click sound & vibration engine
    ├── VoiceInputActivity.kt           # Zero-permission system STT bridge
    └── SettingsActivity.kt             # Multi-page categorized settings + preview
```

---

## Build & Release

### GitHub Actions CI
Every push to `main` (or `v*` tag) automatically builds both `app-debug.apk` and `app-release-unsigned.apk` via `.github/workflows/build.yml`, uploads them as Actions artifacts, and publishes them to **GitHub Releases**.

### Local Build
```bash
./gradlew assembleDebug
```

---

## Manual Setup via ADB

```bash
adb shell ime enable com.keyboard.app/.MinimalKeyboardService
adb shell ime set com.keyboard.app/.MinimalKeyboardService
```
