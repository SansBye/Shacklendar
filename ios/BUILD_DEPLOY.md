# iOS 版安装到 iPhone 的完整指南

> 一句话原理：iPhone 只安装"编译好的安装包"。iOS 的编译工具链（Xcode）**只能在 macOS 上运行**，
> Windows 无法编译 iOS 程序。所以流程永远是：**在 Mac 上编译 → 签名 → 装进 iPhone**。
> "Mac"可以是真机、租的云 Mac，或云构建服务（免费额度够用）。

## 三条路线（按成本从低到高）

| 路线 | 需要什么 | 费用 | 适合 |
|---|---|---|---|
| A. 云 Mac / 借一台 Mac + Xcode 直接装 | 任何一台能跑 Xcode 的 Mac（云 Mac 按小时租） | 免费 Apple ID 即可（App 每 7 天需重装一次） | 想最快用上、愿意每周点一次 |
| B. 云构建服务出安装包 → 爱思助手/AltStore 侧载 | Windows + 免费 Apple ID + 侧载工具 | 免费（同样 7 天限制） | 只有 Windows、不想租 Mac |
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

## 路线 B：云构建 + 侧载（全程 Windows，但多几步）

### 第 1 步：在云上编译出安装包（IPA）
把项目传到 GitHub/Gitee 仓库（或直接用网盘把 `ios` 文件夹传给云 Mac），任选其一：
- **租云 Mac**（如 MacinCloud，约 $1/小时）：远程桌面进去，照路线 A 编译，导出 IPA；
- **GitHub Actions（免费）**：仓库里加一个 macOS 构建任务即可出未签名安装包。

### 第 2 步：签名（用你自己的 Apple ID）
- Windows 装 **爱思助手**：连接 iPhone → 工具箱 → IPA 签名 → 选你的 Apple ID 签名（爱思会自动申请免费证书）→ 安装到设备。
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

- [ ] 注册/确认一个 Apple ID（免费）
- [ ] 弄到 Mac（借/租）或建 GitHub 仓库走云构建
- [ ] iPhone 连接、信任电脑、信任开发者证书（手机上的两次点信任）
- [ ] 首次 Run / 安装

我能帮你做的：按你选定的路线把对应步骤展开成命令；生成标准 Xcode 工程（已附 `project.yml`）；
写 GitHub Actions 云构建脚本；远程陪你排查编译报错。
