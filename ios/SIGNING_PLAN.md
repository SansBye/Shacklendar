# iOS 签名有效期延长 —— 可行性确认与版本计划

## 可行性结论（已核实，2026-12）

| 方案 | 可行性 | 说明 |
|---|---|---|
| 直接获得超过 7 天的"免费证书" | ❌ **不可行** | Apple 对免费 Apple ID 签名的硬性政策：证书/描述文件固定 7 天，改证书、改描述文件、改系统时间都无法合法延长 |
| **自动续签**（Sideloadly Automatic Refresh / AltStore 自动刷新） | ✅ **可行，推荐** | 本质是"每 7 天内自动重新签一次名"，用户无感、无需手动操作、数据不丢——体验上等同于免 7 天限制 |
| 第三方"共享免费证书/企业证书"签名服务 | ⚠️ 不建议 | 证书频繁被 Apple 吊销，App 随时打不开；且需安装来历不明的描述文件，有隐私风险 |
| 付费 Apple Developer 账号 | ✅ 唯一真正长期方案 | ¥688/年：1 年证书、TestFlight 90 天、可上架 App Store |

参考：[Apple 免费签名 7 天限制说明](https://www.volcengine.com/article/2775745)、
[Sideloadly 自动刷新功能](https://github.com/SideloadlyiOS/Sideloadly-Download)、
[AltStore 自动刷新机制](https://howmobile.net/sideloading/altstore-complete-setup)、
[StackOverflow：免费账号无法长期签名](https://stackoverflow.com/questions/79893803/how-to-sideload-a-custom-swift-app-for-personal-use-without-a-paid-apple-develop)。

## 下个版本实施计划

### 1. 应用内「签名到期提醒」（新增功能）

- 原理：App 安装包内自带 `embedded.mobileprovision` 描述文件（明文含 `ExpirationDate`），
  应用可自行解析并显示剩余天数；
- 交互：
  - 更多页显示一行「签名有效期：剩余 N 天」；
  - 剩余 ≤ 3 天时，主页面顶部显示提醒横幅：「签名即将到期，请连接电脑让 Sideloadly/AltStore 自动续签」；
- 边界说明：**续签动作必须由电脑端工具完成**（iOS 沙箱不允许应用给自己重签），应用只负责提醒。

### 2. 自动续签配置（文档 + 引导，用户侧一次性设置）

- **方案 A（推荐，用户已安装 Sideloadly）**：Sideloadly → 开启 **Automatic Refresh**，
  电脑保持 Sideloadly 运行（常驻后台），手机与电脑同一 WiFi（或 USB 连接），
  之后每 7 天内自动重签，无需手动操作；
- **方案 B（备选）**：AltStore + AltServer（Windows 常驻，同 WiFi 自动刷新），
  需要额外安装 Apple 的 iCloud/iTunes（非商店版）；
- 两种方案都在 `ios/BUILD_DEPLOY.md` 补充分步配置。

### 3. 提醒文案与到期兜底

- 应用内到期提醒文案中注明：「到期后 App 打不开属正常现象，用 Sideloadly/AltStore 重新签名覆盖安装即可，数据不会丢失」。

## 待确认

- ✅ 已确认（v1.3.2 实现）：「应用内签名到期提醒」已随 v1.3.2 发布——更多页显示剩余天数，
  剩余 ≤3 天时主页面顶部显示提醒横幅。
