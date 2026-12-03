import Foundation
import SwiftUI
import UIKit

/// 全局状态：数据、业务规则、持久化（JSON 文件，与安卓版导出的传输格式一致）
@MainActor
final class AppStore: ObservableObject {
    @Published var events: [Event] = []
    @Published var settings = Settings()
    @Published var monthlyWages: [MonthlyWage] = []
    @Published var toast: String?
    @Published var bgImage: UIImage?
    @Published var liveBgOpacity: Double?

    /// 时薪提醒横幅：本会话内可关闭
    var wageBannerHidden = false

    /// 签名到期提醒横幅：本会话内可关闭
    var signBannerHidden = false

    private var dataURL: URL {
        let dir = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
        return dir.appendingPathComponent("shacklendar-data.json")
    }

    private var bgURL: URL {
        let dir = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
        return dir.appendingPathComponent("background.jpg")
    }

    init() { load() }

    // MARK: - 持久化

    private func load() {
        bgImage = UIImage(contentsOfFile: bgURL.path)
        guard let data = try? Data(contentsOf: dataURL),
              let t = try? JSONDecoder().decode(TransferData.self, from: data) else { return }
        events = t.events
        monthlyWages = t.monthlyWages
        settings.normalWage = t.settings.normalWage
        settings.overtimeWage = t.settings.overtimeWage
        settings.themeMode = t.settings.themeMode == "DARK" ? .dark : .light
        settings.bgOpacity = t.settings.bgOpacity
    }

    private func save() {
        if let data = try? JSONEncoder().encode(makeTransferData()) {
            try? data.write(to: dataURL, options: .atomic)
        }
    }

    func makeTransferData() -> TransferData {
        TransferData(
            format: "shacklendar",
            version: 1,
            settings: TransferSettings(
                normalWage: settings.normalWage,
                overtimeWage: settings.overtimeWage,
                themeMode: settings.themeMode.rawValue,
                bgOpacity: settings.bgOpacity
            ),
            monthlyWages: monthlyWages,
            events: events
        )
    }

    // MARK: - 提示

    func showToast(_ text: String) {
        toast = text
        let current = text
        DispatchQueue.main.asyncAfter(deadline: .now() + 2.2) {
            if self.toast == current { self.toast = nil }
        }
    }

    // MARK: - 时薪（按月；该月未设置时沿用当前时薪）

    func wageForMonth(_ key: String) -> (Double, Double) {
        if let w = monthlyWages.first(where: { $0.yearMonth == key }) {
            return (w.normalWage, w.overtimeWage)
        }
        return (settings.normalWage, settings.overtimeWage)
    }

    var currentMonthWageUnset: Bool {
        let (n, o) = wageForMonth(currentYearMonthKey())
        return n <= 0 || o <= 0
    }

    func saveWages(yearMonth: String, normal: Double, overtime: Double) {
        if let idx = monthlyWages.firstIndex(where: { $0.yearMonth == yearMonth }) {
            monthlyWages[idx] = MonthlyWage(yearMonth: yearMonth, normalWage: normal, overtimeWage: overtime)
        } else {
            monthlyWages.append(MonthlyWage(yearMonth: yearMonth, normalWage: normal, overtimeWage: overtime))
        }
        if yearMonth == currentYearMonthKey() {
            settings.normalWage = normal
            settings.overtimeWage = overtime
        }
        save()
        showToast("时薪已保存")
    }

    // MARK: - 主题与背景

    func setTheme(_ mode: ThemeMode) {
        settings.themeMode = mode
        save()
    }

    func previewBgOpacity(_ v: Double) { liveBgOpacity = min(max(v, 0), 1) }

    func commitBgOpacity(_ v: Double) {
        settings.bgOpacity = min(max(v, 0), 1)
        liveBgOpacity = nil
        save()
    }

    var effectiveBgOpacity: Double { liveBgOpacity ?? settings.bgOpacity }

    func setBgImage(data: Data?) {
        guard let data = data, let img = UIImage(data: data) else {
            showToast("图片处理失败，请重试")
            return
        }
        let resized = resize(img, maxEdge: 2160)
        if let jpg = resized.jpegData(compressionQuality: 0.85) {
            try? jpg.write(to: bgURL, options: .atomic)
            bgImage = resized
            showToast("背景图片已更新")
        } else {
            showToast("图片处理失败，请重试")
        }
    }

