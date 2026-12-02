import SwiftUI

/// 统计页：默认按月（本月+上月，可扩展至12个月）；周默认4周可展开；
/// 周↔月↔年可左右滑动或点标签切换；收入/支出可点击查看明细；年报含去年对比；
/// 薪资按事件所在月份的时薪实时计算并显示来源。
struct StatsView: View {
    @EnvironmentObject var store: AppStore
    @Environment(\.colorScheme) var cs

    @State private var granularity = 1
    @State private var weekCount = 4
    @State private var monthCount = 2
    @State private var showLastYear = false
    @State private var moneyDetail: MoneyDetailData?
    @State private var detailEvent: Event?

    private var pal: Palette { Palette.current(cs) }

    var body: some View {
        VStack(spacing: 0) {
            SegmentedRow(
                options: ["按周", "按月", "按年"],
                selection: $granularity,
                pal: pal
            )
            .padding(.horizontal, 16)
            .padding(.vertical, 8)
            TabView(selection: $granularity) {
                WeekStatsView(weekCount: $weekCount, onMoney: { moneyDetail = $0 }, onEvent: { detailEvent = $0 })
                    .tag(0)
                MonthStatsView(monthCount: $monthCount, onMoney: { moneyDetail = $0 }, onEvent: { detailEvent = $0 })
                    .tag(1)
                YearStatsView(showLastYear: $showLastYear, onMoney: { moneyDetail = $0 }, onEvent: { detailEvent = $0 })
                    .tag(2)
            }
            .tabViewStyle(.page(indexDisplayMode: .never))
        }
        .background(pal.background.ignoresSafeArea())
        .navigationTitle("统计")
        .navigationBarTitleDisplayMode(.inline)
        .sheet(item: $moneyDetail) { d in
            MoneyDetailSheet(title: d.title, events: d.events, isIncome: d.isIncome) { ev in
                detailEvent = ev
            }
        }
        .sheet(item: $detailEvent) { ev in
            EventDetailSheet(event: ev).environmentObject(store)
        }
    }
}

struct MoneyDetailData: Identifiable {
    let id = UUID()
    let title: String
    let events: [Event]
    let isIncome: Bool
}

// MARK: - 按周

struct WeekStatsView: View {
    @EnvironmentObject var store: AppStore
    @Environment(\.colorScheme) var cs
    @Binding var weekCount: Int
    let onMoney: (MoneyDetailData) -> Void
    let onEvent: (Event) -> Void

    var body: some View {
        let pal = Palette.current(cs)
        let today = todayEpochDay()
        let wage: WageLookup = { store.wageForMonth($0) }
        let buckets = buildWeekBuckets(store.events, today: today, count: weekCount, wageForMonth: wage)
        let summaryEvents = buckets.flatMap { $0.events }
        let (cnw, cow) = store.wageForMonth(currentYearMonthKey())
        let wageNote = "薪资按事件所在月份的时薪计算（本月：普通 ¥\(fmtPlain(cnw))/时 · 加班 ¥\(fmtPlain(cow))/时）"
        ScrollView {
            LazyVStack(spacing: 12) {
                PeriodCard(
                    label: "近\(weekCount)周汇总",
                    events: summaryEvents,
                    stats: aggStats(summaryEvents, wageForMonth: wage),
                    wageNote: wageNote,
                    highlight: true,
                    pal: pal
                ) { isIncome in
                    onMoney(MoneyDetailData(title: "近\(weekCount)周汇总", events: summaryEvents, isIncome: isIncome))
                }
                ForEach(buckets) { b in
                    PeriodCard(label: b.label, events: b.events, stats: b.stats, pal: pal) { isIncome in
                        onMoney(MoneyDetailData(title: b.label, events: b.events, isIncome: isIncome))
                    }
                }
                loadMoreRow(
                    enabled: canLoadMoreWeeks(store.events, today: today, count: weekCount),
                    label: weekCount == 4 ? "展开更多" : "查看更久以前",
                    disabledText: "已显示全部数据",
                    pal: pal
                ) { weekCount += 4 }
            }
            .padding(16)
            .padding(.bottom, 12)
        }
    }

