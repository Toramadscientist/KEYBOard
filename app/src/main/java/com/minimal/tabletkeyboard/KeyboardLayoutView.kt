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
 * Lightweight native Canvas QWERTY keyboard tailored for Android tablets.
 * Zero heavy animations, zero popup bubbles, safe key-repeat handling.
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

    private data class KeySpec(
        val label: String,
        val output: String? = null,
        val action: KeyAction = KeyAction.TEXT,
        val weight: Float = 1f,
        val isSpecial: Boolean = false,
        val repeatable: Boolean = false,
        val keyCode: Int = KeyEvent.KEYCODE_UNKNOWN,
        val bounds: RectF = RectF()
    )

    private enum class KeyAction {
        TEXT, SHIFT, BACKSPACE, ENTER, SPACE, TAB, KEY_EVENT
    }

    var listener: KeyboardListener? = null

    private var isShifted = false
    private var pressedKey: KeySpec? = null

    private val repeatHandler = Handler(Looper.getMainLooper())
    private var repeatRunnable: Runnable? = null

    private val keyGapPx = 6f * resources.displayMetrics.density
    private val cornerRadiusPx = 6f * resources.displayMetrics.density
    private val sidePaddingPx = 8f * resources.displayMetrics.density
    private val verticalPaddingPx = 8f * resources.displayMetrics.density

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 18f * resources.displayMetrics.scaledDensity
    }

    private val colorBg = context.getColor(R.color.kb_background)
    private val colorKey = context.getColor(R.color.kb_key_bg)
    private val colorSpecial = context.getColor(R.color.kb_key_special_bg)
    private val colorPressed = context.getColor(R.color.kb_key_pressed_bg)
    private val colorActive = context.getColor(R.color.kb_key_active_bg)
    private val colorText = context.getColor(R.color.kb_key_text)
    private val colorActiveText = context.getColor(R.color.kb_key_active_text)

    private val rows: List<List<KeySpec>> = listOf(
        // Row 1: Numbers
        listOf(
            KeySpec("1", "1"), KeySpec("2", "2"), KeySpec("3", "3"),
            KeySpec("4", "4"), KeySpec("5", "5"), KeySpec("6", "6"),
            KeySpec("7", "7"), KeySpec("8", "8"), KeySpec("9", "9"),
            KeySpec("0", "0"), KeySpec("-", "-"), KeySpec("=", "=")
        ),
        // Row 2: Tab + QWERTY
        listOf(
            KeySpec("TAB", action = KeyAction.TAB, weight = 1.3f, isSpecial = true),
            KeySpec("q", "q"), KeySpec("w", "w"), KeySpec("e", "e"),
            KeySpec("r", "r"), KeySpec("t", "t"), KeySpec("y", "y"),
            KeySpec("u", "u"), KeySpec("i", "i"), KeySpec("o", "o"),
            KeySpec("p", "p"),
            KeySpec("DEL", action = KeyAction.BACKSPACE, weight = 1.5f, isSpecial = true, repeatable = true)
        ),
        // Row 3: ASDFGHJKL + Enter
        listOf(
            KeySpec("a", "a"), KeySpec("s", "s"), KeySpec("d", "d"),
            KeySpec("f", "f"), KeySpec("g", "g"), KeySpec("h", "h"),
            KeySpec("j", "j"), KeySpec("k", "k"), KeySpec("l", "l"),
            KeySpec(";", ";"), KeySpec("'", "'"),
            KeySpec("ENTER", action = KeyAction.ENTER, weight = 1.7f, isSpecial = true)
        ),
        // Row 4: Shift + ZXCVBNM + punctuation
        listOf(
            KeySpec("SHIFT", action = KeyAction.SHIFT, weight = 1.5f, isSpecial = true),
            KeySpec("z", "z"), KeySpec("x", "x"), KeySpec("c", "c"),
            KeySpec("v", "v"), KeySpec("b", "b"), KeySpec("n", "n"),
            KeySpec("m", "m"), KeySpec(",", ","), KeySpec(".", "."),
            KeySpec("/", "/"),
            KeySpec("SHIFT", action = KeyAction.SHIFT, weight = 1.5f, isSpecial = true)
        ),
        // Row 5: Space + simple arrow keys
        listOf(
            KeySpec("SPACE", " ", action = KeyAction.SPACE, weight = 6.5f),
            KeySpec("←", action = KeyAction.KEY_EVENT, weight = 1.1f, isSpecial = true, repeatable = true, keyCode = KeyEvent.KEYCODE_DPAD_LEFT),
            KeySpec("→", action = KeyAction.KEY_EVENT, weight = 1.1f, isSpecial = true, repeatable = true, keyCode = KeyEvent.KEYCODE_DPAD_RIGHT)
        )
    )

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val rowHeightDp = if (isLandscape) 46f else 54f
        val rowHeightPx = rowHeightDp * resources.displayMetrics.density
        val desiredHeight = (rows.size * rowHeightPx + (rows.size - 1) * keyGapPx + verticalPaddingPx * 2).toInt()
        setMeasuredDimension(width, resolveSize(desiredHeight, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        computeKeyBounds(width.toFloat(), height.toFloat())
    }

    private fun computeKeyBounds(totalWidth: Float, totalHeight: Float) {
        // Keep keys ergonomically centered on ultra-wide tablets instead of over-stretching.
        val maxKeyboardWidthPx = 1040f * resources.displayMetrics.density
        val usableWidth = minOf(totalWidth - sidePaddingPx * 2, maxKeyboardWidthPx)
        val startOffsetX = (totalWidth - usableWidth) / 2f

        val rowCount = rows.size
        val usableHeight = totalHeight - verticalPaddingPx * 2 - keyGapPx * (rowCount - 1)
        val rowHeight = usableHeight / rowCount

        for (r in rows.indices) {
            val row = rows[r]
            val totalWeight = row.sumOf { it.weight.toDouble() }.toFloat()
            val rowGaps = keyGapPx * (row.size - 1)
            val availableRowWidth = usableWidth - rowGaps

            var x = startOffsetX
            val y = verticalPaddingPx + r * (rowHeight + keyGapPx)
            for (key in row) {
                val keyWidth = availableRowWidth * (key.weight / totalWeight)
                key.bounds.set(x, y, x + keyWidth, y + rowHeight)
                x += keyWidth + keyGapPx
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(colorBg)
        val fontMetrics = textPaint.fontMetrics
        val baselineOffset = -(fontMetrics.ascent + fontMetrics.descent) / 2f

        for (row in rows) {
            for (key in row) {
                val isShiftActive = key.action == KeyAction.SHIFT && isShifted
                val isPressed = key === pressedKey

                bgPaint.color = when {
                    isPressed -> colorPressed
                    isShiftActive -> colorActive
                    key.isSpecial -> colorSpecial
                    else -> colorKey
                }
                canvas.drawRoundRect(key.bounds, cornerRadiusPx, cornerRadiusPx, bgPaint)

                textPaint.color = if (isShiftActive) colorActiveText else colorText
                val displayLabel = if (key.action == KeyAction.TEXT && isShifted && key.label.length == 1) {
                    key.label.uppercase()
                } else {
                    key.label
                }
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
        for (row in rows) {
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
            KeyAction.TEXT -> {
                val raw = key.output ?: return
                val out = if (isShifted && raw.length == 1) raw.uppercase() else raw
                listener?.onText(out)
                if (isShifted) {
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
    }
}
