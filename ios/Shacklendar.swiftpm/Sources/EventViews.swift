import SwiftUI

// MARK: - 事件行

struct EventRow: View {
    let event: Event
    let pal: Palette
    var showDate = false

    var body: some View {
        HStack(alignment: .center, spacing: 12) {
            ZStack {
                RoundedRectangle(cornerRadius: 10)
                    .fill(event.isTimer ? pal.secondaryContainer : pal.tertiaryContainer)
                    .frame(width: 38, height: 38)
                Image(systemName: event.isTimer ? "clock" : "creditcard")
                    .font(.system(size: 17))
                    .foregroundColor(event.isTimer ? pal.onSecondaryContainer : pal.onTertiaryContainer)
            }
            VStack(alignment: .leading, spacing: 2) {
                if showDate {
                    Text("\(fmtDateShort(epochDay: event.epochDay)) \(weekdayName(epochDay: event.epochDay))")
                        .font(.caption2)
                        .foregroundColor(pal.onSurfaceVariant)
                }
                if event.isTimer {
                    Text("计时事件 · 合计 \(fmtHours(event.normalHours + event.overtimeHours)) 小时")
                        .font(.subheadline)
                        .fontWeight(.medium)
                        .foregroundColor(pal.onSurface)
                    Text("普通 \(fmtHours(event.normalHours)) 小时 + 加班 \(fmtHours(event.overtimeHours)) 小时")
                        .font(.caption)
                        .foregroundColor(pal.onSurfaceVariant)
                } else {
                    Text(event.content.isEmpty ? "（无内容）" : event.content)
                        .font(.subheadline)
                        .fontWeight(.medium)
                        .foregroundColor(pal.onSurface)
                        .lineLimit(1)
                    Text("\(event.isIncome ? "收入" : "支出") · \(fmtMoney(event.amount)) · \(event.timeMinutes.map { fmtTime(minutes: $0) } ?? "--:--")")
                        .font(.caption)
                        .foregroundColor(event.isIncome ? pal.income : pal.expense)
                }
            }
            Spacer(minLength: 0)
            if isLocked(epochDay: event.epochDay) {
                Image(systemName: "lock.fill")
                    .font(.system(size: 12))
                    .foregroundColor(pal.outline)
            }
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 12)
        .background(pal.surface, in: RoundedRectangle(cornerRadius: 14))
    }
}

// MARK: - 事件详情（修改/删除需二次确认；90天前锁定）

struct EventDetailSheet: View {
    @EnvironmentObject var store: AppStore
    @Environment(\.colorScheme) var cs
    @Environment(\.dismiss) private var dismiss

    let event: Event
    @State private var showEdit = false
    @State private var confirmDelete = false

