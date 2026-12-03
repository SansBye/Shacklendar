import Foundation

// MARK: - 提示文案（与安卓版一致）
enum MSG {
    static let dupTimer = "该日已有计时事件，请勿重复添加"
    static let dayLocked = "该日期已超过90天，无法新增事件"
    static let eventLocked = "该事件超过90天，无法修改或删除"
    static let futureTimer = "不能为未来日期添加计时事件，请选择今天或之前日期"
}

// MARK: - 数据模型（与安卓版 Room 字段一一对应，JSON 键名一致）

enum EventType: String, Codable {
    case timer = "TIMER"
    case money = "MONEY"
}

enum ThemeMode: String, Codable {
    case light = "LIGHT"
    case dark = "DARK"
}

struct Event: Codable, Identifiable, Equatable {
    var id: String
    var type: EventType
    var epochDay: Int64
    var createdAt: Int64
    var normalHours: Double
    var overtimeHours: Double
    var normalWage: Double
    var overtimeWage: Double
    var content: String
    var isIncome: Bool
    var amount: Double
    var timeMinutes: Int?
    var timerDay: Int64?

    var isTimer: Bool { type == .timer }

    static func make(type: EventType, epochDay: Int64) -> Event {
        Event(
            id: UUID().uuidString,
            type: type,
            epochDay: epochDay,
            createdAt: Int64(Date().timeIntervalSince1970 * 1000),
            normalHours: 0, overtimeHours: 0,
            normalWage: 0, overtimeWage: 0,
            content: "", isIncome: true, amount: 0,
            timeMinutes: nil, timerDay: nil
        )
    }
}

struct MonthlyWage: Codable, Identifiable, Equatable {
    var yearMonth: String
    var normalWage: Double
    var overtimeWage: Double
    var id: String { yearMonth }
}

struct Settings: Codable, Equatable {
    var normalWage: Double = 0
    var overtimeWage: Double = 0
    var themeMode: ThemeMode = .light
    var bgOpacity: Double = 0.5
}

/// 跨平台传输信封（安卓版导出的 JSON 与此格式完全一致）
struct TransferSettings: Codable {
    var normalWage: Double
    var overtimeWage: Double
    var themeMode: String
    var bgOpacity: Double
}

struct TransferData: Codable {
    var format: String
    var version: Int
    var settings: TransferSettings
    var monthlyWages: [MonthlyWage]
    var events: [Event]
}

// MARK: - 日期工具（本地日历日序，与安卓 java.time.LocalDate.toEpochDay 语义一致）
let cal = Calendar(identifier: .gregorian)

/// 本地日历锚点：2001-01-01 本地零点
private let epochReference: Date = {
    var comps = DateComponents()
    comps.year = 2001
    comps.month = 1
    comps.day = 1
    return cal.date(from: comps) ?? Date()
}()

/// 1970-01-01 至 2001-01-01 的日历天数（Java LocalDate.toEpochDay 同口径）
private let epochDayOfReference: Int64 = 11323

func startOfDay(_ d: Date) -> Date { cal.startOfDay(for: d) }

/// 本地日历日序。注意：不能用"UTC 秒数 ÷ 86400 再截断"——
/// 在 UTC+8 等东时区会把今天截断成昨天（导致今日页偏移一天、月统计多算上月最后一天）。
func epochDay(from date: Date) -> Int64 {
    let days = cal.dateComponents([.day], from: epochReference, to: startOfDay(date)).day ?? 0
    return epochDayOfReference + Int64(days)
}

func todayEpochDay() -> Int64 { epochDay(from: Date()) }

func date(fromEpochDay epochDay: Int64) -> Date {
    cal.date(byAdding: .day, value: Int(epochDay - epochDayOfReference), to: epochReference) ?? epochReference
}

func dateComponents(epochDay: Int64) -> DateComponents {
    cal.dateComponents([.year, .month, .day, .weekday], from: date(fromEpochDay: epochDay))
}

func yearMonthKey(epochDay: Int64) -> String {
    let c = dateComponents(epochDay: epochDay)
    return String(format: "%04d-%02d", c.year ?? 2000, c.month ?? 1)
}

func currentYearMonthKey() -> String { yearMonthKey(epochDay: todayEpochDay()) }

func splitYearMonth(_ key: String) -> (Int, Int) {
    let parts = key.split(separator: "-").compactMap { Int($0) }
    return (parts.first ?? 2000, parts.count > 1 ? parts[1] : 1)
}

func shiftMonth(_ key: String, by delta: Int) -> String {
    let (y, m) = splitYearMonth(key)
    let total = y * 12 + (m - 1) + delta
    let ny = Int(floor(Double(total) / 12.0))
    let nm = total - ny * 12 + 1
    return String(format: "%04d-%02d", ny, nm)
}

func monthStartEpochDay(yearMonth key: String) -> Int64 {
    let (y, m) = splitYearMonth(key)
    var comps = DateComponents()
    comps.year = y
    comps.month = m
    comps.day = 1
    return epochDay(from: cal.date(from: comps) ?? Date())
}

