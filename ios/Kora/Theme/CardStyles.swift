import SwiftUI

// Las opciones de apariencia de las tarjetas. Cada `id` es el valor que se guarda en Firestore, igual que en Android.

/// Color de la paleta: el suave de la tarjeta y uno más vivo para la muestra y el logo.
struct CardColor: Identifiable {
    let id: String
    let card: UInt32
    let vivid: UInt32

    static let all = [
        CardColor(id: "blanco", card: 0xFFFFFF, vivid: 0xFFFFFF),
        CardColor(id: "amarillo", card: 0xFFFBE6, vivid: 0xFFF1B3),
        CardColor(id: "morado", card: 0xF3E6FF, vivid: 0xDAB3FF),
        CardColor(id: "azul", card: 0xE6F7FA, vivid: 0xB3E0F2),
        CardColor(id: "verde", card: 0xF3FDF6, vivid: 0x8EE6B7),
        CardColor(id: "rosa", card: 0xFFE6F0, vivid: 0xFFB3CF),
        CardColor(id: "naranja", card: 0xFFF3E6, vivid: 0xFFCCB3),
    ]

    /// `value` es un color de la paleta ("rosa") o uno propio ("#ffb3cf").
    static func card(_ value: String) -> UInt32 {
        UInt32(hexColor: value) ?? all.first { $0.id == value }?.card ?? 0xFFFFFF
    }

    /// Para el logo, que va sobre fondo oscuro: ahí los colores de las tarjetas se verían casi blancos.
    static func vivid(_ value: String) -> UInt32 {
        UInt32(hexColor: value) ?? all.first { $0.id == value }?.vivid ?? 0xFFFFFF
    }
}

enum CardDesign: String, CaseIterable, Identifiable {
    case classic = "clasico"
    case vertical
    case compact = "compacto"
    case featured = "destacado"
    case square = "cuadrado"

    var id: String { rawValue }

    var name: String {
        switch self {
        case .classic: return "Clásico"
        case .vertical: return "Vertical"
        case .compact: return "Compacto"
        case .featured: return "Destacado"
        case .square: return "Cuadrado"
        }
    }

    var details: String {
        switch self {
        case .classic: return "Imagen a la izquierda y texto a la derecha"
        case .vertical: return "Foto redonda pequeña arriba y texto centrado debajo"
        case .compact: return "Sin imagen, ideal para listas largas"
        case .featured: return "Fondo a la vista con la información en una barra flotante"
        case .square: return "Foto cuadrada grande; ideal para 2 por hilera"
        }
    }
}

/// Tipo de letra de las tarjetas.
enum CardFont: String, CaseIterable, Identifiable {
    case kids, sans, serif, mono

    var id: String { rawValue }

    var name: String {
        switch self {
        case .kids: return "Divertida"
        case .sans: return "Sencilla"
        case .serif: return "Clásica"
        case .mono: return "Máquina"
        }
    }

    var font: KoraFont {
        switch self {
        case .kids: return .baloo
        case .sans: return .nunito
        case .serif: return .serif
        case .mono: return .mono
        }
    }
}

/// Dibujo suave detrás del contenido de la tarjeta.
struct CardBackground: Identifiable {
    static let none = "ninguno"

    let id: String
    let name: String
    /// Es un paisaje pegado abajo; si no, un patrón que cubre toda la tarjeta.
    var atBottom = false

    var image: String { "fondo_card_\(id)" }

    static func named(_ id: String) -> CardBackground? {
        all.first { $0.id == id }
    }

    static let all = [
        CardBackground(id: "hojas", name: "Hojitas"),
        CardBackground(id: "bosque", name: "Bosque", atBottom: true),
        CardBackground(id: "noche", name: "Noche"),
        CardBackground(id: "suelo", name: "Suelo"),
        CardBackground(id: "burbujas", name: "Burbujas"),
        CardBackground(id: "arena", name: "Arena"),
        CardBackground(id: "estrellas", name: "Estrellas"),
        CardBackground(id: "dunas", name: "Dunas"),
        CardBackground(id: "tropical", name: "Tropical"),
        CardBackground(id: "selva", name: "Selva"),
        CardBackground(id: "copos", name: "Copos"),
        CardBackground(id: "nieve", name: "Nieve", atBottom: true),
        CardBackground(id: "petalos", name: "Pétalos"),
        CardBackground(id: "jardin", name: "Jardín", atBottom: true),
        CardBackground(id: "lirios", name: "Lirios"),
        CardBackground(id: "charca", name: "Charca", atBottom: true),
        CardBackground(id: "huellas", name: "Huellas"),
        CardBackground(id: "pastizal", name: "Pastizal", atBottom: true),
        CardBackground(id: "florecitas", name: "Florecitas"),
        CardBackground(id: "prado", name: "Prado", atBottom: true),
        CardBackground(id: "nubecitas", name: "Nubecitas"),
        CardBackground(id: "cordillera", name: "Cordillera", atBottom: true),
        CardBackground(id: "gemas", name: "Gemas"),
        CardBackground(id: "gruta", name: "Gruta", atBottom: true),
        CardBackground(id: "chispas", name: "Chispas"),
        CardBackground(id: "volcanes", name: "Volcanes", atBottom: true),
        CardBackground(id: "coralitos", name: "Coralitos"),
        CardBackground(id: "arrecife", name: "Arrecife", atBottom: true),
        CardBackground(id: "gotitas", name: "Gotitas"),
        CardBackground(id: "orilla", name: "Orilla", atBottom: true),
    ]
}