    var body: some View {
        let pal = Palette.current(cs)
        let locked = isLocked(epochDay: event.epochDay)
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Image(systemName: event.isTimer ? "clock" : "creditcard")
                    .foregroundColor(pal.primary)
                VStack(alignment: .leading, spacing: 2) {
                    Text(event.isTimer ? "计时事件" : "收支事件")
                        .font(.headline)
                        .foregroundColor(pal.onSurface)
                    Text(fmtDateFull(epochDay: event.epochDay))
                        .font(.caption)
                        .foregroundColor(pal.onSurfaceVariant)
                }
                Spacer()
                Button { dismiss() } label: {
                    Image(systemName: "xmark")
                        .foregroundColor(pal.onSurfaceVariant)
                }
            }
            Divider()
            if event.isTimer {
                let (nw, ow) = store.wageForMonth(yearMonthKey(epochDay: event.epochDay))
                detailLine("普通工时", "\(fmtHours(event.normalHours)) 小时", pal)
                detailLine("加班工时", "\(fmtHours(event.overtimeHours)) 小时", pal)
                detailLine("合计工时", "\(fmtHours(event.normalHours + event.overtimeHours)) 小时", pal)
                detailLine("该月时薪", "普通 \(fmtMoney(nw))/时 · 加班 \(fmtMoney(ow))/时", pal)
                detailLine("对应薪资", fmtMoney(event.normalHours * nw + event.overtimeHours * ow), pal)
            } else {
                detailLine("正文", event.content.isEmpty ? "（无内容）" : event.content, pal)
                detailLine("收支类型", event.isIncome ? "收入" : "支出", pal)
                detailLine("金额", fmtMoney(event.amount), pal)
                detailLine("时间", event.timeMinutes.map { fmtTime(minutes: $0) } ?? "--:--", pal)
            }
            detailLine("添加时间", fmtDateTime(millis: event.createdAt), pal)
            if locked {
                HStack(spacing: 4) {
                    Image(systemName: "lock.fill").font(.system(size: 11))
                    Text("该事件超过90天，无法修改或删除").font(.caption)
                }
                .foregroundColor(pal.error)
            }
            HStack {
                Spacer()
                Button(role: .destructive) { confirmDelete = true } label: {
                    Text("删除").foregroundColor(locked ? pal.outline : pal.error)
                }
                .disabled(locked)
                Button { showEdit = true } label: {
                    Text("修改").bold()
                }
                .buttonStyle(.borderedProminent)
                .tint(pal.primary)
                .disabled(locked)
            }
            Spacer(minLength: 0)
        }
        .padding(20)
        .presentationDetents([.medium, .large])
        .sheet(isPresented: $showEdit) {
            EventFormSheet(editing: event)
                .environmentObject(store)
                .onDisappear { dismiss() }
        }
        .confirmationDialog("确认删除？", isPresented: $confirmDelete, titleVisibility: .visible) {
            Button("确认删除", role: .destructive) {
                if let err = store.deleteEvent(id: event.id) {
                    store.showToast(err)
                } else {
                    store.showToast("已删除")
                    dismiss()
                }
            }
            Button("取消", role: .cancel) {}
        } message: {
            Text("删除后无法恢复，确定要删除该事件吗？")
        }
    }

    private func detailLine(_ label: String, _ value: String, _ pal: Palette) -> some View {
        HStack(alignment: .top) {
            Text(label)
                .font(.subheadline)
                .foregroundColor(pal.onSurfaceVariant)
                .frame(width: 76, alignment: .leading)
            Text(value)
                .font(.subheadline)
                .foregroundColor(pal.onSurface)
                .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

// MARK: - 新增/编辑表单（打开即完整显示：按钮与错误固定可见）

struct EventFormSheet: View {
    @EnvironmentObject var store: AppStore
    @Environment(\.colorScheme) var cs
    @Environment(\.dismiss) private var dismiss

    var editing: Event?
    var initialEpochDay: Int64 = 0

    @State private var isTimer: Bool
    @State private var epochDay: Int64
    @State private var normalText: String
    @State private var overtimeText: String
    @State private var content: String
    @State private var isIncome: Bool
    @State private var amountText: String
    @State private var timeDate: Date
    @State private var error: String?
    @State private var confirmSave = false

    init(editing: Event? = nil, initialEpochDay: Int64 = 0) {
        self.editing = editing
        self.initialEpochDay = initialEpochDay
        let ev = editing
        _isTimer = State(initialValue: ev?.isTimer ?? false)
        _epochDay = State(initialValue: ev?.epochDay ?? initialEpochDay)
        _normalText = State(initialValue: ev.map { fmtHours($0.normalHours) } ?? "")
        _overtimeText = State(initialValue: ev.map { fmtHours($0.overtimeHours) } ?? "0")
        _content = State(initialValue: ev?.content ?? "")
        _isIncome = State(initialValue: ev?.isIncome ?? false)
        _amountText = State(initialValue: ev.map { fmtPlain($0.amount) } ?? "")
        _timeDate = State(initialValue: {
            let minutes = ev?.timeMinutes ?? {
                let now = Date()
                let c = Calendar.current.dateComponents([.hour, .minute], from: now)
                return (c.hour ?? 0) * 60 + (c.minute ?? 0)
            }()
            var comps = Calendar.current.dateComponents([.year, .month, .day], from: Date())
            comps.hour = minutes / 60
            comps.minute = minutes % 60
            return Calendar.current.date(from: comps) ?? Date()
        }())
    }

    var body: some View {
        let pal = Palette.current(cs)
        let today = todayEpochDay()
        let minDay = today - 89
        let maxDay = isTimer ? today : today + 3650
        VStack(spacing: 12) {
            Text(editing == nil ? "新增事件" : (isTimer ? "修改计时事件" : "修改收支事件"))
                .font(.title3)
                .fontWeight(.bold)
                .foregroundColor(pal.onSurface)
            if editing == nil {
                SegmentedRow(
                    options: ["计时", "收支"],
                    selection: Binding(
                        get: { isTimer ? 0 : 1 },
                        set: { isTimer = $0 == 0; error = nil }
                    ),
                    pal: pal
                )
            }
            ScrollView {
                VStack(spacing: 12) {
                    DatePicker(
                        "日期",
                        selection: Binding(
                            get: { Shacklendar.date(fromEpochDay: epochDay) },
                            set: { epochDay = Shacklendar.epochDay(from: $0); error = nil }
                        ),
                        in: Shacklendar.date(fromEpochDay: minDay)...Shacklendar.date(fromEpochDay: maxDay),
                        displayedComponents: .date
                    )
                    if isTimer {
                        inputField("普通工时（小时）", text: $normalText, pal: pal)
                        inputField("加班工时（小时）", text: $overtimeText, pal: pal)
                    } else {
                        inputField("事件内容", text: $content, pal: pal, decimal: false)
                        SegmentedRow(
                            options: ["收入", "支出"],
                            selection: Binding(
                                get: { isIncome ? 0 : 1 },
                                set: { isIncome = $0 == 0; error = nil }
                            ),
                            pal: pal
                        )
                        inputField("金额", text: $amountText, pal: pal)
                        DatePicker("时间", selection: $timeDate, displayedComponents: .hourAndMinute)
                    }
                }
            }
            if let e = error {
                Text(e)
                    .font(.footnote)
                    .foregroundColor(pal.error)
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
            HStack {
                // 取消：左下角，中性底色
                Button { dismiss() } label: {
                    Text("取消")
                        .font(.headline)
                        .foregroundColor(pal.onSurface)
                        .padding(.horizontal, 24)
                        .padding(.vertical, 10)
                        .background(pal.surfaceVariant, in: RoundedRectangle(cornerRadius: 10))
                }
                .buttonStyle(.plain)
                Spacer()
                // 保存：右下角，主色底色
                Button { saveTapped() } label: {
                    Text("保存")
                        .font(.headline)
                        .foregroundColor(pal.onPrimary)
                        .padding(.horizontal, 28)
                        .padding(.vertical, 10)
                        .background(pal.primary, in: RoundedRectangle(cornerRadius: 10))
                }
                .buttonStyle(.plain)
            }
        }
        .padding(20)
        .presentationDetents([.large])
        .confirmationDialog("确认修改？", isPresented: $confirmSave, titleVisibility: .visible) {
            Button("确认修改") { applySave() }
            Button("取消", role: .cancel) {}
        } message: {
            Text("确认保存对该事件的修改吗？")
        }
    }

    private func inputField(_ label: String, text: Binding<String>, pal: Palette, decimal: Bool = true) -> some View {
        TextField(label, text: text)
            .keyboardType(decimal ? .decimalPad : .default)
            .textFieldStyle(.plain)
            .padding(10)
            .background(pal.surfaceVariant, in: RoundedRectangle(cornerRadius: 10))
            .onChange(of: text.wrappedValue) { _ in error = nil }
    }

    private func saveTapped() {
        if let err = validateForm(
            isTimer: isTimer,
            epochDay: epochDay,
            normalText: normalText,
            overtimeText: overtimeText,
            content: content,
            amountText: amountText
        ) {
            error = err
            return
        }
        if editing != nil {
            confirmSave = true
        } else {
            applySave()
        }
    }

    private func applySave() {
        let calNow = Calendar.current
        let minutes = calNow.component(.hour, from: timeDate) * 60 + calNow.component(.minute, from: timeDate)
        let result: String?
        if isTimer {
            let n = Double(normalText) ?? 0
            let o = Double(overtimeText) ?? 0
            if let e = editing {
                result = store.updateTimer(id: e.id, epochDay: epochDay, normal: n, overtime: o)
            } else {
                result = store.addTimer(epochDay: epochDay, normal: n, overtime: o)
            }
        } else {
            let a = Double(amountText) ?? 0
            let trimmed = content.trimmingCharacters(in: .whitespaces)
            if let e = editing {
                result = store.updateMoney(id: e.id, epochDay: epochDay, content: trimmed, isIncome: isIncome, amount: a, timeMinutes: minutes)
            } else {
                result = store.addMoney(epochDay: epochDay, content: trimmed, isIncome: isIncome, amount: a, timeMinutes: minutes)
            }
        }
        if let err = result {
            error = err
        } else {
            store.showToast(editing == nil ? "已添加" : "已修改")
            dismiss()
        }
    }
}

// MARK: - 收入/支出明细弹窗

struct MoneyDetailSheet: View {
    @Environment(\.colorScheme) var cs
    @Environment(\.dismiss) private var dismiss

    let title: String
    let events: [Event]
    let isIncome: Bool
    let onEvent: (Event) -> Void

    var body: some View {
        let pal = Palette.current(cs)
        let list = events
            .filter { $0.type == .money && $0.isIncome == isIncome }
            .sorted { ($0.timeMinutes ?? -1) > ($1.timeMinutes ?? -1) }
        VStack(spacing: 12) {
            HStack {
                Text("\(title) · \(isIncome ? "收入明细" : "支出明细")")
                    .font(.headline)
                    .foregroundColor(isIncome ? pal.income : pal.expense)
                Spacer()
                Button { dismiss() } label: {
                    Image(systemName: "xmark").foregroundColor(pal.onSurfaceVariant)
                }
            }
            Divider()
            if list.isEmpty {
                Text("该周期内暂无相关事件")
                    .foregroundColor(pal.onSurfaceVariant)
                    .padding(.vertical, 24)
            } else {
                ScrollView {
                    LazyVStack(spacing: 8) {
                        ForEach(list) { ev in
                            EventRow(event: ev, pal: pal, showDate: true)
                                .onTapGesture { onEvent(ev) }
                        }
                    }
                }
            }
            Spacer(minLength: 0)
        }
        .padding(16)
        .presentationDetents([.medium, .large])
    }
}

// MARK: - 日期选择弹窗（搜索等场景，无90天限制）

struct DatePickSheet: View {
    @Environment(\.dismiss) private var dismiss

    let initial: Int64
    let onPick: (Int64) -> Void

    @State private var date: Date

    init(initial: Int64, onPick: @escaping (Int64) -> Void) {
        self.initial = initial
        self.onPick = onPick
        _date = State(initialValue: Shacklendar.date(fromEpochDay: initial))
    }

    var body: some View {
        VStack(spacing: 12) {
            DatePicker("选择日期", selection: $date, displayedComponents: .date)
                .datePickerStyle(.graphical)
            HStack {
                Button("取消") { dismiss() }
                Spacer()
                Button("确定") {
                    onPick(epochDay(from: date))
                    dismiss()
                }
                .bold()
            }
        }
        .padding(20)
        .presentationDetents([.medium])
    }
}
