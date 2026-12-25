import SwiftUI

/// Fondo ilustrado del tema, detrás de todas las pantallas: cielo, estrellas, escena y luces que flotan.
struct SceneBackground: View {
    /// Escena elegida, para los temas que tienen más de una.
    let scene: Int
    @Environment(\.theme) private var theme

    var body: some View {
        GeometryReader { screen in
            ZStack(alignment: .bottomLeading) {
                theme.night
                if let sky = theme.sky { CoverArt(name: sky) }
                if theme.stars == .behindScene { SkyStars(screen: screen.size) }
                CoverArt(name: theme.scene(scene).image)
                if theme.stars == .overScene { SkyStars(screen: screen.size) }
                if let roots = theme.roots {
                    ArtImage(name: roots, width: 230).offset(x: -12, y: -52)
                }
                // Sombra hacia los bordes, para que el texto se lea bien
                RadialGradient(
                    colors: [.clear, Color(0x06030C, opacity: 0.4)], center: UnitPoint(x: 0.5, y: 0.45),
                    startRadius: 0, endRadius: screen.size.width * 0.9
                )
                FloatingLights()
            }
        }
        .ignoresSafeArea()
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }
}

/// Dibujo que cubre todo el espacio sin deformarse. Lo que sobra se recorta de arriba y de los lados.
private struct CoverArt: View {
    let name: String

    var body: some View {
        Color.clear
            .overlay(alignment: .bottom) { Image(art: name).resizable().scaledToFill() }
            .clipped()
    }
}

/// Estrellas y destellos que titilan en el cielo.
private struct SkyStars: View {
    private struct Star {
        /// Posición en la pantalla, de 0 a 1.
        let x, y: CGFloat
        let width: CGFloat
        var image = "deco_estrella_1_blur"
    }

    private static let stars = [
        Star(x: 0.80, y: 0.27, width: 34),
        Star(x: 0.10, y: 0.36, width: 30, image: "deco_estrella_2_blur"),
        Star(x: 0.60, y: 0.07, width: 22, image: "deco_estrella_2_blur"),
        Star(x: 0.28, y: 0.17, width: 20),
        Star(x: 0.90, y: 0.52, width: 20, image: "deco_estrella_2_blur"),
    ]

    let screen: CGSize

    var body: some View {
        Animated { time in
            let twinkle = Motion.swing(time, from: 0.55, to: 1, duration: 2.2)
            ZStack {
                ForEach(Self.stars.indices, id: \.self) { index in
                    let star = Self.stars[index]
                    ArtImage(name: star.image, width: star.width)
                        // Se turnan: cuando unas brillan más, las otras brillan menos
                        .opacity(index.isMultiple(of: 2) ? twinkle : 1.55 - twinkle)
                        .position(x: screen.width * star.x, y: screen.height * star.y + star.width / 2)
                }
            }
        }
    }
}

/// Lo que flota por el fondo: luces (y hormigas en el bosque) o, en los temas submarinos, burbujas que suben.
private struct FloatingLights: View {
    private struct Light {
        /// Posición en la pantalla, de 0 a 1.
        let x, y: CGFloat
        let size: CGFloat
        /// Se pasea un poco, en vez de quedarse en su lugar.
        var drifts = false
    }

    private struct Bubble {
        let x, size: CGFloat
        let duration, phase: Double
    }

    private static let lights = [
        Light(x: 0.30, y: 0.55, size: 6), Light(x: 0.72, y: 0.46, size: 6), Light(x: 0.60, y: 0.62, size: 6),
        Light(x: 0.86, y: 0.70, size: 6), Light(x: 0.15, y: 0.72, size: 6),
        Light(x: 0.09, y: 0.55, size: 7, drifts: true), Light(x: 0.80, y: 0.47, size: 6, drifts: true),
        Light(x: 0.37, y: 0.75, size: 5, drifts: true),
    ]

