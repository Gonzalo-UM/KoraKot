import SwiftUI

/// El corazón con latido de Kora, pintado del color elegido.
struct KoraHeart: View {
    let color: Color
    let size: CGFloat
    /// Late mientras las animaciones estén encendidas.
    var beats = true

    /// `logo_latido` trae los 16 cuadros del latido en una sola imagen, en 4 columnas y 4 filas.
    private static let columns = 4
    private static let beatDuration = 1.92

    var body: some View {
        Animated { time in
            if beats, let time {
                let count = Self.columns * Self.columns
                let frame = Int(Motion.loop(time, duration: Self.beatDuration) * Double(count)) % count
                let sheet = size * CGFloat(Self.columns)
                heart("logo_latido")
                    .frame(width: sheet, height: sheet)
                    .offset(x: -size * CGFloat(frame % Self.columns), y: -size * CGFloat(frame / Self.columns))
                    .frame(width: size, height: size, alignment: .topLeading)
                    .clipped()
            } else {
                // Quieto llena más su imagen que en los cuadros del latido
                heart("logo_corazon").frame(width: size * 0.8, height: size * 0.8).frame(width: size, height: size)
            }
        }
        .accessibilityHidden(true)
    }

    private func heart(_ image: String) -> some View {
        Image(art: image).renderingMode(.template).resizable().foregroundStyle(color)
    }
}

/// La pieza central del Inicio (un tronco, una roca…) y, flotando encima, el logo dentro de una burbuja.
struct LogoStage: View {
    let color: Color
    @Environment(\.theme) private var theme

    private static let bubbleSize: CGFloat = 132

    var body: some View {
        GeometryReader { space in
            let aspect = Art.aspect(theme.stage.image)
            // Las piezas altas van más angostas, para no tapar los botones
            let width = min(space.size.width * 0.8, 260) * (aspect < 1.2 ? 0.8 : 1)
            let height = width / aspect
            let surface = space.size.height - height * (1 - theme.stage.surface)
            ArtImage(name: theme.stage.image, width: width)
                .position(x: space.size.width / 2, y: space.size.height - height / 2)
            Animated { time in
                let wobble: CGFloat = Motion.swing(time, from: -0.035, to: 0.035, duration: 1.9)
                let drift: CGFloat = Motion.swing(time, from: -4, to: 4, duration: 3.7)
                let bob: CGFloat = Motion.swing(time, from: 0, to: -9, duration: 2.6)
                bubble
                    .scaleEffect(x: 1 + wobble, y: 1 - wobble)
                    .position(x: space.size.width / 2 + drift, y: surface - Self.bubbleSize * 0.28 + bob)
            }
        }
        .frame(height: 260)
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }

    private var bubble: some View {
        let radius = Self.bubbleSize / 2
        let edge = Color(0xE7DEFF)
        let film = Gradient(stops: [
            .init(color: .white.opacity(0.26), location: 0),
            .init(color: Color(theme.palette.bubble, opacity: 0.22), location: 0.6),
            .init(color: edge.opacity(0.38), location: 0.86),
            .init(color: edge.opacity(0.18), location: 0.94),
            .init(color: .clear, location: 1),
        ])
        return ZStack {
            Circle().fill(RadialGradient(gradient: film, center: .center, startRadius: 0, endRadius: radius))
            // Brillo arriba a la izquierda
            RadialGradient(colors: [.white.opacity(0.55), .clear], center: .center, startRadius: 0, endRadius: radius * 0.22)
                .frame(width: radius * 0.44, height: radius * 0.44)
                .offset(x: -radius * 0.42, y: -radius * 0.45)
            KoraHeart(color: color, size: Self.bubbleSize * 0.82)
        }
        .frame(width: Self.bubbleSize, height: Self.bubbleSize)
    }
}
