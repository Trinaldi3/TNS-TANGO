package com.example.tns_tango.feature.dashboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow

/**
 * Grafik batang SIPEKA: skala sumbu Y rapi, angka di atas batang, legenda,
 * dan label sumbu X yang boleh dua baris (pisahkan dengan "\n", mis. "19 Nov\n13:40")
 * serta otomatis mengecil agar tidak saling menumpuk.
 */
class SipekaBarChartView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    data class Entry(val label: String, val value: Float)

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFDCE4DF.toInt()
        strokeWidth = dp(1f)
    }
    private val axisTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF3F4F48.toInt()
        textSize = dp(11f)
        textAlign = Paint.Align.RIGHT
    }
    private val unitTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF0B4938.toInt()
        textSize = dp(11f)
        textAlign = Paint.Align.LEFT
        typeface = Typeface.DEFAULT_BOLD
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF2F3E38.toInt()
        textSize = dp(10.5f)
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    private val subLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF5B6B64.toInt()
        textSize = dp(10f)
        textAlign = Paint.Align.CENTER
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF0B4938.toInt()
        textSize = dp(11.5f)
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    private val barDarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF0B4938.toInt()
        style = Paint.Style.FILL
    }
    private val barLimePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF8BC34A.toInt()
        style = Paint.Style.FILL
    }
    private val legendTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF33443C.toInt()
        textSize = dp(11f)
        textAlign = Paint.Align.LEFT
    }

    private var entries: List<Entry> = emptyList()
    private var unitName: String = "kg"

    fun setEntries(items: List<Entry>, unit: String = "kg") {
        entries = items
        unitName = unit
        contentDescription = items.joinToString { "${it.label.replace("\n", " ")}: ${it.value.toInt()} $unit" }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return

        val hasTwoLineLabels = entries.any { it.label.contains('\n') }
        val plotLeft = dp(44f)
        val plotRight = width - dp(10f)
        val plotTop = dp(40f)
        val plotBottom = height - if (hasTwoLineLabels) dp(40f) else dp(26f)
        val plotWidth = max(dp(40f), plotRight - plotLeft)
        val plotHeight = max(dp(40f), plotBottom - plotTop)

        canvas.drawText("Skala ($unitName)", dp(2f), dp(16f), unitTextPaint)
        drawLegend(canvas, width - dp(8f))

        if (entries.isEmpty()) return

        val (step, maxScale) = niceScale(entries.maxOf { it.value })
        val tickCount = (maxScale / step).toInt().coerceIn(1, 8)

        for (i in 0..tickCount) {
            val value = step * i
            val y = plotBottom - plotHeight * (value / maxScale)
            canvas.drawLine(plotLeft, y, plotRight, y, gridPaint)
            canvas.drawText(formatAxis(value), plotLeft - dp(6f), y + dp(4f), axisTextPaint)
        }

        val slot = plotWidth / entries.size
        val barWidth = minOf(dp(28f), slot * 0.5f)
        val maxLabelWidth = slot - dp(2f)

        entries.forEachIndexed { index, item ->
            val v = item.value.coerceAtLeast(0f)
            val barHeight = (v / maxScale) * plotHeight
            val cx = plotLeft + slot * (index + 0.5f)
            val rect = RectF(cx - barWidth / 2f, plotBottom - barHeight, cx + barWidth / 2f, plotBottom)
            canvas.drawRoundRect(rect, dp(6f), dp(6f), if (index == entries.lastIndex) barLimePaint else barDarkPaint)

            val valueText = if (v >= 1_000) String.format(Locale("id", "ID"), "%,.0f", v) else v.toInt().toString()
            fitText(valuePaint, valueText, maxLabelWidth + dp(4f), dp(9f))
            canvas.drawText(valueText, cx, max(plotTop - dp(2f), rect.top - dp(5f)), valuePaint)

            // Label sumbu X: baris 1 tebal, baris 2 (jika ada) lebih tipis.
            val parts = item.label.split('\n')
            fitText(labelPaint, parts[0], maxLabelWidth, dp(8f))
            canvas.drawText(parts[0], cx, plotBottom + dp(15f), labelPaint)
            if (parts.size > 1) {
                fitText(subLabelPaint, parts[1], maxLabelWidth, dp(8f))
                canvas.drawText(parts[1], cx, plotBottom + dp(29f), subLabelPaint)
            }
        }
    }

    /** Kecilkan ukuran teks sampai muat di [maxWidth] (tidak lebih kecil dari [minSize]). */
    private fun fitText(paint: Paint, text: String, maxWidth: Float, minSize: Float) {
        val base = when (paint) {
            valuePaint -> dp(11.5f)
            labelPaint -> dp(10.5f)
            else -> dp(10f)
        }
        paint.textSize = base
        while (paint.measureText(text) > maxWidth && paint.textSize > minSize) {
            paint.textSize -= dp(0.5f)
        }
    }

    private fun drawLegend(canvas: Canvas, rightPos: Float) {
        val box = dp(10f)
        val textLalu = "Periode lalu"
        val textBaru = "Terbaru"
        val wBaru = legendTextPaint.measureText(textBaru) + box + dp(6f)
        val wLalu = legendTextPaint.measureText(textLalu) + box + dp(16f)
        val xBaru = rightPos - wBaru
        val xLalu = xBaru - wLalu
        val textY = dp(16f)

        canvas.drawRoundRect(RectF(xLalu, dp(7f), xLalu + box, dp(7f) + box), dp(2f), dp(2f), barDarkPaint)
        canvas.drawText(textLalu, xLalu + box + dp(4f), textY, legendTextPaint)
        canvas.drawRoundRect(RectF(xBaru, dp(7f), xBaru + box, dp(7f) + box), dp(2f), dp(2f), barLimePaint)
        canvas.drawText(textBaru, xBaru + box + dp(4f), textY, legendTextPaint)
    }

    /**
     * Skala "cantik": langkah 1/2/2.5/5 x 10^n sehingga garis grid jatuh di angka bulat
     * (mis. 0, 200, 400, 600, 800 — bukan 266, 533).
     * @return pasangan (langkah, nilai maksimum sumbu)
     */
    private fun niceScale(maxValue: Float): Pair<Float, Float> {
        if (maxValue <= 0f) return 25f to 100f
        val target = maxValue * 1.1f
        val rough = target / 4f
        val magnitude = 10.0.pow(floor(log10(rough.toDouble()))).toFloat()
        val normalized = rough / magnitude
        val niceFactor = when {
            normalized <= 1f -> 1f
            normalized <= 2f -> 2f
            normalized <= 2.5f -> 2.5f
            normalized <= 5f -> 5f
            else -> 10f
        }
        val step = niceFactor * magnitude
        val max = ceil(target / step) * step
        return step to max
    }

    private fun formatAxis(value: Float): String = when {
        value >= 1_000_000f -> String.format(Locale("id", "ID"), "%.1fM", value / 1_000_000f)
        value >= 10_000f -> String.format(Locale("id", "ID"), "%.0frb", value / 1_000f)
        value == value.toInt().toFloat() -> String.format(Locale("id", "ID"), "%,d", value.toInt())
        else -> String.format(Locale("id", "ID"), "%.1f", value)
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density
}
