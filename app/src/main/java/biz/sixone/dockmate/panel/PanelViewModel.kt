package biz.sixone.dockmate.panel

import android.app.Application
import android.graphics.drawable.Drawable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import biz.sixone.dockmate.R
import biz.sixone.dockmate.data.AppCatalogLoader
import biz.sixone.dockmate.data.DockPrefs
import biz.sixone.dockmate.model.DockApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 面板状态：应用清单/图标、显隐、顺序、选择模式。
 * [revision] 触发界面增量刷新；[iconsVersion] 标记图标批次更新（需重绑格子）。
 */
class PanelViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = DockPrefs(application)
    private val loader = AppCatalogLoader(application, prefs)
    private val addEntry = DockApp.addEntry(application.getString(R.string.tile_add_apps))

    private var apps: List<DockApp> = emptyList()
    private var icons: Map<String, Drawable> = emptyMap()
    private var loadingStarted = false

    var isEditMode = false
        private set
    var iconsVersion = 0
        private set

    private val _revision = MutableStateFlow(0)
    val revision: StateFlow<Int> = _revision.asStateFlow()

    fun startLoading() {
        if (loadingStarted) return
        loadingStarted = true
        viewModelScope.launch {
            // 先出清单，再按「可见应用 → 其余应用」分批加载图标
            val loaded = withContext(Dispatchers.IO) { loader.loadApps() }
            apps = loaded
            _revision.value++

            val visible = loaded.filter { it.isVisible }.map { it.packageName }
            val rest = loaded.filter { !it.isVisible }.map { it.packageName }
            if (visible.isNotEmpty()) loadIcons(visible)
            if (rest.isNotEmpty()) loadIcons(rest)
        }
    }

    private suspend fun loadIcons(packages: List<String>) {
        val loaded = withContext(Dispatchers.IO) {
            packages.mapNotNull { pkg -> loader.loadIcon(pkg)?.let { pkg to it } }
        }
        if (loaded.isEmpty()) return
        icons = icons + loaded
        iconsVersion++
        _revision.value++
    }

    fun iconFor(packageName: String): Drawable? = icons[packageName]

    /** 选择模式展示全部应用；面板模式展示可见应用 + 末尾「添加应用」。 */
    fun pages(): List<List<DockApp>> =
        if (isEditMode) {
            PanelLogic.paginate(PanelLogic.editList(apps))
        } else {
            PanelLogic.paginate(PanelLogic.visibleList(apps, addEntry))
        }

    fun enterEditMode() {
        if (isEditMode) return
        isEditMode = true
        _revision.value++
    }

    /** 退出选择模式并保存。 */
    fun exitEditMode() {
        if (!isEditMode) return
        persist()
        isEditMode = false
        _revision.value++
    }

    /** 关闭面板时保存选择，不刷新界面。 */
    fun leaveEditModeSaving() {
        if (!isEditMode) return
        persist()
        isEditMode = false
    }

    fun toggleVisibility(packageName: String) {
        if (!isEditMode) return
        apps = PanelLogic.toggleVisibility(apps, packageName)
        _revision.value++
    }

    /** 把 [source] 移到 [target] 之前并立即持久化；返回是否发生移动。 */
    fun reorderVisible(source: String, target: String?): Boolean {
        val updated = PanelLogic.reorderVisible(apps, source, target) ?: return false
        apps = updated
        persist()
        return true
    }

    fun persist() {
        prefs.save(PanelLogic.visiblePackages(apps), PanelLogic.orderedPackages(apps))
    }
}
