package biz.sixone.dockmate.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Path
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.graphics.withClip
import biz.sixone.dockmate.R

/** 圆角裁剪的应用图标（96×96，圆角 20px）。 */
class RoundedIconView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : AppCompatImageView(context, attrs, defStyleAttr) {

    private val clipPath = Path()
    private val cornerRadius = resources.getDimension(R.dimen.tile_icon_radius)

    init {
        scaleType = ScaleType.FIT_CENTER
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            clipPath.reset()
            clipPath.addRoundRect(0f, 0f, w.toFloat(), h.toFloat(), cornerRadius, cornerRadius, Path.Direction.CW)
        }
    }

    override fun draw(canvas: Canvas) = canvas.withClip(clipPath) {
        super@RoundedIconView.draw(this)
    }
}
