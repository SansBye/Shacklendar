# Shacklendar 项目交接文档（HANDOFF）

> 最后更新：2027-01-02（安卓 v1.3.1 / iOS v1.3.8）
> 新会话接手请先读完本文，再读 `ios/BUILD_DEPLOY.md`、`ios/LIVE_CONTAINER_MIGRATION.md`、`MIGRATION.md`。

---

## 1. 项目概况

| 项目 | 内容 |
|---|---|
| 应用名 | Shacklendar（安卓记账 / 事件管理） |
| 工作区 | `D:\AndroidProjects\Shacklendar` |
| GitHub 仓库 | https://github.com/SansBye/Shacklendar （**Public**，无 token 可读；写入需凭证） |
| 安卓版 | **v1.3.1**（versionCode 9）：Kotlin + Jetpack Compose + Room |
| iOS 版 | **v1.3.8**（bundleVersion 9）：SwiftUI（Swift Playgrounds App 包 + XcodeGen 工程），位于 `ios/Shacklendar.swiftpm` |
| 数据互通 | 统一 JSON（`format: "shacklendar"`，v1），详见 `MIGRATION.md` |
| iOS 分发 | GitHub Actions 云构建出未签名 IPA → Sideloadly/爱思助手签名安装（免费 Apple ID，7 天需重签） |

### 交付物 / 产物位置

- 安卓 APK：`app\build\outputs\apk\debug\app-debug.apk`
- iOS IPA（每次云端构建后由本机脚本下载）：`dist\ipa\Shacklendar-unsigned.ipa`
- iOS 签名工具安装器：`dist\SideloadlySetup64.exe`
- 云端构建产物页面：仓库 → Actions → 最近一次成功运行 → Artifacts

---

## 2. 本机环境事实（重要，能省大量时间）

| 事项 | 事实 |
|---|---|
| Java | 便携 JDK17：`.toolchain\jdk-17.0.2`（JAVA_HOME 需要它） |
| Gradle | 便携 8.10.2：`.toolchain\gradle-8.10.2\bin\gradle.bat` |
| Android SDK | `.toolchain\android-sdk`（platform 35 + build-tools 34/35），`local.properties` 已指向它 |
| Gradle 缓存 | `GRADLE_USER_HOME=.toolchain\gradle-home`（依赖已缓存，可离线构建） |
| Swift 语法自检 | 便携 Swift 5.10：`C:\Users\Meiroku\AppData\Local\Programs\Swift\Toolchains\5.10.1+Asserts\usr\bin\swiftc.exe`，用法：先把 toolchain `usr\bin` 与 `Runtimes\5.10.1\usr\bin` 加进 PATH，再 `swiftc.exe -parse <files>`（**只能查语法**，类型错误要靠云端构建） |
| git | 已 `git config --global http.sslbackend openssl`（schannel 坏） |
| 网络 | GitHub 直连不稳定（间歇 reset）；本机**系统代理 127.0.0.1:7890**（浏览器用它，git 默认不用）。推送前：若代理端口开 → `git config http.proxy/https.proxy http://127.0.0.1:7890`，否则 unset 走直连，并**重试 3~5 次** |
| 凭据 | Git Credential Manager 已存 GitHub OAuth token（`git credential fill` 可取），可用于 GitHub API |

### 安卓构建命令（受限沙箱会拦 Gradle 原生库，必须全权限）

```powershell
$env:JAVA_HOME="D:\AndroidProjects\Shacklendar\.toolchain\jdk-17.0.2"
$env:GRADLE_USER_HOME="D:\AndroidProjects\Shacklendar\.toolchain\gradle-home"
$env:ANDROID_USER_HOME="D:\AndroidProjects\Shacklendar\.toolchain\android-user-home"
& "D:\AndroidProjects\Shacklendar\.toolchain\gradle-8.10.2\bin\gradle.bat" -p "D:\AndroidProjects\Shacklendar" lintDebug assembleDebug --no-daemon "-Pkotlin.compiler.execution.strategy=in-process"
```

### iOS 工具脚本（`.toolchain\tools\`，Node，可用 GH_TOKEN 调 API）

