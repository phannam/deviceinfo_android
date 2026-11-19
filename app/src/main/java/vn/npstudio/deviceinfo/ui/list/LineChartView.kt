package vn.npstudio.deviceinfo.ui.list

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import androidx.core.graphics.ColorUtils
import com.google.android.material.R as MaterialR
import com.google.android.material.color.MaterialColors
import androidx.appcompat.R as AppCompatR

/** Signed line chart with a zero baseline, a filled area toward zero and labeled axes. */
class LineChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val lineColor = MaterialColors.getColor(this, AppCompatR.attr.colorPrimary)
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(2f)
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        color = lineColor
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = ColorUtils.setAlphaComponent(lineColor, FILL_ALPHA)
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lineColor }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(1f)
        color = MaterialColors.getColor(this@LineChartView, MaterialR.attr.colorOutlineVariant)
        pathEffect = DashPathEffect(floatArrayOf(dp(4f), dp(4f)), 0f)
    }
    private val zeroPaint = Paint(gridPaint).apply {
        pathEffect = null
        color = MaterialColors.getColor(this@LineChartView, MaterialR.attr.colorOutline)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 11f, resources.displayMetrics)
        color = MaterialColors.getColor(this@LineChartView, MaterialR.attr.colorOnSurfaceVariant)
    }
    private val line = Path()
    private val fill = Path()

    private var points: List<Float?> = emptyList()
    private var capacity = 2
    private var axisMin = -1f
    private var axisMax = 1f
    private var axisMinLabel = ""
    private var axisMaxLabel = ""
    private var timeLabels: List<String> = emptyList()

    fun setData(
        points: List<Float?>,
        capacity: Int,
        axisMin: Float,
        axisMax: Float,
        axisMinLabel: String,
        axisMaxLabel: String,
        timeLabels: List<String>,
    ) {
        this.points = points.takeLast(capacity)
        this.capacity = capacity.coerceAtLeast(2)
        this.axisMin = axisMin
        this.axisMax = if (axisMax > axisMin) axisMax else axisMin + 1f
        this.axisMinLabel = axisMinLabel
        this.axisMaxLabel = axisMaxLabel
        this.timeLabels = timeLabels
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val textHeight = labelPaint.fontMetrics.let { it.descent - it.ascent }
        val gap = dp(6f)
        val left = maxOf(labelPaint.measureText(axisMinLabel), labelPaint.measureText(axisMaxLabel), labelPaint.measureText(ZERO)) + gap
        val top = textHeight / 2
        val right = width.toFloat() - dp(4f)
        val bottom = height - textHeight - gap
        if (right <= left || bottom <= top) return

        fun yOf(value: Float) = bottom - (value - axisMin) / (axisMax - axisMin) * (bottom - top)
        val zeroY = yOf(0f.coerceIn(axisMin, axisMax))

        // Grid and y labels; the zero label is skipped when it would collide with an end label.
        canvas.drawLine(left, top, right, top, gridPaint)
        canvas.drawLine(left, bottom, right, bottom, gridPaint)
        canvas.drawLine(left, zeroY, right, zeroY, zeroPaint)
        drawYLabel(canvas, axisMaxLabel, top, left - gap)
        drawYLabel(canvas, axisMinLabel, bottom, left - gap)
        if (zeroY - top > textHeight && bottom - zeroY > textHeight) drawYLabel(canvas, ZERO, zeroY, left - gap)

        // Time labels with a vertical guide each: first left-aligned, last right-aligned.
        timeLabels.forEachIndexed { index, label ->
            val fraction = if (timeLabels.size > 1) index / (timeLabels.size - 1f) else 1f
            val x = left + fraction * (right - left)
            if (index in 1 until timeLabels.lastIndex) canvas.drawLine(x, top, x, bottom, gridPaint)
            labelPaint.textAlign = when (index) {
                0 -> Paint.Align.LEFT
                timeLabels.lastIndex -> Paint.Align.RIGHT
                else -> Paint.Align.CENTER
            }
            canvas.drawText(label, x, height - labelPaint.fontMetrics.descent, labelPaint)
        }

        // Each run of non-null points is drawn as its own segment.
        val step = (right - left) / (capacity - 1)
        val offset = capacity - points.size
        var runStartX = 0f
        var lastX = 0f
        var lastY = 0f
        var drawing = false
        line.reset()
        fill.reset()
        fun closeRun() {
            if (!drawing) return
            fill.lineTo(lastX, zeroY)
            fill.lineTo(runStartX, zeroY)
            fill.close()
            drawing = false
        }
        points.forEachIndexed { index, value ->
            if (value == null) {
                closeRun()
                return@forEachIndexed
            }
            val x = left + (offset + index) * step
            val y = yOf(value.coerceIn(axisMin, axisMax))
            if (drawing) {
                line.lineTo(x, y)
                fill.lineTo(x, y)
            } else {
                line.moveTo(x, y)
                fill.moveTo(x, zeroY)
                fill.lineTo(x, y)
                runStartX = x
                drawing = true
            }
            lastX = x
            lastY = y
        }
        val endsWithPoint = drawing
        closeRun()
        canvas.drawPath(fill, fillPaint)
        canvas.drawPath(line, linePaint)
        if (endsWithPoint) canvas.drawCircle(lastX, lastY, dp(3.5f), dotPaint)
    }

    private fun drawYLabel(canvas: Canvas, label: String, y: Float, x: Float) {
        labelPaint.textAlign = Paint.Align.RIGHT
        val metrics = labelPaint.fontMetrics
        canvas.drawText(label, x, y - (metrics.ascent + metrics.descent) / 2, labelPaint)
    }

    private fun dp(value: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics)

    private companion object {
        const val FILL_ALPHA = 0x38
        const val ZERO = "0"
    }
}
