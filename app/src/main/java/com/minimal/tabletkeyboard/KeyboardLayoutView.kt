package com.minimal.tabletkeyboard

import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View

/**
 * Lightweight native Canvas QWERTY & Symbol keyboard inspired by Gboard.
 * Features zero heavy animations, zero popup bubbles, safe key-repeat handling,
 * and configurable height scaling for tablet ergonomics.
 */
class KeyboardLayoutView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    interface KeyboardListener {
        fun onText(text: String)
        fun onDelete()
        fun onKeyEvent(keyCode: Int)
    }

    private enum class KeyboardMode {
        ALPHA, SYMBOLS_1, SYMBOLS_2
    }

    private enum class KeyAction {
        TEXT, SHIFT, BACKSPACE, ENTER, SPACE, TAB, KEY_EVENT, MODE_SYMBOLS_1, MODE_SYMBOLS_2, MODE_ALPHA
    }

    private data class KeySpec(
        val label: String,
        val output: String? = null,
        val action: KeyAction = KeyAction.TEXT,
        val weight: Float = 1f,
        val isSpecial: Boolean = false,
        val isAccent: Boolean = false,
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

    private var mode = KeyboardMode.ALPHA
    private var isShifted = false
    private var pressedKey: KeySpec? = null

    private val repeatHandler = Handler(Looper.getMainLooper())
    private var repeatRunnable: Runnable? = null

    private val density = resources.displayMetrics.density
    private val keyGapX = 6f * density
    private val keyGapY = 8f * density
    private val cornerRadiusPx = 8f * density
    private val shadowOffsetPx = 1.5f * density
    private val sidePaddingPx = 8f * density
    private val verticalPaddingPx = 10f * density

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }
    private val primaryTextSizePx = 19f * resources.displayMetrics.scaledDensity
    private val secondaryTextSizePx = 13f * resources.displayMetrics.scaledDensity

    private val colorBg = context.getColor(R.color.kb_background)
    private val colorKey = context.getColor(R.color.kb_key_bg)
    private val colorSpecial = context.getColor(R.color.kb_key_special_bg)
    private val colorPressed = context.getColor(R.color.kb_key_pressed_bg)
    private val colorActive = context.getColor(R.color.kb_key_active_bg)
    private val colorEnter = context.getColor(R.color.kb_key_enter_bg)
    private val colorText = context.getColor(R.color.kb_key_text)
    private val colorActiveText = context.getColor(R.color.kb_key_active_text)
    private val colorShadow = context.getColor(R.color.kb_key_shadow)

    private val alphaRows: List<List<KeySpec>> = listOf(
        // Row 1: Numbers
        listOf(
            KeySpec("1", "1"), KeySpec("2", "2"), KeySpec("3", "3"),
            KeySpec("4", "4"), KeySpec("5", "5"), KeySpec("6", "6"),
            KeySpec("7", "7"), KeySpec("8", "8"), KeySpec("9", "9"),
            KeySpec("0", "0")
        ),
        // Row 2: Tab + QWERTY + Backspace
        listOf(
            KeySpec("TAB", action = KeyAction.TAB, weight = 1.2f, isSpecial = true),
            KeySpec("q", "q"), KeySpec("w", "w"), KeySpec("e", "e"),
            KeySpec("r", "r"), KeySpec("t", "t"), KeySpec("y", "y"),
            KeySpec("u", "u"), KeySpec("i", "i"), KeySpec("o", "o"),
            KeySpec("p", "p"),
            KeySpec("⌫", action = KeyAction.BACKSPACE, weight = 1.4f, isSpecial = true, repeatable = true)
        ),
        // Row 3: ASDFGHJKL + Enter
        listOf(
            KeySpec("a", "a"), KeySpec("s", "s"), KeySpec("d", "d"),
            KeySpec("f", "f"), KeySpec("g", "g"), KeySpec("h", "h"),
            KeySpec("j", "j"), KeySpec("k", "k"), KeySpec("l", "l"),
            KeySpec("ENTER", action = KeyAction.ENTER, weight = 1.7f, isSpecial = true, isAccent = true)
        ),
        // Row 4: Shift + ZXCVBNM + punctuation + Shift
        listOf(
            KeySpec("⇧", action = KeyAction.SHIFT, weight = 1.4f, isSpecial = true),
            KeySpec("z", "z"), KeySpec("x", "x"), KeySpec("c", "c"),
            KeySpec("v", "v"), KeySpec("b", "b"), KeySpec("n", "n"),
            KeySpec("m", "m"), KeySpec(",", ","), KeySpec(".", "."),
            KeySpec("⇧", action = KeyAction.SHIFT, weight = 1.4f, isSpecial = true)
        ),
        // Row 5: ?123 + Space + Arrows
        listOf(
            KeySpec("?123", action = KeyAction.MODE_SYMBOLS_1, weight = 1.5f, isSpecial = true),
            KeySpec("/", "/"),
            KeySpec("English", " ", action = KeyAction.SPACE, weight = 5.6f),
            KeySpec("←", action = KeyAction.KEY_EVENT, weight = 1.0f, isSpecial = true, repeatable = true, keyCode = KeyEvent.KEYCODE_DPAD_LEFT),
            KeySpec("→", action = KeyAction.KEY_EVENT, weight = 1.0f, isSpecial = true, repeatable = true, keyCode = KeyEvent.KEYCODE_DPAD_RIGHT)
        )
    )

    private val symbols1Rows: List<List<KeySpec>> = listOf(
        // Row 1: Numbers
        listOf(
            KeySpec("1", "1"), KeySpec("2", "2"), KeySpec("3", "3"),
            KeySpec("4", "4"), KeySpec("5", "5"), KeySpec("6", "6"),
            KeySpec("7", "7"), KeySpec("8", "8"), KeySpec("9", "9"),
            KeySpec("0", "0")
        ),
        // Row 2: Common symbols
        listOf(
            KeySpec("@", "@"), KeySpec("#", "#"), KeySpec("$", "$"),
            KeySpec("_", "_"), KeySpec("&", "&"), KeySpec("-", "-"),
            KeySpec("+", "+"), KeySpec("(", "("), KeySpec(")", ")"),
            KeySpec("/", "/"),
            KeySpec("⌫", action = KeyAction.BACKSPACE, weight = 1.4f, isSpecial = true, repeatable = true)
        ),
        // Row 3: Punctuation + Enter
        listOf(
            KeySpec("*", "*"), KeySpec("\"", "\""), KeySpec("'", "'"),
            KeySpec(":", ":"), KeySpec(";", ";"), KeySpec("!", "!"),
            KeySpec("?", "?"), KeySpec("\\", "\\"), KeySpec("=", "="),
            KeySpec("ENTER", action = KeyAction.ENTER, weight = 1.7f, isSpecial = true, isAccent = true)
        ),
        // Row 4: More symbols toggle + brackets/percent
        listOf(
            KeySpec("=\\<", action = KeyAction.MODE_SYMBOLS_2, weight = 1.5f, isSpecial = true),
            KeySpec("~", "~"), KeySpec("`", "`"), KeySpec("|", "|"),
            KeySpec("%", "%"), KeySpec("^", "^"), KeySpec("<", "<"),
            KeySpec(">", ">"), KeySpec("[", "["), KeySpec("]", "]"),
            KeySpec("=\\<", action = KeyAction.MODE_SYMBOLS_2, weight = 1.5f, isSpecial = true)
        ),
        // Row 5: ABC + Space + Arrows
        listOf(
            KeySpec("ABC", action = KeyAction.MODE_ALPHA, weight = 1.5f, isSpecial = true),
            KeySpec(",", ","),
            KeySpec(" ", " ", action = KeyAction.SPACE, weight = 5.6f),
            KeySpec(".", "."),
            KeySpec("←", action = KeyAction.KEY_EVENT, weight = 1.0f, isSpecial = true, repeatable = true, keyCode = KeyEvent.KEYCODE_DPAD_LEFT),
            KeySpec("→", action = KeyAction.KEY_EVENT, weight = 1.0f, isSpecial = true, repeatable = true, keyCode = KeyEvent.KEYCODE_DPAD_RIGHT)
        )
    )

    private val symbols2Rows: List<List<KeySpec>> = listOf(
        // Row 1: Braces & extra math
        listOf(
            KeySpec("1", "1"), KeySpec("2", "2"), KeySpec("3", "3"),
            KeySpec("4", "4"), KeySpec("5", "5"), KeySpec("6", "6"),
            KeySpec("7", "7"), KeySpec("8", "8"), KeySpec("9", "9"),
            KeySpec("0", "0")
        ),
        // Row 2: Currency & math
        listOf(
            KeySpec("€", "€"), KeySpec("£", "£"), KeySpec("¥", "¥"),
            KeySpec("¢", "¢"), KeySpec("°", "°"), KeySpec("÷", "÷"),
            KeySpec("×", "×"), KeySpec("§", "§"), KeySpec("•", "•"),
            KeySpec("√", "√"),
            KeySpec("⌫", action = KeyAction.BACKSPACE, weight = 1.4f, isSpecial = true, repeatable = true)
        ),
        // Row 3: Brackets & symbols
        listOf(
            KeySpec("{", "{"), KeySpec("}", "}"), KeySpec("[", "["),
            KeySpec("]", "]"), KeySpec("©", "©"), KeySpec("®", "®"),
            KeySpec("™", "™"), KeySpec("✓", "✓"), KeySpec("π", "π"),
            KeySpec("ENTER", action = KeyAction.ENTER, weight = 1.7f, isSpecial = true, isAccent = true)
        ),
        // Row 4: Back to SYMBOLS_1
        listOf(
            KeySpec("?123", action = KeyAction.MODE_SYMBOLS_1, weight = 1.5f, isSpecial = true),
            KeySpec("—", "—"), KeySpec("–", "–"), KeySpec("«", "«"),
            KeySpec("»", "»"), KeySpec("¿", "¿"), KeySpec("¡", "¡"),
            KeySpec("±", "±"), KeySpec("≠", "≠"), KeySpec("≈", "≈"),
            KeySpec("?123", action = KeyAction.MODE_SYMBOLS_1, weight = 1.5f, isSpecial = true)
        ),
        // Row 5: ABC + Space + Arrows
        listOf(
            KeySpec("ABC", action = KeyAction.MODE_ALPHA, weight = 1.5f, isSpecial = true),
            KeySpec(",", ","),
            KeySpec(" ", " ", action = KeyAction.SPACE, weight = 5.6f),
            KeySpec(".", "."),
            KeySpec("←", action = KeyAction.KEY_EVENT, weight = 1.0f, isSpecial = true, repeatable = true, keyCode = KeyEvent.KEYCODE_DPAD_LEFT),
            KeySpec("→", action = KeyAction.KEY_EVENT, weight = 1.0f, isSpecial = true, repeatable = true, keyCode = KeyEvent.KEYCODE_DPAD_RIGHT)
        )
    )

    private fun currentRows(): List<List<KeySpec>> = when (mode) {
        KeyboardMode.ALPHA -> alphaRows
        KeyboardMode.SYMBOLS_1 -> symbols1Rows
        KeyboardMode.SYMBOLS_2 -> symbols2Rows
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val baseRowHeightDp = if (isLandscape) 46f else 54f
        val rowHeightPx = baseRowHeightDp * heightScale * density
        val rowCount = currentRows().size
        val desiredHeight = (rowCount * rowHeightPx + (rowCount - 1) * keyGapY + verticalPaddingPx * 2).toInt()
        setMeasuredDimension(width, resolveSize(desiredHeight, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        computeAllKeyBounds(width.toFloat(), height.toFloat())
    }

    private fun computeAllKeyBounds(totalWidth: Float, totalHeight: Float) {
        computeBoundsFor(alphaRows, totalWidth, totalHeight)
        computeBoundsFor(symbols1Rows, totalWidth, totalHeight)
        computeBoundsFor(symbols2Rows, totalWidth, totalHeight)
    }

    private fun computeBoundsFor(rows: List<List<KeySpec>>, totalWidth: Float, totalHeight: Float) {
        // Keep keys ergonomically centered on ultra-wide tablets instead of over-stretching.
        val maxKeyboardWidthPx = 1040f * density
        val usableWidth = minOf(totalWidth - sidePaddingPx * 2, maxKeyboardWidthPx)
        val startOffsetX = (totalWidth - usableWidth) / 2f

        val rowCount = rows.size
        val usableHeight = totalHeight - verticalPaddingPx * 2 - keyGapY * (rowCount - 1)
        val rowHeight = usableHeight / rowCount

        for (r in rows.indices) {
            val row = rows[r]
            val totalWeight = row.sumOf { it.weight.toDouble() }.toFloat()
            val rowGaps = keyGapX * (row.size - 1)
            val availableRowWidth = usableWidth - rowGaps

            var x = startOffsetX
            val y = verticalPaddingPx + r * (rowHeight + keyGapY)
            for (key in row) {
                val keyWidth = availableRowWidth * (key.weight / totalWeight)
                key.bounds.set(x, y, x + keyWidth, y + rowHeight)
                x += keyWidth + keyGapX
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(colorBg)
        shadowPaint.color = colorShadow

        for (row in currentRows()) {
            for (key in row) {
                val isShiftActive = key.action == KeyAction.SHIFT && isShifted && mode == KeyboardMode.ALPHA
                val isPressed = key === pressedKey

                // Subtle Gboard-style bottom elevation shadow
                if (!isPressed) {
                    canvas.drawRoundRect(
                        key.bounds.left,
                        key.bounds.top + shadowOffsetPx,
                        key.bounds.right,
                        key.bounds.bottom + shadowOffsetPx,
                        cornerRadiusPx,
                        cornerRadiusPx,
                        shadowPaint
                    )
                }

                bgPaint.color = when {
                    isPressed -> colorPressed
                    key.isAccent -> colorEnter
                    isShiftActive -> colorActive
                    key.isSpecial -> colorSpecial
                    else -> colorKey
                }
                canvas.drawRoundRect(key.bounds, cornerRadiusPx, cornerRadiusPx, bgPaint)

                val displayLabel = if (key.action == KeyAction.TEXT && isShifted && mode == KeyboardMode.ALPHA && key.label.length == 1) {
                    key.label.uppercase()
                } else {
                    key.label
                }

                textPaint.textSize = if (displayLabel.length > 1) secondaryTextSizePx else primaryTextSizePx
                textPaint.color = when {
                    key.isAccent || isShiftActive -> colorActiveText
                    else -> colorText
                }

                val fontMetrics = textPaint.fontMetrics
                val baselineOffset = -(fontMetrics.ascent + fontMetrics.descent) / 2f
                canvas.drawText(
                    displayLabel,
                    key.bounds.centerX(),
                    key.bounds.centerY() + baselineOffset,
                    textPaint
                )
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val key = findKeyAt(event.x, event.y)
                if (key != null) {
                    pressedKey = key
                    handleKeyPress(key)
                    if (key.repeatable) {
                        startKeyRepeat(key)
                    }
                    invalidate()
                }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val current = pressedKey
                if (current != null && !current.bounds.contains(event.x, event.y)) {
                    stopKeyRepeat()
                    pressedKey = null
                    invalidate()
                }
                return true
            }
            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> {
                stopKeyRepeat()
                pressedKey = null
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDetachedFromWindow() {
        stopKeyRepeat()
        pressedKey = null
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
            KeyAction.TAB -> listener?.onKeyEvent(KeyEvent.KEYCODE_TAB)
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
            KeyAction.TEXT -> {
                val raw = key.output ?: return
                val out = if (isShifted && mode == KeyboardMode.ALPHA && raw.length == 1) {
                    raw.uppercase()
                } else {
                    raw
                }
                listener?.onText(out)
                if (isShifted && mode == KeyboardMode.ALPHA) {
                    isShifted = false
                }
            }
        }
    }

    private fun startKeyRepeat(key: KeySpec) {
        stopKeyRepeat()
        val runnable = object : Runnable {
            override fun run() {
                if (pressedKey === key) {
                    handleKeyPress(key)
                    repeatHandler.postDelayed(this, REPEAT_INTERVAL_MS)
                }
            }
        }
        repeatRunnable = runnable
        repeatHandler.postDelayed(runnable, REPEAT_INITIAL_DELAY_MS)
    }

    private fun stopKeyRepeat() {
        repeatRunnable?.let { repeatHandler.removeCallbacks(it) }
        repeatRunnable = null
    }

    companion object {
        private const val REPEAT_INITIAL_DELAY_MS = 380L
        private const val REPEAT_INTERVAL_MS = 55L
        const val MIN_HEIGHT_SCALE = 0.75f
        const val MAX_HEIGHT_SCALE = 1.45f
    }
}
