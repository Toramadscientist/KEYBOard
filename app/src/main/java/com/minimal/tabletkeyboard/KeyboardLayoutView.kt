package com.minimal.tabletkeyboard

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.util.SparseArray
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import java.io.File
import kotlin.math.abs

/**
 * Lightweight native Canvas keyboard matching preview.jpg (4-row Gboard Material You style)
 * with:
 * - Full multitouch pointer tracking (fast typing & Shift+key chords)
 * - Direct on-keyboard interactive resize overlay matching resize.jpg
 * - Optional custom wallpaper photo background (stored in app filesDir, no storage permission)
 */
class KeyboardLayoutView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    interface KeyboardListener {
        fun onText(text: String)
        fun onDelete()
        fun onKeyEvent(keyCode: Int)
        fun onResizeFinished(heightScale: Float, bottomOffsetDp: Float) {}
    }

    private enum class KeyboardMode {
        ALPHA, SYMBOLS_1, SYMBOLS_2
    }

    private enum class KeyAction {
        TEXT, SHIFT, BACKSPACE, ENTER, SPACE, KEY_EVENT, MODE_SYMBOLS_1, MODE_SYMBOLS_2, MODE_ALPHA, OPEN_RESIZE
    }

    private enum class DragTarget {
        NONE, TOP_HANDLE, BOTTOM_HANDLE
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
                requestLayout()
                invalidate()
            }
        }

    var bottomOffsetDp: Float = 0f
        set(value) {
            val clamped = value.coerceIn(MIN_BOTTOM_OFFSET_DP, MAX_BOTTOM_OFFSET_DP)
            if (field != clamped) {
                field = clamped
                requestLayout()
                invalidate()
            }
        }

    private var mode = KeyboardMode.ALPHA
    private var isShifted = false

    // Multitouch: track each active pointer independently
    private val activePointers = SparseArray<KeySpec>()
    private val longPressTriggeredPointers = SparseArray<Boolean>()
    private val shiftPointers = HashSet<Int>()
    private var repeatPointerId = MotionEvent.INVALID_POINTER_ID

    // Resize overlay state (resize.jpg)
    private var isResizeMode = false
    private var dragTarget = DragTarget.NONE
    private var dragStartY = 0f
    private var dragStartScale = 1.0f
    private var dragStartBottomDp = 0f

    private val borderRect = RectF()
    private val topHandleRect = RectF()
    private val bottomHandleRect = RectF()
    private val resetBtnRect = RectF()
    private val doneBtnRect = RectF()
    private val centerIconRect = RectF()

    // Custom wallpaper photo
    private var wallpaperBitmap: Bitmap? = null
    private val wallpaperDstRect = RectF()
    private var lastWallpaperModified: Long = -1L

    private val handler = Handler(Looper.getMainLooper())
    private var repeatRunnable: Runnable? = null
    private val longPressRunnables = SparseArray<Runnable>()

    private val density = resources.displayMetrics.density
    private val scaledDensity = resources.displayMetrics.scaledDensity
    private val keyGapX = 6f * density
    private val keyGapY = 10f * density
    private val cornerRadiusPx = 10f * density
    private val sidePaddingPx = 8f * density
    private val topPaddingPx = 10f * density
    private val baseBottomPaddingPx = 10f * density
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

    // 4-row layout matching preview.jpg, with a direct compact resize button (⇕) in row 4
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
            KeySpec("⬆", action = KeyAction.SHIFT, weight = 1.45f, isSpecial = true),
            KeySpec("z", "z"), KeySpec("x", "x"), KeySpec("c", "c"),
            KeySpec("v", "v"), KeySpec("b", "b"), KeySpec("n", "n"),
            KeySpec("m", "m"),
            KeySpec("⌫", action = KeyAction.BACKSPACE, weight = 1.45f, isSpecial = true, repeatable = true)
        ),
        listOf(
            KeySpec("?123", action = KeyAction.MODE_SYMBOLS_1, weight = 1.45f, isSpecial = true, isPill = true),
            KeySpec(",", ",", weight = 0.85f, isSpecial = true),
            KeySpec("KEYBOard", " ", action = KeyAction.SPACE, weight = 4.1f),
            KeySpec("⇕", action = KeyAction.OPEN_RESIZE, weight = 0.85f, isSpecial = true),
            KeySpec(".", ".", weight = 0.85f, isSpecial = true),
            KeySpec("↵", action = KeyAction.ENTER, weight = 1.45f, isSpecial = true, isPill = true)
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
            KeySpec("⌫", action = KeyAction.BACKSPACE, weight = 1.45f, isSpecial = true, repeatable = true)
        ),
        listOf(
            KeySpec("ABC", action = KeyAction.MODE_ALPHA, weight = 1.45f, isSpecial = true, isPill = true),
            KeySpec(",", ",", weight = 0.85f, isSpecial = true),
            KeySpec("=  ~  %", " ", action = KeyAction.SPACE, weight = 4.1f),
            KeySpec("⇕", action = KeyAction.OPEN_RESIZE, weight = 0.85f, isSpecial = true),
            KeySpec(".", ".", weight = 0.85f, isSpecial = true),
            KeySpec("↵", action = KeyAction.ENTER, weight = 1.45f, isSpecial = true, isPill = true)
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
            KeySpec("⌫", action = KeyAction.BACKSPACE, weight = 1.45f, isSpecial = true, repeatable = true)
        ),
        listOf(
            KeySpec("ABC", action = KeyAction.MODE_ALPHA, weight = 1.45f, isSpecial = true, isPill = true),
            KeySpec("<", "<", weight = 0.85f, isSpecial = true),
            KeySpec("KEYBOard", " ", action = KeyAction.SPACE, weight = 4.1f),
            KeySpec("⇕", action = KeyAction.OPEN_RESIZE, weight = 0.85f, isSpecial = true),
            KeySpec(">", ">", weight = 0.85f, isSpecial = true),
            KeySpec("↵", action = KeyAction.ENTER, weight = 1.45f, isSpecial = true, isPill = true)
        )
    )

    private fun currentRows(): List<List<KeySpec>> = when (mode) {
        KeyboardMode.ALPHA -> alphaRows
        KeyboardMode.SYMBOLS_1 -> symbols1Rows
        KeyboardMode.SYMBOLS_2 -> symbols2Rows
    }

    fun reloadWallpaper() {
        val file = File(context.filesDir, WALLPAPER_FILE_NAME)
        if (!file.exists()) {
            wallpaperBitmap = null
            lastWallpaperModified = -1L
            invalidate()
            return
        }
        val modified = file.lastModified()
        if (modified == lastWallpaperModified && wallpaperBitmap != null) return

        wallpaperBitmap = BitmapFactory.decodeFile(file.absolutePath)
        lastWallpaperModified = modified
        invalidate()
    }

    fun enterResizeMode() {
        stopKeyRepeat()
        cancelAllLongPresses()
        activePointers.clear()
        longPressTriggeredPointers.clear()
        shiftPointers.clear()
        isResizeMode = true
        computeResizeBounds(width.toFloat(), height.toFloat())
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val baseRowHeightDp = if (isLandscape) 48f else 62f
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
        computeBoundsFor(alphaRows, w, h)
        computeBoundsFor(symbols1Rows, w, h)
        computeBoundsFor(symbols2Rows, w, h)
        computeResizeBounds(w, h)
    }

    private fun computeBoundsFor(rows: List<List<KeySpec>>, totalWidth: Float, totalHeight: Float) {
        val maxKeyboardWidthPx = 960f * density
        val usableWidth = minOf(totalWidth - sidePaddingPx * 2, maxKeyboardWidthPx)
        val startOffsetX = (totalWidth - usableWidth) / 2f

        val bottomPad = baseBottomPaddingPx + bottomOffsetDp * density
        val rowCount = rows.size
        val usableHeight = totalHeight - topPaddingPx - bottomPad - keyGapY * (rowCount - 1)
        val rowHeight = (usableHeight / rowCount).coerceAtLeast(24f * density)

        for (r in rows.indices) {
            val row = rows[r]
            val rowInset = if (r == 1 && rows === alphaRows) usableWidth * 0.05f else 0f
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

    private fun isEffectiveShiftActive(): Boolean = isShifted || shiftPointers.isNotEmpty()

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(colorBg)

        // Draw custom wallpaper photo if configured, with subtle dim scrim for legibility
        val bmp = wallpaperBitmap
        val hasWallpaper = bmp != null && !bmp.isRecycled
        if (hasWallpaper && bmp != null) {
            canvas.drawBitmap(bmp, null, wallpaperDstRect, bitmapPaint)
            bgPaint.color = 0x55000000
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
        }

        val shiftActive = isEffectiveShiftActive() && mode == KeyboardMode.ALPHA

        for (row in currentRows()) {
            for (key in row) {
                val isShiftKeyActive = key.action == KeyAction.SHIFT && shiftActive
                val isPressed = isKeyPressed(key)

                val baseColor = when {
                    isPressed -> colorPressed
                    isShiftKeyActive -> colorActive
                    key.isSpecial -> colorSpecial
                    else -> colorKey
                }
                // Semi-transparent keys when a custom wallpaper photo is active
                bgPaint.color = if (hasWallpaper && !isPressed) {
                    (baseColor and 0x00FFFFFF) or (0xCC shl 24)
                } else {
                    baseColor
                }

                val radius = if (key.isPill) minOf(key.bounds.width(), key.bounds.height()) / 2f else cornerRadiusPx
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

                val displayLabel = if (key.action == KeyAction.TEXT && shiftActive && key.label.length == 1) {
                    key.label.uppercase()
                } else {
                    key.label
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

        if (isResizeMode) {
            drawResizeOverlay(canvas)
        }
    }

    private fun drawResizeOverlay(canvas: Canvas) {
        bgPaint.color = colorResizeOverlay
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        strokePaint.color = colorResizeAccent
        canvas.drawRoundRect(borderRect, borderCornerPx, borderCornerPx, strokePaint)

        bgPaint.color = colorResizeAccent
        val handleR = topHandleRect.height() / 2f
        canvas.drawRoundRect(topHandleRect, handleR, handleR, bgPaint)
        canvas.drawRoundRect(bottomHandleRect, handleR, handleR, bgPaint)

        bgPaint.color = colorBg
        canvas.drawOval(centerIconRect, bgPaint)
        textPaint.color = colorText
        textPaint.textSize = 18f * scaledDensity
        val iconFm = textPaint.fontMetrics
        canvas.drawText("✥", centerIconRect.centerX(), centerIconRect.centerY() - (iconFm.ascent + iconFm.descent) / 2f, textPaint)

        bgPaint.color = colorResizeBtnBg
        val btnR = resetBtnRect.height() / 2f
        canvas.drawRoundRect(resetBtnRect, btnR, btnR, bgPaint)
        textPaint.color = colorResizeBtnText
        textPaint.textSize = 14f * scaledDensity
        val btnFm = textPaint.fontMetrics
        val btnBaseline = -(btnFm.ascent + btnFm.descent) / 2f
        canvas.drawText("↻  Reset", resetBtnRect.centerX(), resetBtnRect.centerY() + btnBaseline, textPaint)

        bgPaint.color = colorResizeBtnBg
        canvas.drawRoundRect(doneBtnRect, btnR, btnR, bgPaint)
        canvas.drawText("✓  Selesai", doneBtnRect.centerX(), doneBtnRect.centerY() + btnBaseline, textPaint)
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
                val pointerId = event.getPointerId(index)
                val key = findKeyAt(event.getX(index), event.getY(index))
                if (key != null) {
                    activePointers.put(pointerId, key)
                    longPressTriggeredPointers.put(pointerId, false)

                    if (key.action == KeyAction.SHIFT) {
                        shiftPointers.add(pointerId)
                        isShifted = !isShifted
                    } else if (key.repeatable) {
                        handleKeyPress(key)
                        startKeyRepeat(pointerId, key)
                    } else if (key.hint != null || key.action == KeyAction.MODE_SYMBOLS_1) {
                        scheduleLongPress(pointerId, key)
                    } else {
                        handleKeyPress(key)
                    }
                    invalidate()
                }
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                var changed = false
                for (i in 0 until event.pointerCount) {
                    val pointerId = event.getPointerId(i)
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
                val pointerId = event.getPointerId(index)
                val current = activePointers.get(pointerId)
                val wasLongPressed = longPressTriggeredPointers.get(pointerId) == true

                if (repeatPointerId == pointerId) stopKeyRepeat()
                cancelPendingLongPress(pointerId)
                shiftPointers.remove(pointerId)
                activePointers.remove(pointerId)
                longPressTriggeredPointers.remove(pointerId)

                if (current != null && !wasLongPressed && !current.repeatable &&
                    (current.hint != null || current.action == KeyAction.MODE_SYMBOLS_1)
                ) {
                    handleKeyPress(current)
                }
                invalidate()
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                stopKeyRepeat()
                cancelAllLongPresses()
                activePointers.clear()
                longPressTriggeredPointers.clear()
                shiftPointers.clear()
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun handleResizeTouch(event: MotionEvent): Boolean {
        val touchSlop = 32f * density
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (resetBtnRect.contains(event.x, event.y)) {
                    heightScale = 1.0f
                    bottomOffsetDp = 0f
                    return true
                }
                if (doneBtnRect.contains(event.x, event.y)) {
                    isResizeMode = false
                    listener?.onResizeFinished(heightScale, bottomOffsetDp)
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
                val dy = event.rawY - dragStartY
                when (dragTarget) {
                    DragTarget.TOP_HANDLE -> {
                        val deltaScale = -dy / (220f * density)
                        heightScale = dragStartScale + deltaScale
                    }
                    DragTarget.BOTTOM_HANDLE -> {
                        val deltaDp = -dy / density
                        bottomOffsetDp = dragStartBottomDp + deltaDp
                    }
                    DragTarget.NONE -> {}
                }
                return true
            }
            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> {
                dragTarget = DragTarget.NONE
                return true
            }
        }
        return true
    }

    override fun onDetachedFromWindow() {
        stopKeyRepeat()
        cancelAllLongPresses()
        activePointers.clear()
        longPressTriggeredPointers.clear()
        shiftPointers.clear()
        super.onDetachedFromWindow()
    }

    private fun findKeyAt(x: Float, y: Float): KeySpec? {
        for (row in currentRows()) {
            for (key in row) {
                if (key.bounds.contains(x, y)) return key
            }
        }
        return null
    }

    private fun handleKeyPress(key: KeySpec) {
        when (key.action) {
            KeyAction.SHIFT -> isShifted = !isShifted
            KeyAction.BACKSPACE -> listener?.onDelete()
            KeyAction.ENTER -> listener?.onKeyEvent(KeyEvent.KEYCODE_ENTER)
            KeyAction.SPACE -> listener?.onText(" ")
            KeyAction.KEY_EVENT -> listener?.onKeyEvent(key.keyCode)
            KeyAction.OPEN_RESIZE -> enterResizeMode()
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
            KeyAction.TEXT -> {
                val raw = key.output ?: return
                val out = if (isEffectiveShiftActive() && mode == KeyboardMode.ALPHA && raw.length == 1) {
                    raw.uppercase()
                } else {
                    raw
                }
                listener?.onText(out)
                if (isShifted && shiftPointers.isEmpty() && mode == KeyboardMode.ALPHA) {
                    isShifted = false
                }
            }
        }
    }

    private fun scheduleLongPress(pointerId: Int, key: KeySpec) {
        cancelPendingLongPress(pointerId)
        val runnable = Runnable {
            if (activePointers.get(pointerId) === key) {
                longPressTriggeredPointers.put(pointerId, true)
                if (key.action == KeyAction.MODE_SYMBOLS_1) {
                    enterResizeMode()
                } else if (key.hint != null) {
                    listener?.onText(key.hint)
                }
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
        private const val REPEAT_INITIAL_DELAY_MS = 380L
        private const val REPEAT_INTERVAL_MS = 55L
        private const val LONG_PRESS_DELAY_MS = 420L
        const val MIN_HEIGHT_SCALE = 0.75f
        const val MAX_HEIGHT_SCALE = 1.45f
        const val MIN_BOTTOM_OFFSET_DP = 0f
        const val MAX_BOTTOM_OFFSET_DP = 64f
        const val WALLPAPER_FILE_NAME = "keyboard_bg.jpg"
    }
}
