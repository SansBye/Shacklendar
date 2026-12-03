import SwiftUI

enum SubScreen: Hashable {
    case settings
    case stats
    case search
}

/// 根视图：三页滑动框架（顶部指示点 + 时薪提醒横幅 + 固定背景层 + 底部滑块）
struct RootView: View {
    @EnvironmentObject var store: AppStore
    @Environment(\.colorScheme) var cs

    var body: some View {
        NavigationStack {
            MainPager()
                .navigationDestination(for: SubScreen.self) { screen in
                    switch screen {
                    case .settings: SettingsView()
                    case .stats: StatsView()
                    case .search: SearchView()
                    }
                }
        }
        .preferredColorScheme(store.settings.themeMode == .dark ? .dark : .light)
        .overlay(alignment: .bottom) {
            if let t = store.toast {
                Text(t)
                    .font(.subheadline)
                    .padding(.horizontal, 16)
                    .padding(.vertical, 10)
                    .background(pal.surface, in: Capsule())
                    .foregroundColor(pal.onSurface)
                    .shadow(color: .black.opacity(0.2), radius: 4, y: 1)
                    .padding(.bottom, 96)
                    .transition(.opacity)
            }
        }
        .animation(.easeInOut(duration: 0.2), value: store.toast)
    }

    private var pal: Palette { Palette.current(cs) }
}

struct MainPager: View {
    @EnvironmentObject var store: AppStore
    @Environment(\.colorScheme) var cs
    @State private var page = 1
    @State private var dragOffset: CGFloat = 0

    private var pal: Palette { Palette.current(cs) }

    var body: some View {
        VStack(spacing: 0) {
            TopDots(page: page, pal: pal)
            if store.currentMonthWageUnset && !store.wageBannerHidden {
                NavigationLink(value: SubScreen.settings) {
                    WageBanner(pal: pal, onClose: { store.wageBannerHidden = true })
                }
                .buttonStyle(.plain)
            }
            if let days = provisionRemainingDays(), days <= 3, !store.signBannerHidden {
                ProvisionBanner(pal: pal, remainingDays: days, onClose: { store.signBannerHidden = true })
            }
            GeometryReader { geo in
                ZStack(alignment: .topLeading) {
                    // 背景固定于页面滑动层之下：切换页面时背景不随内容滑动。
                    // 显式锚定到视口左上角并固定尺寸，避免被 3 倍宽的页面 HStack
                    // 撑大 ZStack 后背景被居中错位（甚至盖住内容）。
                    AppBackground(pal: pal, image: store.bgImage, opacity: store.effectiveBgOpacity)
                        .frame(width: geo.size.width, height: geo.size.height, alignment: .topLeading)
                        .zIndex(0)
                    HStack(spacing: 0) {
                        CalendarView()
                            .frame(width: geo.size.width)
                        TodayView()
                            .frame(width: geo.size.width)
                        MoreView()
                            .frame(width: geo.size.width)
                    }
                    .frame(width: geo.size.width * 3, height: geo.size.height, alignment: .leading)
                    .offset(x: -CGFloat(page) * geo.size.width + dragOffset)
                    .zIndex(1)
                }
                .frame(width: geo.size.width, height: geo.size.height, alignment: .topLeading)
                .clipped()
                .contentShape(Rectangle())
                // 日历页禁用页面级滑动：其网格滑动切换月/年；其余区域左滑返回今日页
                .gesture(page != 0 ? dragGesture(width: geo.size.width) : nil)
            }
            BottomBar(page: page, pal: pal, onSelect: { p in
                withAnimation(.easeOut(duration: 0.25)) { page = p }
            })
        }
        .background(pal.background.ignoresSafeArea())
        .onReceive(NotificationCenter.default.publisher(for: .goToTodayPage)) { _ in
            withAnimation(.easeOut(duration: 0.25)) { page = 1 }
        }
    }

    private func dragGesture(width: CGFloat) -> some Gesture {
        DragGesture()
            .onChanged { v in
                if abs(v.translation.width) > abs(v.translation.height) {
                    dragOffset = v.translation.width
                }
            }
            .onEnded { v in
                guard abs(v.translation.width) > abs(v.translation.height) else {
                    dragOffset = 0
                    return
                }
                let threshold = width * 0.25
                var target = page
                if v.predictedEndTranslation.width < -threshold && page < 2 { target = page + 1 }
                if v.predictedEndTranslation.width > threshold && page > 0 { target = page - 1 }
                withAnimation(.easeOut(duration: 0.25)) {
                    dragOffset = 0
                    page = target
                }
            }
    }
}

// MARK: - 顶部指示点

struct TopDots: View {
    let page: Int
    let pal: Palette

