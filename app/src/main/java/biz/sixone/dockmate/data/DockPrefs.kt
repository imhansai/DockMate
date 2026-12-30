package biz.sixone.dockmate.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/** 面板状态持久化：显隐、顺序、「添加应用」入口是否已露出。 */
class DockPrefs(context: Context) {

    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    /** 首次安装无记录：所有应用默认不在面板上。 */
    fun loadVisiblePackages(): Set<String> =
        sp.getStringSet(KEY_VISIBLE, null)?.toSet() ?: emptySet()

    fun loadOrderedPackages(): List<String> =
        sp.getString(KEY_ORDERED, null)
            ?.split(SEPARATOR)
            ?.filter { it.isNotEmpty() }
            ?: emptyList()

    fun save(visible: Set<String>, ordered: List<String>) {
        sp.edit {
            putStringSet(KEY_VISIBLE, visible.toSet())
            putString(KEY_ORDERED, ordered.joinToString(SEPARATOR))
        }
    }

    private companion object {
        const val PREF_NAME = "dockmate_panel"
        const val KEY_VISIBLE = "visible_packages"
        const val KEY_ORDERED = "ordered_packages"
        const val SEPARATOR = ";"
    }
}
