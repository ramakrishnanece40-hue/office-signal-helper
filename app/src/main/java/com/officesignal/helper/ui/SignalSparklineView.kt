package com.officesignal.helper.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View

class SignalSparklineView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val samples = ArrayDeque<Int>(30)

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#14B8A6")
        strokeWidth = 5f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#334155")
        strokeWidth = 2f
        style = Paint.Style.STROKE
        pathEffect = DashPathEffect(floatArrayOf(10f, 10f), 0f)
    }

    private val weakZonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#33EF4444")
        style = Paint.Style.FILL
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#94A3B8")
        textSize = 24f
    }

    private val path = Path()

    fun pushSample(dbm: Int?) {
        if (dbm == null) return
        samples.addLast(dbm.coerceIn(-125, -50))
        while (samples.size > 30) {
            samples.removeFirst()
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val minDbm = -125f
        val maxDbm = -50f
        fun yFor(dbm: Float): Float {
            val norm = (dbm - minDbm) / (maxDbm - minDbm)
            return h - norm * (h - 20f) - 10f
        }

        val yWeak = yFor(-105f)
        canvas.drawRect(0f, yWeak, w, h, weakZonePaint)

        val yGood = yFor(-85f)
        canvas.drawLine(0f, yGood, w, yGood, gridPaint)
        canvas.drawLine(0f, yWeak, w, yWeak, gridPaint)

        canvas.drawText("-85", 8f, yGood - 6f, labelPaint)
        canvas.drawText("-105", 8f, yWeak - 6f, labelPaint)

        if (samples.size < 2) return

        path.reset()
        val list = samples.toList()
        val stepX = w / (list.size - 1).coerceAtLeast(1)
        list.forEachIndexed { idx, value ->
            val x = idx * stepX
            val y = yFor(value.toFloat())
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        val lastVal = list.last()
        linePaint.color = when {
            lastVal >= -90 -> Color.parseColor("#22C55E")
            lastVal >= -105 -> Color.parseColor("#F59E0B")
            else -> Color.parseColor("#EF4444")
        }
        canvas.drawPath(path, linePaint)
    }
}
