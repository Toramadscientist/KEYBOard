package com.keyboard.app

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

/**
 * Pure Canvas SVG-style vector icon renderer (zero bitmap/drawable bloat).
 * Draws crisp, resolution-independent icons for keyboard keys, toolbar buttons,
 * and emoji category tabs.
 */
object KeyboardIcons {

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val path = Path()
    private val rect = RectF()

    fun drawGear(canvas: Canvas, cx: Float, cy: Float, d: Float, color: Int) {
        strokePaint.color = color
        strokePaint.strokeWidth = 1.6f * d
        val rOuter = 6.8f * d
        val rInner = 2.6f * d
        canvas.drawCircle(cx, cy, rInner, strokePaint)
        for (i in 0 until 6) {
            val angle = Math.toRadians(i * 60.0)
            val x1 = cx + (Math.cos(angle) * 4.5f * d).toFloat()
            val y1 = cy + (Math.sin(angle) * 4.5f * d).toFloat()
            val x2 = cx + (Math.cos(angle) * rOuter).toFloat()
            val y2 = cy + (Math.sin(angle) * rOuter).toFloat()
            canvas.drawLine(x1, y1, x2, y2, strokePaint)
        }
    }

    fun drawClipboard(canvas: Canvas, cx: Float, cy: Float, d: Float, color: Int) {
        strokePaint.color = color
        strokePaint.strokeWidth = 1.6f * d
        val w = 10.5f * d
        val h = 13f * d
        rect.set(cx - w / 2f, cy - h / 2f + 1f * d, cx + w / 2f, cy + h / 2f + 1f * d)
        canvas.drawRoundRect(rect, 2f * d, 2f * d, strokePaint)
        val clipW = 5.2f * d
        rect.set(cx - clipW / 2f, rect.top - 2.2f * d, cx + clipW / 2f, rect.top + 1.4f * d)
        canvas.drawRoundRect(rect, 1.2f * d, 1.2f * d, strokePaint)
        canvas.drawLine(cx - 2.8f * d, cy + 0.5f * d, cx + 2.8f * d, cy + 0.5f * d, strokePaint)
        canvas.drawLine(cx - 2.8f * d, cy + 3.6f * d, cx + 2.8f * d, cy + 3.6f * d, strokePaint)
    }

    fun drawEmojiFace(canvas: Canvas, cx: Float, cy: Float, d: Float, color: Int) {
        strokePaint.color = color
        strokePaint.strokeWidth = 1.6f * d
        fillPaint.color = color
        val r = 7.0f * d
        canvas.drawCircle(cx, cy, r, strokePaint)
        canvas.drawCircle(cx - 2.3f * d, cy - 1.5f * d, 1.0f * d, fillPaint)
        canvas.drawCircle(cx + 2.3f * d, cy - 1.5f * d, 1.0f * d, fillPaint)
        rect.set(cx - 3.5f * d, cy - 2.0f * d, cx + 3.5f * d, cy + 3.6f * d)
        canvas.drawArc(rect, 20f, 140f, false, strokePaint)
    }

    fun drawTranslate(canvas: Canvas, cx: Float, cy: Float, d: Float, color: Int) {
        strokePaint.color = color
        strokePaint.strokeWidth = 1.55f * d
        // Crisp "A <-> 文" / globe-translate vector
        val r = 6.5f * d
        canvas.drawCircle(cx, cy, r, strokePaint)
        rect.set(cx - 2.8f * d, cy - r, cx + 2.8f * d, cy + r)
        canvas.drawOval(rect, strokePaint)
        canvas.drawLine(cx - r, cy - 2.0f * d, cx + r, cy - 2.0f * d, strokePaint)
        canvas.drawLine(cx - r, cy + 2.0f * d, cx + r, cy + 2.0f * d, strokePaint)
    }