/// Borde ilustrado de la tarjeta.
struct CardFrame: Identifiable {
    static let none = "ninguno"

    let id: String
    let name: String
    /// Color de la línea que va bajo el dibujo.
    let line: UInt32

    var image: String { "marco_\(id)" }

    static func named(_ id: String) -> CardFrame? {
        all.first { $0.id == id }
    }

    static let all = [
        CardFrame(id: "ramitas", name: "Ramitas", line: 0x7FA36B),
        CardFrame(id: "hongos", name: "Hongos", line: 0x7E9A45),
        CardFrame(id: "helechos", name: "Helechos", line: 0x6FA46F),
        CardFrame(id: "bellotas", name: "Bellotas", line: 0xC99A5B),
        CardFrame(id: "noche", name: "Noche", line: 0xB9A3F0),
        CardFrame(id: "conchas", name: "Conchas", line: 0xE9A07A),
        CardFrame(id: "olas", name: "Olas", line: 0x3FC1C9),
        CardFrame(id: "cactus", name: "Cactus", line: 0x6FA35A),
        CardFrame(id: "dunas", name: "Dunas", line: 0x3B3A7A),
        CardFrame(id: "lianas", name: "Lianas", line: 0x4E9A3E),
        CardFrame(id: "tropical", name: "Tropical", line: 0x2F8F4E),
        CardFrame(id: "hielo", name: "Hielo", line: 0x7FC4E8),
        CardFrame(id: "aurora", name: "Aurora", line: 0x2E5C8A),
        CardFrame(id: "sakura", name: "Sakura", line: 0xE88FB0),
        CardFrame(id: "bambu", name: "Bambú", line: 0x6FA84B),
        CardFrame(id: "juncos", name: "Juncos", line: 0x7A8F3C),
        CardFrame(id: "nenufares", name: "Nenúfares", line: 0x3F9C7A),
        CardFrame(id: "acacias", name: "Acacias", line: 0xC9952F),
        CardFrame(id: "cebra", name: "Cebra", line: 0x5A4636),
        CardFrame(id: "margaritas", name: "Margaritas", line: 0x8CB84A),
        CardFrame(id: "amapolas", name: "Amapolas", line: 0xD9534A),
        CardFrame(id: "cumbres", name: "Cumbres", line: 0x6C8FC7),
        CardFrame(id: "lupinos", name: "Lupinos", line: 0x8E6FC2),
        CardFrame(id: "cristales", name: "Cristales", line: 0x8B6CE0),
        CardFrame(id: "setas", name: "Setas de luz", line: 0x2FA9A0),
        CardFrame(id: "lava", name: "Lava", line: 0xE0632F),
        CardFrame(id: "fuego", name: "Flores de fuego", line: 0xEF8A3C),
        CardFrame(id: "corales", name: "Corales", line: 0xE8609A),
        CardFrame(id: "anemonas", name: "Anémonas", line: 0x7E6BD6),
        CardFrame(id: "sauce", name: "Sauce", line: 0x6DAE5A),
        CardFrame(id: "guijarros", name: "Guijarros", line: 0x5B9DB8),
    ]
}

/// Cómo se ve una tarjeta: con lo suyo o, si no eligió, con lo de Configuración, llevado al tema en uso.
struct CardLook {
    let design: CardDesign
    let color: UInt32
    let background: String
    let frame: CardFrame?
    let font: KoraFont

    static func design(of card: Card, settings: AppSettings) -> CardDesign {
        CardDesign(rawValue: card.design ?? settings.cardDesign) ?? .classic
    }

    init(card: Card, settings: AppSettings, theme: KoraTheme) {
        design = Self.design(of: card, settings: settings)
        color = CardColor.card(card.color ?? settings.cardColor)
        background = theme.background(card.background ?? settings.cardBackground)
        frame = CardFrame.named(theme.frame(card.frame ?? settings.cardFrame))
        font = (CardFont(rawValue: card.font ?? settings.cardFont) ?? .sans).font
    }

    var title: Color { color.isLight ? .cardInk : .white }
    var text: Color { color.isLight ? .cardBody : .white.opacity(0.85) }
}
