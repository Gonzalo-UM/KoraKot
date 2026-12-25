import SwiftUI

extension Color {
    /// Color en hexadecimal: `Color(0xF4F0E6)`.
    init(_ rgb: UInt32, opacity: Double = 1) {
        self.init(
            .sRGB,
            red: Double((rgb >> 16) & 0xFF) / 255,
            green: Double((rgb >> 8) & 0xFF) / 255,
            blue: Double(rgb & 0xFF) / 255,
            opacity: opacity
        )
    }

    /// Letras sobre los fondos oscuros.
    static let ink = Color(0xF4ECFF)
    /// Contorno de los dibujos.
    static let cream = Color(0xF4F0E6)
    /// Letras sobre las tarjetas claras: título y descripción.
    static let cardInk = Color(0x5B21B6)
    static let cardBody = Color(0x5B4A75)
    static let jade = Color(0x34D399)
    static let sunny = Color(0xFFD166)
    static let tangerine = Color(0xFF8A3D)
    static let bubblegum = Color(0xD946EF)
    static let danger = Color(0xFF8A8A)
    /// Fichas y botones sin elegir.
    static let chip = Color(0x1F1733)
    /// Recuadros casi opacos que se leen por encima del tronco del Inicio.
    static let shelf = Color(0x241B45, opacity: 0.94)
}

extension UInt32 {
    /// Color escrito como `#RRGGBB`; `nil` si no lo es.
    init?(hexColor text: String) {
        guard text.hasPrefix("#"), text.count == 7, let rgb = UInt32(text.dropFirst(), radix: 16) else { return nil }
        self = rgb
    }

    /// Un color de SwiftUI como 0xRRGGBB, sin su transparencia.
    init(_ color: Color) {
        var red: CGFloat = 0, green: CGFloat = 0, blue: CGFloat = 0, alpha: CGFloat = 0
        UIColor(color).getRed(&red, green: &green, blue: &blue, alpha: &alpha)
        func byte(_ value: CGFloat) -> UInt32 { UInt32((Swift.min(Swift.max(value, 0), 1) * 255).rounded()) }
        self = byte(red) << 16 | byte(green) << 8 | byte(blue)
    }

    /// El color 0xRRGGBB como `#rrggbb`.
    var hexColor: String {
        let digits = String(self, radix: 16)
        return "#" + String(repeating: "0", count: 6 - digits.count) + digits
    }

    /// El color 0xRRGGBB es claro: encima se leen mejor las letras oscuras.
    var isLight: Bool {
        let red = Double((self >> 16) & 0xFF), green = Double((self >> 8) & 0xFF), blue = Double(self & 0xFF)
        return (0.2126 * red + 0.7152 * green + 0.0722 * blue) / 255 > 0.45
    }
}