    fun drawEditCursor(canvas: Canvas, cx: Float, cy: Float, d: Float, color: Int) {
        strokePaint.color = color
        strokePaint.strokeWidth = 1.6f * d
        val len = 6.2f * d
        canvas.drawLine(cx - len, cy, cx + len, cy, strokePaint)
        canvas.drawLine(cx, cy - len, cx, cy + len, strokePaint)
        // Arrow tips
        canvas.drawLine(cx - len, cy, cx - len + 2.2f * d, cy - 2.2f * d, strokePaint)
        canvas.drawLine(cx - len, cy, cx - len + 2.2f * d, cy + 2.2f * d, strokePaint)
        canvas.drawLine(cx + len, cy, cx + len - 2.2f * d, cy - 2.2f * d, strokePaint)
        canvas.drawLine(cx + len, cy, cx + len - 2.2f * d, cy + 2.2f * d, strokePaint)
    }

    fun drawShift(canvas: Canvas, cx: Float, cy: Float, d: Float, color: Int, filled: Boolean, capsLock: Boolean) {
        path.reset()
        val w = 7.5f * d
        val h = 7.0f * d
        val stemW = 3.2f * d
        path.moveTo(cx, cy - h)
        path.lineTo(cx + w, cy + 0.5f * d)
        path.lineTo(cx + stemW, cy + 0.5f * d)
        path.lineTo(cx + stemW, cy + 6.0f * d)
        path.lineTo(cx - stemW, cy + 6.0f * d)
        path.lineTo(cx - stemW, cy + 0.5f * d)
        path.lineTo(cx - w, cy + 0.5f * d)
        path.close()

        if (filled) {
            fillPaint.color = color
            canvas.drawPath(path, fillPaint)
        } else {
            strokePaint.color = color
            strokePaint.strokeWidth = 1.8f * d
            canvas.drawPath(path, strokePaint)
        }
        if (capsLock) {
            fillPaint.color = color
            rect.set(cx - stemW - 1f * d, cy + 7.5f * d, cx + stemW + 1f * d, cy + 9.2f * d)
            canvas.drawRoundRect(rect, 0.8f * d, 0.8f * d, fillPaint)
        }
    }

    fun drawBackspace(canvas: Canvas, cx: Float, cy: Float, d: Float, color: Int) {
        strokePaint.color = color
        strokePaint.strokeWidth = 1.8f * d
        path.reset()
        val left = cx - 9f * d
        val right = cx + 8.5f * d
        val top = cy - 6f * d
        val bottom = cy + 6f * d
        path.moveTo(left, cy)
        path.lineTo(left + 4.5f * d, top)
        path.lineTo(right, top)
        path.lineTo(right, bottom)
        path.lineTo(left + 4.5f * d, bottom)
        path.close()
        canvas.drawPath(path, strokePaint)

        // X inside
        val xCx = cx + 1.5f * d
        val xR = 2.6f * d
        canvas.drawLine(xCx - xR, cy - xR, xCx + xR, cy + xR, strokePaint)
        canvas.drawLine(xCx + xR, cy - xR, xCx - xR, cy + xR, strokePaint)
    }

    fun drawEnter(canvas: Canvas, cx: Float, cy: Float, d: Float, color: Int) {
        strokePaint.color = color
        strokePaint.strokeWidth = 2.0f * d
        path.reset()
        path.moveTo(cx + 6.5f * d, cy - 4.5f * d)
        path.lineTo(cx + 6.5f * d, cy + 1.5f * d)
        path.lineTo(cx - 6.5f * d, cy + 1.5f * d)
        canvas.drawPath(path, strokePaint)
        // Arrowhead
        canvas.drawLine(cx - 6.5f * d, cy + 1.5f * d, cx - 2.5f * d, cy - 2.2f * d, strokePaint)
        canvas.drawLine(cx - 6.5f * d, cy + 1.5f * d, cx - 2.5f * d, cy + 5.2f * d, strokePaint)
    }

