# DockMate（桌面助手）

安卓车机上的悬浮应用面板：点一下桌面图标，弹出常用应用的格子面板，点应用即可启动。面板只占屏幕左下一块，其余桌面保持可见。

- **应用名**：英文 DockMate，简体中文显示「桌面助手」
- **包名**：`com.maxinf.car`（车机桌面白名单要求使用该包名；代码命名空间是 `biz.sixone.dockmate`）
- **系统要求**：Android 11（API 30）及以上，按 1920×720、160dpi 车机屏幕设计

## 使用方法

| 操作 | 效果 |
| --- | --- |
| 首次打开 | 面板里只有一个「添加应用」格子 |
| 点「添加应用」 | 进入选择模式：列出全部应用 |
| 选择模式点应用 | 切换是否加入面板；已加入的应用图标和名称变灰 |
| 选择模式点面板外 / 返回键 | 保存并退出选择模式 |
| 面板模式点应用 | 启动该应用并关闭面板 |
| 面板模式长按应用 | 拖动排序；拖到左右边缘自动翻页；拖到「＋」或空白处移到末尾 |
| 再次点桌面图标 / 点面板外 / 返回键 | 关闭面板 |
| 按 Home 后再点图标 | 回到原来的面板，不重新加载 |
| 日间 / 夜间模式 | 跟随系统自动切换配色 |

## 界面

- 面板 936×584，距左 16、距顶 112、距底 24，圆角 24
- 每页 6 列 × 3 行，共 18 格；超过 1 页时底部显示分页点（选中 22×12，未选 12×12）
- 格子 144×138：图标 80×80（圆角 20），名称 24px 单行，最多 6 字
- 面板为纯色圆角底（浅色 `#EDF0F5` / 深色 `#1B1C1E`，叠一层半透明同色系着色）
- 面板外完全透明，不压暗、不模糊桌面；出现/关闭使用系统默认过渡动画，无自绘动画
- 状态栏保持可见，不隐藏系统栏

## 技术实现

- Kotlin + 经典 View：AppCompat、ViewPager2、RecyclerView + GridLayoutManager
- 拖拽使用系统 `startDragAndDrop` / `OnDragListener`，支持跨页拖放
- 单 Activity（透明全屏、`singleTask`）+ `PanelViewModel`（StateFlow 驱动增量刷新）+ SharedPreferences 持久化
- 排序、分页、显隐等纯逻辑集中在 `PanelLogic`，有单元测试覆盖
- 不调用任何隐藏 API；不申请 `QUERY_ALL_PACKAGES`，用 `<queries>` 只查询带 LAUNCHER 入口的应用
- 图标分批加载：先加载可见应用，其余后台加载，并缓存已加载图标

## 目录结构

```
app/src/main/java/biz/sixone/dockmate/
├── MainActivity.kt              透明全屏面板入口：点击、长按、拖拽、关闭
├── model/DockApp.kt             格子数据模型
├── panel/PanelLogic.kt          排序、分页、显隐切换、重排（纯函数）
├── panel/PanelViewModel.kt      应用清单、图标加载、状态与持久化
├── data/DockPrefs.kt            SharedPreferences 存储
├── data/AppCatalogLoader.kt     查询 LAUNCHER 应用、加载图标
└── ui/
    ├── PanelBackdropView.kt     纯色圆角面板底
    ├── RoundedIconView.kt       圆角图标
    ├── PageDotsView.kt          分页指示点
    ├── PanelPagerAdapter.kt     每页一个 6 列网格
    ├── TileAdapter.kt           格子绑定与样式（置灰、高亮）
    ├── PageDragHandler.kt       拖拽落点与边缘翻页
    └── DragCoordinator.kt       拖拽状态与重排提交
app/src/test/java/biz/sixone/dockmate/PanelLogicTest.kt   16 个单元测试
```

## 构建与测试

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug     # 单测 + debug APK
./gradlew :app:assembleRelease                          # R8 压缩后的未签名 release APK
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.maxinf.car/biz.sixone.dockmate.MainActivity
```

## 注意事项

- **包名不要改**：车机桌面只对 `com.maxinf.car` 放行，Dock 底栏也会按这个包名显示系统内置的 babyFirst 图标；改包名后无法加入 Dock 列表。
- **调试包不显示在 Dock 长按列表**：系统会过滤 `debuggable` 应用，实机测试请用非 debuggable 包（临时给 `debug` 构建类型设置 `isDebuggable = false` 即可）。
- 面板纯色背景是刻意为之：真实毛玻璃需要调用隐藏 API，本项目不使用。

## 验证情况

- 模拟器（1920×720，Android 11）：首次打开、选择/保存、启动应用、拖拽排序、日/夜切换均已验证。
- 车机（KX11_A2，Android 11）：已安装非 debuggable 版本并启动，面板显示正常，新的格子尺寸生效。
- 尚未验证：选择模式置灰、多页分页点显示。

## 许可证

[MIT License](LICENSE)
