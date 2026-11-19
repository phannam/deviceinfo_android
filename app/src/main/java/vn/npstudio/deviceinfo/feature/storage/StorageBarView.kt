package vn.npstudio.deviceinfo.feature.storage

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.annotation.ColorInt

/** Horizontal bar split into colored segments; the whole bar has rounded ends. */
class StorageBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val clip = Path()
    private val rect = RectF()
    private var segments: List<Pair<Float, Int>> = emptyList()

    //ColorInt
    fun setSegments(segments: List<Pair<Float, Int>>) {
        this.segments = segments
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        clip.reset()
        rect.set(0f, 0f, w.toFloat(), h.toFloat())
        clip.addRoundRect(rect, h / 2f, h / 2f, Path.Direction.CW)
    }

    override fun onDraw(canvas: Canvas) {
        canvas.save()
        canvas.clipPath(clip)
        var start = 0f
        segments.forEach { (fraction, color) ->
            val end = start + fraction * width
            paint.color = color
            canvas.drawRect(start, 0f, end, height.toFloat(), paint)
            start = end
        }
        canvas.restore()
    }
}
