package biz.sixone.dockmate.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import biz.sixone.dockmate.R

/** 面板底：纯色圆角矩形（24px），底色 + 同色系半透明着色两层绘制。 */
class PanelBackdropView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cornerRadius = resources.getDimension(R.dimen.panel_corner_radius)
    private var surfaceColor = Color.TRANSPARENT
    private var tintColor = Color.TRANSPARENT

    fun setSurfaceColor(color: Int) {
        if (surfaceColor == color) return
        surfaceColor = color
        invalidate()
    }

    fun setTintColor(color: Int) {
        if (tintColor == color) return
        tintColor = color
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        paint.color = surfaceColor
        canvas.drawRoundRect(0f, 0f, w, h, cornerRadius, cornerRadius, paint)
        paint.color = tintColor
        canvas.drawRoundRect(0f, 0f, w, h, cornerRadius, cornerRadius, paint)
    }
}
