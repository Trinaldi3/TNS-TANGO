package com.example.tns_tango.feature.owner

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max

/** Grafik batang kustom untuk ringkasan bulanan dengan skala Y dan legenda warna. */
class MonthlyBarChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE0E6E2.toInt()
        strokeWidth = dp(1f)
    }
    private val axisTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF55655E.toInt()
        textSize = dp(10f)
        textAlign = Paint.Align.RIGHT
    }
    private val unitTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF0B4938.toInt()
        textSize = dp(10f)
        textAlign = Paint.Align.LEFT
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF0B4938.toInt()
        style = Paint.Style.FILL
    }
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF8BC34A.toInt()
        style = Paint.Style.FILL
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF4A5A53.toInt()
        textSize = dp(10.5f)
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF0B4938.toInt()
        textSize = dp(10.5f)
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    private val legendTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF33443C.toInt()
        textSize = dp(10f)
        textAlign = Paint.Align.LEFT
    }

    private var labels: List<String> = emptyList()
    private var values: List<Float> = emptyList()

    fun setData(monthLabels: List<String>, chartValues: List<Float>) {
        labels = monthLabels
        values = chartValues
        contentDescription = monthLabels.zip(chartValues).joinToString { (month, value) -> "$month: ${value.toInt()}" }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0 || values.isEmpty()) return

        val paddingLeftScale = dp(46f)
        val paddingRightPlot = dp(12f)
        val paddingTopPlot = dp(38f)
        val paddingBottomPlot = dp(28f)

        val plotLeft = paddingLeftScale
        val plotRight = width - paddingRightPlot
        val plotTop = paddingTopPlot
        val plotBottom = height - paddingBottomPlot

        val plotWidth = max(dp(40f), plotRight - plotLeft)
        val plotHeight = max(dp(40f), plotBottom - plotTop)

        canvas.drawText("Skala (kg)", dp(4f), dp(16f), unitTextPaint)
        drawLegend(canvas, width - dp(12f))

        val maxRaw = values.maxOrNull() ?: 100f
        val maxScale = ceilNice(maxRaw)

        for (i in 0..3) {
            val ratio = i / 3f
            val y = plotBottom - plotHeight * (1f - ratio)
            val scaleVal = maxScale * (1f - ratio)

            canvas.drawLine(plotLeft, y, plotRight, y, gridPaint)
            val valStr = scaleVal.toInt().toString()
            canvas.drawText(valStr, plotLeft - dp(6f), y + dp(3.5f), axisTextPaint)
        }

        val slot = plotWidth / values.size
        val barWidth = minOf(dp(28f), slot * 0.48f)

        values.forEachIndexed { index, raw ->
            val value = raw.coerceAtLeast(0f)
            val barHeight = (value / maxScale) * plotHeight
            val centerX = plotLeft + slot * (index + 0.5f)
            val rect = RectF(centerX - barWidth / 2f, plotBottom - barHeight, centerX + barWidth / 2f, plotBottom)

            canvas.drawRoundRect(rect, dp(6f), dp(6f), if (index == values.lastIndex) highlightPaint else barPaint)
            canvas.drawText(labels.getOrNull(index).orEmpty(), centerX, height - dp(8f), labelPaint)

            val valY = max(plotTop - dp(2f), rect.top - dp(5f))
            canvas.drawText(value.toInt().toString(), centerX, valY, valuePaint)
        }
    }

    private fun drawLegend(canvas: Canvas, rightPos: Float) {
        val rectSize = dp(10f)
        val textLalu = "Periode lalu"
        val textTerbaru = "Terbaru"

        val wTerbaru = legendTextPaint.measureText(textTerbaru) + rectSize + dp(8f)
        val wLalu = legendTextPaint.measureText(textLalu) + rectSize + dp(12f)

        val startXTerbaru = rightPos - wTerbaru
        val startXLalu = startXTerbaru - wLalu

        canvas.drawRoundRect(RectF(startXLalu, dp(7f), startXLalu + rectSize, dp(7f) + rectSize), dp(2f), dp(2f), barPaint)
        canvas.drawText(textLalu, startXLalu + rectSize + dp(4f), dp(15f), legendTextPaint)

        canvas.drawRoundRect(RectF(startXTerbaru, dp(7f), startXTerbaru + rectSize, dp(7f) + rectSize), dp(2f), dp(2f), highlightPaint)
        canvas.drawText(textTerbaru, startXTerbaru + rectSize + dp(4f), dp(15f), legendTextPaint)
    }

    private fun ceilNice(value: Float): Float {
        if (value <= 0f) return 100f
        val target = value * 1.15f
        val step = when {
            target <= 100f -> 20f
            target <= 500f -> 100f
            target <= 1000f -> 200f
            else -> 5000f
        }
        return ceil(target / step) * step
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density
}