    fun drawEnterAction(canvas: Canvas, cx: Float, cy: Float, d: Float, color: Int, imeAction: Int) {
        strokePaint.color = color
        strokePaint.strokeWidth = 2.0f * d
        when (imeAction) {
            android.view.inputmethod.EditorInfo.IME_ACTION_SEND -> {
                // Paper-plane send icon
                path.reset()
                path.moveTo(cx - 6.5f * d, cy - 5.5f * d)
                path.lineTo(cx + 7.5f * d, cy)
                path.lineTo(cx - 6.5f * d, cy + 5.5f * d)
                path.lineTo(cx - 3.5f * d, cy)
                path.close()
                canvas.drawPath(path, strokePaint)
                canvas.drawLine(cx - 3.5f * d, cy, cx + 3.0f * d, cy, strokePaint)
            }
            android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH -> {
                // Magnifying glass
                canvas.drawCircle(cx - 1.5f * d, cy - 1.5f * d, 4.8f * d, strokePaint)
                canvas.drawLine(cx + 2.0f * d, cy + 2.0f * d, cx + 6.5f * d, cy + 6.5f * d, strokePaint)
            }
            android.view.inputmethod.EditorInfo.IME_ACTION_DONE -> {
                // Checkmark
                path.reset()
                path.moveTo(cx - 6.0f * d, cy + 0.5f * d)
                path.lineTo(cx - 1.5f * d, cy + 5.0f * d)
                path.lineTo(cx + 6.5f * d, cy - 4.5f * d)
                canvas.drawPath(path, strokePaint)
            }
            android.view.inputmethod.EditorInfo.IME_ACTION_NEXT -> {
                // Arrow to vertical bar
                canvas.drawLine(cx - 6.5f * d, cy, cx + 3.0f * d, cy, strokePaint)
                canvas.drawLine(cx - 0.5f * d, cy - 3.8f * d, cx + 3.0f * d, cy, strokePaint)
                canvas.drawLine(cx - 0.5f * d, cy + 3.8f * d, cx + 3.0f * d, cy, strokePaint)
                canvas.drawLine(cx + 5.8f * d, cy - 4.5f * d, cx + 5.8f * d, cy + 4.5f * d, strokePaint)
            }
            android.view.inputmethod.EditorInfo.IME_ACTION_GO -> {
                // Right arrow
                canvas.drawLine(cx - 6.5f * d, cy, cx + 6.5f * d, cy, strokePaint)
                canvas.drawLine(cx + 2.0f * d, cy - 4.2f * d, cx + 6.5f * d, cy, strokePaint)
                canvas.drawLine(cx + 2.0f * d, cy + 4.2f * d, cx + 6.5f * d, cy, strokePaint)
            }
            else -> drawEnter(canvas, cx, cy, d, color)
        }
    }

    fun drawMic(canvas: Canvas, cx: Float, cy: Float, d: Float, color: Int) {
        strokePaint.color = color
        strokePaint.strokeWidth = 1.6f * d
        rect.set(cx - 2.6f * d, cy - 6.5f * d, cx + 2.6f * d, cy + 1.2f * d)
        canvas.drawRoundRect(rect, 2.6f * d, 2.6f * d, strokePaint)
        rect.set(cx - 5.2f * d, cy - 2.5f * d, cx + 5.2f * d, cy + 4.2f * d)
        canvas.drawArc(rect, 0f, 180f, false, strokePaint)
        canvas.drawLine(cx, cy + 4.2f * d, cx, cy + 7.0f * d, strokePaint)
        canvas.drawLine(cx - 3.0f * d, cy + 7.0f * d, cx + 3.0f * d, cy + 7.0f * d, strokePaint)
    }

    fun drawResize(canvas: Canvas, cx: Float, cy: Float, d: Float, color: Int) {
        strokePaint.color = color
        strokePaint.strokeWidth = 1.6f * d
        // Frame + diagonal resize arrows
        rect.set(cx - 6.2f * d, cy - 5.2f * d, cx + 6.2f * d, cy + 5.2f * d)
        canvas.drawRoundRect(rect, 1.8f * d, 1.8f * d, strokePaint)
        canvas.drawLine(cx - 3.2f * d, cy + 2.4f * d, cx + 3.2f * d, cy - 2.4f * d, strokePaint)
        canvas.drawLine(cx + 0.6f * d, cy - 2.4f * d, cx + 3.2f * d, cy - 2.4f * d, strokePaint)
        canvas.drawLine(cx + 3.2f * d, cy - 2.4f * d, cx + 3.2f * d, cy + 0.2f * d, strokePaint)
    }

