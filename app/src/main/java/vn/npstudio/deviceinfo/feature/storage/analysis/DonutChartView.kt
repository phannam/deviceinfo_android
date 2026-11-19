package vn.npstudio.deviceinfo.feature.storage.analysis

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import com.google.android.material.color.MaterialColors

/** Ring chart; the part not covered by segments uses the outline-variant color. */
class DonutChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val stroke = resources.displayMetrics.density * 18
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = stroke
    }
    private val track = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurfaceContainerHighest)
    private val bounds = RectF()
    private var segments: List<Pair<Float, Int>> = emptyList()

    private companion object {
        const val MIN_SWEEP = 2f
    }

    /** Fractions of the whole ring with their colors. */
    fun setSegments(values: List<Pair<Float, Int>>) {
        segments = values
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val size = minOf(width, height) - stroke
        bounds.set((width - size) / 2f, (height - size) / 2f, (width + size) / 2f, (height + size) / 2f)
        paint.color = track
        canvas.drawArc(bounds, 0f, 360f, false, paint)
        val visible = segments.filter { it.first > 0f }
        val total = visible.sumOf { it.first.toDouble() }.toFloat()
        if (total <= 0f) return
        // Tiny categories still get a visible sliver; the rest shrink to keep the ring at 360 degrees.
        val sweeps = visible.map { maxOf(it.first / total * 360f, MIN_SWEEP) }
        val scale = 360f / sweeps.sum()
        var start = -90f
        visible.forEachIndexed { index, (_, color) ->
            val sweep = sweeps[index] * scale
            paint.color = color
            // Overlap by a fraction of a degree so anti-aliasing leaves no hairline gaps.
            canvas.drawArc(bounds, start, if (index == visible.lastIndex) sweep else sweep + 0.5f, false, paint)
            start += sweep
        }
    }
}
