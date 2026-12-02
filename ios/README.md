# Shacklendar iOS 版

功能对齐安卓版 v1.3.0（事件管理、90 天时效、按月时薪、周/月/年统计、搜索、主题、背景），
并支持与安卓版通过 JSON 文件互通数据。

## 打开与运行

- **macOS**：用 Xcode 14 或更高版本直接打开本文件夹（`Shacklendar.swiftpm`），选择 iPhone 模拟器或真机后 Run。
- **iPad / Mac**：用 Swift Playgrounds 4 打开本文件夹直接运行。
- 若要上架 App Store：在 Xcode 中新建 iOS App 工程，把 `Sources/` 下所有 `.swift` 文件加入即可。

## 与安卓版的差异

- iOS 平台不允许应用自行退出，「更多」页没有"退出"选项（其余选项一致）。
- 图标为默认占位图标（上架前替换）。
- 内部存储使用 JSON 文件（Documents 目录），而非 SQLite——数据格式与安卓版导出的
  JSON 完全一致，因此互相导入导出无需转换。

## 数据迁移

1. 安卓版：更多 → 设置 → 数据备份 → 导出数据（生成 `shacklendar-data.json`）。
2. 把文件传到 iPhone（AirDrop / 微信 / 网盘）。
3. iOS 版：更多 → 设置 → 数据备份 → 导入数据 → 选择该 JSON → 确认导入。
   反向迁移同理（iOS 导出 → 安卓导入）。

详见仓库根目录的 `MIGRATION.md`（字段映射、可行性评估与注意事项）。

## 文件结构

```
Shacklendar.swiftpm/
├── Package.swift          # Swift Playgrounds App 包定义
└── Sources/
    ├── ShacklendarApp.swift   # 入口
    ├── Models.swift           # 数据模型、日期/格式化/校验/统计逻辑（与安卓一致）
    ├── AppStore.swift         # 全局状态与业务规则、JSON 持久化、导入导出
    ├── Theme.swift            # 粉+蓝柔和配色（与安卓同色值）
    ├── MainView.swift         # 三页滑动框架、指示点、时薪提醒横幅、底部滑块、固定背景
    ├── CalendarView.swift     # 日历页（月/年/日视图、事件面板）
    ├── TodayView.swift        # 今日页（日期横幅含今日收支、事件列表、悬浮按钮）
    ├── MoreView.swift         # 更多页（设置/搜索/统计）
    ├── SettingsView.swift     # 设置页（主题、按月时薪、背景、数据备份）
    ├── StatsView.swift        # 统计页（周/月/年滑动切换、明细、去年对比、时薪来源）
    ├── SearchView.swift       # 搜索页（组合查询，空条件不显示结果）
    └── EventViews.swift       # 事件行、详情、表单、明细、日期选择
```