    private static let bubbles = [
        Bubble(x: 0.10, size: 10, duration: 9, phase: 0), Bubble(x: 0.24, size: 6, duration: 7, phase: 0.5),
        Bubble(x: 0.42, size: 8, duration: 11, phase: 0.2), Bubble(x: 0.63, size: 12, duration: 10, phase: 0.7),
        Bubble(x: 0.78, size: 7, duration: 8, phase: 0.35), Bubble(x: 0.90, size: 9, duration: 12, phase: 0.85),
    ]

    @Environment(\.theme) private var theme

    var body: some View {
        Animated { time in
            Canvas { context, size in
                drawLights(at: time, in: context, size)
                if theme.isUnderwater { drawBubbles(at: time, in: context, size) }
                if theme.id == "bosque" { drawAnts(at: time, in: context, size) }
            }
        }
    }

    private func drawLights(at time: Double?, in context: GraphicsContext, _ size: CGSize) {
        let glow = Color(theme.palette.glow, opacity: Motion.swing(time, from: 0.3, to: 1, duration: 1.8))
        let drift = CGSize(
            width: Motion.swing(time, from: -10, to: 10, duration: 2.6),
            height: Motion.swing(time, from: -6, to: 6, duration: 3.2)
        )
        for light in Self.lights where !(light.drifts && theme.isUnderwater) {
            var center = CGPoint(x: size.width * light.x, y: size.height * light.y)
            if light.drifts {
                center.x += drift.width
                center.y += drift.height
            }
            context.fill(Path(circleAt: center, radius: light.size / 2), with: .color(glow))
        }
    }

    private func drawBubbles(at time: Double?, in context: GraphicsContext, _ size: CGSize) {
        for bubble in Self.bubbles {
            let progress = Motion.loop(time, duration: bubble.duration, phase: bubble.phase)
            let height: CGFloat = 1.05 - 1.15 * progress
            let wave: CGFloat = 10 * sin((progress * 6 + bubble.phase * 3) * .pi)
            let radius = bubble.size / 2
            let center = CGPoint(x: size.width * bubble.x + wave, y: size.height * height)
            // Aparece abajo y se desvanece arriba
            let opacity = 0.8 * min(progress / 0.1, (1 - progress) / 0.15, 1)
            let circle = Path(circleAt: center, radius: radius)
            context.fill(circle, with: .color(Color(0xBFF6FF, opacity: 0.18 * opacity)))
            context.stroke(circle, with: .color(.cream.opacity(opacity)), lineWidth: 1.6)
            let shine = CGPoint(x: center.x - radius * 0.35, y: center.y - radius * 0.35)
            context.fill(Path(circleAt: shine, radius: radius * 0.28), with: .color(.white.opacity(opacity)))
        }
    }

    private func drawAnts(at time: Double?, in context: GraphicsContext, _ size: CGSize) {
        let walk: CGFloat = Motion.swing(time, from: -36, to: 36, duration: 7)
        let ants = [
            CGPoint(x: size.width * 0.08 + walk, y: size.height * 0.9),
            CGPoint(x: size.width * 0.52 - walk, y: size.height * 0.94),
        ]
        for ant in ants {
            var legs = Path()
            for side: CGFloat in [-1, 1] {
                legs.move(to: CGPoint(x: ant.x - 5, y: ant.y - 3.6 * side))
                legs.addLine(to: CGPoint(x: ant.x + 5, y: ant.y + 3.6 * side))
            }
            context.stroke(legs, with: .color(Color(0x150C23)), style: StrokeStyle(lineWidth: 1, lineCap: .round))
            context.fill(Path(circleAt: ant, radius: 3), with: .color(Color(0x150C23)))
        }
    }
}

private extension Path {
    init(circleAt center: CGPoint, radius: CGFloat) {
        self.init(ellipseIn: CGRect(x: center.x - radius, y: center.y - radius, width: radius * 2, height: radius * 2))
    }
}
