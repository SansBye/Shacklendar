# 迁移到 LiveContainer —— 数据是否会丢失的分析与操作手册

## 结论（先说重点）

| 问题 | 答案 |
|---|---|
| 独立安装的 Shacklendar 数据，会**自动**跟着进 LiveContainer 吗？ | ❌ **不会**。两者的数据目录在不同沙箱：独立 App 的数据在它自己的容器里；LiveContainer 里运行的 guest 应用数据在 **LiveContainer 的沙箱**内（每个 guest 独立容器） |
| 用应用内「导出/导入 JSON」迁移会丢数据吗？ | ✅ **不会丢**（事件、各月时薪、主题、透明度完整迁移；**背景图片不在 JSON 里，需重设一次**） |
| 每 7 天重签 LiveContainer 本体，会丢里面 App 的数据吗？ | ✅ 不会（同 bundle id **覆盖安装**，容器保留） |
| **卸载** LiveContainer 会丢数据吗？ | ⚠️ **会**——LiveContainer 沙箱被删除，里面所有 guest 数据一起消失。所以必须保留导出的 JSON 备份 |
| 在 LiveContainer 里「删除应用」会立刻清数据吗？ | 通常不会（LiveContainer 已知行为：删应用不删数据，见 issue #53），但**不要依赖**这一点 |

另外两个机制要点（据 [LiveContainer 官方 README](https://github.com/LiveContainer/LiveContainer)）：
- iOS 26 以下**无 JIT** 时，guest 应用会用 **LiveContainer 自己的证书**重新签名 → 我们构建的 **未签名 IPA 可以直接导入**，不需要你单独签名；
- 支持**外置数据文件夹**（External Data Folder，把数据放到"文件"App 的目录里）——但很多应用在外置存储上会崩，Shacklendar 保守起见先用默认容器。

## 已知限制与替代通道（重要，v1.3.4 新增）

**LiveContainer 里系统文件选择器常常无法选定/读取文件**（沙箱重定向导致），因此 v1.3.4 起提供三条
不依赖文件选择器的数据通道（设置 → 数据备份）：

| 通道 | 用途 | 操作 |
|---|---|---|
| **复制 JSON** | 从 App **带出**数据（容器里也能用） | 点「复制 JSON」→ 内容进剪贴板 → 粘贴到备忘录/微信保存 |
| **粘贴 JSON 导入** | 从剪贴板**带入**数据 | 先把 JSON 文本复制到剪贴板 → 点「粘贴 JSON 导入」→ 自动填入 → 导入 |
| **从 App 文档导入** | 配合外置数据文件夹 | 把 `shacklendar-data.json` 放进 App 文档目录（或用 LiveContainer 绑定外置文件夹）后点此按钮 |

推荐流程（容器内迁移）：
1. 桌面独立版（v1.3.4）：设置 → 数据备份 → **复制 JSON**（数据进剪贴板）；
2. 微信"文件传输助手"发一条纯文本消息（或直接跨 App 粘贴）；
3. LiveContainer 里的 Shacklendar（v1.3.4）：设置 → 数据备份 → **粘贴 JSON 导入** → 确认导入；
4. 核对无误后可卸载桌面独立版释放签名槽位。

> 注：LiveContainer 里更新 guest 应用 = 重新导入同一 IPA 覆盖，数据容器保留；**不要**删除 guest 后再导入。

## 迁移步骤（先保数据，再拆旧装）

1. **先导出（最重要，别跳过）**
   打开**现有独立安装**的 Shacklendar → 更多 → 设置 → 数据备份 → **导出数据** →
   保存到「文件」App 里一个独立文件夹（如"我的 iPhone/Shacklendar备份"），
   确认 `shacklendar-data.json` 真实存在、大小正常（几 KB～几十 KB）。
2. **安装 LiveContainer**（爱思助手的 IPA 签名 / Sideloadly 均可，占用免费签名的 1 个槽位）。
3. **在 LiveContainer 里导入 Shacklendar**：
   LiveContainer → 右上角 ➕ → 选择我们构建的 `Shacklendar-unsigned.ipa` → 安装（它会自动用同一证书签名）。
4. **迁移数据**：从 LiveContainer 启动 Shacklendar → 设置 → 数据备份 → **导入数据** → 选第 1 步的 JSON → 确认导入。
5. **重设背景图**（设置 → 背景设置 → 选择背景图片），透明度按 JSON 里的值已恢复。
6. **核对无误后**再删除桌面上的独立 Shacklendar（释放一个签名槽位）。
   核对项：事件数量/日期、统计（周/月/年）、各月时薪、主题。

## 风险与注意事项

- **LiveContainer 兼容性**：纯 SwiftUI 应用通常可运行；若出现启动闪退，回退方案是「AltStore/SideStore 自动续签 + 3 槽限制内使用」。
- **系统级功能**：照片选择器、文件选择器走系统 UI，一般在 LiveContainer 内可用；若背景图/导入文件picker 异常，数据本身不受影响，可换方式（如把 JSON 放进"我的 iPhone"根目录再试）。
- **签名到期提醒**：LiveContainer 里 guest 的 `embedded.mobileprovision` 可能缺失或被替换，更多页的"剩余天数"可能不显示或显示的是容器的到期时间（代码已做容错，不会崩溃）。
- **养成习惯**：每月在 Shacklendar 里导出一次 JSON 到网盘/电脑——这是唯一能抵抗"卸载 LiveContainer"的保险。
- 参考：[LiveContainer README](https://github.com/LiveContainer/LiveContainer)、
  [容器与外置数据](https://www.livecontainer.site/docs/guides/containers-and-external-data/)、
  [删除应用不删数据 issue #53](https://github.com/LiveContainer/LiveContainer/issues/53)。