    fun drawMenuTileIcon(canvas: Canvas, id: String, cx: Float, cy: Float, d: Float, color: Int) {
        when (id) {
            "clipboard" -> drawClipboard(canvas, cx, cy, d, color)
            "edit" -> drawEditCursor(canvas, cx, cy, d, color)
            "translate" -> drawTranslate(canvas, cx, cy, d, color)
            "voice" -> drawMic(canvas, cx, cy, d, color)
            "resize" -> drawResize(canvas, cx, cy, d, color)
            "settings" -> drawGear(canvas, cx, cy, d, color)
            "lang" -> {
                strokePaint.color = color
                strokePaint.strokeWidth = 1.55f * d
                val r = 6.5f * d
                canvas.drawCircle(cx, cy, r, strokePaint)
                canvas.drawLine(cx - r, cy, cx + r, cy, strokePaint)
                canvas.drawLine(cx, cy - r, cx, cy + r, strokePaint)
            }
            "numpad", "numrow", "fn" -> {
                strokePaint.color = color
                strokePaint.strokeWidth = 1.5f * d
                rect.set(cx - 6.8f * d, cy - 5.2f * d, cx + 6.8f * d, cy + 5.2f * d)
                canvas.drawRoundRect(rect, 2f * d, 2f * d, strokePaint)
                canvas.drawLine(cx - 2.2f * d, cy - 5.2f * d, cx - 2.2f * d, cy + 5.2f * d, strokePaint)
                canvas.drawLine(cx + 2.2f * d, cy - 5.2f * d, cx + 2.2f * d, cy + 5.2f * d, strokePaint)
                canvas.drawLine(cx - 6.8f * d, cy, cx + 6.8f * d, cy, strokePaint)
            }
            "sound" -> {
                strokePaint.color = color
                strokePaint.strokeWidth = 1.6f * d
                path.reset()
                path.moveTo(cx - 5.2f * d, cy - 2.2f * d)
                path.lineTo(cx - 2.0f * d, cy - 2.2f * d)
                path.lineTo(cx + 2.2f * d, cy - 5.5f * d)
                path.lineTo(cx + 2.2f * d, cy + 5.5f * d)
                path.lineTo(cx - 2.0f * d, cy + 2.2f * d)
                path.lineTo(cx - 5.2f * d, cy + 2.2f * d)
                path.close()
                canvas.drawPath(path, strokePaint)
                rect.set(cx + 2.8f * d, cy - 3.5f * d, cx + 6.6f * d, cy + 3.5f * d)
                canvas.drawArc(rect, -55f, 110f, false, strokePaint)
            }
            "onehand" -> {
                strokePaint.color = color
                strokePaint.strokeWidth = 1.55f * d
                rect.set(cx - 5.0f * d, cy - 6.5f * d, cx + 5.0f * d, cy + 6.5f * d)
                canvas.drawRoundRect(rect, 1.8f * d, 1.8f * d, strokePaint)
                rect.set(cx - 2.6f * d, cy - 1.5f * d, cx + 3.5f * d, cy + 4.2f * d)
                canvas.drawRoundRect(rect, 1.0f * d, 1.0f * d, strokePaint)
            }
            "glide" -> {
                strokePaint.color = color
                strokePaint.strokeWidth = 1.6f * d
                canvas.drawLine(cx - 6.5f * d, cy, cx + 6.5f * d, cy, strokePaint)
                canvas.drawLine(cx - 6.5f * d, cy, cx - 3.5f * d, cy - 2.8f * d, strokePaint)
                canvas.drawLine(cx - 6.5f * d, cy, cx - 3.5f * d, cy + 2.8f * d, strokePaint)
                canvas.drawLine(cx + 6.5f * d, cy, cx + 3.5f * d, cy - 2.8f * d, strokePaint)
                canvas.drawLine(cx + 6.5f * d, cy, cx + 3.5f * d, cy + 2.8f * d, strokePaint)
            }
            else -> drawGear(canvas, cx, cy, d, color)
        }
    }

