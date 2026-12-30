package biz.sixone.dockmate.ui

import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import biz.sixone.dockmate.R
import biz.sixone.dockmate.model.DockApp

/** ViewPager2 页面适配器：每页一个 6 列 × 3 行网格，TileAdapter 跨刷新复用。 */
class PanelPagerAdapter(private val host: TileAdapter.Host) :
    RecyclerView.Adapter<PanelPagerAdapter.PageHolder>() {

    private var pages: List<List<DockApp>> = listOf(emptyList())
    private var editMode = false
    private var iconsVersion = 0
    private val tileAdapters = ArrayList<TileAdapter>()

    var dragCoordinator: DragCoordinator? = null

    class PageHolder(view: View) : RecyclerView.ViewHolder(view) {
        val grid: RecyclerView = view.findViewById(R.id.page_grid)
    }

    /** 第二指按下即拦截，屏蔽多点触控。 */
    private val multiTouchBlocker = object : RecyclerView.OnItemTouchListener {
        override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean =
            e.actionMasked == MotionEvent.ACTION_POINTER_DOWN

        override fun onTouchEvent(rv: RecyclerView, e: MotionEvent) = Unit
        override fun onRequestDisallowInterceptTouchEvent(disallowIntercept: Boolean) = Unit
    }

    fun submit(
        newPages: List<List<DockApp>>,
        newEditMode: Boolean,
        newIconsVersion: Int,
        forceRebind: Boolean = false,
    ) {
        val oldCount = pages.size
        pages = newPages
        editMode = newEditMode
        iconsVersion = newIconsVersion

        while (tileAdapters.size < newPages.size) {
            val index = tileAdapters.size
            tileAdapters.add(TileAdapter(newPages[index], editMode, host, iconsVersion))
        }
        while (tileAdapters.size > newPages.size) {
            tileAdapters.removeAt(tileAdapters.lastIndex)
        }
        for (i in 0 until minOf(oldCount, newPages.size)) {
            tileAdapters[i].submit(newPages[i], editMode, iconsVersion, forceRebind)
        }
        when {
            newPages.size > oldCount -> notifyItemRangeInserted(oldCount, newPages.size - oldCount)
            newPages.size < oldCount -> notifyItemRangeRemoved(newPages.size, oldCount - newPages.size)
        }
    }

    override fun getItemCount(): Int = pages.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_page, parent, false)
        val holder = PageHolder(view)
        val context = parent.context
        holder.grid.layoutManager = GridLayoutManager(context, COLUMNS)
        holder.grid.addOnItemTouchListener(multiTouchBlocker)
        return holder
    }

    override fun onBindViewHolder(holder: PageHolder, position: Int) {
        while (tileAdapters.size <= position) {
            tileAdapters.add(TileAdapter(pages[tileAdapters.size], editMode, host, iconsVersion))
        }
        holder.grid.adapter = tileAdapters[position]
        holder.grid.setOnDragListener(PageDragHandler(position, dragCoordinator))
    }

    private companion object {
        const val COLUMNS = 6
    }
}