    func clearBgImage() {
        try? FileManager.default.removeItem(at: bgURL)
        bgImage = nil
        showToast("已恢复默认背景")
    }

    private func resize(_ image: UIImage, maxEdge: CGFloat) -> UIImage {
        let w = image.size.width
        let h = image.size.height
        let maxDim = max(w, h)
        guard maxDim > maxEdge else { return image }
        let scale = maxEdge / maxDim
        let newSize = CGSize(width: w * scale, height: h * scale)
        let renderer = UIGraphicsImageRenderer(size: newSize)
        return renderer.image { _ in
            image.draw(in: CGRect(origin: .zero, size: newSize))
        }
    }

    // MARK: - 事件操作（业务规则与安卓版一致）

    func addTimer(epochDay: Int64, normal: Double, overtime: Double) -> String? {
        if isLocked(epochDay: epochDay) { return MSG.dayLocked }
        if events.contains(where: { $0.type == .timer && $0.epochDay == epochDay }) { return MSG.dupTimer }
        let (nw, ow) = wageForMonth(yearMonthKey(epochDay: epochDay))
        var e = Event.make(type: .timer, epochDay: epochDay)
        e.normalHours = normal
        e.overtimeHours = overtime
        e.normalWage = nw
        e.overtimeWage = ow
        e.timerDay = epochDay
        events.append(e)
        save()
        return nil
    }

    func updateTimer(id: String, epochDay: Int64, normal: Double, overtime: Double) -> String? {
        guard let idx = events.firstIndex(where: { $0.id == id }) else { return "事件不存在" }
        if isLocked(epochDay: events[idx].epochDay) { return MSG.eventLocked }
        if events[idx].epochDay != epochDay &&
            events.contains(where: { $0.type == .timer && $0.epochDay == epochDay && $0.id != id }) {
            return MSG.dupTimer
        }
        let (nw, ow) = wageForMonth(yearMonthKey(epochDay: epochDay))
        events[idx].epochDay = epochDay
        events[idx].normalHours = normal
        events[idx].overtimeHours = overtime
        events[idx].normalWage = nw
        events[idx].overtimeWage = ow
        events[idx].timerDay = epochDay
        save()
        return nil
    }

    func addMoney(epochDay: Int64, content: String, isIncome: Bool, amount: Double, timeMinutes: Int) -> String? {
        if isLocked(epochDay: epochDay) { return MSG.dayLocked }
        var e = Event.make(type: .money, epochDay: epochDay)
        e.content = content
        e.isIncome = isIncome
        e.amount = amount
        e.timeMinutes = timeMinutes
        events.append(e)
        save()
        return nil
    }

    func updateMoney(id: String, epochDay: Int64, content: String, isIncome: Bool, amount: Double, timeMinutes: Int) -> String? {
        guard let idx = events.firstIndex(where: { $0.id == id }) else { return "事件不存在" }
        if isLocked(epochDay: events[idx].epochDay) { return MSG.eventLocked }
        events[idx].epochDay = epochDay
        events[idx].content = content
        events[idx].isIncome = isIncome
        events[idx].amount = amount
        events[idx].timeMinutes = timeMinutes
        save()
        return nil
    }

    func deleteEvent(id: String) -> String? {
        guard let idx = events.firstIndex(where: { $0.id == id }) else { return "事件不存在" }
        if isLocked(epochDay: events[idx].epochDay) { return MSG.eventLocked }
        events.remove(at: idx)
        save()
        return nil
    }

    // MARK: - 数据导入导出（与安卓版互通）

    func exportData() -> Data? {
        try? JSONEncoder().encode(makeTransferData())
    }

    func importData(_ data: Data) -> String? {
        guard let t = try? JSONDecoder().decode(TransferData.self, from: data),
              t.format == "shacklendar" else {
            return "数据文件格式不支持"
        }
        var days = Set<Int64>()
        for e in t.events where e.type == .timer {
            if days.contains(e.epochDay) { return "数据校验失败：同一天存在多个计时事件" }
            days.insert(e.epochDay)
        }
        events = t.events
        monthlyWages = t.monthlyWages
        settings.normalWage = t.settings.normalWage
        settings.overtimeWage = t.settings.overtimeWage
        settings.themeMode = t.settings.themeMode == "DARK" ? .dark : .light
        settings.bgOpacity = t.settings.bgOpacity
        save()
        return nil
    }
}
