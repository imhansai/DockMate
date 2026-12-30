package biz.sixone.dockmate.panel

import biz.sixone.dockmate.model.DockApp

/** 面板纯逻辑：排序、分页、显隐切换、可见项重排（不依赖 Android，可单测）。 */
object PanelLogic {

    /** 6 列 × 3 行 */
    const val PAGE_SIZE = 18

    /** 先按保存顺序；新应用排在最后，按名称（中文 Collator）排序。 */
    fun sortApps(
        apps: List<DockApp>,
        orderedPackages: List<String>,
        byLabel: Comparator<String>,
    ): List<DockApp> {
        val orderIndex = HashMap<String, Int>(orderedPackages.size)
        orderedPackages.forEachIndexed { index, pkg -> orderIndex[pkg] = index }
        return apps.sortedWith { a, b ->
            val ia = orderIndex[a.packageName] ?: Int.MAX_VALUE
            val ib = orderIndex[b.packageName] ?: Int.MAX_VALUE
            if (ia != ib) ia.compareTo(ib) else byLabel.compare(a.label, b.label)
        }
    }

    /** 面板模式：可见应用 + 末尾始终显示的「添加应用」入口（没有可见应用时只剩入口）。 */
    fun visibleList(apps: List<DockApp>, addEntry: DockApp?): List<DockApp> {
        val visible = apps.filter { it.isVisible }
        return if (addEntry != null) visible + addEntry else visible
    }

    /** 编辑模式：全部应用（含隐藏）。 */
    fun editList(apps: List<DockApp>): List<DockApp> = apps.toList()

    /** 每页最多 [pageSize] 项；空列表返回一页空页（ViewPager2 至少需要一页）。 */
    fun paginate(items: List<DockApp>, pageSize: Int = PAGE_SIZE): List<List<DockApp>> {
        if (items.isEmpty()) return listOf(emptyList())
        return items.chunked(pageSize)
    }

    /** 切换应用显隐（编辑模式点击）。 */
    fun toggleVisibility(apps: List<DockApp>, packageName: String): List<DockApp> =
        apps.map {
            if (!it.isAddEntry && it.packageName == packageName) it.copy(isVisible = !it.isVisible) else it
        }

    /**
     * 把可见应用 [sourceId] 移到 [targetId] 之前；目标为 null / 入口 / 找不到时移到最后一个可见应用之后。
     * 隐藏应用的相对位置不变。无需移动时返回 null。
     */
    fun reorderVisible(apps: List<DockApp>, sourceId: String, targetId: String?): List<DockApp>? {
        if (targetId != null && sourceId == targetId) return null
        val sourceIdx = apps.indexOfFirst { it.isVisible && it.packageName == sourceId }
        if (sourceIdx < 0) return null
        val targetIdx = if (targetId == null || targetId == DockApp.ADD_ENTRY_ID) {
            -1
        } else {
            apps.indexOfFirst { it.isVisible && it.packageName == targetId }
        }
        val list = apps.toMutableList()
        val moving = list.removeAt(sourceIdx)
        if (targetIdx < 0) {
            val lastVisible = list.indexOfLast { it.isVisible }
            list.add(if (lastVisible >= 0) lastVisible + 1 else list.size, moving)
        } else {
            list.add(if (sourceIdx < targetIdx) targetIdx - 1 else targetIdx, moving)
        }
        return list
    }

    /** 持久化用：可见应用包名集合。 */
    fun visiblePackages(apps: List<DockApp>): Set<String> =
        apps.filter { it.isVisible && !it.isAddEntry }.mapTo(LinkedHashSet()) { it.packageName }

    /** 持久化用：全部应用（含隐藏）的完整顺序。 */
    fun orderedPackages(apps: List<DockApp>): List<String> =
        apps.filter { !it.isAddEntry }.map { it.packageName }
}
