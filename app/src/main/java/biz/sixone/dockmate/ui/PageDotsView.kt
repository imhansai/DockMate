package biz.sixone.dockmate.ui

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import biz.sixone.dockmate.R

/** 分页指示器：选中为 22×12 胶囊，未选中为 12×12 圆点，间距与 Dock 一致。 */
class PageDotsView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val dots = ArrayList<ImageView>()
    private val dotMargin = resources.getDimensionPixelSize(R.dimen.indicator_dot_margin)

    init {
        gravity = Gravity.CENTER
        orientation = HORIZONTAL
    }

    /** 页数不变时不重建圆点，仅刷新选中态与配色（日/夜切换后需重新取资源）。 */
    fun initIndicator(count: Int) {
        if (count != dots.size) {
            dots.clear()
            removeAllViews()
            repeat(count) {
                val dot = ImageView(context)
                val params = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
                params.setMargins(dotMargin, dotMargin, dotMargin, dotMargin)
                addView(dot, params)
                dots.add(dot)
            }
        }
        setSelectedPage(0)
    }

    fun setSelectedPage(page: Int) {
        dots.forEachIndexed { index, dot ->
            dot.setImageResource(
                if (index == page) R.drawable.indicator_selected else R.drawable.indicator_unselected
            )
        }
    }
}
