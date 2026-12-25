import SwiftUI

/// Lo que pasa por delante de las pantallas: las plantas de abajo y el animal que cruza. No recibe toques ni tapa la
/// barra de arriba.
struct Foreground: View {
    @Environment(\.theme) private var theme

    var body: some View {
        GeometryReader { screen in
            let scale: CGFloat = screen.size.width > 700 ? 1.5 : 1
            Animated { time in
                ZStack {
                    ArtImage(name: theme.leftPlants, width: 110 * scale)
                        .rotationEffect(.degrees(Motion.swing(time, from: -2.5, to: 2.5, duration: 3.4)), anchor: .bottom)
                        .offset(x: -10 * scale, y: 66 * scale)
                        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomLeading)
                    ArtImage(name: theme.rightPlants, width: 100 * scale)
                        .rotationEffect(.degrees(Motion.swing(time, from: 2, to: -3, duration: 2.9)), anchor: .bottom)
                        .offset(x: 10 * scale, y: 56 * scale)
                        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomTrailing)
                    if let time { crossing(theme.flyer, at: time, in: screen.size) }
                }
            }
        }
        .clipped()
        .padding(.top, TopBar.height)
        .ignoresSafeArea(edges: [.horizontal, .bottom])
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }

    private func crossing(_ flyer: KoraTheme.Flyer, at time: Double, in screen: CGSize) -> some View {
        let isMoth = flyer.style == .flutter
        let beat: CGFloat = Motion.swing(time, from: 0, to: 1, duration: isMoth ? 0.2 : 0.26)
        let progress: CGFloat = Motion.loop(time, duration: isMoth ? 16 : 14)
        let bob: CGFloat = Motion.swing(time, from: -12, to: 12, duration: 2.2)
        var stretch = CGSize(width: 1, height: 1)
        var tilt: CGFloat = 0
        switch flyer.style {
        case .flap:
            stretch.height = 0.55 + 0.45 * beat
        case .swim:
            stretch.width = 0.97 + 0.06 * beat
            tilt = 6 * beat - 3
        case .flutter:
            stretch.width = 0.45 + 0.55 * beat
        }
        return ArtImage(name: flyer.image, width: flyer.width)
            .scaleEffect(stretch)
            .rotationEffect(.degrees(tilt))
            .position(
                x: progress * (screen.width + 2 * flyer.width) - flyer.width,
                y: screen.height * flyer.height + bob
            )
    }
}
