package biz.sixone.dockmate.ui

import android.view.DragEvent
import android.view.View
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import biz.sixone.dockmate.R
import biz.sixone.dockmate.model.DockApp

/** 单个页面的拖放事件处理：边缘翻页、悬停高亮、记录落点、结束提交。 */
class PageDragHandler(
    private val pageIndex: Int,
    private val coordinator: DragCoordinator?,
) : View.OnDragListener {

    private var highlightedView: View? = null

    override fun onDrag(v: View, event: DragEvent): Boolean {
        val grid = v as RecyclerView
        val c = coordinator ?: return false
        when (event.action) {
            DragEvent.ACTION_DRAG_STARTED -> return true
            DragEvent.ACTION_DRAG_LOCATION -> {
                c.onDragLocation(pageIndex, event.x, grid.width)
                updateHighlight(grid.findChildViewUnder(event.x, event.y), c)
            }
            DragEvent.ACTION_DROP -> {
                clearHighlight()
                c.recordDrop(grid.findChildViewUnder(event.x, event.y)?.tag as? DockApp)
                return true
            }
            DragEvent.ACTION_DRAG_ENDED -> {
                clearHighlight()
                c.completeDrag()
                return true
            }
            DragEvent.ACTION_DRAG_EXITED -> clearHighlight()
        }
        return false
    }

    private fun updateHighlight(view: View?, c: DragCoordinator) {
        if (highlightedView === view) return
        highlightedView?.let { setRing(it, false) }
        highlightedView = view
        if (view != null) {
            val app = view.tag as? DockApp ?: return
            val showRing = !app.isAddEntry && !c.isDragSource(app)
            setRing(view, showRing)
        }
    }

    private fun clearHighlight() {
        highlightedView?.let { setRing(it, false) }
        highlightedView = null
    }

    private fun setRing(view: View, show: Boolean) {
        view.findViewById<ImageView>(R.id.tile_ring)?.visibility = if (show) View.VISIBLE else View.GONE
    }
}
