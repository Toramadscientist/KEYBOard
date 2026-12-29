<p align="center">
  <img src="icon-android-keyboard.svg" alt="KEYBOard Logo" width="112" height="112" />
</p>

<h1 align="center">KEYBOard</h1>

<p align="center">
  Lightweight, zero-bloat, open-source Android IME for phones and tablets with automatic physical keyboard detection, offline translation, and built-in productivity tools.
</p>

<p align="center">
  <a href="#features">Features</a> •
  <a href="#project-structure">Project Structure</a> •
  <a href="#build--setup">Build & Setup</a> •
  <a href="#license">License</a>
</p>

---

## Features

- **Privacy-First & Zero Bloat** — Pure Android framework APIs with no external libraries, telemetry, or cloud AI. Requests zero sensitive permissions (`INTERNET`, `READ_CONTACTS`, `RECORD_AUDIO`, `READ_EXTERNAL_STORAGE`).
- **Physical Keyboard Auto-Hide** — Detects USB OTG and Bluetooth keyboards in real time via `InputManager` and automatically hides the virtual keyboard (configurable in Settings).
- **Multilingual Layouts** — Supports **EN**, **ID**, **JA (Romaji → Hiragana)**, **AR**, and **RU**. Long-press the **Spacebar** for quick switching or the system IME picker.
- **Offline Quick Translator** — Live toolbar supporting **Auto → EN, ID, JA, AR, ES, FR, DE, KO, ZH, JV, SU** 100% offline. Reads and replaces text directly inside the active input field.
- **Unicode Emoji Picker** — 1,500+ emojis filtered dynamically via `Paint.hasGlyph()` to prevent missing boxes, organized into 10 SVG-style category tabs.
- **Smart Input & Customization**
  - **Auto Numpad** — Triggers on numeric/phone fields or manually from the Menu Grid.
  - **Long-Press Popups** — Quick access to digits, fractions, superscripts, symbols, and Latin diacritics.
  - **Text Editing D-Pad** — Built-in `Select All`, `Copy`, `Paste`, `Delete`, plus optional Spacebar cursor glide.
  - **Interactive Resize** — Smooth drag handles directly on the keyboard or inside Settings.
  - **Themes & Audio** — Light/Dark mode, optional custom wallpaper with dynamic palette extraction, 4 click sound profiles, and 3 vibration levels.

---

## Project Structure

```text
app/src/main/
├── AndroidManifest.xml
├── res/
│   ├── xml/method.xml                 # IME metadata
│   ├── layout/                        # Keyboard & settings layouts
│   └── values(-night)/                # Light/dark themes, strings & styles
└── java/com/keyboard/app/
    ├── MinimalKeyboardService.kt      # Core InputMethodService
    ├── HardwareKeyboardMonitor.kt     # USB/BT keyboard detection
    ├── KeyboardLayoutView.kt          # Canvas rendering & touch handler
    ├── KeyboardIcons.kt               # Vector-style Canvas icons
    ├── EmojiData.kt                   # Categorized emoji dataset
    ├── KeyPopupData.kt                # Diacritics, digits & symbols
    ├── LanguageLayouts.kt             # Multilingual keymaps
    ├── TranslateData.kt               # Offline translator engine
    ├── SoundFeedback.kt               # Audio & haptic feedback
    └── SettingsActivity.kt            # Settings UI & live preview
```

---

## Build & Setup

### GitHub Actions CI
Pushing to `main` (or a `v*` tag) triggers `.github/workflows/build.yml` to build `app-debug.apk` and `app-release-unsigned.apk`, upload artifacts, and publish them to **GitHub Releases**.

### Local Build
```bash
./gradlew assembleDebug
```

### Enable via ADB
```bash
adb shell ime enable com.keyboard.app/.MinimalKeyboardService
adb shell ime set com.keyboard.app/.MinimalKeyboardService
```

---

## License

This project is licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see the [LICENSE](LICENSE) file for details.
