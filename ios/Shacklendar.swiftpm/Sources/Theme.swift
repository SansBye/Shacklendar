import SwiftUI

extension Color {
    init(hex: UInt32) {
        self.init(
            .sRGB,
            red: Double((hex >> 16) & 0xFF) / 255.0,
            green: Double((hex >> 8) & 0xFF) / 255.0,
            blue: Double(hex & 0xFF) / 255.0,
            opacity: 1.0
        )
    }
}

/// 粉+蓝柔和配色（与安卓版色值一致）
struct Palette {
    let primary: Color
    let onPrimary: Color
    let primaryContainer: Color
    let onPrimaryContainer: Color
    let secondaryContainer: Color
    let onSecondaryContainer: Color
    let tertiaryContainer: Color
    let onTertiaryContainer: Color
    let background: Color
    let onSurface: Color
    let surface: Color
    let surfaceVariant: Color
    let onSurfaceVariant: Color
    let outline: Color
    let error: Color
    let income: Color
    let expense: Color

    static let light = Palette(
        primary: Color(hex: 0x5B7FB4),
        onPrimary: .white,
        primaryContainer: Color(hex: 0xDCE6F8),
        onPrimaryContainer: Color(hex: 0x16263F),
        secondaryContainer: Color(hex: 0xF6DCE6),
        onSecondaryContainer: Color(hex: 0x3E1828),
        tertiaryContainer: Color(hex: 0xF2DCE6),
        onTertiaryContainer: Color(hex: 0x341523),
        background: Color(hex: 0xFAF4EA),
        onSurface: Color(hex: 0x211C18),
        surface: Color(hex: 0xFFFDF8),
        surfaceVariant: Color(hex: 0xF2E9DE),
        onSurfaceVariant: Color(hex: 0x4A423B),
        outline: Color(hex: 0x7A7067),
        error: Color(hex: 0xBA1A1A),
        income: Color(hex: 0x2E7D32),
        expense: Color(hex: 0xC04851)
    )

    static let dark = Palette(
        primary: Color(hex: 0xA9C3EC),
        onPrimary: Color(hex: 0x243B63),
        primaryContainer: Color(hex: 0x3D5E94),
        onPrimaryContainer: Color(hex: 0xDCE6F8),
        secondaryContainer: Color(hex: 0x62414F),
        onSecondaryContainer: Color(hex: 0xF6DCE6),
        tertiaryContainer: Color(hex: 0x634154),
        onTertiaryContainer: Color(hex: 0xF2DCE6),
        background: Color(hex: 0x161216),
        onSurface: Color(hex: 0xEFE6EC),
        surface: Color(hex: 0x1E181D),
        surfaceVariant: Color(hex: 0x44363E),
        onSurfaceVariant: Color(hex: 0xD3C4CD),
        outline: Color(hex: 0x9C8D96),
        error: Color(hex: 0xFFB4AB),
        income: Color(hex: 0x9CCFA0),
        expense: Color(hex: 0xEFA7AE)
    )

    static func current(_ scheme: ColorScheme) -> Palette {
        scheme == .dark ? .dark : .light
    }
}

/// 分段选择控件（浅色/深色、计时/收支、收入/支出、按周/按月/按年共用）
struct SegmentedRow: View {
    let options: [String]
    @Binding var selection: Int
    let pal: Palette

    var body: some View {
        HStack(spacing: 6) {
            ForEach(0..<options.count, id: \.self) { i in
                Text(options[i])
                    .font(.subheadline)
                    .fontWeight(i == selection ? .semibold : .regular)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 8)
                    .background(i == selection ? pal.primary : pal.surfaceVariant, in: Capsule())
                    .foregroundColor(i == selection ? pal.onPrimary : pal.onSurfaceVariant)
                    .contentShape(Capsule())
                    .onTapGesture {
                        withAnimation(.easeInOut(duration: 0.15)) { selection = i }
                    }
            }
        }
    }
}
