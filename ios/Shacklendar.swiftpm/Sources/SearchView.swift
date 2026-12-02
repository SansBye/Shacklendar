import SwiftUI

/// 搜索页：正文模糊 / 金额范围 / 日期范围组合查询；未输入条件时不显示结果
struct SearchView: View {
    @EnvironmentObject var store: AppStore
    @Environment(\.colorScheme) var cs

    @State private var keyword = ""
    @State private var minText = ""
    @State private var maxText = ""
    @State private var startEpoch: Int64?
    @State private var endEpoch: Int64?
    @State private var detailEvent: Event?
    @State private var pickStart = false
    @State private var pickEnd = false

    private var pal: Palette { Palette.current(cs) }

    var body: some View {
        let hasCondition = !keyword.isEmpty || !minText.isEmpty || !maxText.isEmpty ||
            startEpoch != nil || endEpoch != nil
        let results = filterEvents(
            store.events,
            keyword: keyword,
            minAmount: Double(minText),
            maxAmount: Double(maxText),
            start: startEpoch,
            end: endEpoch
        )
        VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 8) {
                Image(systemName: "magnifyingglass")
                    .foregroundColor(pal.onSurfaceVariant)
                TextField("关键字（按事件内容模糊搜索）", text: $keyword)
            }
            .padding(10)
            .background(pal.surfaceVariant, in: RoundedRectangle(cornerRadius: 10))
            HStack(spacing: 10) {
                TextField("最低金额", text: $minText)
                    .keyboardType(.decimalPad)
                    .padding(10)
                    .background(pal.surfaceVariant, in: RoundedRectangle(cornerRadius: 10))
                TextField("最高金额", text: $maxText)
                    .keyboardType(.decimalPad)
                    .padding(10)
                    .background(pal.surfaceVariant, in: RoundedRectangle(cornerRadius: 10))
            }
            HStack(spacing: 10) {
                Button { pickStart = true } label: {
                    Text(startEpoch.map { fmtDateShort(epochDay: $0) } ?? "起始日期")
                        .frame(maxWidth: .infinity)
                        .padding(10)
                        .overlay(RoundedRectangle(cornerRadius: 10).stroke(pal.outline, lineWidth: 1))
                }
                Button { pickEnd = true } label: {
                    Text(endEpoch.map { fmtDateShort(epochDay: $0) } ?? "结束日期")
                        .frame(maxWidth: .infinity)
                        .padding(10)
                        .overlay(RoundedRectangle(cornerRadius: 10).stroke(pal.outline, lineWidth: 1))
                }
            }
            .foregroundColor(pal.primary)
            if hasCondition {
                Button("清空条件") {
                    keyword = ""
                    minText = ""
                    maxText = ""
                    startEpoch = nil
                    endEpoch = nil
                }
                .font(.subheadline)
                .foregroundColor(pal.error)
                Text("查询结果（\(results.count)）")
                    .font(.subheadline)
                    .foregroundColor(pal.onSurface)
                if results.isEmpty {
                    Text("未找到符合条件的事件")
                        .font(.subheadline)
                        .foregroundColor(pal.onSurfaceVariant)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 24)
                } else {
                    ScrollView {
                        LazyVStack(spacing: 8) {
                            ForEach(results) { ev in
                                EventRow(event: ev, pal: pal, showDate: true)
                                    .onTapGesture { detailEvent = ev }
                            }
                        }
                        .padding(.bottom, 12)
                    }
                }
            } else {
                Text("输入查询条件后自动显示结果")
                    .font(.subheadline)
                    .foregroundColor(pal.onSurfaceVariant)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 32)
                Spacer()
            }
        }
        .padding(16)
        .background(pal.background.ignoresSafeArea())
        .navigationTitle("搜索")
        .navigationBarTitleDisplayMode(.inline)
        .sheet(isPresented: $pickStart) {
            DatePickSheet(initial: startEpoch ?? todayEpochDay()) {
                startEpoch = $0
                pickStart = false
            }
        }
        .sheet(isPresented: $pickEnd) {
            DatePickSheet(initial: endEpoch ?? todayEpochDay()) {
                endEpoch = $0
                pickEnd = false
            }
        }
        .sheet(item: $detailEvent) { ev in
            EventDetailSheet(event: ev).environmentObject(store)
        }
    }
}
