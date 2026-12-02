# iOS 版安装到 iPhone 的完整指南

> 一句话原理：iPhone 只安装"编译好的安装包"。iOS 的编译工具链（Xcode）**只能在 macOS 上运行**，
> Windows 无法编译 iOS 程序。所以流程永远是：**在 Mac 上编译 → 签名 → 装进 iPhone**。
> "Mac"可以是真机、租的云 Mac，或云构建服务（免费额度够用）。

---

## ★ 已选定路线：GitHub 云构建 + 爱思助手侧载（全程 Windows，免费）

> 工程已本地提交好（65 个文件、无构建产物），GitHub Actions 工作流已就位：
> 只要把代码推到 GitHub，云端 macOS 会自动编译出安装包（约 5~10 分钟），
> 下载后用爱思助手签名装进 iPhone。**7 天到期后用爱思重新签一次即可，数据不丢。**

### 第 1 步：把代码推到 GitHub

**方式一：命令行推送（已全部准备好，推荐）**

1. 网页登录 GitHub → 右上角 **+ → New repository** → 名字填 `Shacklendar` →
   Private 或 Public 均可 → **不要勾选** "Add a README / .gitignore" → Create repository。
2. 创建访问令牌：头像 → Settings → 最底部 Developer settings →
   Personal access tokens → Tokens (classic) → Generate new token (classic) →
   只勾 `repo` 权限 → 生成后**复制保存**（只显示一次）。
3. 在本机 PowerShell 里执行（把 `<你的用户名>` 换掉）：
   ```powershell
   cd D:\AndroidProjects\Shacklendar
   git remote add origin https://github.com/<你的用户名>/Shacklendar.git
   git push -u origin main
   ```
   弹出登录时：用户名填 GitHub 用户名，密码填第 2 步的令牌。
   （git 已配置好 openssl 后端，无需代理即可推送。）

**方式二：网页上传（不想用令牌时）**

新建空仓库后 → Add file → Upload files → 把下面这些文件夹/文件拖进网页（**不要拖 `.toolchain` 和 `app\build`**）：
`.github`、`ios`、`app`、`gradle`、根目录下的 `build.gradle.kts`、`settings.gradle.kts`、`gradle.properties`、
`gradlew`、`gradlew.bat`、`README.md`、`CHANGELOG.md`、`MIGRATION.md` → Commit changes。

### 第 2 步：等云端编译、下载安装包

1. 仓库页面顶部 **Actions** 标签 → 找到 "Build iOS App" 正在运行的任务 →
   变绿勾（约 5~10 分钟，免费额度足够）。
2. 点进该次运行 → 页面底部 **Artifacts** → `Shacklendar-unsigned-ipa` → 下载解压，
   得到 `Shacklendar-unsigned.ipa`（未签名安装包）。

### 第 3 步：签名并装进 iPhone（免费 Apple ID）

1. Windows 安装**爱思助手**（i4.cn），iPhone 用数据线连电脑，手机上点"信任此电脑"。
2. 爱思助手 → **工具箱 → IPA 签名** → 导入上一步的 IPA。
3. 点"添加 Apple ID"登录你的 iCloud 账号（免费账号即可），爱思会自动申请签名证书。
4. 选择你的 Apple ID 签名 → 开始签名 → 完成后点"安装到设备"。
5. 手机上：设置 → 通用 → VPN与设备管理 → 信任你的开发者证书 → App 就能打开了。

### 续期与数据

- 免费证书 **7 天过期**：过期后用爱思助手对同一个 IPA 重新签名、覆盖安装即可（**数据不丢**；
  千万别在手机"删除 App"，那才会丢数据）。
- 数据迁移：安卓版 设置 → 数据备份 → 导出 JSON → 传到 iPhone → iOS 版 设置 → 数据备份 → 导入。
- 想一劳永逸（无 7 天限制、可分享）：买 Apple Developer 账号走 TestFlight（见路线 C）。

### 如果 Actions 构建失败

把 Actions 页面的红色任务点开，复制 "Build unsigned app" 步骤里的**红色报错**发我，
我改完代码你再推送一次即可（云构建免费，试错零成本）。

---

## 三条路线总览（按成本从低到高）

| 路线 | 需要什么 | 费用 | 适合 |
|---|---|---|---|
| B. **云构建服务出安装包 → 爱思助手/AltStore 侧载（已选定）** | Windows + 免费 Apple ID + 爱思助手 | 免费（每 7 天重签一次） | 只有 Windows、不想租 Mac |
| A. 云 Mac / 借一台 Mac + Xcode 直接装 | 任何一台能跑 Xcode 的 Mac | 免费 Apple ID 即可（每 7 天重装一次） | 想最快用上、愿意每周点一次 |
| C. 开发者账号 + TestFlight / App Store | Apple Developer Program 账号 | ¥688/年 | 长期正式使用、不折腾、可分享给别人 |

