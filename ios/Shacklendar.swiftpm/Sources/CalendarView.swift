import SwiftUI

/// 日历页：月视图（默认，网格滑动翻月）/ 年视图（滑动换年）/ 日视图（顶部箭头换日）
/// 选中日期下方展示当日事件；90 天前日期淡化且不可新增
struct CalendarView: View {
    @EnvironmentObject var store: AppStore
    @Environment(\.colorScheme) var cs

    private enum CalMode { case month, year, day }

    @State private var mode: CalMode = .month
    @State private var monthIndex: Int = Self.currentMonthIndex()
    @State private var year: Int = Calendar.current.component(.year, from: Date())
    @State private var selectedEpochDay: Int64 = todayEpochDay()
    @State private var detailEvent: Event?
    @State private var showAdd = false
    @State private var dragX: CGFloat = 0

    private var pal: Palette { Palette.current(cs) }

    var body: some View {
        VStack(spacing: 0) {
            header
            switch mode {
            case .month: monthView
            case .year: yearView
            case .day: dayView
            }
        }
        .sheet(item: $detailEvent) { ev in
            EventDetailSheet(event: ev).environmentObject(store)
        }
        .sheet(isPresented: $showAdd) {
            EventFormSheet(initialEpochDay: selectedEpochDay).environmentObject(store)
        }
    }

    // MARK: 顶部工具栏

    private var header: some View {
        HStack {
            Button { step(-1) } label: {
                Image(systemName: "chevron.left")
            }
            Spacer()
            Text(title)
                .font(.headline)
                .fontWeight(.bold)
            Spacer()
            Button { step(1) } label: {
                Image(systemName: "chevron.right")
            }
            Menu {
                Button("月视图") { mode = .month }
                Button("年视图") { mode = .year }
                Button("日视图") { mode = .day }
                Button("回到今天") { goToday() }
            } label: {
                Image(systemName: "chevron.down")
            }
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 4)
        .foregroundColor(pal.onSurface)
    }

    private var title: String {
        switch mode {
        case .month:
            let (y, m) = monthOf(index: monthIndex)
            return "\(y)年\(m)月"
        case .year:
            return "\(year)年"
        case .day:
            return "\(fmtDateFull(epochDay: selectedEpochDay)) \(weekdayName(epochDay: selectedEpochDay))"
        }
    }

    private func step(_ delta: Int) {
        switch mode {
        case .month:
            monthIndex = max(monthIndex + delta, 0)
            alignSelection()
        case .year:
            year = max(year + delta, 2000)
        case .day:
            selectedEpochDay += Int64(delta)
        }
    }

    private func goToday() {
        monthIndex = Self.currentMonthIndex()
        year = Calendar.current.component(.year, from: Date())
        selectedEpochDay = todayEpochDay()
    }

    private func alignSelection() {
        let (y, m) = monthOf(index: monthIndex)
        let c = dateComponents(epochDay: selectedEpochDay)
        if c.year != y || c.month != m {
            let selKey = String(format: "%04d-%02d", y, m)
            selectedEpochDay = selKey == currentYearMonthKey()
                ? todayEpochDay()
                : monthStartEpochDay(yearMonth: selKey)
        }
    }

    private func monthOf(index: Int) -> (Int, Int) {
        (2000 + index / 12, index % 12 + 1)
    }

    private static func currentMonthIndex() -> Int {
        let c = Calendar.current.dateComponents([.year, .month], from: Date())
        return ((c.year ?? 2000) - 2000) * 12 + ((c.month ?? 1) - 1)
    }

    // MARK: 月视图

    private var monthView: some View {
        VStack(spacing: 0) {
            MonthGrid(
                monthIndex: monthIndex,
                selectedEpochDay: selectedEpochDay,
                events: store.events,
                pal: pal,
                onSelect: { selectedEpochDay = $0 }
            )
            .offset(x: dragX)
            .contentShape(Rectangle())
            .gesture(monthSwipeGesture)
            Divider().background(pal.outline.opacity(0.3))
            DayPanel(epochDay: selectedEpochDay)
        }
    }

    private var monthSwipeGesture: some Gesture {
        DragGesture()
            .onChanged { v in
                if abs(v.translation.width) > abs(v.translation.height) {
                    dragX = v.translation.width
                }
            }
            .onEnded { v in
                guard abs(v.translation.width) > abs(v.translation.height) else {
                    withAnimation(.easeOut(duration: 0.2)) { dragX = 0 }
                    return
                }
                if v.predictedEndTranslation.width < -80 {
                    monthIndex += 1
                    alignSelection()
                } else if v.predictedEndTranslation.width > 80 {
                    monthIndex = max(monthIndex - 1, 0)
                    alignSelection()
                }
                withAnimation(.easeOut(duration: 0.2)) { dragX = 0 }
            }
    }

    // MARK: 年视图