    @ViewBuilder
    private func loadMoreRow(enabled: Bool, label: String, disabledText: String, pal: Palette, action: @escaping () -> Void) -> some View {
        if enabled {
            Button(label) { action() }
                .font(.subheadline)
                .foregroundColor(pal.primary)
                .padding(.vertical, 6)
        } else {
            Text(disabledText)
                .font(.caption)
                .foregroundColor(pal.outline)
                .padding(.vertical, 6)
        }
    }
}

// MARK: - 按月（默认本月+上月，逐月扩展，最多12个月）

struct MonthStatsView: View {
    @EnvironmentObject var store: AppStore
    @Environment(\.colorScheme) var cs
    @Binding var monthCount: Int
    let onMoney: (MoneyDetailData) -> Void
    let onEvent: (Event) -> Void

    private let maxMonths = 12

    var body: some View {
        let pal = Palette.current(cs)
        let today = todayEpochDay()
        let wage: WageLookup = { store.wageForMonth($0) }
        let buckets = buildMonthBuckets(store.events, today: today, count: monthCount, wageForMonth: wage)
        let curKey = yearMonthKey(epochDay: today)
        ScrollView {
            LazyVStack(spacing: 12) {
                ForEach(Array(buckets.enumerated()), id: \.element.id) { index, b in
                    let key = shiftMonth(curKey, by: -index)
                    let (nw, ow) = store.wageForMonth(key)
                    let source = store.monthlyWages.contains { $0.yearMonth == key } ? "该月设置" : "沿用当前时薪"
                    let wageNote = "时薪：普通 ¥\(fmtPlain(nw))/时 · 加班 ¥\(fmtPlain(ow))/时（\(source)）"
                    PeriodCard(
                        label: b.label,
                        events: b.events,
                        stats: b.stats,
                        wageNote: wageNote,
                        pal: pal
                    ) { isIncome in
                        onMoney(MoneyDetailData(title: b.label, events: b.events, isIncome: isIncome))
                    }
                }
                if monthCount < maxMonths {
                    Button("查看更久以前") { monthCount += 1 }
                        .font(.subheadline)
                        .foregroundColor(pal.primary)
                        .padding(.vertical, 6)
                } else {
                    Text("已显示过去\(maxMonths)个月的数据")
                        .font(.caption)
                        .foregroundColor(pal.outline)
                        .padding(.vertical, 6)
                }
            }
            .padding(16)
            .padding(.bottom, 12)
        }
    }
}

// MARK: - 按年（年报 + 去年对比）

struct YearStatsView: View {
    @EnvironmentObject var store: AppStore
    @Environment(\.colorScheme) var cs
    @Binding var showLastYear: Bool
    let onMoney: (MoneyDetailData) -> Void
    let onEvent: (Event) -> Void

    var body: some View {
        let pal = Palette.current(cs)
        let today = todayEpochDay()
        let wage: WageLookup = { store.wageForMonth($0) }
        let buckets = buildYearBuckets(store.events, today: today, wageForMonth: wage)
        let summaryEvents = buckets.flatMap { $0.events }
        let curKey = currentYearMonthKey()
        let (cnw, cow) = store.wageForMonth(curKey)
        let wageNote = "薪资按事件所在月份的时薪计算（本月：普通 ¥\(fmtPlain(cnw))/时 · 加班 ¥\(fmtPlain(cow))/时）"
        let year = dateComponents(epochDay: today).year ?? 2026
        let lastYearEvents = store.events.filter {
            dateComponents(epochDay: $0.epochDay).year == year - 1
        }
        ScrollView {
            LazyVStack(spacing: 12) {
                PeriodCard(
                    label: "\(year)年（截至今日）",
                    events: summaryEvents,
                    stats: aggStats(summaryEvents, wageForMonth: wage),
                    wageNote: wageNote,
                    highlight: true,
                    pal: pal
                ) { isIncome in
                    onMoney(MoneyDetailData(title: "\(year)年（截至今日）", events: summaryEvents, isIncome: isIncome))
                }
                ForEach(Array(buckets.enumerated()), id: \.element.id) { index, b in
                    let key = String(format: "%04d-%02d", year, (dateComponents(epochDay: today).month ?? 12) - index)
                    let (nw, ow) = store.wageForMonth(key)
                    let source = store.monthlyWages.contains { $0.yearMonth == key } ? "该月设置" : "沿用当前时薪"
                    let note = "时薪：普通 ¥\(fmtPlain(nw))/时 · 加班 ¥\(fmtPlain(ow))/时（\(source)）"
                    PeriodCard(
                        label: b.label,
                        events: b.events,
                        stats: b.stats,
                        wageNote: note,
                        pal: pal
                    ) { isIncome in
                        onMoney(MoneyDetailData(title: b.label, events: b.events, isIncome: isIncome))
                    }
                }
                Text("年报统计范围：\(year)年1月1日 至 今日")
                    .font(.caption)
                    .foregroundColor(pal.outline)
                    .padding(.vertical, 4)
                Button(showLastYear ? "隐藏去年对比" : "显示去年对比") {
                    withAnimation { showLastYear.toggle() }
                }
                .font(.subheadline)
                .foregroundColor(pal.primary)
                if showLastYear {
                    PeriodCard(
                        label: "去年（\(year - 1)年）全年总数据",
                        events: lastYearEvents,
                        stats: aggStats(lastYearEvents, wageForMonth: wage),
                        pal: pal
                    ) { isIncome in
                        onMoney(MoneyDetailData(title: "去年（\(year - 1)年）全年总数据", events: lastYearEvents, isIncome: isIncome))
                    }
                }
            }
            .padding(16)
            .padding(.bottom, 12)
        }
    }
}