三条路线**都需要一个 Apple ID**（就是 iCloud 账号，免费）。

---

## 路线 A：Mac + Xcode（最推荐，首次安装约 30 分钟）

### 准备工作（在 Mac 上，一次性）
1. 把整个 `ios` 文件夹拷到 Mac（U 盘 / 网盘 / 微信文件传输助手都行）。
2. App Store 安装 **Xcode**（免费，约 12GB）。
3. 首次打开 Xcode 会要求装组件，点安装并等待完成。

### 打开工程
- 打开 Xcode → File → Open → 选择 `ios/Shacklendar.swiftpm` 文件夹 → 等待加载。
  （该包是 Swift Playgrounds App 格式，Xcode 14+ 可直接打开运行。）
- 如果打开报错或想生成标准工程，在终端执行（macOS 自带终端）：
  ```bash
  brew install xcodegen        # 若没有 brew 先装 brew
  cd ios/Shacklendar.swiftpm
  xcodegen generate            # 用 project.yml 生成 Shacklendar.xcodeproj
  open Shacklendar.xcodeproj
  ```

### 签名并装进 iPhone
1. Xcode 顶部选目标设备（先把 iPhone 用数据线连到 Mac，手机弹"信任此电脑"点信任）。
2. 点工程名 → Signing & Capabilities → 勾选 Automatically manage signing →
   Team 里点 Add an Account… 登录你的 Apple ID。
3. 改 Bundle Identifier 为独一无二的（如 `com.你的名字.shacklendar`，默认的已被占可能冲突）。
4. 手机设置 → 通用 → VPN与设备管理（或"描述文件"）→ 开发者 App 里信任你的 Apple ID。
5. 点 Xcode 的 ▶ Run，等编译（第一次约 2-5 分钟），App 就会出现在 iPhone 桌面。

### 免费签名的限制
- 免费 Apple ID 签名的 App **每 7 天过期**：过期后打不开，把 iPhone 连回 Mac 再点一次 Run 即可续期（数据不会丢）。
- 不想每周续期：购买开发者账号（路线 C）。

---

## 路线 B：云构建 + 侧载（已选定，操作见文档顶部 ★ 章节）

签名与安装要点：
- Windows 装 **爱思助手**：连接 iPhone → 工具箱 → IPA 签名 → 选你的 Apple ID 签名（自动申请免费证书）→ 安装到设备。
- 或使用 **AltStore** / **Sideloadly**：同样用免费 Apple ID 签名（7 天过期，AltStore 可在同一 WiFi 下自动续签）。

> 提醒：第三方签名/侧载工具的稳定性与安全性良莠不齐，选知名工具，Apple ID 密码只在签名工具内使用，避免"共享企业证书"类服务。

---

## 路线 C：正式长期使用（不折腾）

1. 注册 [Apple Developer Program](https://developer.apple.com/programs/)（¥688/年）。
2. 路线 A 的 Mac 上登录开发者账号并签名，或上传到 App Store Connect。
3. 二选一：
   - **TestFlight**：最多邀请 10000 名测试者，通过链接安装，构建有效期 90 天——个人使用绰绰有余；
   - **App Store 上架**：需要准备图标、截图、隐私说明，审核通过后永久安装、可更新。

---

## 常见问题

- **数据迁移**：先在安卓版"设置 → 数据备份 → 导出数据"得到 JSON，装好 iOS 版后"设置 → 数据备份 → 导入数据"即可，详见仓库根目录 `MIGRATION.md`。
- **图标是默认占位的**：上架前需要替换；个人安装不影响使用。
- **Windows 上真的一点办法都没有吗？** 编译阶段确实没有；"云构建 + 侧载"（路线 B）是纯 Windows 用户的标准做法。
- **每 7 天重装会丢数据吗？** 用同一 Apple ID 重新签名安装（覆盖安装）不会丢数据；卸载重装会丢，所以别卸载。

## 需要你动手的步骤清单（我能协助的部分）

- [ ] 新建 GitHub 仓库并把代码推上去（或网页上传，见顶部 ★ 章节）
- [ ] 等 Actions 变绿，下载 `Shacklendar-unsigned-ipa` 安装包
- [ ] 安装爱思助手、连接 iPhone、Apple ID 签名并安装
- [ ] 手机上两次"信任"操作（信任电脑、信任开发者证书）

我能帮你做的：排查 Actions 构建报错（把红字发我）；按需调整功能；数据迁移指导。
