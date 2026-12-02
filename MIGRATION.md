# 数据打包迁移（安卓 ↔ iOS）可行性评估与方案

**结论：完全可行，已落地实现。** 两端均为结构化小数据量应用，采用统一的 JSON 传输格式，
安卓 v1.3.0 与 iOS 版 v1.0.0 均已内置"数据备份（导出/导入）"，无需转换工具即可互迁。

---

## 1. 总体方案（已实现）

```
安卓版 设置 → 数据备份 → 导出数据 ── shacklendar-data.json ──(AirDrop/微信/网盘/邮件)──► iOS 版 设置 → 数据备份 → 导入数据
iOS 版 设置 → 数据备份 → 导出数据 ── shacklendar-data.json ──► 安卓版 设置 → 数据备份 → 导入数据
```

- 传输载体：单个 JSON 文件（约几十 KB 量级，含全部事件、各月时薪、主题与背景透明度设置）。
- 导入语义：**整体替换**（先完整解析并校验，全部通过后才落库；失败不动原数据），
  导入前两端均有"确认导入？"二次确认，并提示先导出备份。
- 背景图片文件不随 JSON 迁移（见第 4 节注意事项）。

## 2. JSON 格式（两端共用，v1）

```json
{
  "format": "shacklendar",
  "version": 1,
  "settings": { "normalWage": 20.0, "overtimeWage": 30.0, "themeMode": "LIGHT", "bgOpacity": 0.5 },
  "monthlyWages": [ { "yearMonth": "2026-07", "normalWage": 25.0, "overtimeWage": 40.0 } ],
  "events": [
    {
      "id": "42", "type": "MONEY", "epochDay": 20635, "createdAt": 1764000000000,
      "normalHours": 0, "overtimeHours": 0, "normalWage": 0, "overtimeWage": 0,
      "content": "午餐", "isIncome": false, "amount": 18.5, "timeMinutes": 735, "timerDay": null
    },
    {
      "id": "43", "type": "TIMER", "epochDay": 20635, "createdAt": 1764000000001,
      "normalHours": 8, "overtimeHours": 2, "normalWage": 20, "overtimeWage": 30,
      "content": "", "isIncome": true, "amount": 0, "timeMinutes": null, "timerDay": 20635
    }
  ]
}
```

## 3. 字段映射

| 语义 | 安卓（Room/SQLite） | iOS（Swift Codable） | 兼容性 |
|---|---|---|---|
| 事件 id | Long 自增 | String（UUID） | JSON 中统一为字符串；iOS 原样保留导入 id，安卓导入后由 Room 重新分配 Long id（无跨表引用，安全） |
| 日期 | epochDay（Long，本地日序） | Int64 epochDay | ✅ 语义一致，无时区歧义 |
| 创建时间 | createdAt（epoch 毫秒） | Int64 createdAt | ✅ 一致 |
| 工时/金额/时薪 | REAL（Double） | Double | ✅ 一致 |
| 时间 | timeMinutes（Int，可空） | Int? | ✅ 一致（null 用 JSON null） |
| 类型 | "TIMER"/"MONEY" | EventType 枚举 | ✅ 字符串一致 |
| 计时日唯一 | timerDay 唯一索引 | 代码校验 | 导入时两端都二次校验"同一天唯一计时事件" |
| 月时薪 | monthly_wages 表 | MonthlyWage 数组 | ✅ 键名一致（"2026-07" 形式） |
| 主题 | "LIGHT"/"DARK" | ThemeMode 枚举 | ✅ 一致 |
| 背景透明度 | Float 0~1 | Double 0~1 | ✅ 一致 |
| 背景图片 | 应用私有 jpg | 应用私有 jpg | ⚠️ 不随 JSON 迁移（见下） |

## 4. 注意事项与边界

1. **背景图片**：图片是较大的二进制，不放入 JSON。迁移后需在新设备上重新选择一次背景图；
   如确需连图片一起迁移，可扩展格式增加 base64 图片字段（代价：文件变大、需限制图片尺寸），
   本方案选择不包含，避免过度设计。
2. **90 天时效**：导入的历史事件按同一规则判定锁定（`今天 - 事件日期 >= 90`），两端规则一致，
   迁移不会放宽或收紧。
3. **时薪口径**：统计按"事件所在月份的时薪"实时计算，月时薪表随 JSON 迁移，
   因此迁移后统计结果与迁移前完全一致（无需重算）。
4. **导入安全**：两端均为"先校验后替换"；安卓端保留当前背景图路径不覆盖；
   建议导入前先导出一次备份。
5. **安卓侧技术点**：使用 SAF（CreateDocument/OpenDocument），Android 10+ 无需存储权限，
   文件可存到系统文件选择器提供的任意位置（下载目录、云盘 App 等）。

## 5. 备选方案对比（为何选 JSON）

| 方案 | 可行性 | 评价 |
|---|---|---|
| **JSON 导出/导入（已实现）** | ✅ 高 | 版本宽容、可校验、可人工查看；两端独立演化不互相耦合 |
| 直接拷贝 SQLite 文件 | ⚠️ 中 | 安卓 Room 需先 checkpoint 并关闭连接；iOS 侧需用 SQLite C API 或 GRDB 直读，schema 任何变动都会破坏兼容；不推荐 |
| 云端同步（iCloud/自建服务） | ⏳ 后续可做 | 需要账号体系与服务端，超出当前范围；可作为未来增强 |

## 6. 迁移操作步骤（用户视角）

1. 旧设备（安卓）：更多 → 设置 → 数据备份 → 导出数据 → 选择保存位置（如微信"文件传输助手"）。
2. 新设备（iOS）：收到文件 → 用"存储到文件"存到本地 → 打开 Shacklendar → 更多 → 设置 →
   数据备份 → 导入数据 → 选择该 JSON → 确认导入。
3. 核对：事件列表、统计页（按月/按年）、设置中的各月时薪与主题是否一致；重新设置背景图。
