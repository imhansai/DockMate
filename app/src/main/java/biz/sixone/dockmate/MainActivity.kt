package biz.sixone.dockmate

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import android.content.res.Configuration
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.RelativeLayout
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.widget.ViewPager2
import biz.sixone.dockmate.model.DockApp
import biz.sixone.dockmate.panel.PanelViewModel
import biz.sixone.dockmate.ui.DragCoordinator
import biz.sixone.dockmate.ui.PageDotsView
import biz.sixone.dockmate.ui.PanelBackdropView
import biz.sixone.dockmate.ui.PanelPagerAdapter
import biz.sixone.dockmate.ui.TileAdapter
import kotlinx.coroutines.launch

/**
 * 透明全屏的悬浮应用面板。
 *
 * 面板模式：点应用启动并关闭；长按已显示应用拖拽排序；末尾始终显示「添加应用」。
 * 选择模式：点应用切换对勾角标；点空白 / 返回键退出并保存。
 */
class MainActivity : AppCompatActivity(), TileAdapter.Host {

    private val viewModel: PanelViewModel by viewModels()

    private lateinit var rootView: View
    private lateinit var panel: RelativeLayout
    private lateinit var panelBackdrop: PanelBackdropView
    private lateinit var pager: ViewPager2
    private lateinit var pageDots: PageDotsView
    private lateinit var pagerAdapter: PanelPagerAdapter
    private lateinit var dragCoordinator: DragCoordinator

    private var wasStopped = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 内容铺满全屏（状态栏透明叠加），面板坐标不受状态栏影响
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_panel)

        rootView = findViewById(R.id.root)
        panel = findViewById(R.id.panel)
        panelBackdrop = findViewById(R.id.panel_backdrop)
        pager = findViewById(R.id.pager)
        pageDots = findViewById(R.id.page_dots)
        applyPanelColors()

        pagerAdapter = PanelPagerAdapter(this)
        pager.adapter = pagerAdapter
        pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                pageDots.setSelectedPage(position)
            }
        })

        dragCoordinator = DragCoordinator(
            pager = pager,
            viewModel = viewModel,
            onRefresh = { refreshUi(forceRebind = true) }, // 拖拽结束需整体重绑恢复压暗样式
        )
        pagerAdapter.dragCoordinator = dragCoordinator

        // 面板外空白：选择模式 → 退出选择并保存；面板模式 → 关闭面板
        rootView.setOnClickListener {
            if (viewModel.isEditMode) exitEditMode() else dismiss()
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (viewModel.isEditMode) exitEditMode() else dismiss()
            }
        })

        lifecycleScope.launch {
            viewModel.revision.collect { refreshUi() }
        }
        viewModel.startLoading()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (wasStopped) {
            Log.i(TAG, "onNewIntent reopen")
        } else {
            Log.i(TAG, "onNewIntent close")
            dismiss()
        }
        wasStopped = false
    }

    override fun onResume() {
        super.onResume()
        wasStopped = false
    }

    override fun onStop() {
        super.onStop()
        wasStopped = true
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // 日/夜切换后重新取色并重绑格子
        applyPanelColors()
        refreshUi(forceRebind = true)
    }

    private fun applyPanelColors() {
        panelBackdrop.setSurfaceColor(ContextCompat.getColor(this, R.color.panel_surface))
        panelBackdrop.setTintColor(ContextCompat.getColor(this, R.color.panel_tint))
    }

    // ---------- 界面 ----------

    private fun refreshUi(forceRebind: Boolean = false) {
        val pages = viewModel.pages()
        pagerAdapter.submit(pages, viewModel.isEditMode, viewModel.iconsVersion, forceRebind)
        updateIndicator(pages.size)
    }

    private fun updateIndicator(pageCount: Int) {
        if (pageCount <= 1) {
            pageDots.visibility = View.GONE
            return
        }
        pageDots.visibility = View.VISIBLE
        pageDots.post {
            pageDots.initIndicator(pageCount)
            pageDots.setSelectedPage(pager.currentItem)
        }
    }

    private fun enterEditMode() {
        if (viewModel.isEditMode) return
        pager.setCurrentItem(0, false)
        viewModel.enterEditMode()
    }

    private fun exitEditMode() {
        if (!viewModel.isEditMode) return
        pager.setCurrentItem(0, false)
        viewModel.exitEditMode()
    }

    private fun dismiss() {
        if (viewModel.isEditMode) viewModel.leaveEditModeSaving()
        finish()
    }

    // ---------- TileAdapter.Host ----------

    override fun iconFor(app: DockApp): Drawable? = viewModel.iconFor(app.packageName)

    override fun isDragSource(app: DockApp): Boolean = dragCoordinator.isDragSource(app)

    override fun onTileClick(app: DockApp) {
        when {
            viewModel.isEditMode -> viewModel.toggleVisibility(app.packageName)
            app.isAddEntry -> enterEditMode()
            else -> launchApp(app.packageName)
        }
    }

    override fun onTileLongClick(app: DockApp, view: View): Boolean {
        if (viewModel.isEditMode) return false
        if (app.isAddEntry || !app.isVisible) return false
        // 先进入拖拽状态：刷新页面时拖拽源会按 isDragSource 自动变暗
        dragCoordinator.onDragStart(app)
        val data = ClipData.newIntent(
            "drag_data",
            Intent().putExtra(EXTRA_DRAG_MODEL, app.packageName),
        )
        val started = view.startDragAndDrop(data, View.DragShadowBuilder(view), null, 0)
        if (!started) {
            dragCoordinator.abortDrag()
            return false
        }
        TileAdapter.setDimmed(view, true)
        return true
    }

    private fun launchApp(packageName: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        if (intent == null) {
            Log.e(TAG, "onTileClick: no launch intent for pkg=$packageName")
            return
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            startActivity(intent)
            finish()
        } catch (e: ActivityNotFoundException) {
            Log.e(TAG, "onTileClick: launch failed for pkg=$packageName", e)
        }
    }

    private companion object {
        const val TAG = "DockMate"
        const val EXTRA_DRAG_MODEL = "drag_app_package"
    }
}