func monthLength(yearMonth key: String) -> Int {
    let (y, m) = splitYearMonth(key)
    var comps = DateComponents()
    comps.year = y
    comps.month = m + 1
    comps.day = 0
    let date = cal.date(from: comps) ?? Date()
    return cal.component(.day, from: date)
}

/// 90 天时效规则（与安卓一致：距今天数 >= 90 即锁定）
func isLocked(epochDay: Int64) -> Bool { todayEpochDay() - epochDay >= 90 }

func weekStartEpochDay(epochDay: Int64) -> Int64 {
    let c = dateComponents(epochDay: epochDay)
    let weekday = c.weekday ?? 1
    let sinceMonday = (weekday + 5) % 7
    return epochDay - Int64(sinceMonday)
}

// MARK: - 格式化
func fmtMoney(_ v: Double) -> String { String(format: "¥%.2f", v) }

func fmtPlain(_ v: Double) -> String { String(format: "%.2f", v) }

func fmtHours(_ v: Double) -> String {
    var s = String(format: "%.2f", v)
    while s.hasSuffix("0") { s.removeLast() }
    if s.hasSuffix(".") { s.removeLast() }
    return s
}

func fmtTime(minutes: Int) -> String { String(format: "%02d:%02d", minutes / 60, minutes % 60) }

func fmtDateFull(epochDay: Int64) -> String {
    let c = dateComponents(epochDay: epochDay)
    return "\(c.year ?? 0)年\(c.month ?? 0)月\(c.day ?? 0)日"
}

func fmtDateShort(epochDay: Int64) -> String {
    let c = dateComponents(epochDay: epochDay)
    return "\(c.month ?? 0)月\(c.day ?? 0)日"
}

private let weekdayNames = ["周日", "周一", "周二", "周三", "周四", "周五", "周六"]

func weekdayName(epochDay: Int64) -> String {
    let c = dateComponents(epochDay: epochDay)
    return weekdayNames[(c.weekday ?? 1) - 1]
}

func fmtDateTime(millis: Int64) -> String {
    let d = Date(timeIntervalSince1970: Double(millis) / 1000)
    let c = cal.dateComponents([.year, .month, .day, .hour, .minute], from: d)
    return String(format: "%d年%d月%d日 %02d:%02d", c.year ?? 0, c.month ?? 0, c.day ?? 0, c.hour ?? 0, c.minute ?? 0)
}

// MARK: - 排序（先收支后计时；同类型按发生/创建时间新→旧，与安卓一致）
func sortedEvents(_ events: [Event]) -> [Event] {
    events.sorted { a, b in
        if a.type != b.type { return a.type == .money }
        let ta = a.timeMinutes ?? -1
        let tb = b.timeMinutes ?? -1
        if ta != tb { return ta > tb }
        return a.createdAt > b.createdAt
    }
}

// MARK: - 表单校验（与安卓一致）
func validateForm(isTimer: Bool, epochDay: Int64, normalText: String, overtimeText: String, content: String, amountText: String) -> String? {
    if isTimer && epochDay > todayEpochDay() { return MSG.futureTimer }
    if isLocked(epochDay: epochDay) { return MSG.dayLocked }
    if isTimer {
        guard let n = Double(normalText) else { return "请输入有效的普通工时" }
        if n < 0 || n > 24 { return "普通工时需在0~24之间" }
        guard let o = Double(overtimeText) else { return "请输入有效的加班工时" }
        if o < 0 || o > 24 { return "加班工时需在0~24之间" }
        if n + o > 24 { return "普通工时与加班工时合计不能超过24小时" }
        return nil
    } else {
        if content.trimmingCharacters(in: .whitespaces).isEmpty { return "请输入事件内容" }
        guard let a = Double(amountText) else { return "请输入有效的金额" }
        if a < 0 { return "金额不能为负数" }
        return nil
    }
}

// MARK: - 统计
struct AggStats {
    var normalHours: Double = 0
    var overtimeHours: Double = 0
    var salary: Double = 0
    var income: Double = 0
    var expense: Double = 0
    var totalHours: Double { normalHours + overtimeHours }
    var profit: Double { income - expense }
}

typealias WageLookup = (String) -> (Double, Double)

/// 薪资按事件所在月份的时薪实时计算（该月未设置时沿用当前时薪）
func aggStats(_ events: [Event], wageForMonth: WageLookup) -> AggStats {
    var s = AggStats()
    for e in events {
        if e.type == .timer {
            let (nw, ow) = wageForMonth(yearMonthKey(epochDay: e.epochDay))
            s.normalHours += e.normalHours
            s.overtimeHours += e.overtimeHours
            s.salary += e.normalHours * nw + e.overtimeHours * ow
        } else if e.type == .money {
            if e.isIncome { s.income += e.amount } else { s.expense += e.amount }
        }
    }
    return s
}

struct PeriodBucket: Identifiable {
    let id = UUID()
    let label: String
    let events: [Event]
    let stats: AggStats
}

func eventsIn(_ events: [Event], from start: Int64, to end: Int64) -> [Event] {
    events.filter { $0.epochDay >= start && $0.epochDay <= end }
}