| 脚本 | 用途 |
|---|---|
| `poll-actions.mjs <repo>` | 轮询最近一次 Actions 运行状态（成功/失败） |
| `fetch-latest-run-artifact.mjs <repo>` | **按"最新一次运行"**下载产物到 `dist\`（勿按 artifact id 排序，id 不单调，曾取错旧包） |
| `fetch-failed-logs.mjs <repo>` | 用 token 拉失败步骤日志 |
| `inspect-runs.mjs <repo>` | 列最近 6 次运行及其产物 |
| `dl.mjs / fetch-sdk.mjs` | 通用下载器（Node TLS 可用，schannel 不可用） |

---

## 3. 两端功能差异（需知）

- iOS 无「退出」项（平台限制）；其余功能对齐。
- **背景图片不随 JSON 迁移**（迁移后需重设一次）。
- iOS 版内有「签名有效期提醒」：更多页显示剩余天数，≤3 天主页顶部横幅（读取 `embedded.mobileprovision`；LiveContainer 内可能不显示，代码已容错）。
- Android 版无 LiveContainer 相关通道（不需要）。

---

## 4. iOS 侧当前待办（用户侧，进行中）

用户正把 iOS 版从「独立签名安装」迁往 **LiveContainer**（规避免费签名 3 个 App 上限）。
**LiveContainer 内系统文件选择器不可用**，因此 v1.3.4 新增三条通道（设置 → 数据备份）：
**复制 JSON / 粘贴 JSON 导入 / 从 App 文档导入**。用户操作序列：

1. 桌面独立版升级到 v1.3.4（覆盖安装，数据保留）→ 设置 → 数据备份 → **复制 JSON**；
2. 文本经微信"文件传输助手"或直接跨 App 粘贴；
3. LiveContainer 里更新 Shacklendar 至 v1.3.4 → **粘贴 JSON 导入** → 确认；
4. 核对事件/统计/时薪后，卸载桌面独立版释放签名槽位。

详见 `ios/LIVE_CONTAINER_MIGRATION.md`。

---

## 5. 已知坑与教训（避免重复踩）

1. **iOS 日序**：曾用"UTC 秒数 ÷ 86400 截断"算今天的日序，UTC+8 会变成昨天 → 今日页错一天、月统计多算前一天。现已改为**本地日历日序**（`epochDay(from:)` 用日历天数差，与安卓 `LocalDate.toEpochDay()` 同口径）。**任何日期计算改动必须保持该口径。**
2. **Actions 产物**：artifact ID 不与时间单调 → 必须按"最新 run"取产物。
3. **Actions 偶发 cancelled**：runner 排队后启动即取消（非代码问题）→ 空提交重推即可。
4. **`.gitignore`**：`build/`（不限层级）、`.toolchain/`、`dist/` 必须忽略；`local.properties` 忽略。
5. **iOS 编译错误定位**：本地只能 `swiftc -parse`；类型错误看云端日志（`fetch-failed-logs.mjs`）。
6. **LiveContainer**：重签本体保留 guest 数据；**卸载 LiveContainer 会清空全部 guest 数据** → 定期导出 JSON。
7. **导入语义**：两端均为**整体替换**（先校验后落库），导入前先导出备份。
8. 免费签名：7 天到期；Sideloadly 的 Automatic Refresh / AltStore 自动刷新可自动续签（本质是定时重签，非延长证书）。
9. **iOS 27.2.1 时薪输入焦点问题（多次修复失败）**：用户真机（iPhone 18 Pro Max、iOS 27.2.1、系统输入法）实测——v1.3.5 键盘工具栏「完成」后第二项点不进；v1.3.6 固定操作栏可收起键盘，但收起后加班时薪仍无法进入；v1.3.7 普通/加班并排后两项都点不进（不是键盘遮挡）。v1.3.8 改为**单个输入框 + 普通时薪／加班时薪分段选择**（切换选项直接聚焦同一输入框），不再依赖第二个 TextField；另保留 `safeAreaInset` 固定操作栏、`@FocusState` 与 UIKit `resignFirstResponder` 兜底。后续不要再仅凭“键盘遮挡”假设改布局，先在真机确认输入框是否获得焦点。

---

## 6. 版本历史摘要

- 安卓：1.0 → 1.1.x（主题/背景/手势/统计重构）→ 1.2.x（搜索、按月时薪、统计明细、更多页布局、护眼背景）→ 1.3.0（JSON 导出/导入）→ **1.3.1**（表单按钮布局）。
- iOS：1.0.0 → 1.3.1（对齐功能）→ 1.3.2（日期口径修复 + 签名提醒）→ 1.3.3（表单按钮布局）→ 1.3.4（LiveContainer 数据通道）→ 1.3.5（时薪输入键盘「完成」按钮，实测仍不足）→ 1.3.6（固定操作栏，实测仍不足）→ 1.3.7（两项并排 + 下一项，实测两项都点不进）→ **1.3.8**（单输入框 + 普通/加班分段选择，修复输入焦点）。
- 详见根目录 `CHANGELOG.md`（安卓）与 git log（iOS）。

---

## 7. 新会话开工提示

1. 先 `git log --oneline | head` 与 `git status` 确认本地是否领先远端（最后一个交接文档提交可能未推送）；
2. 改代码 → 安卓走上面构建命令验证；iOS 改完先 `swiftc -parse`，再提交推送触发云端构建；
3. 推送失败先看代理端口再重试；构建失败用 `fetch-failed-logs.mjs` 抓报错；
4. 每次版本变更同步：`app/build.gradle.kts`（安卓）、`ios/.../Package.swift` + `project.yml` + MoreView/SettingsView 版本字符串（iOS）、`CHANGELOG.md`、更多页页脚；
5. 验收标准：安卓 `lintDebug` 0 错误、APK 版本号正确；iOS Actions 成功且产物版本号与预期一致。