    var body: some View {
        HStack(spacing: 8) {
            ForEach(0..<3, id: \.self) { i in
                Capsule()
                    .fill(i == page ? pal.primary : pal.outline.opacity(0.35))
                    .frame(width: i == page ? 20 : 8, height: 8)
            }
        }
        .padding(.vertical, 10)
        .animation(.easeInOut(duration: 0.2), value: page)
    }
}

// MARK: - 时薪未设置提醒横幅

struct WageBanner: View {
    let pal: Palette
    let onClose: () -> Void

    var body: some View {
        HStack(spacing: 8) {
            Image(systemName: "exclamationmark.triangle.fill")
                .font(.system(size: 15))
            Text("请设置当前月份的时薪，以确保统计准确。")
                .font(.footnote)
                .frame(maxWidth: .infinity, alignment: .leading)
            Button(action: onClose) {
                Image(systemName: "xmark")
                    .font(.system(size: 13))
            }
        }
        .foregroundColor(pal.onTertiaryContainer)
        .padding(.horizontal, 16)
        .padding(.vertical, 8)
        .background(pal.tertiaryContainer)
    }
}

// MARK: - 签名到期提醒横幅（剩余 ≤3 天时显示）

struct ProvisionBanner: View {
    let pal: Palette
    let remainingDays: Int
    let onClose: () -> Void

    var body: some View {
        HStack(spacing: 8) {
            Image(systemName: "exclamationmark.triangle.fill")
                .font(.system(size: 15))
            Text(remainingDays <= 0
                 ? "签名已到期：请连接电脑用 Sideloadly/爱思重新签名安装（数据不丢）"
                 : "签名将于 \(remainingDays) 天后到期，请连接电脑让 Sideloadly/爱思自动续签")
                .font(.footnote)
                .frame(maxWidth: .infinity, alignment: .leading)
            Button(action: onClose) {
                Image(systemName: "xmark")
                    .font(.system(size: 13))
            }
        }
        .foregroundColor(pal.onTertiaryContainer)
        .padding(.horizontal, 16)
        .padding(.vertical, 8)
        .background(pal.tertiaryContainer)
    }
}

// MARK: - 底部滑块导航

struct BottomBar: View {
    let page: Int
    let pal: Palette
    let onSelect: (Int) -> Void

    private let labels = ["日历", "今日", "更多"]
    private let icons = ["calendar", "sun.max", "ellipsis"]

    var body: some View {
        GeometryReader { geo in
            let w = geo.size.width / 3
            ZStack(alignment: .topLeading) {
                Capsule()
                    .fill(pal.primaryContainer)
                    .frame(width: w - 16, height: 44)
                    .offset(x: CGFloat(page) * w + 8, y: 8)
                HStack(spacing: 0) {
                    ForEach(0..<3, id: \.self) { i in
                        VStack(spacing: 2) {
                            Image(systemName: icons[i])
                                .font(.system(size: 20))
                            Text(labels[i])
                                .font(.caption2)
                        }
                        .frame(width: w, height: 60)
                        .foregroundColor(i == page ? pal.onPrimaryContainer : pal.onSurfaceVariant)
                        .contentShape(Rectangle())
                        .onTapGesture { onSelect(i) }
                    }
                }
            }
        }
        .frame(height: 60)
        .background(pal.surface.opacity(0.96))
        .animation(.easeInOut(duration: 0.2), value: page)
    }
}

// MARK: - 固定背景层（图片 + 透明度）

struct AppBackground: View {
    let pal: Palette
    let image: UIImage?
    let opacity: Double

    var body: some View {
        ZStack {
            LinearGradient(
                colors: [pal.primaryContainer.opacity(0.4), pal.background],
                startPoint: .top,
                endPoint: .bottom
            )
            if let img = image {
                Image(uiImage: img)
                    .resizable()
                    .scaledToFill()
                    .opacity(opacity)
            }
        }
        .clipped()
        .allowsHitTesting(false)
    }
}

// MARK: - 悬浮按钮（FABView 为纯视觉部分，可直接放进 NavigationLink；FAB 为带点击的按钮）

struct FABView: View {
    let icon: String
    let bg: Color
    let fg: Color

    var body: some View {
        Image(systemName: icon)
            .font(.system(size: 22, weight: .semibold))
            .foregroundColor(fg)
            .frame(width: 56, height: 56)
            .background(bg, in: Circle())
            .shadow(color: .black.opacity(0.15), radius: 4, y: 2)
    }
}

struct FAB: View {
    let icon: String
    let bg: Color
    let fg: Color
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            FABView(icon: icon, bg: bg, fg: fg)
        }
    }
}