func weekLabel(start: Int64, end: Int64, suffix: String) -> String {
    let sc = dateComponents(epochDay: start)
    let ec = dateComponents(epochDay: end)
    let s = (sc.year == ec.year) ? "\(sc.month ?? 0)月\(sc.day ?? 0)日" : "\(sc.year ?? 0)年\(sc.month ?? 0)月\(sc.day ?? 0)日"
    let e = (sc.year == ec.year) ? "\(ec.month ?? 0)月\(ec.day ?? 0)日" : "\(ec.year ?? 0)年\(ec.month ?? 0)月\(ec.day ?? 0)日"
    return "\(s) - \(e)\(suffix)"
}

func buildWeekBuckets(_ events: [Event], today: Int64, count: Int, wageForMonth: @escaping WageLookup) -> [PeriodBucket] {
    let cur = weekStartEpochDay(epochDay: today)
    return (0..<count).map { i in
        let start = cur - Int64(i) * 7
        let end = start + 6
        let es = eventsIn(events, from: start, to: end)
        return PeriodBucket(
            label: weekLabel(start: start, end: end, suffix: i == 0 ? "（本周）" : ""),
            events: es,
            stats: aggStats(es, wageForMonth: wageForMonth)
        )
    }
}

func canLoadMoreWeeks(_ events: [Event], today: Int64, count: Int) -> Bool {
    guard let earliest = events.map({ weekStartEpochDay(epochDay: $0.epochDay) }).min() else { return false }
    let oldestShown = weekStartEpochDay(epochDay: today) - Int64(count - 1) * 7
    return oldestShown > earliest
}

func buildMonthBuckets(_ events: [Event], today: Int64, count: Int, wageForMonth: @escaping WageLookup) -> [PeriodBucket] {
    let curKey = yearMonthKey(epochDay: today)
    return (0..<count).map { i in
        let key = shiftMonth(curKey, by: -i)
        let start = monthStartEpochDay(yearMonth: key)
        let end = start + Int64(monthLength(yearMonth: key)) - 1
        let es = eventsIn(events, from: start, to: end)
        let (y, m) = splitYearMonth(key)
        return PeriodBucket(
            label: "\(y)年\(m)月" + (i == 0 ? "（本月）" : ""),
            events: es,
            stats: aggStats(es, wageForMonth: wageForMonth)
        )
    }
}

/// 年报月度明细：倒序（本月最上、1月最下），不含未来事件
func buildYearBuckets(_ events: [Event], today: Int64, wageForMonth: @escaping WageLookup) -> [PeriodBucket] {
    let c = dateComponents(epochDay: today)
    let year = c.year ?? 2026
    let curMonth = c.month ?? 12
    return (1...curMonth).reversed().map { m in
        let key = String(format: "%04d-%02d", year, m)
        let start = monthStartEpochDay(yearMonth: key)
        let end = start + Int64(monthLength(yearMonth: key)) - 1
        let es = eventsIn(events, from: start, to: end).filter { $0.epochDay <= today }
        return PeriodBucket(
            label: "\(year)年\(m)月",
            events: es,
            stats: aggStats(es, wageForMonth: wageForMonth)
        )
    }
}

// MARK: - 签名有效期（读取安装包内 embedded.mobileprovision 的 ExpirationDate）
func provisionExpirationDate() -> Date? {
    guard let path = Bundle.main.path(forResource: "embedded", ofType: "mobileprovision"),
          let data = FileManager.default.contents(atPath: path) else { return nil }
    // 描述文件是 CMS 包装的 plist，plist 段为明文，可直接截取解析
    guard let text = String(data: data, encoding: .ascii),
          let start = text.range(of: "<plist"),
          let end = text.range(of: "</plist>") else { return nil }
    let plistText = String(text[start.lowerBound..<end.upperBound])
    guard let plistData = plistText.data(using: .utf8),
          let plist = try? PropertyListSerialization.propertyList(from: plistData, options: [], format: nil) as? [String: Any],
          let expiration = plist["ExpirationDate"] as? Date else { return nil }
    return expiration
}

func provisionRemainingDays() -> Int? {
    guard let exp = provisionExpirationDate() else { return nil }
    return max(Int(ceil(exp.timeIntervalSinceNow / 86400)), 0)
}

// MARK: - 搜索过滤（与安卓一致：空条件不显示结果）
func filterEvents(_ events: [Event], keyword: String, minAmount: Double?, maxAmount: Double?, start: Int64?, end: Int64?) -> [Event] {
    let kw = keyword.trimmingCharacters(in: .whitespaces)
    return events.filter { e in
        let dateOk = (start == nil || e.epochDay >= start!) && (end == nil || e.epochDay <= end!)
        let kwOk = kw.isEmpty || (e.type == .money && e.content.localizedCaseInsensitiveContains(kw))
        let amountOk: Bool
        if minAmount == nil && maxAmount == nil {
            amountOk = true
        } else if e.type == .money {
            amountOk = (minAmount == nil || e.amount >= minAmount!) && (maxAmount == nil || e.amount <= maxAmount!)
        } else {
            amountOk = false
        }
        return dateOk && kwOk && amountOk
    }
    .sorted { $0.epochDay > $1.epochDay }
}
