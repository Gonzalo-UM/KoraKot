import SwiftUI

/// Tema visual de la app: colores, fondo, decorados del Inicio, animales y opciones de las tarjetas.
/// Los dibujos van por su nombre de archivo (ver `Art`).
struct KoraTheme: Identifiable {
    /// Colores en hexadecimal (0xRRGGBB).
    struct Palette {
        let night, panel, accent, accentSoft: UInt32
        let topBar: [UInt32]
        let primary, primaryShadow, secondary, secondaryShadow: UInt32
        /// Tinte de la burbuja del logo.
        let bubble: UInt32
        /// Luces que flotan sobre el fondo.
        let glow: UInt32
    }

    struct Backdrop {
        let name: String
        let image: String

        var thumbnail: String { "\(image)_mini" }
    }

    enum Stars {
        case none, behindScene, overScene
    }

    /// Pieza central del Inicio, donde flota la burbuja del logo.
    struct Stage {
        let image: String
        /// Altura de su superficie, de 0 (arriba) a 1.
        let surface: CGFloat
    }

    /// Rama que pasa por detrás del título.
    struct Branch {
        let image: String
        /// Punto donde se posan los animales.
        let perch: UnitPoint
    }

    /// Adulto y cría posados en la rama; sus dibujos terminan en las patas.
    struct Pair {
        let big: String
        let bigHeight: CGFloat
        let baby: String
        let babyHeight: CGFloat
        /// Corrimiento respecto del punto de la rama.
        var offset: CGFloat = -6
        /// Al asustarse dan una vuelta nadando, en vez de un saltito.
        var spins = false
    }

    /// Animal que pasea por el suelo del Inicio.
    struct Walker {
        let image: String
        let width: CGFloat
        /// Hacia dónde mira el dibujo; `nil` si camina de lado, como el cangrejo.
        var facesLeft: Bool? = true
        var trailing: CGFloat = 88
        var bottom: CGFloat = 16
    }

    /// Animal que cruza la pantalla de izquierda a derecha.
    struct Flyer {
        enum Style {
            /// Pliega las alas hacia abajo, como las aves.
            case flap
            /// Avanza ondulando, como los peces y los insectos.
            case swim
            /// Pliega las alas hacia el centro, como las polillas.
            case flutter
        }

        let image: String
        let width: CGFloat
        /// Altura a la que cruza, de 0 (arriba) a 1.
        let height: CGFloat
        var style = Style.flap
    }

    let id: String
    let name: String
    /// Comienzo de la frase del Inicio, que sigue con "de palabras".
    let phrase: String
    let palette: Palette
    let scenes: [Backdrop]
    var sky: String?
    var stars = Stars.none
    var roots: String?
    /// Suben burbujas, en vez de luces que flotan.
    var isUnderwater = false
    let stage: Stage
    let branch: Branch
    let leftPlants: String
    let rightPlants: String
    var pair: Pair?
    var walker: Walker?
    let flyer: Flyer
    /// Bordes y fondos de tarjeta que ofrece (ver `CardFrame` y `CardBackground`).
    let frames: [String]
    let backgrounds: [String]
    /// Con qué se reemplazan los bordes y fondos de otros temas.
    var frameMap: [String: String] = [:]
    var backgroundMap: [String: String] = [:]
}

extension KoraTheme {
    static func named(_ id: String) -> KoraTheme {
        all.first { $0.id == id } ?? .bosque
    }

    func scene(_ index: Int) -> Backdrop {
        scenes[min(max(index, 0), scenes.count - 1)]
    }

    var preview: String { scene(scenes.count - 1).thumbnail }

    var night: Color { Color(palette.night) }
    var panel: Color { Color(palette.panel, opacity: 0.85) }
    var accent: Color { Color(palette.accent) }
    var accentSoft: Color { Color(palette.accentSoft) }
    /// Letras sobre el color de acento: blancas u oscuras, lo que se lea mejor.
    var onAccent: Color { palette.accent.isLight ? night : .white }

    var topBar: LinearGradient {
        let opacities = [0.9, 0.9, 0.78]
        let colors = zip(palette.topBar, opacities).map { Color($0, opacity: $1) }
        return LinearGradient(colors: colors, startPoint: .leading, endPoint: .trailing)
    }

    /// Borde de este tema para uno de otro: así las tarjetas creadas con otro tema también combinan.
    func frame(_ id: String) -> String {
        translate(id, to: frames, map: frameMap, list: \.frames)
    }

    func background(_ id: String) -> String {
        translate(id, to: backgrounds, map: backgroundMap, list: \.backgrounds)
    }

    private func translate(
        _ id: String, to own: [String], map: [String: String], list: KeyPath<KoraTheme, [String]>
    ) -> String {
        if own.contains(id) { return id }
        if let equivalent = map[id] { return equivalent }
        // Sin equivalente escrito, por posición: el primero de un tema corresponde al primero de otro
        for theme in Self.all {
            if let index = theme[keyPath: list].firstIndex(of: id) { return own[index % own.count] }
        }
        return id
    }
}

private struct ThemeKey: EnvironmentKey {
    static let defaultValue = KoraTheme.bosque
}

extension EnvironmentValues {
    /// Tema en uso.
    var theme: KoraTheme {
        get { self[ThemeKey.self] }
        set { self[ThemeKey.self] = newValue }
    }
}