    fun drawEmojiCategoryIcon(canvas: Canvas, cat: EmojiData.Category, cx: Float, cy: Float, d: Float, color: Int) {
        strokePaint.color = color
        strokePaint.strokeWidth = 1.5f * d
        fillPaint.color = color
        when (cat) {
            EmojiData.Category.RECENT -> {
                canvas.drawCircle(cx, cy, 6.2f * d, strokePaint)
                canvas.drawLine(cx, cy, cx, cy - 3.5f * d, strokePaint)
                canvas.drawLine(cx, cy, cx + 2.8f * d, cy + 1.4f * d, strokePaint)
            }
            EmojiData.Category.SMILEYS -> {
                drawEmojiFace(canvas, cx, cy, d * 0.9f, color)
            }
            EmojiData.Category.PEOPLE -> {
                canvas.drawCircle(cx, cy - 2.8f * d, 2.5f * d, strokePaint)
                rect.set(cx - 5f * d, cy + 1.2f * d, cx + 5f * d, cy + 7.5f * d)
                canvas.drawArc(rect, 180f, 180f, false, strokePaint)
            }
            EmojiData.Category.NATURE -> {
                path.reset()
                path.moveTo(cx - 5f * d, cy + 5f * d)
                path.quadTo(cx - 5f * d, cy - 5f * d, cx + 5f * d, cy - 5f * d)
                path.quadTo(cx + 5f * d, cy + 5f * d, cx - 5f * d, cy + 5f * d)
                canvas.drawPath(path, strokePaint)
                canvas.drawLine(cx - 5f * d, cy + 5f * d, cx + 1.5f * d, cy - 1.5f * d, strokePaint)
            }
            EmojiData.Category.FOOD -> {
                rect.set(cx - 4.5f * d, cy - 2.5f * d, cx + 3.5f * d, cy + 5.0f * d)
                canvas.drawRoundRect(rect, 2f * d, 2f * d, strokePaint)
                rect.set(cx + 2.5f * d, cy - 1.2f * d, cx + 5.8f * d, cy + 2.5f * d)
                canvas.drawArc(rect, -90f, 180f, false, strokePaint)
            }
            EmojiData.Category.TRAVEL -> {
                path.reset()
                path.moveTo(cx - 6f * d, cy)
                path.lineTo(cx + 6f * d, cy)
                path.moveTo(cx - 1f * d, cy - 5.5f * d)
                path.lineTo(cx + 2f * d, cy)
                path.lineTo(cx - 1f * d, cy + 5.5f * d)
                canvas.drawPath(path, strokePaint)
            }
            EmojiData.Category.ACTIVITIES -> {
                canvas.drawCircle(cx, cy, 6.2f * d, strokePaint)
                rect.set(cx - 6.2f * d, cy - 3.0f * d, cx + 6.2f * d, cy + 3.0f * d)
                canvas.drawArc(rect, 15f, 150f, false, strokePaint)
            }
            EmojiData.Category.OBJECTS -> {
                canvas.drawCircle(cx, cy - 1.5f * d, 4.2f * d, strokePaint)
                canvas.drawLine(cx - 2f * d, cy + 4.2f * d, cx + 2f * d, cy + 4.2f * d, strokePaint)
                canvas.drawLine(cx - 1.5f * d, cy + 6.0f * d, cx + 1.5f * d, cy + 6.0f * d, strokePaint)
            }
            EmojiData.Category.SYMBOLS -> {
                path.reset()
                path.moveTo(cx, cy + 5.2f * d)
                path.cubicTo(cx - 8f * d, cy + 0.5f * d, cx - 5.5f * d, cy - 6f * d, cx, cy - 2f * d)
                path.cubicTo(cx + 5.5f * d, cy - 6f * d, cx + 8f * d, cy + 0.5f * d, cx, cy + 5.2f * d)
                canvas.drawPath(path, strokePaint)
            }
            EmojiData.Category.FLAGS -> {
                canvas.drawLine(cx - 4f * d, cy - 5.5f * d, cx - 4f * d, cy + 6f * d, strokePaint)
                rect.set(cx - 4f * d, cy - 5.5f * d, cx + 5f * d, cy + 0.5f * d)
                canvas.drawRect(rect, strokePaint)
            }
        }
    }
}