    private var yearView: some View {
        YearGrid(
            year: year,
            events: store.events,
            pal: pal,
            onMonthTap: { ym in
                monthIndex = ym
                alignSelection()
                mode = .month
            }
        )
        .offset(x: dragX)
        .contentShape(Rectangle())
        .gesture(
            DragGesture()
                .onChanged { v in
                    if abs(v.translation.width) > abs(v.translation.height) {
                        dragX = v.translation.width
                    }
                }
                .onEnded { v in
                    guard abs(v.translation.width) > abs(v.translation.height) else {
                        withAnimation(.easeOut(duration: 0.2)) { dragX = 0 }
                        return
                    }
                    if v.predictedEndTranslation.width < -80 { year += 1 }
                    else if v.predictedEndTranslation.width > 80 { year = max(year - 1, 2000) }
                    withAnimation(.easeOut(duration: 0.2)) { dragX = 0 }
                }
        )
        .frame(maxHeight: .infinity, alignment: .top)
    }

    // MARK: 日视图（箭头换日；左滑返回今日页）

    private var dayView: some View {
        VStack(spacing: 8) {
            HStack {
                VStack(alignment: .leading) {
                    Text(fmtDateFull(epochDay: selectedEpochDay))
                        .font(.headline)
                        .fontWeight(.bold)
                        .foregroundColor(pal.onSurface)
                    Text(weekdayName(epochDay: selectedEpochDay) +
                         (selectedEpochDay == todayEpochDay() ? " · 今天" : ""))
                        .font(.caption)
                        .foregroundColor(pal.onSurfaceVariant)
                }
                Spacer()
                if !isLocked(epochDay: selectedEpochDay) {
                    Button { showAdd = true } label: {
                        HStack(spacing: 4) {
                            Image(systemName: "plus")
                            Text("添加")
                        }
                        .font(.subheadline)
                        .foregroundColor(pal.primary)
                    }
                }
            }
            .padding(.horizontal, 16)
            if isLocked(epochDay: selectedEpochDay) {
                Text("该日期超过90天，无法新增事件")
                    .font(.caption)
                    .foregroundColor(pal.error)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.horizontal, 16)
            }
            EventList(
                events: store.events.filter { $0.epochDay == selectedEpochDay },
                onEvent: { detailEvent = $0 }
            )
            .padding(.horizontal, 16)
        }
        .frame(maxHeight: .infinity, alignment: .top)
        .simultaneousGesture(
            DragGesture().onEnded { v in
                if v.translation.width < -70 && abs(v.translation.width) > abs(v.translation.height) {
                    NotificationCenter.default.post(name: .goToTodayPage, object: nil)
                }
            }
        )
    }
}

extension Notification.Name {
    static let goToTodayPage = Notification.Name("shacklendar.goToTodayPage")
}

// MARK: - 月网格

struct MonthGrid: View {
    let monthIndex: Int
    let selectedEpochDay: Int64
    let events: [Event]
    let pal: Palette
    let onSelect: (Int64) -> Void

    var body: some View {
        let cells = monthCells()
        VStack(spacing: 2) {
            HStack {
                ForEach(["一", "二", "三", "四", "五", "六", "日"], id: \.self) { w in
                    Text(w)
                        .font(.caption2)
                        .foregroundColor(pal.onSurfaceVariant)
                        .frame(maxWidth: .infinity)
                }
            }
            .padding(.bottom, 2)
            ForEach(0..<(cells.count / 7), id: \.self) { row in
                HStack(spacing: 2) {
                    ForEach(0..<7, id: \.self) { col in
                        if let day = cells[row * 7 + col] {
                            DayCell(
                                epochDay: day,
                                selected: day == selectedEpochDay,
                                hasMoney: events.contains { $0.epochDay == day && $0.type == .money },
                                hasTimer: events.contains { $0.epochDay == day && $0.type == .timer },
                                pal: pal
                            )
                            .onTapGesture { onSelect(day) }
                        } else {
                            Color.clear
                                .frame(maxWidth: .infinity)
                                .frame(height: 44)
                        }
                    }
                }
            }
        }
        .padding(.horizontal, 8)
    }

    private func monthCells() -> [Int64?] {
        let (y, m) = monthOf()
        let key = String(format: "%04d-%02d", y, m)
        let start = monthStartEpochDay(yearMonth: key)
        let len = monthLength(yearMonth: key)
        let weekday = dateComponents(epochDay: start).weekday ?? 1
        let offset = (weekday + 5) % 7
        var cells: [Int64?] = []
        for _ in 0..<offset { cells.append(nil) }
        for i in 0..<len { cells.append(start + Int64(i)) }
        while cells.count % 7 != 0 { cells.append(nil) }
        return cells
    }

    private func monthOf() -> (Int, Int) {
        (2000 + monthIndex / 12, monthIndex % 12 + 1)
    }
}

struct DayCell: View {
    let epochDay: Int64
    let selected: Bool
    let hasMoney: Bool
    let hasTimer: Bool
    let pal: Palette

