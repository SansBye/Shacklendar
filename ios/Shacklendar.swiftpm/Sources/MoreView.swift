import SwiftUI

/// 更多页：设置 / 搜索 / 统计（垂直居中、大触控区）
/// 说明：iOS 平台不允许应用自行退出，故没有"退出"选项（与安卓版差异）
struct MoreView: View {
    @Environment(\.colorScheme) var cs

    var body: some View {
        let pal = Palette.current(cs)
        VStack {
            Text("更多")
                .font(.title2)
                .fontWeight(.bold)
                .foregroundColor(pal.onSurface)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 20)
            VStack(spacing: 28) {
                VStack(spacing: 0) {
                    MoreRow(icon: "gearshape", label: "设置", pal: pal) { SubScreen.settings }
                    Divider().padding(.leading, 64)
                    MoreRow(icon: "magnifyingglass", label: "搜索", pal: pal) { SubScreen.search }
                    Divider().padding(.leading, 64)
                    MoreRow(icon: "chart.bar", label: "统计", pal: pal) { SubScreen.stats }
                }
                .background(pal.surface, in: RoundedRectangle(cornerRadius: 20))
            }
            .frame(maxHeight: .infinity)
            Spacer()
            Text("Shacklendar iOS v1.3.3")
                .font(.caption)
                .foregroundColor(pal.onSurfaceVariant)
                .padding(.bottom, 12)
            if let days = provisionRemainingDays() {
                Text(days <= 0 ? "签名已到期：请连接电脑重新签名安装"
                               : "签名有效期：剩余 \(days) 天")
                    .font(.caption2)
                    .foregroundColor(days <= 3 ? pal.error : pal.onSurfaceVariant)
                    .padding(.bottom, 12)
            }
        }
    }
}

struct MoreRow: View {
    let icon: String
    let label: String
    let pal: Palette
    let destination: () -> SubScreen

    var body: some View {
        NavigationLink(value: destination()) {
            HStack(spacing: 16) {
                Image(systemName: icon)
                    .font(.system(size: 22))
                    .foregroundColor(pal.primary)
                    .frame(width: 28)
                Text(label)
                    .font(.headline)
                    .foregroundColor(pal.onSurface)
                Spacer()
                Image(systemName: "chevron.right")
                    .font(.system(size: 14))
                    .foregroundColor(pal.outline)
            }
            .padding(.horizontal, 20)
            .padding(.vertical, 18)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}