// MARK: - 周期统计卡片（收入/支出可点击查看明细）

struct PeriodCard: View {
    let label: String
    let events: [Event]
    let stats: AggStats
    var wageNote: String? = nil
    var highlight = false
    let pal: Palette
    let onMoney: (Bool) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            HStack {
                Text(label)
                    .font(.subheadline)
                    .fontWeight(.bold)
                    .foregroundColor(highlight ? pal.primary : pal.onSurface)
                if events.isEmpty {
                    Spacer()
                    Text("暂无数据")
                        .font(.caption2)
                        .foregroundColor(pal.outline)
                }
            }
            Spacer().frame(height: 6)
            statLine("普通工时", "\(fmtHours(stats.normalHours)) 小时", pal)
            statLine("加班工时", "\(fmtHours(stats.overtimeHours)) 小时", pal)
            statLine("总工时", "\(fmtHours(stats.totalHours)) 小时", pal)
            statLine("薪资", fmtMoney(stats.salary), pal, valueColor: pal.primary, bold: true)
            if let wn = wageNote {
                statLine("时薪来源", wn, pal, valueColor: pal.onSurfaceVariant)
            }
            Divider()
            HStack(spacing: 8) {
                moneyChip("收入", stats.income, pal.income, pal) { onMoney(true) }
                moneyChip("支出", stats.expense, pal.expense, pal) { onMoney(false) }
                moneyChip("利润", stats.profit, stats.profit >= 0 ? pal.income : pal.expense, pal, action: nil)
            }
        }
        .padding(16)
        .background(pal.surface, in: RoundedRectangle(cornerRadius: 16))
    }

    private func statLine(_ label: String, _ value: String, _ pal: Palette,
                          valueColor: Color? = nil, bold: Bool = false) -> some View {
        HStack {
            Text(label)
                .font(.subheadline)
                .foregroundColor(pal.onSurfaceVariant)
            Spacer()
            Text(value)
                .font(.subheadline)
                .fontWeight(bold ? .bold : .regular)
                .foregroundColor(valueColor ?? pal.onSurface)
        }
    }

    private func moneyChip(_ label: String, _ value: Double, _ color: Color, _ pal: Palette,
                           action: (() -> Void)?) -> some View {
        VStack(spacing: 2) {
            Text(label)
                .font(.caption2)
                .foregroundColor(pal.onSurfaceVariant)
            Text(fmtMoney(value))
                .font(.caption)
                .fontWeight(.bold)
                .foregroundColor(color)
                .lineLimit(1)
        }
        .frame(maxWidth: .infinity)
        .padding(8)
        .background(color.opacity(0.10), in: RoundedRectangle(cornerRadius: 10))
        .contentShape(Rectangle())
        .onTapGesture { action?() }
    }
}
