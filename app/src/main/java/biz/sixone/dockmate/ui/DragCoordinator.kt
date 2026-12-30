package biz.sixone.dockmate.ui

import android.os.SystemClock
import androidx.viewpager2.widget.ViewPager2
import biz.sixone.dockmate.model.DockApp
import biz.sixone.dockmate.panel.PanelViewModel

/** 跨页拖拽状态：记录拖拽源与落点、边缘翻页，松手后提交重排。 */
class DragCoordinator(
    private val pager: ViewPager2,
    private val viewModel: PanelViewModel,
    private val onRefresh: () -> Unit,
) {
    private var isDragging = false
    private var dragSource: DockApp? = null
    private var pendingDropTarget: DockApp? = null
    private var dropRecorded = false
    private var lastPageSwitchMs = 0L

    fun onDragStart(app: DockApp) {
        dragSource = app
        pendingDropTarget = null
        dropRecorded = false
        isDragging = true
        lastPageSwitchMs = 0L
    }

    fun isDragSource(app: DockApp): Boolean =
        isDragging && dragSource?.packageName == app.packageName

    /** 拖到页面左右边缘 80px 内自动翻页（500ms 冷却）。 */
    fun onDragLocation(pageIndex: Int, x: Float, pageWidth: Int) {
        if (!isDragging) return
        val now = SystemClock.uptimeMillis()
        if (now - lastPageSwitchMs < PAGE_SWITCH_COOLDOWN_MS) return
        val pageCount = pager.adapter?.itemCount ?: 0
        val targetPage = when {
            x < EDGE_THRESHOLD_PX && pageIndex > 0 -> pageIndex - 1
            x > pageWidth - EDGE_THRESHOLD_PX && pageIndex < pageCount - 1 -> pageIndex + 1
            else -> -1
        }
        if (targetPage >= 0) {
            lastPageSwitchMs = now
            pager.setCurrentItem(targetPage, true)
        }
    }

    /** 记录落点。仅 ACTION_DROP 时调用；[app] 为 null 表示落在空白处（移到可见项末尾）。 */
    fun recordDrop(app: DockApp?) {
        if (!isDragging) return
        pendingDropTarget = app
        dropRecorded = true
    }

    fun completeDrag() {
        if (!isDragging) return
        val source = dragSource
        // 只有真正收到过 ACTION_DROP 才重排；拖到面板外被取消时 dropRecorded 为 false
        if (source != null && dropRecorded) {
            viewModel.reorderVisible(source.packageName, pendingDropTarget?.packageName)
        }
        reset()
        onRefresh()
    }

    /** 拖拽未能启动时复位。 */
    fun abortDrag() {
        if (!isDragging) return
        reset()
        onRefresh()
    }

    private fun reset() {
        isDragging = false
        dragSource = null
        pendingDropTarget = null
        dropRecorded = false
    }

    private companion object {
        const val EDGE_THRESHOLD_PX = 80f
        const val PAGE_SWITCH_COOLDOWN_MS = 500L
    }
}
