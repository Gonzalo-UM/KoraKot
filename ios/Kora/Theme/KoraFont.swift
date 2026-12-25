import CoreText
import SwiftUI

/// Letras de Kora. Baloo 2 y Nunito vienen en la app como archivos variables: uno solo con todos los grosores.
enum KoraFont: String {
    case baloo = "baloo2"
    case nunito
    case system, serif, mono

    func font(size: CGFloat, weight: CGFloat) -> Font {
        switch self {
        case .system: return .system(size: size, weight: Self.systemWeight(weight))
        case .serif: return .system(size: size, weight: Self.systemWeight(weight), design: .serif)
        case .mono: return .system(size: size, weight: Self.systemWeight(weight), design: .monospaced)
        case .baloo, .nunito: break
        }
        guard let file = Self.files[self] else {
            return .system(size: size, weight: Self.systemWeight(weight), design: .rounded)
        }
        let axis = [Self.weightAxis: weight]
        let style = CTFontDescriptorCreateCopyWithAttributes(file, [kCTFontVariationAttribute: axis] as CFDictionary)
        return Font(CTFontCreateWithFontDescriptor(style, size, nil))
    }

    /// Código del eje de grosor ("wght") de una letra variable.
    private static let weightAxis = 0x7767_6874

    private static let files: [KoraFont: CTFontDescriptor] = {
        var files: [KoraFont: CTFontDescriptor] = [:]
        for font in [KoraFont.baloo, .nunito] {
            guard let url = Bundle.main.url(forResource: font.rawValue, withExtension: "ttf", subdirectory: "Fonts"),
                  let found = CTFontManagerCreateFontDescriptorsFromURL(url as CFURL) as? [CTFontDescriptor]
            else { continue }
            files[font] = found.first
        }
        return files
    }()

    private static func systemWeight(_ weight: CGFloat) -> Font.Weight {
        switch weight {
        case ..<500: return .regular
        case ..<650: return .semibold
        case ..<750: return .bold
        default: return .heavy
        }
    }
}

private struct KoraFontModifier: ViewModifier {
    /// Crece con el tamaño de letra elegido en el dispositivo.
    @ScaledMetric private var size: CGFloat
    private let weight: CGFloat
    private let font: KoraFont

    init(size: CGFloat, weight: CGFloat, font: KoraFont) {
        _size = ScaledMetric(wrappedValue: size)
        self.weight = weight
        self.font = font
    }

    func body(content: Content) -> some View {
        content.font(font.font(size: size, weight: weight))
    }
}

extension View {
    /// Letra de Kora. Los grosores van de 400 (normal) a 800 (muy gruesa).
    func koraFont(_ size: CGFloat, weight: CGFloat = 400, _ font: KoraFont = .baloo) -> some View {
        modifier(KoraFontModifier(size: size, weight: weight, font: font))
    }

    /// Las tarjetas y botones ya son grandes: con letras aún mayores no cabría el texto.
    func limitedTextSize() -> some View {
        dynamicTypeSize(...DynamicTypeSize.xxLarge)
    }
}
