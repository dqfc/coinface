package com.coinface.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class FlyView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var onCrash: ((Int) -> Unit)? = null

    private val face: Bitmap = BitmapFactory.decodeResource(resources, Sprite.drawable(context))
        .apply { setHasMipMap(true) } // drawn much smaller than its real size
    private val pipe: Bitmap = BitmapFactory.decodeResource(resources, R.drawable.pipe)

    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val scoreFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val scoreStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF000000.toInt()
        textAlign = Paint.Align.CENTER
        style = Paint.Style.STROKE
        isFakeBoldText = true
    }

    private class Pipe(var x: Float, val gapCenter: Float, var scored: Boolean = false)

    private val pipes = ArrayList<Pipe>()
    private val tmp = RectF()
    private val hitBox = RectF()

    // Sizes, set in onSizeChanged
    private var birdSize = 0f
    private var birdX = 0f
    private var pipeW = 0f
    private var capW = 0f
    private var capH = 0f
    private var gap = 0f
    private var spacing = 0f
    private var speed = 0f
    private var gravity = 0f
    private var flapVelocity = 0f

    // State
    private var birdY = 0f
    private var velocity = 0f
    private var score = 0
    private var started = false
    private var crashed = false
    private var running = false
    private var lastNanos = 0L
    private var idleTime = 0f

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val s = min(w, h).toFloat()
        birdSize = s * 0.14f
        birdX = w * 0.28f
        pipeW = s * 0.2f
        capW = pipeW * 1.15f
        capH = capW * pipe.height / pipe.width
        gap = max(h * 0.27f, birdSize * 3.2f)
        spacing = max(w * 0.62f, pipeW * 3.2f)
        speed = s * 0.5f
        gravity = h * 2.4f
        flapVelocity = -h * 0.72f
        scoreFill.textSize = s * 0.16f
        scoreStroke.textSize = s * 0.16f
        scoreStroke.strokeWidth = s * 0.012f
        reset()
    }

    private fun reset() {
        pipes.clear()
        birdY = height / 2f - birdSize / 2f
        velocity = 0f
        score = 0
        started = false
        crashed = false
        lastNanos = 0L
    }

    fun resume() {
        running = true
        lastNanos = 0L
        postInvalidateOnAnimation()
    }

    fun pause() {
        running = false
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN && !crashed) {
            if (!started) {
                started = true
                spawnPipe(width + pipeW)
            }
            velocity = flapVelocity
            return true
        }
        return event.actionMasked == MotionEvent.ACTION_DOWN
    }

    private fun spawnPipe(x: Float) {
        val margin = capH + birdSize * 0.5f
        val minC = margin + gap / 2f
        val maxC = height - margin - gap / 2f
        val center = if (maxC > minC) Random.nextFloat() * (maxC - minC) + minC else height / 2f
        pipes.add(Pipe(x, center))
    }

    private fun update(dt: Float) {
        if (!started) {
            idleTime += dt
            birdY = height / 2f - birdSize / 2f + kotlin.math.sin(idleTime * 5f) * birdSize * 0.15f
            return
        }

        velocity += gravity * dt
        birdY += velocity * dt
        if (birdY < 0f) {
            birdY = 0f
            velocity = 0f
        }

        for (p in pipes) p.x -= speed * dt
        pipes.removeAll { it.x + capW < 0f }
        val last = pipes.lastOrNull()
        if (last == null || last.x < width - spacing) spawnPipe((last?.x ?: width.toFloat()) + spacing)

        val inset = birdSize * 0.12f
        hitBox.set(birdX + inset, birdY + inset, birdX + birdSize - inset, birdY + birdSize - inset)

        var hit = birdY + birdSize >= height
        for (p in pipes) {
            if (!p.scored && p.x + pipeW < birdX) {
                p.scored = true
                score++
            }
            val capLeft = p.x - (capW - pipeW) / 2f
            val gapTop = p.gapCenter - gap / 2f
            val gapBottom = p.gapCenter + gap / 2f
            if (RectF.intersects(hitBox, RectF(p.x, 0f, p.x + pipeW, gapTop)) ||
                RectF.intersects(hitBox, RectF(capLeft, gapTop - capH, capLeft + capW, gapTop)) ||
                RectF.intersects(hitBox, RectF(p.x, gapBottom, p.x + pipeW, height.toFloat())) ||
                RectF.intersects(hitBox, RectF(capLeft, gapBottom, capLeft + capW, gapBottom + capH))
            ) {
                hit = true
            }
        }

        if (hit) {
            crashed = true
            running = false
            post { onCrash?.invoke(score) }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width == 0 || height == 0) return

        val now = System.nanoTime()
        if (running && !crashed) {
            val dt = if (lastNanos == 0L) 0f else min((now - lastNanos) / 1e9f, 0.05f)
            update(dt)
        }
        lastNanos = now

        for (p in pipes) drawPipe(canvas, p)

        val angle = if (started) (velocity / -flapVelocity * 35f).coerceIn(-25f, 70f) else 0f
        canvas.save()
        canvas.rotate(angle, birdX + birdSize / 2f, birdY + birdSize / 2f)
        tmp.set(birdX, birdY, birdX + birdSize, birdY + birdSize)
        canvas.drawBitmap(face, null, tmp, bitmapPaint)
        canvas.restore()

        if (started) {
            val y = height * 0.18f
            canvas.drawText(score.toString(), width / 2f, y, scoreStroke)
            canvas.drawText(score.toString(), width / 2f, y, scoreFill)
        }

        if (running && !crashed) postInvalidateOnAnimation()
    }

    private fun drawPipe(canvas: Canvas, p: Pipe) {
        val capLeft = p.x - (capW - pipeW) / 2f
        val gapTop = p.gapCenter - gap / 2f
        val gapBottom = p.gapCenter + gap / 2f

        // Top pipe: stretched body, then cap at the gap
        tmp.set(p.x, 0f, p.x + pipeW, gapTop - capH)
        if (tmp.height() > 0f) canvas.drawBitmap(pipe, null, tmp, bitmapPaint)
        tmp.set(capLeft, gapTop - capH, capLeft + capW, gapTop)
        canvas.drawBitmap(pipe, null, tmp, bitmapPaint)

        // Bottom pipe: cap at the gap, then stretched body
        tmp.set(capLeft, gapBottom, capLeft + capW, gapBottom + capH)
        canvas.drawBitmap(pipe, null, tmp, bitmapPaint)
        tmp.set(p.x, gapBottom + capH, p.x + pipeW, height.toFloat())
        if (tmp.height() > 0f) canvas.drawBitmap(pipe, null, tmp, bitmapPaint)
    }
}
