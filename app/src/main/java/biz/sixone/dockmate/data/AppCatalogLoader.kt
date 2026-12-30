package biz.sixone.dockmate.data

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import biz.sixone.dockmate.model.DockApp
import biz.sixone.dockmate.panel.PanelLogic
import java.text.Collator
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/** 查询 LAUNCHER 应用并排序、按需加载图标；所有方法需在后台线程调用。 */
class AppCatalogLoader(private val context: Context, private val prefs: DockPrefs) {

    /** 查询并排序全部 LAUNCHER 应用（不含图标）。 */
    fun loadApps(): List<DockApp> {
        val pm = context.packageManager
        val selfPackage = context.packageName
        val launchIntent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(launchIntent, 0).orEmpty()

        val visible = prefs.loadVisiblePackages()
        val appsByPackage = LinkedHashMap<String, DockApp>()

        for (info in resolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg.isEmpty() || pkg == selfPackage || appsByPackage.containsKey(pkg)) continue
            val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotEmpty() } ?: pkg
            appsByPackage[pkg] = DockApp(packageName = pkg, label = label, isVisible = pkg in visible)
        }

        val collator = Collator.getInstance(Locale.CHINA)
        return PanelLogic.sortApps(appsByPackage.values.toList(), prefs.loadOrderedPackages()) { a, b ->
            collator.compare(a, b)
        }
    }

    /** 加载单个应用图标，进程级缓存复用。 */
    fun loadIcon(packageName: String): Drawable? {
        iconCache[packageName]?.let { return it }
        val icon = runCatching { context.packageManager.getApplicationIcon(packageName) }.getOrNull()
            ?: return null
        iconCache[packageName] = icon
        return icon
    }

    private companion object {
        val iconCache = ConcurrentHashMap<String, Drawable>()
    }
}
