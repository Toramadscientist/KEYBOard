package com.keyboard.app

import android.animation.ValueAnimator
import android.content.ClipboardManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.util.SparseArray
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.OverScroller
import java.io.File
import kotlin.math.abs

/**
 * Lightweight native Canvas keyboard with:
 * - Pure Canvas SVG-style vector icons (KeyboardIcons)
 * - Smooth animated interactive resize overlay
 * - Long-press character & Latin diacritic popup selector
 * - Categorized open-source Unicode emoji picker with fling scroll & recents
 * - Offline open-source ID <-> EN quick translator (TL)
 * - Spacebar cursor glide & Cursor/Edit pad
 */
class KeyboardLayoutView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    interface KeyboardListener {
        fun onText(text: String)
        fun onDelete()
        fun onKeyEvent(keyCode: Int)
        fun onContextAction(actionId: Int) {}
        fun onCommitReplace(deleteCount: Int, text: String) {}
        fun onResizeFinished(heightScale: Float, bottomOffsetDp: Float) {}
        fun onOpenSettings() {}
    }

    private enum class KeyboardMode {
        ALPHA, SYMBOLS_1, SYMBOLS_2, EMOJI, CLIPBOARD, TRANSLATE, EDIT
    }

    private enum class KeyAction {
        TEXT, SHIFT, BACKSPACE, ENTER, SPACE, KEY_EVENT, MODE_SYMBOLS_1, MODE_SYMBOLS_2, MODE_ALPHA, MODE_EMOJI
    }

    private enum class DragTarget {
        NONE, TOP_HANDLE, BOTTOM_HANDLE, CENTER_HANDLE
    }

    private data class KeySpec(
        val label: String,
        val output: String? = null,
        val hint: String? = null,
        val action: KeyAction = KeyAction.TEXT,
        val weight: Float = 1f,
        val isSpecial: Boolean = false,
        val isPill: Boolean = false,
        val repeatable: Boolean = false,
        val keyCode: Int = KeyEvent.KEYCODE_UNKNOWN,
        val bounds: RectF = RectF()
    )

    var listener: KeyboardListener? = null

    var heightScale: Float = 1.0f
        set(value) {
            val clamped = value.coerceIn(MIN_HEIGHT_SCALE, MAX_HEIGHT_SCALE)
            if (field != clamped) {
                field = clamped
                if (width > 0 && height > 0 && isResizeMode) {
                    computeResizeBounds(width.toFloat(), height.toFloat())
                }
                requestLayout()
                invalidate()
            }
        }

    var bottomOffsetDp: Float = 0f
        set(value) {
            val clamped = value.coerceIn(MIN_BOTTOM_OFFSET_DP, MAX_BOTTOM_OFFSET_DP)
            if (field != clamped) {
                field = clamped
                if (width > 0 && height > 0 && isResizeMode) {
                    computeResizeBounds(width.toFloat(), height.toFloat())
                }
                requestLayout()
                invalidate()
            }
        }

    private enum class ShiftState {
        OFF, SHIFTED, CAPS_LOCK
    }

    private var mode = KeyboardMode.ALPHA
    private var shiftState = ShiftState.OFF
    private var lastShiftTapTimeMs = 0L
    private var isToolbarExpanded = false

    // Multitouch: track each active pointer independently
    private val activePointers = SparseArray<KeySpec>()
    private val longPressTriggeredPointers = SparseArray<Boolean>()
    private val shiftPointers = HashSet<Int>()
    private var repeatPointerId = MotionEvent.INVALID_POINTER_ID

    // Long-press diacritic / number popup state
    private var popupPointerId = MotionEvent.INVALID_POINTER_ID
    private var popupKey: KeySpec? = null
    private var popupVariants: List<String> = emptyList()
    private var popupSelectedIndex = 0
    private val popupRect = RectF()
    private val popupItemRects = mutableListOf<RectF>()

    // Spacebar cursor glide state
    private var spaceGlidePointerId = MotionEvent.INVALID_POINTER_ID
    private var spaceGlideLastX = 0f
    private var spaceGlideActive = false

    // Top bar hit areas
    private val gearBtnRect = RectF()
    private val clipboardBtnRect = RectF()
    private val emojiBtnRect = RectF()
    private val translateBtnRect = RectF()
    private val editBtnRect = RectF()
    private val toolbarResizeBtnRect = RectF()
    private val toolbarPrefsBtnRect = RectF()

    // Lightweight in-memory clipboard history
    private val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    private val clipboardHistory = mutableListOf<String>()
    private val clipboardItemRects = mutableListOf<RectF>()
    private val clipboardBackRect = RectF()
    private val clipboardClearRect = RectF()

    // Offline open-source Translate (TL) state
    private var tlDirection = TranslateData.Direction.ID_TO_EN
    private var tlInputText = ""
    private var tlOutputText = ""
    private val tlDirBtnRect = RectF()
    private val tlPasteBtnRect = RectF()
    private val tlInsertBtnRect = RectF()
    private val tlBackBtnRect = RectF()
    private val tlClearBtnRect = RectF()
    private val tlPhraseRects = mutableListOf<RectF>()

    // Edit / Cursor pad state
    private data class EditAction(val label: String, val keyCode: Int = 0, val contextAction: Int = 0, val rect: RectF = RectF())
    private val editButtons = mutableListOf<EditAction>()
    private val editBackRect = RectF()
    private var pressedEditIndex = -1

    // Resize overlay state & smooth animators
    private var isResizeMode = false
    private var resizeAnimProgress = 0f
    private var resizeAnimator: ValueAnimator? = null
    private var resetAnimator: ValueAnimator? = null
    private var dragTarget = DragTarget.NONE
    private var dragStartY = 0f
    private var dragStartScale = 1.0f
    private var dragStartBottomDp = 0f
    private var resizePressedBtn = 0 // 0=none, 1=reset, 2=done

    private val borderRect = RectF()
    private val topHandleRect = RectF()
    private val bottomHandleRect = RectF()
    private val resetBtnRect = RectF()
    private val doneBtnRect = RectF()
    private val centerIconRect = RectF()

    // Custom wallpaper photo + dynamically extracted palette
    private var wallpaperBitmap: Bitmap? = null
    private val wallpaperDstRect = RectF()
    private var lastWallpaperModified: Long = -1L
    private var hasDynamicPalette = false
    private var dynKeyColor = 0
    private var dynSpecialColor = 0
    private var dynPressedColor = 0
    private var dynActiveColor = 0
    private var dynAccentColor = 0

    private val handler = Handler(Looper.getMainLooper())
    private var repeatRunnable: Runnable? = null
    private val longPressRunnables = SparseArray<Runnable>()

    private val density = resources.displayMetrics.density
    private val scaledDensity = resources.displayMetrics.scaledDensity
    private val keyGapX = 3.5f * density
    private val keyGapY = 6.5f * density
    private val cornerRadiusPx = 10f * density
    private val sidePaddingPx = 3f * density
    private val topBarHeightPx = 38f * density
    private val topPaddingPx = topBarHeightPx + 6f * density
    private val baseBottomPaddingPx = 30f * density
    private val borderCornerPx = 24f * density
    private val borderStrokePx = 2.5f * density

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = borderStrokePx
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }
    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.RIGHT
        textSize = 11f * scaledDensity
    }

    private val primaryTextSizePx = 21f * scaledDensity
    private val secondaryTextSizePx = 14.5f * scaledDensity
    private val spaceTextSizePx = 13.5f * scaledDensity
    private val barTextSizePx = 13f * scaledDensity

    private val colorBg = context.getColor(R.color.kb_background)
    private val colorKey = context.getColor(R.color.kb_key_bg)
    private val colorSpecial = context.getColor(R.color.kb_key_special_bg)
    private val colorPressed = context.getColor(R.color.kb_key_pressed_bg)
    private val colorActive = context.getColor(R.color.kb_key_active_bg)
    private val colorText = context.getColor(R.color.kb_key_text)
    private val colorHint = context.getColor(R.color.kb_key_hint_text)
    private val colorActiveText = context.getColor(R.color.kb_key_active_text)
    private val colorResizeAccent = context.getColor(R.color.kb_resize_accent)
    private val colorResizeOverlay = context.getColor(R.color.kb_resize_overlay)
    private val colorResizeBtnBg = context.getColor(R.color.kb_resize_btn_bg)
    private val colorResizeBtnText = context.getColor(R.color.kb_resize_btn_text)

    // Clean 4-row layout: rectangular rounded keys (no circular pills) + dedicated Emoji key
    private val alphaRows: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("q", "q", hint = "1"), KeySpec("w", "w", hint = "2"),
            KeySpec("e", "e", hint = "3"), KeySpec("r", "r", hint = "4"),
            KeySpec("t", "t", hint = "5"), KeySpec("y", "y", hint = "6"),
            KeySpec("u", "u", hint = "7"), KeySpec("i", "i", hint = "8"),
            KeySpec("o", "o", hint = "9"), KeySpec("p", "p", hint = "0")
        ),
        listOf(
            KeySpec("a", "a"), KeySpec("s", "s"), KeySpec("d", "d"),
            KeySpec("f", "f"), KeySpec("g", "g"), KeySpec("h", "h"),
            KeySpec("j", "j"), KeySpec("k", "k"), KeySpec("l", "l")
        ),
        listOf(
            KeySpec("SHIFT", action = KeyAction.SHIFT, weight = 1.45f, isSpecial = true),
            KeySpec("z", "z"), KeySpec("x", "x"), KeySpec("c", "c"),
            KeySpec("v", "v"), KeySpec("b", "b"), KeySpec("n", "n"),
            KeySpec("m", "m"),
            KeySpec("DEL", action = KeyAction.BACKSPACE, weight = 1.45f, isSpecial = true, repeatable = true)
        ),
        listOf(
            KeySpec("?123", action = KeyAction.MODE_SYMBOLS_1, weight = 1.4f, isSpecial = true),
            KeySpec("EMOJI", action = KeyAction.MODE_EMOJI, weight = 1.0f, isSpecial = true),
            KeySpec(",", ",", weight = 0.85f, isSpecial = true),
            KeySpec("KEYBOard", " ", action = KeyAction.SPACE, weight = 4.2f),
            KeySpec(".", ".", weight = 0.85f, isSpecial = true),
            KeySpec("ENTER", action = KeyAction.ENTER, weight = 1.4f, isSpecial = true)
        )
    )

    private val symbols1Rows: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("1", "1"), KeySpec("2", "2"), KeySpec("3", "3"),
            KeySpec("4", "4"), KeySpec("5", "5"), KeySpec("6", "6"),
            KeySpec("7", "7"), KeySpec("8", "8"), KeySpec("9", "9"),
            KeySpec("0", "0")
        ),
        listOf(
            KeySpec("@", "@"), KeySpec("#", "#"), KeySpec("$", "$"),
            KeySpec("_", "_"), KeySpec("&", "&"), KeySpec("-", "-"),
            KeySpec("+", "+"), KeySpec("(", "("), KeySpec(")", ")"),
            KeySpec("/", "/")
        ),
        listOf(
            KeySpec("=\\<", action = KeyAction.MODE_SYMBOLS_2, weight = 1.45f, isSpecial = true),
            KeySpec("*", "*"), KeySpec("\"", "\""), KeySpec("'", "'"),
            KeySpec(":", ":"), KeySpec(";", ";"), KeySpec("!", "!"),
            KeySpec("?", "?"),
            KeySpec("DEL", action = KeyAction.BACKSPACE, weight = 1.45f, isSpecial = true, repeatable = true)
        ),
        listOf(
            KeySpec("ABC", action = KeyAction.MODE_ALPHA, weight = 1.4f, isSpecial = true),
            KeySpec("EMOJI", action = KeyAction.MODE_EMOJI, weight = 1.0f, isSpecial = true),
            KeySpec(",", ",", weight = 0.85f, isSpecial = true),
            KeySpec("=  ~  %", " ", action = KeyAction.SPACE, weight = 4.2f),
            KeySpec(".", ".", weight = 0.85f, isSpecial = true),
            KeySpec("ENTER", action = KeyAction.ENTER, weight = 1.4f, isSpecial = true)
        )
    )

    private val symbols2Rows: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("~", "~"), KeySpec("`", "`"), KeySpec("|", "|"),
            KeySpec("•", "•"), KeySpec("√", "√"), KeySpec("π", "π"),
            KeySpec("÷", "÷"), KeySpec("×", "×"), KeySpec("§", "§"),
            KeySpec("Δ", "Δ")
        ),
        listOf(
            KeySpec("£", "£"), KeySpec("¢", "¢"), KeySpec("€", "€"),
            KeySpec("¥", "¥"), KeySpec("^", "^"), KeySpec("°", "°"),
            KeySpec("=", "="), KeySpec("{", "{"), KeySpec("}", "}"),
            KeySpec("\\", "\\")
        ),
        listOf(
            KeySpec("?123", action = KeyAction.MODE_SYMBOLS_1, weight = 1.45f, isSpecial = true),
            KeySpec("%", "%"), KeySpec("©", "©"), KeySpec("®", "®"),
            KeySpec("™", "™"), KeySpec("✓", "✓"), KeySpec("[", "["),
            KeySpec("]", "]"),
            KeySpec("DEL", action = KeyAction.BACKSPACE, weight = 1.45f, isSpecial = true, repeatable = true)
        ),
        listOf(
            KeySpec("ABC", action = KeyAction.MODE_ALPHA, weight = 1.4f, isSpecial = true),
            KeySpec("EMOJI", action = KeyAction.MODE_EMOJI, weight = 1.0f, isSpecial = true),
            KeySpec("<", "<", weight = 0.85f, isSpecial = true),
            KeySpec("KEYBOard", " ", action = KeyAction.SPACE, weight = 4.2f),
            KeySpec(">", ">", weight = 0.85f, isSpecial = true),
            KeySpec("ENTER", action = KeyAction.ENTER, weight = 1.4f, isSpecial = true)
        )
    )

    // Categorized open-source Unicode Emoji state with fling scrolling
    private val emojiCategories = EmojiData.Category.values()
    private var currentEmojiCategory = EmojiData.Category.SMILEYS
    private var currentEmojiList: List<String> = emptyList()
    private val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }
    private val emojiTabRects = Array(EmojiData.Category.values().size) { RectF() }
    private val emojiCategoryBarRect = RectF()
    private var emojiScrollY = 0f
    private var emojiMaxScrollY = 0f
    private var emojiDragStartY = 0f
    private var emojiDragStartScroll = 0f
    private var emojiIsScrolling = false
    private var emojiTouchInArea = false
    private var emojiPressedIndex = -1
    private var emojiPressedFooterBtn = 0 // 0=none, 1=back, 2=del
    private var emojiCols = 10
    private val emojiBackRect = RectF()
    private val emojiDelRect = RectF()
    private val emojiAreaRect = RectF()
    private val emojiScroller = OverScroller(context)
    private var velocityTracker: VelocityTracker? = null

    private fun loadEmojiCategory(category: EmojiData.Category) {
        emojiScroller.abortAnimation()
        currentEmojiCategory = category
        currentEmojiList = EmojiData.getEmojis(context, category, emojiPaint)
        emojiScrollY = 0f
        emojiPressedIndex = -1
        updateEmojiScrollBounds()
    }

    private fun updateEmojiScrollBounds() {
        if (emojiAreaRect.width() <= 0f) return
        emojiCols = if (emojiAreaRect.width() > 600f * density) 12 else 10
        val cellSize = emojiAreaRect.width() / emojiCols
        val rows = (currentEmojiList.size + emojiCols - 1) / emojiCols
        val contentH = rows * cellSize
        emojiMaxScrollY = (contentH - emojiAreaRect.height()).coerceAtLeast(0f)
        emojiScrollY = emojiScrollY.coerceIn(0f, emojiMaxScrollY)
    }

    private fun currentRows(): List<List<KeySpec>> = when (mode) {
        KeyboardMode.ALPHA -> alphaRows
        KeyboardMode.SYMBOLS_1 -> symbols1Rows
        KeyboardMode.SYMBOLS_2 -> symbols2Rows
        else -> alphaRows
    }

    private fun refreshClipboardHistory() {
        val clip = clipboardManager.primaryClip ?: return
        if (clip.itemCount == 0) return
        val text = clip.getItemAt(0).coerceToText(context)?.toString()?.trim() ?: return
        if (text.isNotEmpty() && !clipboardHistory.contains(text)) {
            clipboardHistory.add(0, text)
            if (clipboardHistory.size > 6) {
                clipboardHistory.removeAt(clipboardHistory.lastIndex)
            }
        }
    }

    private fun refreshTranslateFromClipboard() {
        val clip = clipboardManager.primaryClip
        val text = if (clip != null && clip.itemCount > 0) {
            clip.getItemAt(0).coerceToText(context)?.toString()?.trim().orEmpty()
        } else ""
        if (text.isNotEmpty() && tlInputText.isEmpty()) {
            tlInputText = text.take(80)
        }
        tlOutputText = TranslateData.translate(tlInputText, tlDirection)
    }

    fun reloadWallpaper() {
        val file = File(context.filesDir, WALLPAPER_FILE_NAME)
        if (!file.exists()) {
            wallpaperBitmap = null
            lastWallpaperModified = -1L
            hasDynamicPalette = false
            invalidate()
            return
        }
        val modified = file.lastModified()
        if (modified == lastWallpaperModified && wallpaperBitmap != null) return

        val bmp = BitmapFactory.decodeFile(file.absolutePath)
        wallpaperBitmap = bmp
        lastWallpaperModified = modified
        if (bmp != null) {
            extractDynamicPalette(bmp)
        } else {
            hasDynamicPalette = false
        }
        invalidate()
    }

    private fun extractDynamicPalette(source: Bitmap) {
        val sample = Bitmap.createScaledBitmap(source, 8, 8, true)
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        val count = sample.width * sample.height
        for (y in 0 until sample.height) {
            for (x in 0 until sample.width) {
                val pixel = sample.getPixel(x, y)
                rSum += Color.red(pixel)
                gSum += Color.green(pixel)
                bSum += Color.blue(pixel)
            }
        }
        if (sample !== source) sample.recycle()

        val avgColor = Color.rgb((rSum / count).toInt(), (gSum / count).toInt(), (bSum / count).toInt())
        val hsv = FloatArray(3)
        Color.colorToHSV(avgColor, hsv)
        val hue = hsv[0]
        val sat = hsv[1].coerceIn(0.15f, 0.55f)

        val isDarkMode = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        if (isDarkMode) {
            dynKeyColor = Color.HSVToColor(0xCC, floatArrayOf(hue, (sat * 0.65f).coerceAtMost(0.4f), 0.22f))
            dynSpecialColor = Color.HSVToColor(0xD8, floatArrayOf(hue, sat, 0.32f))
            dynPressedColor = Color.HSVToColor(0xEE, floatArrayOf(hue, sat, 0.46f))
            dynActiveColor = Color.HSVToColor(0xF0, floatArrayOf(hue, (sat * 1.15f).coerceAtMost(0.7f), 0.58f))
            dynAccentColor = Color.HSVToColor(floatArrayOf(hue, (sat * 1.1f).coerceAtMost(0.65f), 0.78f))
        } else {
            dynKeyColor = Color.HSVToColor(0xD8, floatArrayOf(hue, (sat * 0.25f).coerceAtMost(0.18f), 0.97f))
            dynSpecialColor = Color.HSVToColor(0xE0, floatArrayOf(hue, (sat * 0.45f).coerceAtMost(0.32f), 0.87f))
            dynPressedColor = Color.HSVToColor(0xF0, floatArrayOf(hue, (sat * 0.6f).coerceAtMost(0.42f), 0.76f))
            dynActiveColor = Color.HSVToColor(0xF0, floatArrayOf(hue, (sat * 1.1f).coerceAtMost(0.7f), 0.62f))
            dynAccentColor = Color.HSVToColor(floatArrayOf(hue, (sat * 1.1f).coerceAtMost(0.7f), 0.52f))
        }
        hasDynamicPalette = true
    }

    fun enterResizeMode() {
        stopKeyRepeat()
        cancelAllLongPresses()
        clearPopup()
        activePointers.clear()
        longPressTriggeredPointers.clear()
        shiftPointers.clear()
        isToolbarExpanded = false
        isResizeMode = true
        dragTarget = DragTarget.NONE
        resizePressedBtn = 0
        if (width > 0 && height > 0) {
            computeResizeBounds(width.toFloat(), height.toFloat())
        }
        animateResizeOverlay(1f)
    }

    fun exitResizeMode() {
        if (!isResizeMode) return
        resizeAnimator?.cancel()
        resetAnimator?.cancel()
        isResizeMode = false
        resizeAnimProgress = 0f
        dragTarget = DragTarget.NONE
        resizePressedBtn = 0
        invalidate()
    }

    private fun animateResizeOverlay(target: Float, onEnd: (() -> Unit)? = null) {
        resizeAnimator?.cancel()
        resizeAnimator = ValueAnimator.ofFloat(resizeAnimProgress, target).apply {
            duration = 180L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                resizeAnimProgress = anim.animatedValue as Float
                invalidate()
            }
            if (onEnd != null) {
                addListener(object : android.animation.AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: android.animation.Animator) {
                        onEnd()
                    }
                })
            }
            start()
        }
    }

    private fun animateResetResize() {
        resetAnimator?.cancel()
        val startScale = heightScale
        val startOffset = bottomOffsetDp
        resetAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 220L
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { anim ->
                val t = anim.animatedValue as Float
                heightScale = startScale + (1.0f - startScale) * t
                bottomOffsetDp = startOffset + (0f - startOffset) * t
            }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    heightScale = 1.0f
                    bottomOffsetDp = 0f
                    listener?.onResizeFinished(heightScale, bottomOffsetDp)
                }
            })
            start()
        }
    }

    override fun computeScroll() {
        if (mode == KeyboardMode.EMOJI && emojiScroller.computeScrollOffset()) {
            emojiScrollY = emojiScroller.currY.toFloat().coerceIn(0f, emojiMaxScrollY)
            postInvalidateOnAnimation()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val baseRowHeightDp = if (isLandscape) 52f else 66f
        val rowHeightPx = baseRowHeightDp * heightScale * density
        val rowCount = 4
        val bottomPad = baseBottomPaddingPx + bottomOffsetDp * density
        val desiredHeight = (rowCount * rowHeightPx + (rowCount - 1) * keyGapY + topPaddingPx + bottomPad).toInt()
        setMeasuredDimension(width, resolveSize(desiredHeight, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        val w = width.toFloat()
        val h = height.toFloat()
        wallpaperDstRect.set(0f, 0f, w, h)
        computeTopBarBounds()
        computeBoundsFor(alphaRows, w, h)
        computeBoundsFor(symbols1Rows, w, h)
        computeBoundsFor(symbols2Rows, w, h)
        computeEmojiBounds(w, h)
        computeClipboardBounds(w, h)
        computeTranslateBounds(w, h)
        computeEditBounds(w, h)
        computeResizeBounds(w, h)
    }

    private fun computeTopBarBounds() {
        val pad = 8f * density
        val btnH = 28f * density
        val top = (topBarHeightPx - btnH) / 2f + 2f * density
        val iconSize = 32f * density
        val gap = 6f * density

        gearBtnRect.set(pad, top, pad + iconSize, top + btnH)
        clipboardBtnRect.set(gearBtnRect.right + gap, top, gearBtnRect.right + gap + iconSize, top + btnH)
        emojiBtnRect.set(clipboardBtnRect.right + gap, top, clipboardBtnRect.right + gap + iconSize, top + btnH)
        translateBtnRect.set(emojiBtnRect.right + gap, top, emojiBtnRect.right + gap + iconSize, top + btnH)
        editBtnRect.set(translateBtnRect.right + gap, top, translateBtnRect.right + gap + iconSize, top + btnH)

        val resizeW = 78f * density
        val prefsW = 92f * density
        toolbarResizeBtnRect.set(editBtnRect.right + gap, top, editBtnRect.right + gap + resizeW, top + btnH)
        toolbarPrefsBtnRect.set(toolbarResizeBtnRect.right + gap, top, toolbarResizeBtnRect.right + gap + prefsW, top + btnH)
    }

    private fun computeEmojiBounds(totalWidth: Float, totalHeight: Float) {
        val pad = 8f * density
        val bottomPad = baseBottomPaddingPx + bottomOffsetDp * density
        val footerH = 38f * density
        val footerTop = totalHeight - bottomPad - footerH
        val btnW = 84f * density

        // Category bar at the top of emoji panel (below top utility bar)
        val tabBarH = 34f * density
        emojiCategoryBarRect.set(pad, topPaddingPx, totalWidth - pad, topPaddingPx + tabBarH)
        val tabW = emojiCategoryBarRect.width() / emojiCategories.size
        for (i in emojiCategories.indices) {
            val left = emojiCategoryBarRect.left + i * tabW
            emojiTabRects[i].set(left, emojiCategoryBarRect.top, left + tabW, emojiCategoryBarRect.bottom)
        }

        // Clean footer: ABC on left, status in center, Backspace on right
        emojiBackRect.set(pad, footerTop, pad + btnW, footerTop + footerH)
        emojiDelRect.set(totalWidth - pad - btnW, footerTop, totalWidth - pad, footerTop + footerH)

        emojiAreaRect.set(pad, emojiCategoryBarRect.bottom + 4f * density, totalWidth - pad, footerTop - 6f * density)
        if (currentEmojiList.isEmpty()) {
            loadEmojiCategory(currentEmojiCategory)
        } else {
            updateEmojiScrollBounds()
        }
    }

    private fun computeClipboardBounds(totalWidth: Float, totalHeight: Float) {
        clipboardItemRects.clear()
        val pad = 10f * density
        val bottomPad = baseBottomPaddingPx + bottomOffsetDp * density
        val footerH = 38f * density
        val footerTop = totalHeight - bottomPad - footerH
        val btnW = 88f * density
        clipboardBackRect.set(pad, footerTop, pad + btnW, footerTop + footerH)
        clipboardClearRect.set(totalWidth - pad - btnW, footerTop, totalWidth - pad, footerTop + footerH)

        val listTop = topPaddingPx + 4f * density
        val listBottom = footerTop - 8f * density
        val cols = 2
        val rows = 3
        val gap = 8f * density
        val cellW = (totalWidth - pad * 2 - gap * (cols - 1)) / cols
        val cellH = ((listBottom - listTop - gap * (rows - 1)) / rows).coerceAtLeast(36f * density)

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val left = pad + c * (cellW + gap)
                val top = listTop + r * (cellH + gap)
                clipboardItemRects.add(RectF(left, top, left + cellW, top + cellH))
            }
        }
    }

    private fun computeTranslateBounds(totalWidth: Float, totalHeight: Float) {
        tlPhraseRects.clear()
        val pad = 10f * density
        val bottomPad = baseBottomPaddingPx + bottomOffsetDp * density
        val footerH = 38f * density
        val footerTop = totalHeight - bottomPad - footerH
        val btnW = 84f * density

        val headerH = 34f * density
        val headerTop = topPaddingPx + 2f * density
        tlDirBtnRect.set(pad, headerTop, pad + 94f * density, headerTop + headerH)
        tlPasteBtnRect.set(tlDirBtnRect.right + 8f * density, headerTop, tlDirBtnRect.right + 96f * density, headerTop + headerH)
        tlClearBtnRect.set(totalWidth - pad - 72f * density, headerTop, totalWidth - pad, headerTop + headerH)

        tlBackBtnRect.set(pad, footerTop, pad + btnW, footerTop + footerH)
        tlInsertBtnRect.set(totalWidth - pad - 110f * density, footerTop, totalWidth - pad, footerTop + footerH)

        // Quick phrase chips
        val phrasesTop = headerTop + headerH + 64f * density
        val phrasesBottom = footerTop - 8f * density
        val cols = 2
        val rows = 3
        val gap = 6f * density
        val cellW = (totalWidth - pad * 2 - gap * (cols - 1)) / cols
        val availH = (phrasesBottom - phrasesTop).coerceAtLeast(90f * density)
        val cellH = ((availH - gap * (rows - 1)) / rows).coerceAtLeast(28f * density)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val left = pad + c * (cellW + gap)
                val top = phrasesTop + r * (cellH + gap)
                tlPhraseRects.add(RectF(left, top, left + cellW, top + cellH))
            }
        }
    }

    private fun computeEditBounds(totalWidth: Float, totalHeight: Float) {
        editButtons.clear()
        val pad = 10f * density
        val bottomPad = baseBottomPaddingPx + bottomOffsetDp * density
        val footerH = 38f * density
        val footerTop = totalHeight - bottomPad - footerH
        editBackRect.set(pad, footerTop, pad + 84f * density, footerTop + footerH)

        val gridTop = topPaddingPx + 4f * density
        val gridBottom = footerTop - 8f * density
        val cols = 4
        val rows = 3
        val gap = 8f * density
        val cellW = (totalWidth - pad * 2 - gap * (cols - 1)) / cols
        val cellH = ((gridBottom - gridTop - gap * (rows - 1)) / rows).coerceAtLeast(36f * density)

        val items = listOf(
            Triple("⇤ Home", KeyEvent.KEYCODE_MOVE_HOME, 0),
            Triple("▲ Up", KeyEvent.KEYCODE_DPAD_UP, 0),
            Triple("⇥ End", KeyEvent.KEYCODE_MOVE_END, 0),
            Triple("Select All", 0, android.R.id.selectAll),
            Triple("◀ Left", KeyEvent.KEYCODE_DPAD_LEFT, 0),
            Triple("▼ Down", KeyEvent.KEYCODE_DPAD_DOWN, 0),
            Triple("▶ Right", KeyEvent.KEYCODE_DPAD_RIGHT, 0),
            Triple("Copy", 0, android.R.id.copy),
            Triple("Cut", 0, android.R.id.cut),
            Triple("Paste", 0, android.R.id.paste),
            Triple("Undo", 0, android.R.id.undo),
            Triple("⌫ Del", KeyEvent.KEYCODE_DEL, 0)
        )

        for (idx in items.indices) {
            val r = idx / cols
            val c = idx % cols
            val left = pad + c * (cellW + gap)
            val top = gridTop + r * (cellH + gap)
            val (label, kc, ctxAct) = items[idx]
            editButtons.add(EditAction(label, kc, ctxAct, RectF(left, top, left + cellW, top + cellH)))
        }
    }

    private fun computeBoundsFor(rows: List<List<KeySpec>>, totalWidth: Float, totalHeight: Float) {
        val maxKeyboardWidthPx = 1080f * density
        val usableWidth = minOf(totalWidth - sidePaddingPx * 2, maxKeyboardWidthPx)
        val startOffsetX = (totalWidth - usableWidth) / 2f

        val bottomPad = baseBottomPaddingPx + bottomOffsetDp * density
        val rowCount = rows.size
        val usableHeight = totalHeight - topPaddingPx - bottomPad - keyGapY * (rowCount - 1)
        val rowHeight = (usableHeight / rowCount).coerceAtLeast(24f * density)

        for (r in rows.indices) {
            val row = rows[r]
            val rowInset = if (r == 1 && rows === alphaRows) usableWidth * 0.025f else 0f
            val rowWidth = usableWidth - rowInset * 2
            val totalWeight = row.sumOf { it.weight.toDouble() }.toFloat()
            val rowGaps = keyGapX * (row.size - 1)
            val availableRowWidth = rowWidth - rowGaps

            var x = startOffsetX + rowInset
            val y = topPaddingPx + r * (rowHeight + keyGapY)
            for (key in row) {
                val keyWidth = availableRowWidth * (key.weight / totalWeight)
                key.bounds.set(x, y, x + keyWidth, y + rowHeight)
                x += keyWidth + keyGapX
            }
        }
    }

    private fun computeResizeBounds(totalWidth: Float, totalHeight: Float) {
        val inset = 4f * density
        val bottomPad = bottomOffsetDp * density
        val frameBottom = (totalHeight - bottomPad - inset).coerceAtLeast(inset + 80f * density)
        borderRect.set(inset, inset, totalWidth - inset, frameBottom)

        val handleW = 46f * density
        val handleH = 5f * density
        val cx = borderRect.centerX()
        topHandleRect.set(cx - handleW / 2f, borderRect.top + 8f * density, cx + handleW / 2f, borderRect.top + 8f * density + handleH)
        bottomHandleRect.set(cx - handleW / 2f, borderRect.bottom - 13f * density, cx + handleW / 2f, borderRect.bottom - 13f * density + handleH)

        val cy = borderRect.centerY()
        val btnW = 112f * density
        val btnH = 42f * density
        val iconR = 20f * density
        val gap = 14f * density

        centerIconRect.set(cx - iconR, cy - iconR, cx + iconR, cy + iconR)
        resetBtnRect.set(centerIconRect.left - gap - btnW, cy - btnH / 2f, centerIconRect.left - gap, cy + btnH / 2f)
        doneBtnRect.set(centerIconRect.right + gap, cy - btnH / 2f, centerIconRect.right + gap + btnW, cy + btnH / 2f)
    }

    private fun isKeyPressed(key: KeySpec): Boolean {
        for (i in 0 until activePointers.size()) {
            if (activePointers.valueAt(i) === key) return true
        }
        return false
    }

    private fun isEffectiveShiftActive(): Boolean = shiftState != ShiftState.OFF || shiftPointers.isNotEmpty()

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(colorBg)

        val isDarkMode = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val bmp = wallpaperBitmap
        val hasWallpaper = bmp != null && !bmp.isRecycled
        if (hasWallpaper && bmp != null) {
            canvas.drawBitmap(bmp, null, wallpaperDstRect, bitmapPaint)
            bgPaint.color = if (isDarkMode) 0x55000000 else 0x55FFFFFF
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
        }

        val activeKeyColor = if (hasDynamicPalette) dynKeyColor else colorKey
        val activeSpecialColor = if (hasDynamicPalette) dynSpecialColor else colorSpecial
        val activePressedColor = if (hasDynamicPalette) dynPressedColor else colorPressed
        val activeShiftColor = if (hasDynamicPalette) dynActiveColor else colorActive

        drawTopBar(canvas, activeSpecialColor, activeShiftColor)

        when (mode) {
            KeyboardMode.CLIPBOARD -> drawClipboardPanel(canvas, activeKeyColor, activeSpecialColor)
            KeyboardMode.EMOJI -> drawEmojiPanel(canvas, activeSpecialColor, activePressedColor)
            KeyboardMode.TRANSLATE -> drawTranslatePanel(canvas, activeKeyColor, activeSpecialColor, activeShiftColor)
            KeyboardMode.EDIT -> drawEditPanel(canvas, activeKeyColor, activeSpecialColor, activePressedColor)
            else -> drawKeyboardKeys(canvas, activeKeyColor, activeSpecialColor, activePressedColor, activeShiftColor)
        }

        if (popupKey != null && popupVariants.isNotEmpty()) {
            drawLongPressPopup(canvas, activeSpecialColor, activeShiftColor)
        }

        if (isResizeMode || resizeAnimProgress > 0.01f) {
            drawResizeOverlay(canvas, activeSpecialColor)
        }
    }

    private fun drawKeyboardKeys(
        canvas: Canvas,
        activeKeyColor: Int,
        activeSpecialColor: Int,
        activePressedColor: Int,
        activeShiftColor: Int
    ) {
        val shiftActive = isEffectiveShiftActive() && mode == KeyboardMode.ALPHA

        for (row in currentRows()) {
            for (key in row) {
                val isShiftKeyActive = key.action == KeyAction.SHIFT && shiftActive
                val isEnterKey = key.action == KeyAction.ENTER
                val isPressed = isKeyPressed(key)

                bgPaint.color = when {
                    isPressed -> activePressedColor
                    isShiftKeyActive -> activeShiftColor
                    isEnterKey -> activeShiftColor
                    key.isSpecial -> activeSpecialColor
                    else -> activeKeyColor
                }

                // Rectangular rounded keys (no circular pills)
                val radius = cornerRadiusPx
                canvas.drawRoundRect(key.bounds, radius, radius, bgPaint)

                val hint = key.hint
                if (hint != null && mode == KeyboardMode.ALPHA) {
                    hintPaint.color = colorHint
                    canvas.drawText(
                        hint,
                        key.bounds.right - 7f * density,
                        key.bounds.top + 14f * density,
                        hintPaint
                    )
                }

                val iconColor = if (isShiftKeyActive || isEnterKey) colorActiveText else colorText
                when (key.action) {
                    KeyAction.SHIFT -> {
                        KeyboardIcons.drawShift(
                            canvas,
                            key.bounds.centerX(),
                            key.bounds.centerY(),
                            density,
                            iconColor,
                            filled = shiftActive,
                            capsLock = shiftState == ShiftState.CAPS_LOCK
                        )
                    }
                    KeyAction.BACKSPACE -> {
                        KeyboardIcons.drawBackspace(canvas, key.bounds.centerX(), key.bounds.centerY(), density, colorText)
                    }
                    KeyAction.ENTER -> {
                        KeyboardIcons.drawEnter(canvas, key.bounds.centerX(), key.bounds.centerY(), density, colorActiveText)
                    }
                    KeyAction.MODE_EMOJI -> {
                        KeyboardIcons.drawEmojiFace(canvas, key.bounds.centerX(), key.bounds.centerY(), density * 1.1f, colorText)
                    }
                    else -> {
                        val displayLabel = when {
                            key.action == KeyAction.SPACE && spaceGlideActive -> "◀  Cursor  ▶"
                            key.action == KeyAction.TEXT && shiftActive && key.label.length == 1 -> key.label.uppercase()
                            else -> key.label
                        }
                        textPaint.textSize = when {
                            key.action == KeyAction.SPACE -> spaceTextSizePx
                            displayLabel.length > 1 -> secondaryTextSizePx
                            else -> primaryTextSizePx
                        }
                        textPaint.color = if (isShiftKeyActive) colorActiveText else colorText
                        val fm = textPaint.fontMetrics
                        val baseline = -(fm.ascent + fm.descent) / 2f
                        canvas.drawText(displayLabel, key.bounds.centerX(), key.bounds.centerY() + baseline, textPaint)
                    }
                }
            }
        }
    }

    private fun drawLongPressPopup(canvas: Canvas, panelColor: Int, activeColor: Int) {
        val accent = if (hasDynamicPalette) dynAccentColor else colorResizeAccent
        bgPaint.color = panelColor
        canvas.drawRoundRect(popupRect, cornerRadiusPx, cornerRadiusPx, bgPaint)
        strokePaint.color = accent
        strokePaint.strokeWidth = 1.5f * density
        canvas.drawRoundRect(popupRect, cornerRadiusPx, cornerRadiusPx, strokePaint)
        strokePaint.strokeWidth = borderStrokePx

        textPaint.textSize = primaryTextSizePx
        val fm = textPaint.fontMetrics
        val baseline = -(fm.ascent + fm.descent) / 2f

        for (i in popupVariants.indices) {
            if (i >= popupItemRects.size) break
            val r = popupItemRects[i]
            val selected = i == popupSelectedIndex
            if (selected) {
                bgPaint.color = activeColor
                canvas.drawRoundRect(r, cornerRadiusPx * 0.8f, cornerRadiusPx * 0.8f, bgPaint)
            }
            textPaint.color = if (selected) colorActiveText else colorText
            canvas.drawText(popupVariants[i], r.centerX(), r.centerY() + baseline, textPaint)
        }
    }

    private fun drawTopBar(canvas: Canvas, specialColor: Int, activeColor: Int) {
        val btnR = 8f * density

        bgPaint.color = if (isToolbarExpanded) activeColor else specialColor
        canvas.drawRoundRect(gearBtnRect, btnR, btnR, bgPaint)
        KeyboardIcons.drawGear(canvas, gearBtnRect.centerX(), gearBtnRect.centerY(), density, if (isToolbarExpanded) colorActiveText else colorText)

        bgPaint.color = if (mode == KeyboardMode.CLIPBOARD) activeColor else specialColor
        canvas.drawRoundRect(clipboardBtnRect, btnR, btnR, bgPaint)
        KeyboardIcons.drawClipboard(canvas, clipboardBtnRect.centerX(), clipboardBtnRect.centerY(), density, if (mode == KeyboardMode.CLIPBOARD) colorActiveText else colorText)

        bgPaint.color = if (mode == KeyboardMode.EMOJI) activeColor else specialColor
        canvas.drawRoundRect(emojiBtnRect, btnR, btnR, bgPaint)
        KeyboardIcons.drawEmojiFace(canvas, emojiBtnRect.centerX(), emojiBtnRect.centerY(), density, if (mode == KeyboardMode.EMOJI) colorActiveText else colorText)

        bgPaint.color = if (mode == KeyboardMode.TRANSLATE) activeColor else specialColor
        canvas.drawRoundRect(translateBtnRect, btnR, btnR, bgPaint)
        KeyboardIcons.drawTranslate(canvas, translateBtnRect.centerX(), translateBtnRect.centerY(), density, if (mode == KeyboardMode.TRANSLATE) colorActiveText else colorText)

        bgPaint.color = if (mode == KeyboardMode.EDIT) activeColor else specialColor
        canvas.drawRoundRect(editBtnRect, btnR, btnR, bgPaint)
        KeyboardIcons.drawEditCursor(canvas, editBtnRect.centerX(), editBtnRect.centerY(), density, if (mode == KeyboardMode.EDIT) colorActiveText else colorText)

        if (isToolbarExpanded) {
            textPaint.textSize = barTextSizePx
            textPaint.color = colorText
            val barFm = textPaint.fontMetrics
            val barBaseline = -(barFm.ascent + barFm.descent) / 2f

            bgPaint.color = specialColor
            canvas.drawRoundRect(toolbarResizeBtnRect, btnR, btnR, bgPaint)
            canvas.drawText("⇕ Resize", toolbarResizeBtnRect.centerX(), toolbarResizeBtnRect.centerY() + barBaseline, textPaint)

            canvas.drawRoundRect(toolbarPrefsBtnRect, btnR, btnR, bgPaint)
            canvas.drawText("Settings", toolbarPrefsBtnRect.centerX(), toolbarPrefsBtnRect.centerY() + barBaseline, textPaint)
        }
    }

    private fun drawEmojiPanel(canvas: Canvas, specialColor: Int, pressedColor: Int) {
        val activeColor = if (hasDynamicPalette) dynActiveColor else colorActive

        // SVG-style category tabs bar
        val tabRadius = 10f * density
        bgPaint.color = specialColor
        canvas.drawRoundRect(emojiCategoryBarRect, tabRadius, tabRadius, bgPaint)

        for (i in emojiCategories.indices) {
            val tabRect = emojiTabRects[i]
            val cat = emojiCategories[i]
            val isSelected = cat == currentEmojiCategory
            if (isSelected) {
                bgPaint.color = activeColor
                canvas.drawRoundRect(
                    tabRect.left + 2f * density,
                    tabRect.top + 2f * density,
                    tabRect.right - 2f * density,
                    tabRect.bottom - 2f * density,
                    tabRadius * 0.85f,
                    tabRadius * 0.85f,
                    bgPaint
                )
            }
            val iconColor = if (isSelected) colorActiveText else colorText
            KeyboardIcons.drawEmojiCategoryIcon(canvas, cat, tabRect.centerX(), tabRect.centerY(), density, iconColor)
        }

        // Scrollable emoji grid
        val cols = emojiCols.coerceAtLeast(1)
        val cellSize = emojiAreaRect.width() / cols
        emojiPaint.textSize = (cellSize * 0.58f).coerceIn(18f * scaledDensity, 28f * scaledDensity)
        emojiPaint.color = colorText
        val fm = emojiPaint.fontMetrics
        val baseline = -(fm.ascent + fm.descent) / 2f

        canvas.save()
        canvas.clipRect(emojiAreaRect)
        if (currentEmojiList.isEmpty()) {
            textPaint.color = colorHint
            textPaint.textSize = barTextSizePx
            canvas.drawText("No emojis", emojiAreaRect.centerX(), emojiAreaRect.centerY(), textPaint)
        } else {
            for (i in currentEmojiList.indices) {
                val col = i % cols
                val row = i / cols
                val cy = emojiAreaRect.top + row * cellSize + cellSize / 2f - emojiScrollY
                if (cy + cellSize < emojiAreaRect.top || cy - cellSize > emojiAreaRect.bottom) continue
                val cx = emojiAreaRect.left + col * cellSize + cellSize / 2f
                if (i == emojiPressedIndex) {
                    bgPaint.color = pressedColor
                    canvas.drawRoundRect(
                        cx - cellSize * 0.42f,
                        cy - cellSize * 0.42f,
                        cx + cellSize * 0.42f,
                        cy + cellSize * 0.42f,
                        8f * density,
                        8f * density,
                        bgPaint
                    )
                }
                canvas.drawText(currentEmojiList[i], cx, cy + baseline, emojiPaint)
            }
        }
        canvas.restore()

        // Clean rectangular footer: ABC | Category (count) | Backspace
        val btnR = cornerRadiusPx
        textPaint.textSize = barTextSizePx
        val bfm = textPaint.fontMetrics
        val bbase = -(bfm.ascent + bfm.descent) / 2f

        bgPaint.color = if (emojiPressedFooterBtn == 1) pressedColor else specialColor
        textPaint.color = colorText
        canvas.drawRoundRect(emojiBackRect, btnR, btnR, bgPaint)
        canvas.drawText("ABC", emojiBackRect.centerX(), emojiBackRect.centerY() + bbase, textPaint)

        textPaint.color = colorHint
        val statusLabel = "${currentEmojiCategory.label} (${currentEmojiList.size})"
        canvas.drawText(statusLabel, width / 2f, emojiBackRect.centerY() + bbase, textPaint)

        bgPaint.color = if (emojiPressedFooterBtn == 2) pressedColor else specialColor
        canvas.drawRoundRect(emojiDelRect, btnR, btnR, bgPaint)
        KeyboardIcons.drawBackspace(canvas, emojiDelRect.centerX(), emojiDelRect.centerY(), density, colorText)
    }

    private fun drawClipboardPanel(canvas: Canvas, keyColor: Int, specialColor: Int) {
        textPaint.textSize = barTextSizePx
        val fm = textPaint.fontMetrics
        val baseline = -(fm.ascent + fm.descent) / 2f

        if (clipboardHistory.isEmpty()) {
            textPaint.color = colorHint
            canvas.drawText("Clipboard is empty", width / 2f, height / 2f, textPaint)
        } else {
            for (i in clipboardHistory.indices) {
                if (i >= clipboardItemRects.size) break
                val rect = clipboardItemRects[i]
                bgPaint.color = keyColor
                canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, bgPaint)
                val raw = clipboardHistory[i].replace("\n", " ")
                val preview = if (raw.length > 22) raw.take(22) + "…" else raw
                textPaint.color = colorText
                canvas.drawText(preview, rect.centerX(), rect.centerY() + baseline, textPaint)
            }
        }

        val btnR = cornerRadiusPx
        bgPaint.color = specialColor
        textPaint.color = colorText
        canvas.drawRoundRect(clipboardBackRect, btnR, btnR, bgPaint)
        canvas.drawText("ABC", clipboardBackRect.centerX(), clipboardBackRect.centerY() + baseline, textPaint)

        canvas.drawRoundRect(clipboardClearRect, btnR, btnR, bgPaint)
        canvas.drawText("Clear", clipboardClearRect.centerX(), clipboardClearRect.centerY() + baseline, textPaint)
    }

    private fun drawTranslatePanel(canvas: Canvas, keyColor: Int, specialColor: Int, activeColor: Int) {
        val btnR = cornerRadiusPx
        textPaint.textSize = barTextSizePx
        val fm = textPaint.fontMetrics
        val baseline = -(fm.ascent + fm.descent) / 2f

        // Header controls: Direction | Paste Clip | Clear
        bgPaint.color = activeColor
        canvas.drawRoundRect(tlDirBtnRect, btnR, btnR, bgPaint)
        textPaint.color = colorActiveText
        canvas.drawText(tlDirection.label, tlDirBtnRect.centerX(), tlDirBtnRect.centerY() + baseline, textPaint)

        bgPaint.color = specialColor
        canvas.drawRoundRect(tlPasteBtnRect, btnR, btnR, bgPaint)
        textPaint.color = colorText
        canvas.drawText("Paste Clip", tlPasteBtnRect.centerX(), tlPasteBtnRect.centerY() + baseline, textPaint)

        canvas.drawRoundRect(tlClearBtnRect, btnR, btnR, bgPaint)
        canvas.drawText("Clear", tlClearBtnRect.centerX(), tlClearBtnRect.centerY() + baseline, textPaint)

        // Result box
        val boxTop = tlDirBtnRect.bottom + 8f * density
        val boxRect = RectF(10f * density, boxTop, width - 10f * density, boxTop + 48f * density)
        bgPaint.color = keyColor
        canvas.drawRoundRect(boxRect, cornerRadiusPx, cornerRadiusPx, bgPaint)

        val srcPreview = if (tlInputText.isEmpty()) "Tap phrase below or Paste Clip" else tlInputText.take(36)
        val outPreview = if (tlOutputText.isEmpty()) "Offline Open-Source TL (ID ⇄ EN)" else "→ ${tlOutputText.take(36)}"
        textPaint.color = colorHint
        textPaint.textSize = 11.5f * scaledDensity
        canvas.drawText(srcPreview, boxRect.centerX(), boxRect.top + 18f * density, textPaint)
        textPaint.color = colorText
        textPaint.textSize = 14f * scaledDensity
        canvas.drawText(outPreview, boxRect.centerX(), boxRect.top + 38f * density, textPaint)

        // Quick phrase chips
        val phrases = if (tlDirection == TranslateData.Direction.ID_TO_EN) {
            TranslateData.quickPhrasesIdToEn
        } else {
            TranslateData.quickPhrasesEnToId
        }
        textPaint.textSize = 12f * scaledDensity
        for (i in tlPhraseRects.indices) {
            if (i >= phrases.size) break
            val r = tlPhraseRects[i]
            bgPaint.color = keyColor
            canvas.drawRoundRect(r, cornerRadiusPx * 0.8f, cornerRadiusPx * 0.8f, bgPaint)
            textPaint.color = colorText
            canvas.drawText(phrases[i].first, r.centerX(), r.centerY() + baseline, textPaint)
        }

        // Footer: ABC | Insert
        bgPaint.color = specialColor
        textPaint.textSize = barTextSizePx
        textPaint.color = colorText
        canvas.drawRoundRect(tlBackBtnRect, btnR, btnR, bgPaint)
        canvas.drawText("ABC", tlBackBtnRect.centerX(), tlBackBtnRect.centerY() + baseline, textPaint)

        bgPaint.color = if (tlOutputText.isNotEmpty()) activeColor else specialColor
        textPaint.color = if (tlOutputText.isNotEmpty()) colorActiveText else colorHint
        canvas.drawRoundRect(tlInsertBtnRect, btnR, btnR, bgPaint)
        canvas.drawText("✓ Insert", tlInsertBtnRect.centerX(), tlInsertBtnRect.centerY() + baseline, textPaint)
    }

    private fun drawEditPanel(canvas: Canvas, keyColor: Int, specialColor: Int, pressedColor: Int) {
        textPaint.textSize = barTextSizePx
        val fm = textPaint.fontMetrics
        val baseline = -(fm.ascent + fm.descent) / 2f

        for (i in editButtons.indices) {
            val item = editButtons[i]
            bgPaint.color = if (i == pressedEditIndex) pressedColor else keyColor
            canvas.drawRoundRect(item.rect, cornerRadiusPx, cornerRadiusPx, bgPaint)
            textPaint.color = colorText
            canvas.drawText(item.label, item.rect.centerX(), item.rect.centerY() + baseline, textPaint)
        }

        bgPaint.color = specialColor
        textPaint.color = colorText
        canvas.drawRoundRect(editBackRect, cornerRadiusPx, cornerRadiusPx, bgPaint)
        canvas.drawText("ABC", editBackRect.centerX(), editBackRect.centerY() + baseline, textPaint)
    }

    private fun drawResizeOverlay(canvas: Canvas, btnBgColor: Int) {
        val alphaFactor = resizeAnimProgress.coerceIn(0f, 1f)
        val alphaInt = (alphaFactor * 255).toInt()
        val accent = if (hasDynamicPalette) dynAccentColor else colorResizeAccent
        val pressedColor = if (hasDynamicPalette) dynPressedColor else colorPressed

        bgPaint.color = Color.argb(
            (Color.alpha(colorResizeOverlay) * alphaFactor).toInt(),
            Color.red(colorResizeOverlay),
            Color.green(colorResizeOverlay),
            Color.blue(colorResizeOverlay)
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        strokePaint.color = accent
        strokePaint.alpha = alphaInt
        canvas.drawRoundRect(borderRect, borderCornerPx, borderCornerPx, strokePaint)
        strokePaint.alpha = 255

        bgPaint.color = accent
        bgPaint.alpha = alphaInt
        val handleR = topHandleRect.height() / 2f
        canvas.drawRoundRect(topHandleRect, handleR, handleR, bgPaint)
        canvas.drawRoundRect(bottomHandleRect, handleR, handleR, bgPaint)

        textPaint.color = colorText
        textPaint.alpha = alphaInt
        textPaint.textSize = 12f * scaledDensity
        val pctLabel = "${(heightScale * 100f).toInt()}%"
        canvas.drawText(pctLabel, centerIconRect.centerX(), centerIconRect.top - 10f * density, textPaint)

        val scale = 0.85f + 0.15f * alphaFactor
        canvas.save()
        canvas.scale(scale, scale, borderRect.centerX(), borderRect.centerY())

        bgPaint.color = if (dragTarget == DragTarget.CENTER_HANDLE) pressedColor else colorBg
        bgPaint.alpha = alphaInt
        canvas.drawOval(centerIconRect, bgPaint)
        textPaint.color = colorText
        textPaint.alpha = alphaInt
        textPaint.textSize = 18f * scaledDensity
        val iconFm = textPaint.fontMetrics
        canvas.drawText("✥", centerIconRect.centerX(), centerIconRect.centerY() - (iconFm.ascent + iconFm.descent) / 2f, textPaint)

        val baseBtnBg = if (hasDynamicPalette) btnBgColor else colorResizeBtnBg
        val btnR = resetBtnRect.height() / 2f
        textPaint.color = colorResizeBtnText
        textPaint.alpha = alphaInt
        textPaint.textSize = 14f * scaledDensity
        val btnFm = textPaint.fontMetrics
        val btnBaseline = -(btnFm.ascent + btnFm.descent) / 2f

        bgPaint.color = if (resizePressedBtn == 1) pressedColor else baseBtnBg
        bgPaint.alpha = alphaInt
        canvas.drawRoundRect(resetBtnRect, btnR, btnR, bgPaint)
        canvas.drawText("↻  Reset", resetBtnRect.centerX(), resetBtnRect.centerY() + btnBaseline, textPaint)

        bgPaint.color = if (resizePressedBtn == 2) pressedColor else baseBtnBg
        bgPaint.alpha = alphaInt
        canvas.drawRoundRect(doneBtnRect, btnR, btnR, bgPaint)
        canvas.drawText("✓  Selesai", doneBtnRect.centerX(), doneBtnRect.centerY() + btnBaseline, textPaint)

        canvas.restore()
        bgPaint.alpha = 255
        textPaint.alpha = 255
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isResizeMode) {
            return handleResizeTouch(event)
        }

        val action = event.actionMasked
        val index = event.actionIndex

        when (action) {
            MotionEvent.ACTION_DOWN,
            MotionEvent.ACTION_POINTER_DOWN -> {
                val x = event.getX(index)
                val y = event.getY(index)

                if (action == MotionEvent.ACTION_DOWN && y <= topBarHeightPx + 4f * density) {
                    return handleTopBarTap(x, y)
                }

                if (action == MotionEvent.ACTION_DOWN && mode == KeyboardMode.EMOJI) {
                    return handleEmojiDown(event, index, x, y)
                }

                if (action == MotionEvent.ACTION_DOWN && mode == KeyboardMode.CLIPBOARD) {
                    return handleClipboardDown(x, y)
                }

                if (action == MotionEvent.ACTION_DOWN && mode == KeyboardMode.TRANSLATE) {
                    return handleTranslateDown(x, y)
                }

                if (action == MotionEvent.ACTION_DOWN && mode == KeyboardMode.EDIT) {
                    return handleEditDown(x, y)
                }

                val pointerId = event.getPointerId(index)
                val key = findKeyAt(x, y)
                if (key != null) {
                    activePointers.put(pointerId, key)
                    longPressTriggeredPointers.put(pointerId, false)

                    if (key.action == KeyAction.SHIFT) {
                        shiftPointers.add(pointerId)
                        toggleShiftOrCapsLock()
                    } else if (key.action == KeyAction.SPACE) {
                        spaceGlidePointerId = pointerId
                        spaceGlideLastX = x
                        spaceGlideActive = false
                    } else if (key.repeatable) {
                        handleKeyPress(key)
                        startKeyRepeat(pointerId, key)
                    } else {
                        val variants = if (mode == KeyboardMode.ALPHA) {
                            KeyPopupData.getVariants(key.label, isEffectiveShiftActive())
                        } else emptyList()

                        if (variants.isNotEmpty()) {
                            handleKeyPress(key)
                            scheduleLongPress(pointerId, key, variants)
                        } else {
                            handleKeyPress(key)
                        }
                    }
                    invalidate()
                }
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (mode == KeyboardMode.EMOJI) {
                    if (emojiTouchInArea) {
                        velocityTracker?.addMovement(event)
                        val dy = emojiDragStartY - event.getY(0)
                        if (abs(dy) > 8f * density) {
                            emojiIsScrolling = true
                            emojiPressedIndex = -1
                            emojiScrollY = (emojiDragStartScroll + dy).coerceIn(0f, emojiMaxScrollY)
                            invalidate()
                        }
                    }
                    return true
                }

                // Update long-press popup selection if active
                if (popupPointerId != MotionEvent.INVALID_POINTER_ID && popupVariants.isNotEmpty()) {
                    val pIdx = event.findPointerIndex(popupPointerId)
                    if (pIdx >= 0) {
                        val px = event.getX(pIdx)
                        var bestIdx = popupSelectedIndex
                        var bestDist = Float.MAX_VALUE
                        for (i in popupItemRects.indices) {
                            val d = abs(px - popupItemRects[i].centerX())
                            if (d < bestDist) {
                                bestDist = d
                                bestIdx = i
                            }
                        }
                        if (bestIdx != popupSelectedIndex) {
                            popupSelectedIndex = bestIdx
                            invalidate()
                        }
                        return true
                    }
                }

                // Handle spacebar cursor glide
                if (spaceGlidePointerId != MotionEvent.INVALID_POINTER_ID) {
                    val sIdx = event.findPointerIndex(spaceGlidePointerId)
                    if (sIdx >= 0) {
                        val sx = event.getX(sIdx)
                        val dx = sx - spaceGlideLastX
                        val stepPx = 14f * density
                        if (abs(dx) >= stepPx) {
                            spaceGlideActive = true
                            val steps = (dx / stepPx).toInt()
                            val keyCode = if (steps > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
                            repeat(abs(steps)) { listener?.onKeyEvent(keyCode) }
                            spaceGlideLastX += steps * stepPx
                            invalidate()
                        }
                    }
                }

                var changed = false
                for (i in 0 until event.pointerCount) {
                    val pointerId = event.getPointerId(i)
                    if (pointerId == spaceGlidePointerId || pointerId == popupPointerId) continue
                    val current = activePointers.get(pointerId) ?: continue
                    if (!current.bounds.contains(event.getX(i), event.getY(i))) {
                        if (repeatPointerId == pointerId) stopKeyRepeat()
                        cancelPendingLongPress(pointerId)
                        shiftPointers.remove(pointerId)
                        activePointers.remove(pointerId)
                        longPressTriggeredPointers.remove(pointerId)
                        changed = true
                    }
                }
                if (changed) invalidate()
                return true
            }

            MotionEvent.ACTION_POINTER_UP,
            MotionEvent.ACTION_UP -> {
                if (mode == KeyboardMode.EMOJI && action == MotionEvent.ACTION_UP) {
                    return handleEmojiUp(event, index)
                }

                if (mode == KeyboardMode.EDIT && action == MotionEvent.ACTION_UP) {
                    pressedEditIndex = -1
                    if (editBackRect.contains(event.getX(index), event.getY(index))) {
                        mode = KeyboardMode.ALPHA
                    }
                    invalidate()
                    return true
                }

                val pointerId = event.getPointerId(index)

                // Commit popup selected diacritic / number on release
                if (pointerId == popupPointerId && popupVariants.isNotEmpty()) {
                    val chosen = popupVariants.getOrNull(popupSelectedIndex)
                    if (chosen != null) {
                        listener?.onCommitReplace(1, chosen)
                    }
                    clearPopup()
                    activePointers.remove(pointerId)
                    longPressTriggeredPointers.remove(pointerId)
                    invalidate()
                    return true
                }

                // Commit space if user didn't glide cursor
                if (pointerId == spaceGlidePointerId) {
                    if (!spaceGlideActive) {
                        listener?.onText(" ")
                    }
                    spaceGlidePointerId = MotionEvent.INVALID_POINTER_ID
                    spaceGlideActive = false
                    activePointers.remove(pointerId)
                    invalidate()
                    return true
                }

                if (repeatPointerId == pointerId) stopKeyRepeat()
                cancelPendingLongPress(pointerId)
                shiftPointers.remove(pointerId)
                activePointers.remove(pointerId)
                longPressTriggeredPointers.remove(pointerId)
                invalidate()
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                stopKeyRepeat()
                cancelAllLongPresses()
                clearPopup()
                spaceGlidePointerId = MotionEvent.INVALID_POINTER_ID
                spaceGlideActive = false
                activePointers.clear()
                longPressTriggeredPointers.clear()
                shiftPointers.clear()
                emojiTouchInArea = false
                emojiIsScrolling = false
                emojiPressedIndex = -1
                emojiPressedFooterBtn = 0
                pressedEditIndex = -1
                recycleVelocityTracker()
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun handleTopBarTap(x: Float, y: Float): Boolean {
        if (gearBtnRect.contains(x, y)) {
            isToolbarExpanded = !isToolbarExpanded
            invalidate()
            return true
        }
        if (clipboardBtnRect.contains(x, y)) {
            stopKeyRepeat(); cancelAllLongPresses(); clearPopup()
            isToolbarExpanded = false
            if (mode == KeyboardMode.CLIPBOARD) mode = KeyboardMode.ALPHA else {
                refreshClipboardHistory(); mode = KeyboardMode.CLIPBOARD
            }
            invalidate()
            return true
        }
        if (emojiBtnRect.contains(x, y)) {
            stopKeyRepeat(); cancelAllLongPresses(); clearPopup()
            isToolbarExpanded = false
            if (mode == KeyboardMode.EMOJI) mode = KeyboardMode.ALPHA else {
                loadEmojiCategory(currentEmojiCategory); mode = KeyboardMode.EMOJI
            }
            invalidate()
            return true
        }
        if (translateBtnRect.contains(x, y)) {
            stopKeyRepeat(); cancelAllLongPresses(); clearPopup()
            isToolbarExpanded = false
            if (mode == KeyboardMode.TRANSLATE) mode = KeyboardMode.ALPHA else {
                refreshTranslateFromClipboard(); mode = KeyboardMode.TRANSLATE
            }
            invalidate()
            return true
        }
        if (editBtnRect.contains(x, y)) {
            stopKeyRepeat(); cancelAllLongPresses(); clearPopup()
            isToolbarExpanded = false
            mode = if (mode == KeyboardMode.EDIT) KeyboardMode.ALPHA else KeyboardMode.EDIT
            invalidate()
            return true
        }
        if (isToolbarExpanded && toolbarResizeBtnRect.contains(x, y)) {
            enterResizeMode()
            return true
        }
        if (isToolbarExpanded && toolbarPrefsBtnRect.contains(x, y)) {
            isToolbarExpanded = false
            invalidate()
            listener?.onOpenSettings()
            return true
        }
        return true
    }

    private fun handleEmojiDown(event: MotionEvent, index: Int, x: Float, y: Float): Boolean {
        emojiScroller.abortAnimation()
        emojiTouchInArea = false
        emojiIsScrolling = false
        emojiPressedIndex = -1
        emojiPressedFooterBtn = 0

        for (i in emojiTabRects.indices) {
            if (emojiTabRects[i].contains(x, y)) {
                loadEmojiCategory(emojiCategories[i])
                invalidate()
                return true
            }
        }
        if (emojiBackRect.contains(x, y)) {
            emojiPressedFooterBtn = 1
            invalidate()
            return true
        }
        if (emojiDelRect.contains(x, y)) {
            emojiPressedFooterBtn = 2
            listener?.onDelete()
            val delKey = KeySpec("DEL", action = KeyAction.BACKSPACE, repeatable = true)
            val pointerId = event.getPointerId(index)
            activePointers.put(pointerId, delKey)
            startKeyRepeat(pointerId, delKey)
            invalidate()
            return true
        }
        if (emojiAreaRect.contains(x, y)) {
            emojiTouchInArea = true
            emojiDragStartY = y
            emojiDragStartScroll = emojiScrollY
            emojiPressedIndex = findEmojiIndexAt(x, y)
            recycleVelocityTracker()
            velocityTracker = VelocityTracker.obtain()?.apply { addMovement(event) }
            invalidate()
        }
        return true
    }

    private fun handleEmojiUp(event: MotionEvent, index: Int): Boolean {
        val pointerId = event.getPointerId(index)
        if (repeatPointerId == pointerId) stopKeyRepeat()
        activePointers.remove(pointerId)

        val ux = event.getX(index)
        val uy = event.getY(index)
        if (emojiPressedFooterBtn == 1 && emojiBackRect.contains(ux, uy)) {
            mode = KeyboardMode.ALPHA
        } else if (emojiTouchInArea && emojiIsScrolling) {
            velocityTracker?.let { vt ->
                vt.addMovement(event)
                vt.computeCurrentVelocity(1000)
                val vy = -vt.yVelocity.toInt()
                if (abs(vy) > 150) {
                    emojiScroller.fling(0, emojiScrollY.toInt(), 0, vy, 0, 0, 0, emojiMaxScrollY.toInt())
                    postInvalidateOnAnimation()
                }
            }
        } else if (emojiTouchInArea && !emojiIsScrolling && emojiAreaRect.contains(ux, uy)) {
            val emojiIdx = findEmojiIndexAt(ux, uy)
            if (emojiIdx in currentEmojiList.indices) {
                val chosen = currentEmojiList[emojiIdx]
                listener?.onText(chosen)
                EmojiData.recordRecentEmoji(context, chosen)
            }
        }
        recycleVelocityTracker()
        emojiTouchInArea = false
        emojiIsScrolling = false
        emojiPressedIndex = -1
        emojiPressedFooterBtn = 0
        invalidate()
        return true
    }

    private fun handleClipboardDown(x: Float, y: Float): Boolean {
        if (clipboardBackRect.contains(x, y)) {
            mode = KeyboardMode.ALPHA
            invalidate()
            return true
        }
        if (clipboardClearRect.contains(x, y)) {
            clipboardHistory.clear()
            invalidate()
            return true
        }
        for (i in clipboardHistory.indices) {
            if (i < clipboardItemRects.size && clipboardItemRects[i].contains(x, y)) {
                listener?.onText(clipboardHistory[i])
                return true
            }
        }
        return true
    }

    private fun handleTranslateDown(x: Float, y: Float): Boolean {
        if (tlBackBtnRect.contains(x, y)) {
            mode = KeyboardMode.ALPHA
            invalidate()
            return true
        }
        if (tlDirBtnRect.contains(x, y)) {
            tlDirection = if (tlDirection == TranslateData.Direction.ID_TO_EN) {
                TranslateData.Direction.EN_TO_ID
            } else {
                TranslateData.Direction.ID_TO_EN
            }
            tlOutputText = TranslateData.translate(tlInputText, tlDirection)
            invalidate()
            return true
        }
        if (tlPasteBtnRect.contains(x, y)) {
            val clip = clipboardManager.primaryClip
            val text = if (clip != null && clip.itemCount > 0) {
                clip.getItemAt(0).coerceToText(context)?.toString()?.trim().orEmpty()
            } else ""
            if (text.isNotEmpty()) {
                tlInputText = text.take(80)
                tlOutputText = TranslateData.translate(tlInputText, tlDirection)
                invalidate()
            }
            return true
        }
        if (tlClearBtnRect.contains(x, y)) {
            tlInputText = ""
            tlOutputText = ""
            invalidate()
            return true
        }
        if (tlInsertBtnRect.contains(x, y) && tlOutputText.isNotEmpty()) {
            listener?.onText(tlOutputText)
            return true
        }
        val phrases = if (tlDirection == TranslateData.Direction.ID_TO_EN) {
            TranslateData.quickPhrasesIdToEn
        } else {
            TranslateData.quickPhrasesEnToId
        }
        for (i in tlPhraseRects.indices) {
            if (i < phrases.size && tlPhraseRects[i].contains(x, y)) {
                tlInputText = phrases[i].first
                tlOutputText = phrases[i].second
                invalidate()
                return true
            }
        }
        return true
    }

    private fun handleEditDown(x: Float, y: Float): Boolean {
        if (editBackRect.contains(x, y)) {
            mode = KeyboardMode.ALPHA
            invalidate()
            return true
        }
        for (i in editButtons.indices) {
            val item = editButtons[i]
            if (item.rect.contains(x, y)) {
                pressedEditIndex = i
                if (item.contextAction != 0) {
                    listener?.onContextAction(item.contextAction)
                } else if (item.keyCode == KeyEvent.KEYCODE_DEL) {
                    listener?.onDelete()
                } else if (item.keyCode != 0) {
                    listener?.onKeyEvent(item.keyCode)
                }
                invalidate()
                return true
            }
        }
        return true
    }

    private fun findEmojiIndexAt(x: Float, y: Float): Int {
        val cols = emojiCols.coerceAtLeast(1)
        val cellSize = emojiAreaRect.width() / cols
        val col = ((x - emojiAreaRect.left) / cellSize).toInt().coerceIn(0, cols - 1)
        val row = ((y - emojiAreaRect.top + emojiScrollY) / cellSize).toInt()
        val idx = row * cols + col
        return if (idx in currentEmojiList.indices) idx else -1
    }

    private fun handleResizeTouch(event: MotionEvent): Boolean {
        val touchSlop = 40f * density
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val baseRowHeightDp = if (isLandscape) 52f else 66f
        val baseTotalHeightPx = 4f * baseRowHeightDp * density

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                resetAnimator?.cancel()
                if (resetBtnRect.contains(event.x, event.y)) {
                    resizePressedBtn = 1
                    invalidate()
                    return true
                }
                if (doneBtnRect.contains(event.x, event.y)) {
                    resizePressedBtn = 2
                    invalidate()
                    return true
                }
                val centerTouchRadius = 36f * density
                val dx = event.x - centerIconRect.centerX()
                val dy = event.y - centerIconRect.centerY()
                if (dx * dx + dy * dy <= centerTouchRadius * centerTouchRadius) {
                    dragTarget = DragTarget.CENTER_HANDLE
                    dragStartY = event.rawY
                    dragStartBottomDp = bottomOffsetDp
                    invalidate()
                    return true
                }
                if (abs(event.y - topHandleRect.centerY()) <= touchSlop) {
                    dragTarget = DragTarget.TOP_HANDLE
                    dragStartY = event.rawY
                    dragStartScale = heightScale
                    return true
                }
                if (abs(event.y - bottomHandleRect.centerY()) <= touchSlop) {
                    dragTarget = DragTarget.BOTTOM_HANDLE
                    dragStartY = event.rawY
                    dragStartBottomDp = bottomOffsetDp
                    return true
                }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (resizePressedBtn == 1 && !resetBtnRect.contains(event.x, event.y)) {
                    resizePressedBtn = 0
                    invalidate()
                } else if (resizePressedBtn == 2 && !doneBtnRect.contains(event.x, event.y)) {
                    resizePressedBtn = 0
                    invalidate()
                }
                val dy = event.rawY - dragStartY
                when (dragTarget) {
                    DragTarget.TOP_HANDLE -> {
                        val targetScale = (dragStartScale - dy / baseTotalHeightPx)
                            .coerceIn(MIN_HEIGHT_SCALE, MAX_HEIGHT_SCALE)
                        if (abs(targetScale - heightScale) >= 0.002f) {
                            heightScale = targetScale
                        }
                    }
                    DragTarget.BOTTOM_HANDLE,
                    DragTarget.CENTER_HANDLE -> {
                        val targetDp = (dragStartBottomDp - dy / density)
                            .coerceIn(MIN_BOTTOM_OFFSET_DP, MAX_BOTTOM_OFFSET_DP)
                        if (abs(targetDp - bottomOffsetDp) >= 0.25f) {
                            bottomOffsetDp = targetDp
                        }
                    }
                    DragTarget.NONE -> {}
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (resizePressedBtn == 1 && resetBtnRect.contains(event.x, event.y)) {
                    animateResetResize()
                } else if (resizePressedBtn == 2 && doneBtnRect.contains(event.x, event.y)) {
                    listener?.onResizeFinished(heightScale, bottomOffsetDp)
                    animateResizeOverlay(0f) {
                        isResizeMode = false
                    }
                }
                resizePressedBtn = 0
                dragTarget = DragTarget.NONE
                invalidate()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                resizePressedBtn = 0
                dragTarget = DragTarget.NONE
                invalidate()
                return true
            }
        }
        return true
    }

    override fun onDetachedFromWindow() {
        stopKeyRepeat()
        cancelAllLongPresses()
        clearPopup()
        recycleVelocityTracker()
        resizeAnimator?.cancel()
        resetAnimator?.cancel()
        activePointers.clear()
        longPressTriggeredPointers.clear()
        shiftPointers.clear()
        isResizeMode = false
        resizeAnimProgress = 0f
        dragTarget = DragTarget.NONE
        resizePressedBtn = 0
        super.onDetachedFromWindow()
    }

    private fun recycleVelocityTracker() {
        velocityTracker?.recycle()
        velocityTracker = null
    }

    private fun findKeyAt(x: Float, y: Float): KeySpec? {
        for (row in currentRows()) {
            for (key in row) {
                if (key.bounds.contains(x, y)) return key
            }
        }
        var closest: KeySpec? = null
        var bestDistSq = Float.MAX_VALUE
        val maxFallbackDistPx = 22f * density
        val maxDistSq = maxFallbackDistPx * maxFallbackDistPx
        for (row in currentRows()) {
            for (key in row) {
                val dx = x - key.bounds.centerX()
                val dy = y - key.bounds.centerY()
                val distSq = dx * dx + dy * dy
                if (distSq < bestDistSq) {
                    bestDistSq = distSq
                    closest = key
                }
            }
        }
        return if (closest != null &&
            y >= topPaddingPx - 6f * density &&
            bestDistSq <= maxDistSq * 4f
        ) closest else null
    }

    private fun toggleShiftOrCapsLock() {
        val now = System.currentTimeMillis()
        shiftState = when {
            shiftState == ShiftState.CAPS_LOCK -> ShiftState.OFF
            shiftState == ShiftState.SHIFTED && (now - lastShiftTapTimeMs) <= DOUBLE_TAP_CAPS_MS -> ShiftState.CAPS_LOCK
            shiftState == ShiftState.SHIFTED -> ShiftState.OFF
            else -> ShiftState.SHIFTED
        }
        lastShiftTapTimeMs = now
    }

    private fun handleKeyPress(key: KeySpec) {
        when (key.action) {
            KeyAction.SHIFT -> toggleShiftOrCapsLock()
            KeyAction.BACKSPACE -> listener?.onDelete()
            KeyAction.ENTER -> listener?.onKeyEvent(KeyEvent.KEYCODE_ENTER)
            KeyAction.SPACE -> listener?.onText(" ")
            KeyAction.KEY_EVENT -> listener?.onKeyEvent(key.keyCode)
            KeyAction.MODE_SYMBOLS_1 -> {
                stopKeyRepeat()
                mode = KeyboardMode.SYMBOLS_1
            }
            KeyAction.MODE_SYMBOLS_2 -> {
                stopKeyRepeat()
                mode = KeyboardMode.SYMBOLS_2
            }
            KeyAction.MODE_ALPHA -> {
                stopKeyRepeat()
                mode = KeyboardMode.ALPHA
            }
            KeyAction.MODE_EMOJI -> {
                stopKeyRepeat()
                loadEmojiCategory(currentEmojiCategory)
                mode = KeyboardMode.EMOJI
            }
            KeyAction.TEXT -> {
                val raw = key.output ?: return
                val out = if (isEffectiveShiftActive() && mode == KeyboardMode.ALPHA && raw.length == 1) {
                    raw.uppercase()
                } else {
                    raw
                }
                listener?.onText(out)
                if (shiftState == ShiftState.SHIFTED && shiftPointers.isEmpty() && mode == KeyboardMode.ALPHA) {
                    shiftState = ShiftState.OFF
                }
            }
        }
    }

    private fun showLongPressPopup(pointerId: Int, key: KeySpec, variants: List<String>) {
        popupPointerId = pointerId
        popupKey = key
        popupVariants = variants
        popupSelectedIndex = 0

        val itemW = 38f * density
        val itemH = 44f * density
        val pad = 4f * density
        val totalW = variants.size * itemW + pad * 2
        val totalH = itemH + pad * 2

        val left = (key.bounds.centerX() - totalW / 2f).coerceIn(4f * density, (width - totalW - 4f * density).coerceAtLeast(4f * density))
        val top = (key.bounds.top - totalH - 6f * density).coerceAtLeast(2f * density)
        popupRect.set(left, top, left + totalW, top + totalH)

        popupItemRects.clear()
        for (i in variants.indices) {
            val l = left + pad + i * itemW
            popupItemRects.add(RectF(l, top + pad, l + itemW, top + pad + itemH))
        }
    }

    private fun clearPopup() {
        popupPointerId = MotionEvent.INVALID_POINTER_ID
        popupKey = null
        popupVariants = emptyList()
        popupSelectedIndex = 0
        popupItemRects.clear()
    }

    private fun scheduleLongPress(pointerId: Int, key: KeySpec, variants: List<String>) {
        cancelPendingLongPress(pointerId)
        val runnable = Runnable {
            if (activePointers.get(pointerId) === key) {
                longPressTriggeredPointers.put(pointerId, true)
                showLongPressPopup(pointerId, key, variants)
                invalidate()
            }
        }
        longPressRunnables.put(pointerId, runnable)
        handler.postDelayed(runnable, LONG_PRESS_DELAY_MS)
    }

    private fun cancelPendingLongPress(pointerId: Int) {
        longPressRunnables.get(pointerId)?.let { handler.removeCallbacks(it) }
        longPressRunnables.remove(pointerId)
    }

    private fun cancelAllLongPresses() {
        for (i in 0 until longPressRunnables.size()) {
            handler.removeCallbacks(longPressRunnables.valueAt(i))
        }
        longPressRunnables.clear()
    }

    private fun startKeyRepeat(pointerId: Int, key: KeySpec) {
        stopKeyRepeat()
        repeatPointerId = pointerId
        val runnable = object : Runnable {
            override fun run() {
                if (activePointers.get(pointerId) === key) {
                    handleKeyPress(key)
                    handler.postDelayed(this, REPEAT_INTERVAL_MS)
                }
            }
        }
        repeatRunnable = runnable
        handler.postDelayed(runnable, REPEAT_INITIAL_DELAY_MS)
    }

    private fun stopKeyRepeat() {
        repeatRunnable?.let { handler.removeCallbacks(it) }
        repeatRunnable = null
        repeatPointerId = MotionEvent.INVALID_POINTER_ID
    }

    companion object {
        private const val REPEAT_INITIAL_DELAY_MS = 300L
        private const val REPEAT_INTERVAL_MS = 42L
        private const val LONG_PRESS_DELAY_MS = 240L
        private const val DOUBLE_TAP_CAPS_MS = 350L
        const val MIN_HEIGHT_SCALE = 0.65f
        const val MAX_HEIGHT_SCALE = 1.60f
        const val MIN_BOTTOM_OFFSET_DP = 0f
        const val MAX_BOTTOM_OFFSET_DP = 96f
        const val WALLPAPER_FILE_NAME = "keyboard_bg.jpg"
    }
}
