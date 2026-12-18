import SwiftUI

enum NUTheme {
    static let petrolDeep = Color(hex: 0x0B3B45)
    static let petrolCyan = Color(hex: 0x0D5E6E)
    static let petrolLight = Color(hex: 0x168092)
    static let petrolContainer = Color(hex: 0xD1F0F4)

    static let mistTealBg = Color(hex: 0xECF4F3)
    static let surface = Color.white
    static let outline = Color(hex: 0xCBE0DE)

    static let coralFlame = Color(hex: 0xFF5A36)
    static let coralBg = Color(hex: 0xFFE8E2)
    static let vividEmerald = Color(hex: 0x0F9D6E)
    static let emeraldBg = Color(hex: 0xDCFCE7)
    static let brightMarigold = Color(hex: 0xE88C00)
    static let marigoldBg = Color(hex: 0xFEF3C7)
    static let electricViolet = Color(hex: 0x6D4AFF)
    static let violetBg = Color(hex: 0xEDE9FE)
    static let roseBerry = Color(hex: 0xE11D64)
    static let roseBg = Color(hex: 0xFFE4EC)

    static let textPrimary = Color(hex: 0x0B2A32)
    static let textSecondary = Color(hex: 0x4A656B)

    static let headerGradient = LinearGradient(
        colors: [petrolDeep, petrolCyan, petrolLight],
        startPoint: .leading,
        endPoint: .trailing
    )

    static let accentTrimGradient = LinearGradient(
        colors: [coralFlame, vividEmerald, Color(hex: 0x4FD6E8)],
        startPoint: .leading,
        endPoint: .trailing
    )
}

extension Color {
    init(hex: UInt, alpha: Double = 1.0) {
        self.init(
            .sRGB,
            red: Double((hex >> 16) & 0xFF) / 255.0,
            green: Double((hex >> 8) & 0xFF) / 255.0,
            blue: Double(hex & 0xFF) / 255.0,
            opacity: alpha
        )
    }

    init(hexString: String, fallback: Color = NUTheme.petrolCyan) {
        let cleaned = hexString.trimmingCharacters(in: CharacterSet.alphanumerics.inverted)
        var int: UInt64 = 0
        if Scanner(string: cleaned).scanHexInt64(&int), cleaned.count == 6 {
            self.init(hex: UInt(int))
        } else {
            self = fallback
        }
    }
}

func formatRelativeTime(ms: Int64) -> String {
    guard ms > 0 else { return "now" }
    let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
    let diff = max(0, (nowMs - ms) / 1000)
    switch diff {
    case ..<60: return "\(diff)s"
    case ..<3600: return "\(diff / 60)m"
    case ..<86400: return "\(diff / 3600)h"
    default: return "\(diff / 86400)d"
    }
}
