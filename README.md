# Shacklendar — 安卓记账（事件管理）应用

一款基于 **Kotlin + Jetpack Compose + Room** 的 Android 记账应用，围绕“事件”进行记录与统计，
支持 **计时（工时）** 与 **收支** 两类事件。应用包含三个主页面（日历 / 今日 / 更多），
通过左右滑动或底部滑块切换。

## 页面结构

| 页面 | 功能 |
| ---- | ---- |
| 日历 | 月视图（默认）/ 年视图 / 日视图；点击日期在下方展示当日事件；前后翻月/年/日（顶部箭头或网格滑动）；高亮今日；下拉菜单切换视图 |
| 今日 | 顶部日历样式日期横幅；当日事件列表；右下角“+”悬浮按钮新增事件（默认收支/支出）、左下角放大镜按钮搜索事件；自定义背景 |
| 更多 | 设置 / 搜索 / 统计 / 退出（选项垂直居中） |

- **底部横幅**：固定在屏幕下方，三个滑块标签（日历 / 今日 / 更多），带滑动指示器。
- **顶部指示点**：状态栏下方显示 3 个指示点，高亮当前页；系统状态栏（时间、电量等）保持可见；
  时薪未设置时指示点下方显示提醒横幅（会话内可关闭）。
- **手势切换**：今日页左右滑动切换页面（右滑→日历，左滑→更多）；
  日历页月/年视图的上方网格区域滑动切换月/年，下方区域左滑返回今日页；
  日视图通过顶部箭头切换日期，页面左滑返回今日页。
- **背景**：自定义背景图固定于页面滑动层下方，切换页面时背景不跟随滑动；
  从设置/统计/搜索子页面返回时回到更多页。

## 事件规则

- **排序**：先收支事件，后计时事件；同一类型内按发生/创建时间从新到旧。
- **计时事件**：
  - 普通工时与加班工时各自范围 0~24，合计也不得超过 24 小时；
  - 同一天只能存在一个计时事件（重复添加提示“该日已有计时事件，请勿重复添加”）；
  - 不允许为未来日期添加计时事件（收支事件不受限）。
- **收支事件**：金额必须 ≥ 0；包含正文、收支类型（收入/支出）、金额、时间。
- **修改/删除**：详情弹窗中提供修改与删除按钮，操作前均有二次确认（“确认修改？/确认删除？”）。
- **90 天时效限制**：距今天数 ≥ 90 天的事件不可修改、不可删除；也不可补录 90 天前的日期
  （例如 2026-07-26 时，2026-04-27 及更早均被锁定）。

## 搜索

更多页 → 搜索：支持按**正文模糊**、**金额范围**、**日期范围**组合查询已有事件，
结果列表展示日期、类型、内容、金额/工时，点击可查看详情（复用事件详情弹窗）。

## 设置

- **主题设置**：粉色+蓝色柔和配色，浅色主题为柔和暖白背景（护眼）；浅色（默认）/深色可切换，立即生效并持久保存。
- **时薪设置**：支持**按月份设置**——默认显示本月，可通过月份选择器回溯任意历史月份（如上月）补设时薪。
  统计时优先使用事件所在月份的时薪；该月未设置时沿用当前时薪；历史统计会自动重新计算。
- **背景设置**：从本地相册选择背景图片，同步应用于今日、日历、更多三个页面。
  图片自适应屏幕（保持宽高比填充，横屏图片截取中心区域），透明度 0%~100% 可调
  （设置页内提供实时预览，拖动滑块即时生效），修改后立即应用；可一键恢复默认背景。

## 统计

- **时间粒度**：按周 / 按月 / 按年，支持**左右滑动切换**（周 ↔ 月 ↔ 年）或点击顶部标签。
- **计时类**：总普通工时、总加班工时、总工时、薪资（工时 × 事件所在月份的时薪，未设置时沿用当前时薪）。
- **收支类**：总收入、总支出、总利润（收入 - 支出）；点击“收入/支出”可查看该周期明细。
- **按周**：默认最近 4 周，“展开更多”显示第 5~8 周，可继续往前加载。
- **按月**：默认本月 + 上月，“查看更久以前”逐月扩展，最多显示过去 12 个月。
- **按年（年报）**：今年 1 月 1 日至今日的全年汇总（按月拆分），可展开“去年全年对比”。
- **时薪来源**：统计页显示所用时薪及来源（“该月设置”或“沿用当前时薪”）。

