package biz.sixone.dockmate.model

/** 面板中的一个格子：已安装应用，或「添加应用」入口（包名为 [ADD_ENTRY_ID]）。 */
data class DockApp(
    val packageName: String,
    val label: String,
    val isVisible: Boolean,
) {
    val isAddEntry: Boolean get() = packageName == ADD_ENTRY_ID

    companion object {
        const val ADD_ENTRY_ID = "__add_apps__"

        fun addEntry(label: String) = DockApp(packageName = ADD_ENTRY_ID, label = label, isVisible = false)
    }
}
