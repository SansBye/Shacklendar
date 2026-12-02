import SwiftUI

/// 今日页（首页）：日期横幅（右侧今日支出/收入）、事件列表、右下加号、左下搜索
struct TodayView: View {
    @EnvironmentObject var store: AppStore
    @Environment(\.colorScheme) var cs
    @State private var showAdd = false
    @State private var detailEvent: Event?

    private var pal: Palette { Palette.current(cs) }

    var body: some View {
        let today = todayEpochDay()
        let todays = store.events.filter { $0.epochDay == today }
        let income = todays
            .filter { $0.type == .money && $0.isIncome }
            .reduce(0) { $0 + $1.amount }
        let expense = todays
            .filter { $0.type == .money && !$0.isIncome }
            .reduce(0) { $0 + $1.amount }

        ZStack(alignment: .bottom) {
            VStack(spacing: 12) {
                DateBanner(epochDay: today, income: income, expense: expense, pal: pal)
                Text("今日事件")
                    .font(.headline)
                    .fontWeight(.bold)
                    .foregroundColor(pal.onSurface)
                    .frame(maxWidth: .infinity, alignment: .leading)
                EventList(events: todays, onEvent: { detailEvent = $0 })
            }
            .padding(16)
            HStack {
                NavigationLink(value: SubScreen.search) {
                    FABView(
                        icon: "magnifyingglass",
                        bg: pal.secondaryContainer,
                        fg: pal.onSecondaryContainer
                    )
                }
                .buttonStyle(.plain)
                Spacer()
                FAB(icon: "plus", bg: pal.primary, fg: pal.onPrimary) { showAdd = true }
            }
            .padding(20)
        }
        .sheet(isPresented: $showAdd) {
            EventFormSheet(initialEpochDay: today).environmentObject(store)
        }
        .sheet(item: $detailEvent) { ev in
            EventDetailSheet(event: ev).environmentObject(store)
        }
    }
}

/// 日历样式日期横幅（右侧两行：今日支出 / 今日收入）
struct DateBanner: View {
    let epochDay: Int64
    let income: Double
    let expense: Double
    let pal: Palette

    var body: some View {
        VStack(spacing: 0) {
            HStack {
                Text("\(dateComponents(epochDay: epochDay).month ?? 0)月")
                Spacer()
                Text("\(dateComponents(epochDay: epochDay).year ?? 0)年")
            }
            .font(.caption)
            .foregroundColor(pal.onPrimary)
            .padding(.horizontal, 16)
            .padding(.vertical, 5)
            .background(pal.primary)
            HStack {
                Text("\(dateComponents(epochDay: epochDay).day ?? 0)")
                    .font(.system(size: 40, weight: .bold))
                    .foregroundColor(pal.onPrimaryContainer)
                VStack(alignment: .leading, spacing: 2) {
                    Text(weekdayName(epochDay: epochDay))
                        .font(.title3)
                        .foregroundColor(pal.onPrimaryContainer)
                    Text(epochDay == todayEpochDay() ? "今天" : fmtDateFull(epochDay: epochDay))
                        .font(.subheadline)
                        .foregroundColor(pal.onPrimaryContainer.opacity(0.85))
                }
                .padding(.leading, 14)
                Spacer()
                VStack(alignment: .trailing, spacing: 6) {
                    HStack(spacing: 8) {
                        Text("今日支出")
                            .font(.caption)
                            .foregroundColor(pal.onPrimaryContainer.opacity(0.8))
                        Text(fmtMoney(expense))
                            .font(.headline)
                            .fontWeight(.bold)
                            .foregroundColor(pal.expense)
                    }
                    HStack(spacing: 8) {
                        Text("今日收入")
                            .font(.caption)
                            .foregroundColor(pal.onPrimaryContainer.opacity(0.8))
                        Text(fmtMoney(income))
                            .font(.headline)
                            .fontWeight(.bold)
                            .foregroundColor(pal.income)
                    }
                }
            }
            .padding(16)
        }
        .background(pal.primaryContainer, in: RoundedRectangle(cornerRadius: 20))
        .shadow(color: .black.opacity(0.08), radius: 2, y: 1)
    }
}