## 数据迁移与 iOS 版

- **数据备份（v1.3.0）**：设置 → 数据备份 → 导出/导入 JSON 文件，可在安卓与 iOS 之间
  迁移全部数据（事件、各月时薪、主题与透明度设置）；导入前二次确认、先校验后替换。
  详见 [MIGRATION.md](MIGRATION.md)（可行性评估、字段映射与操作步骤）。
- **iOS 版**：`ios/Shacklendar.swiftpm`（SwiftUI，功能对齐安卓 v1.3.0，浅色/深色主题、
  按月时薪、周/月/年统计、搜索、背景与透明度、数据导入导出）。
  需 macOS + Xcode 14+（或 Swift Playgrounds 4）构建运行，说明见 [ios/README.md](ios/README.md)。

## 技术栈

- Kotlin 2.0 / Jetpack Compose（Material 3）
- Room（KSP）+ Flow + ViewModel
- java.time（minSdk 26）
- Gradle 8.10.2 + AGP 8.7.3

## 构建说明

### 方式一：Android Studio（推荐）

1. 安装 [Android Studio](https://developer.android.com/studio)（自带 JDK）。
2. 用 Android Studio 打开本项目根目录，等待 Gradle 同步完成后直接 Run。
3. 命令行：`./gradlew assembleDebug`，产物位于 `app/build/outputs/apk/debug/app-debug.apk`。

### 方式二：使用内置便携工具链（无需安装任何东西）

项目附带的 `.toolchain/` 目录内含便携版 JDK 17、Gradle 8.10.2、Android SDK（platform 35 + build-tools）与依赖缓存，开箱即可命令行构建（Windows）：

```bat
set JAVA_HOME=D:\AndroidProjects\Shacklendar\.toolchain\jdk-17.0.2
set GRADLE_USER_HOME=D:\AndroidProjects\Shacklendar\.toolchain\gradle-home
.toolchain\gradle-8.10.2\bin\gradle.bat -p . assembleDebug
```

或在 PowerShell 中：

```powershell
$env:JAVA_HOME = "D:\AndroidProjects\Shacklendar\.toolchain\jdk-17.0.2"
$env:GRADLE_USER_HOME = "D:\AndroidProjects\Shacklendar\.toolchain\gradle-home"
& ".toolchain\gradle-8.10.2\bin\gradle.bat" -p . assembleDebug
```

> 注意：
> - `local.properties` 已指向内置 SDK；安装 Android Studio 后可删除整个 `.toolchain` 目录（约 2.3GB），
>   并删除 `local.properties` 让 Android Studio 自动生成指向其自带 SDK 的新文件。
> - `settings.gradle.kts` 中将阿里云 Maven 镜像放在最前（Google/Central/Gradle Plugin Portal 的镜像），
>   国内网络同步更快；如需使用官方源，删除镜像或将 `google()/mavenCentral()` 移到最前即可。
> - `gradle/wrapper/gradle-wrapper.properties` 的 `distributionUrl` 指向腾讯云 Gradle 镜像，
>   如网络环境支持可改回 `https://services.gradle.org/distributions/gradle-8.10.2-bin.zip`。

## 项目结构

```
app/src/main/java/com/shacklendar/app/
├── MainActivity.kt              # 入口 Activity
├── data/                        # Room 实体、DAO、数据库、仓库（业务规则）
├── util/                        # 格式化工具、90天规则、背景图存取
└── ui/
    ├── MainScreen.kt            # 主框架：顶部指示点、时薪提醒横幅、三页滑动、底部滑块
    ├── MainViewModel.kt
    ├── theme/                   # Material3 主题（粉+蓝、暖白护眼浅色）
    ├── components/              # 事件列表/行、表单、详情弹窗、日期时间选择器、背景
    ├── calendar/                # 日历页（月/年/日视图）
    ├── today/                   # 今日页
    ├── more/                    # 更多页
    ├── search/                  # 搜索页（正文/金额/日期组合查询）
    ├── settings/                # 设置页（主题、按月时薪、背景）
    └── stats/                   # 统计页 + 统计计算逻辑
```
