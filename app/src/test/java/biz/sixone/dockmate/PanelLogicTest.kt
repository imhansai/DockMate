package biz.sixone.dockmate

import biz.sixone.dockmate.model.DockApp
import biz.sixone.dockmate.panel.PanelLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PanelLogicTest {

    private fun app(pkg: String, visible: Boolean = true, label: String = pkg) =
        DockApp(packageName = pkg, label = label, isVisible = visible)

    private val addEntry = DockApp.addEntry("添加应用")

    // ---------- sortApps ----------

    @Test
    fun sortApps_ordersSavedPackagesFirst_thenByLabel() {
        val apps = listOf(
            app("c", label="丙"), app("new2", label="B"), app("a", label="甲"), app("new1", label="A"),
        )
        val sorted = PanelLogic.sortApps(apps, listOf("c", "a"), String.CASE_INSENSITIVE_ORDER)
        assertEquals(listOf("c", "a", "new1", "new2"), sorted.map { it.packageName })
    }

    @Test
    fun sortApps_emptySavedOrder_sortsAllByLabel() {
        val apps = listOf(app("b", label="乙"), app("a", label="甲"), app("c", label="丙"))
        val sorted = PanelLogic.sortApps(apps, emptyList()) { x, y -> x.compareTo(y) }
        // 简单按字符串比较：丙(U+4E19) < 乙(U+4E59) < 甲(U+7532)
        assertEquals(listOf("c", "b", "a"), sorted.map { it.packageName })
    }

    // ---------- visibleList / editList ----------

    @Test
    fun visibleList_onlyVisibleApps_withAddEntryAlwaysAtEnd() {
        val apps = listOf(app("a", true), app("b", false), app("c", true))
        assertEquals(
            listOf("a", "c", DockApp.ADD_ENTRY_ID),
            PanelLogic.visibleList(apps, addEntry).map { it.packageName },
        )
        // 没有可见应用时只剩「添加应用」入口
        assertEquals(
            listOf(DockApp.ADD_ENTRY_ID),
            PanelLogic.visibleList(listOf(app("b", false)), addEntry).map { it.packageName },
        )
    }

    @Test
    fun editList_containsAllAppsIncludingHidden() {
        val apps = listOf(app("a", true), app("b", false))
        assertEquals(listOf("a", "b"), PanelLogic.editList(apps).map { it.packageName })
    }

    // ---------- paginate ----------

    @Test
    fun paginate_empty_returnsSingleEmptyPage() {
        assertEquals(listOf(emptyList<DockApp>()), PanelLogic.paginate(emptyList()))
    }

    @Test
    fun paginate_18PerPage() {
        val items17 = (1..17).map { app("p$it") }
        assertEquals(listOf(17), PanelLogic.paginate(items17).map { it.size })

        val items18 = (1..18).map { app("p$it") }
        assertEquals(listOf(18), PanelLogic.paginate(items18).map { it.size })

        val items19 = (1..19).map { app("p$it") }
        assertEquals(listOf(18, 1), PanelLogic.paginate(items19).map { it.size })
        assertEquals("p19", PanelLogic.paginate(items19)[1].single().packageName)

        val items37 = (1..37).map { app("p$it") }
        assertEquals(listOf(18, 18, 1), PanelLogic.paginate(items37).map { it.size })
    }

    // ---------- toggleVisibility ----------

    @Test
    fun toggleVisibility_flipsMatchingAppOnly() {
        val apps = listOf(app("a", true), app("b", false), addEntry.copy(isVisible = true))
        val toggled = PanelLogic.toggleVisibility(PanelLogic.toggleVisibility(apps, "a"), "b")
        // a: true→false，b: false→true；入口格不参与切换
        assertEquals(listOf(false, true, true), toggled.map { it.isVisible })
        // 对入口 id 调用也不改变任何状态
        assertEquals(apps, PanelLogic.toggleVisibility(apps, DockApp.ADD_ENTRY_ID))
    }

    // ---------- reorderVisible ----------

    @Test
    fun reorder_moveLaterOntoEarlier_insertsBeforeTarget() {
        val apps = listOf(app("a"), app("b"), app("c"), app("d"))
        val moved = PanelLogic.reorderVisible(apps, "d", "b")!!
        assertEquals(listOf("a", "d", "b", "c"), moved.map { it.packageName })
    }

    @Test
    fun reorder_moveEarlierOntoLater_insertsBeforeTarget() {
        val apps = listOf(app("a"), app("b"), app("c"), app("d"))
        val moved = PanelLogic.reorderVisible(apps, "a", "d")!!
        assertEquals(listOf("b", "c", "a", "d"), moved.map { it.packageName })
    }

    @Test
    fun reorder_ontoAddEntry_movesToEndOfVisible() {
        val apps = listOf(app("a"), app("b"), app("c"))
        val moved = PanelLogic.reorderVisible(apps, "a", DockApp.ADD_ENTRY_ID)!!
        assertEquals(listOf("b", "c", "a"), moved.map { it.packageName })
    }

    @Test
    fun reorder_nullTarget_movesAfterLastVisibleKeepingHiddenRelativeOrder() {
        val apps = listOf(app("a"), app("h1", visible = false), app("b"), app("h2", visible = false), app("c"))
        val moved = PanelLogic.reorderVisible(apps, "c", null)!!
        // c 已是最后一个可见项：紧跟在最后一个可见项之后，隐藏项顺序不变
        assertEquals(listOf("a", "h1", "b", "c", "h2"), moved.map { it.packageName })

        val movedA = PanelLogic.reorderVisible(apps, "a", null)!!
        assertEquals(listOf("h1", "b", "h2", "c", "a"), movedA.map { it.packageName })
        // 可见顺序 a,b,c → b,c,a；隐藏项 h1 仍在 b 前，h2 仍在 c 前
    }

    @Test
    fun reorder_skipsHiddenAppsBetweenVisibleOnes() {
        val apps = listOf(app("a"), app("h1", visible = false), app("b"), app("h2", visible = false), app("c"))
        val moved = PanelLogic.reorderVisible(apps, "a", "c")!!
        // 移到 c 之前：a 越过 h1、b，h1/h2 相对位置不变
        assertEquals(listOf("h1", "b", "h2", "a", "c"), moved.map { it.packageName })
        assertEquals(listOf("b", "a", "c"), moved.filter { it.isVisible }.map { it.packageName })
        assertEquals(listOf("h1", "h2"), moved.filter { !it.isVisible }.map { it.packageName })
    }

    @Test
    fun reorder_noopCases_returnNull() {
        val apps = listOf(app("a"), app("h", visible = false))
        assertNull(PanelLogic.reorderVisible(apps, "a", "a"))
        assertNull(PanelLogic.reorderVisible(apps, "missing", "a"))
        // 隐藏应用不能作为拖拽源
        assertNull(PanelLogic.reorderVisible(apps, "h", "a"))
    }

    @Test
    fun reorder_hiddenTarget_movesToEndOfVisible() {
        val apps = listOf(app("a"), app("b"), app("h", visible = false))
        val moved = PanelLogic.reorderVisible(apps, "a", "h")!!
        // 目标不可见：忽略目标，移到最后一个可见应用之后（仍在隐藏项之前）
        assertEquals(listOf("b", "a", "h"), moved.map { it.packageName })
    }

    // ---------- persistence snapshots ----------

    @Test
    fun snapshots_visibleSetAndFullOrder() {
        val apps = listOf(app("a", true), app("b", false), app("c", true))
        assertEquals(setOf("a", "c"), PanelLogic.visiblePackages(apps))
        assertEquals(listOf("a", "b", "c"), PanelLogic.orderedPackages(apps))
    }

    @Test
    fun reorder_doesNotMutateInputList() {
        val apps = listOf(app("a"), app("b"))
        PanelLogic.reorderVisible(apps, "a", "b")
        assertTrue(apps.map { it.packageName } == listOf("a", "b"))
    }
}