    var body: some View {
        let today = epochDay == todayEpochDay()
        let locked = isLocked(epochDay: epochDay)
        VStack(spacing: 1) {
            Text("\(dateComponents(epochDay: epochDay).day ?? 0)")
                .font(.subheadline)
                .fontWeight(today || selected ? .bold : .regular)
                .foregroundColor(today ? pal.onPrimary
                                 : (selected ? pal.onPrimaryContainer
                                    : (locked ? pal.onSurfaceVariant.opacity(0.45) : pal.onSurface)))
                .frame(width: 30, height: 30)
                .background(
                    today ? pal.primary :
                    (selected ? pal.primaryContainer : Color.clear),
                    in: Circle()
                )
            HStack(spacing: 2) {
                if hasMoney { Circle().fill(pal.tertiaryContainer).frame(width: 4, height: 4) }
                if hasTimer { Circle().fill(pal.secondaryContainer).frame(width: 4, height: 4) }
            }
            .frame(height: 4)
        }
        .frame(maxWidth: .infinity)
        .frame(height: 44)
        .contentShape(Rectangle())
    }
}

// MARK: - 年网格

struct YearGrid: View {
    let year: Int
    let events: [Event]
    let pal: Palette
    let onMonthTap: (Int) -> Void

    var body: some View {
        let nowY = Calendar.current.component(.year, from: Date())
        let nowM = Calendar.current.component(.month, from: Date())
        VStack(spacing: 10) {
            ForEach(0..<4, id: \.self) { row in
                HStack(spacing: 10) {
                    ForEach(0..<3, id: \.self) { col in
                        let m = row * 3 + col + 1
                        let count = events.filter {
                            let c = dateComponents(epochDay: $0.epochDay)
                            return c.year == year && c.month == m
                        }.count
                        VStack(spacing: 2) {
                            Text("\(m)月")
                                .font(.subheadline)
                                .foregroundColor(
                                    (year == nowY && m == nowM) ? pal.onPrimaryContainer : pal.onSurface
                                )
                            Text(count > 0 ? "\(count) 条事件" : "无事件")
                                .font(.caption2)
                                .foregroundColor(pal.onSurfaceVariant)
                        }
                        .frame(maxWidth: .infinity)
                        .frame(height: 58)
                        .background(
                            (year == nowY && m == nowM) ? pal.primaryContainer : pal.surface,
                            in: RoundedRectangle(cornerRadius: 12)
                        )
                        .overlay(
                            RoundedRectangle(cornerRadius: 12)
                                .stroke(year == nowY && m == nowM ? pal.primary : pal.outline.opacity(0.3), lineWidth: 1)
                        )
                        .contentShape(Rectangle())
                        .onTapGesture { onMonthTap((year - 2000) * 12 + (m - 1)) }
                    }
                }
            }
        }
        .padding(.horizontal, 16)
        .padding(.top, 8)
    }
}

// MARK: - 选中日期事件面板

struct DayPanel: View {
    @EnvironmentObject var store: AppStore
    @Environment(\.colorScheme) var cs
    let epochDay: Int64
    @State private var detailEvent: Event?
    @State private var showAdd = false

    var body: some View {
        let pal = Palette.current(cs)
        let locked = isLocked(epochDay: epochDay)
        let dayEvents = store.events.filter { $0.epochDay == epochDay }
        VStack(spacing: 4) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text("\(fmtDateShort(epochDay: epochDay)) \(weekdayName(epochDay: epochDay))")
                        .font(.subheadline)
                        .fontWeight(.bold)
                        .foregroundColor(pal.onSurface)
                    if locked {
                        Text("该日期超过90天，无法新增事件")
                            .font(.caption2)
                            .foregroundColor(pal.error)
                    }
                }
                Spacer()
                if !locked {
                    Button { showAdd = true } label: {
                        HStack(spacing: 4) {
                            Image(systemName: "plus")
                            Text("添加")
                        }
                        .font(.subheadline)
                        .foregroundColor(pal.primary)
                    }
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 6)
            EventList(events: dayEvents, onEvent: { detailEvent = $0 })
                .padding(.horizontal, 16)
        }
        .frame(maxHeight: .infinity, alignment: .top)
        .simultaneousGesture(
            DragGesture().onEnded { v in
                if v.translation.width < -70 && abs(v.translation.width) > abs(v.translation.height) {
                    NotificationCenter.default.post(name: .goToTodayPage, object: nil)
                }
            }
        )
        .sheet(item: $detailEvent) { ev in
            EventDetailSheet(event: ev).environmentObject(store)
        }
        .sheet(isPresented: $showAdd) {
            EventFormSheet(initialEpochDay: epochDay).environmentObject(store)
        }
    }
}

// MARK: - 事件列表

struct EventList: View {
    @Environment(\.colorScheme) var cs
    let events: [Event]
    let onEvent: (Event) -> Void

    var body: some View {
        let pal = Palette.current(cs)
        let sorted = sortedEvents(events)
        ScrollView {
            LazyVStack(spacing: 8) {
                if sorted.isEmpty {
                    Text("当天没有事件")
                        .font(.subheadline)
                        .foregroundColor(pal.onSurfaceVariant)
                        .padding(.vertical, 28)
                } else {
                    ForEach(sorted) { ev in
                        EventRow(event: ev, pal: pal, showDate: false)
                            .onTapGesture { onEvent(ev) }
                    }
                }
            }
            .padding(.bottom, 16)
        }
    }
}
