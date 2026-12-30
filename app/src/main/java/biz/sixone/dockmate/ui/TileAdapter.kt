package biz.sixone.dockmate.ui

import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import biz.sixone.dockmate.R
import biz.sixone.dockmate.model.DockApp

/** 单页应用网格（6 列 × 3 行，每页最多 18 格）。 */
class TileAdapter(
    private var items: List<DockApp>,
    private var editMode: Boolean,
    private val host: Host,
    private var iconsVersion: Int = 0,
) : RecyclerView.Adapter<TileAdapter.TileHolder>() {

    interface Host {
        fun iconFor(app: DockApp): Drawable?
        fun onTileClick(app: DockApp)
        fun onTileLongClick(app: DockApp, view: View): Boolean
        fun isDragSource(app: DockApp): Boolean
    }

    class TileHolder(view: View) : RecyclerView.ViewHolder(view) {
        val icon: RoundedIconView = view.findViewById(R.id.tile_icon)
        val ring: ImageView = view.findViewById(R.id.tile_ring)
        val label: TextView = view.findViewById(R.id.tile_label)
    }

    /** 模式/图标批次变化或 forceRebind 时整体重绑；否则用 DiffUtil 增量刷新。 */
    fun submit(newItems: List<DockApp>, newEditMode: Boolean, newIconsVersion: Int, forceRebind: Boolean = false) {
        if (forceRebind || newEditMode != editMode || newIconsVersion != iconsVersion) {
            items = newItems
            editMode = newEditMode
            iconsVersion = newIconsVersion
            notifyDataSetChanged()
            return
        }
        if (newItems == items) return
        val old = items
        items = newItems
        DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize(): Int = old.size
            override fun getNewListSize(): Int = newItems.size
            override fun areItemsTheSame(oldPos: Int, newPos: Int): Boolean =
                old[oldPos].packageName == newItems[newPos].packageName
            override fun areContentsTheSame(oldPos: Int, newPos: Int): Boolean =
                old[oldPos] == newItems[newPos]
        }).dispatchUpdatesTo(this)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TileHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_tile, parent, false)
        return TileHolder(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: TileHolder, position: Int) {
        val app = items[position]
        val context = holder.itemView.context
        holder.itemView.tag = app
        holder.label.text = app.label
        holder.label.setTextColor(ContextCompat.getColor(context, R.color.text_primary))

        if (app.isAddEntry) {
            holder.icon.setImageResource(R.drawable.ic_tile_add)
        } else {
            holder.icon.setImageDrawable(host.iconFor(app))
        }

        holder.ring.visibility = View.GONE
        if (editMode) {
            // 与 Dock 弹窗一致：已加入面板的应用置灰
            setDimmed(holder.itemView, app.isVisible)
        } else {
            setDimmed(holder.itemView, host.isDragSource(app))
        }

        holder.itemView.setOnClickListener { host.onTileClick(app) }
        holder.itemView.setOnLongClickListener { host.onTileLongClick(app, it) }
    }

    companion object {
        private const val DIMMED_ALPHA = 0.3f

        fun setDimmed(itemView: View, dimmed: Boolean) {
            val alpha = if (dimmed) DIMMED_ALPHA else 1f
            itemView.findViewById<View>(R.id.tile_icon).alpha = alpha
            itemView.findViewById<View>(R.id.tile_label).alpha = alpha
        }
    }
}
