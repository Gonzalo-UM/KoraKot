import SwiftUI

/// Muestras de los bordes que ofrece el tema.
struct FrameSwatches: View {
    let selection: String
    let select: (String) -> Void
    @Environment(\.theme) private var theme

    var body: some View {
        SwatchRow {
            Swatch(name: "Sin borde", size: CGSize(width: 70, height: 50), isSelected: selection == CardFrame.none) {
                select(CardFrame.none)
            } sample: {
                EmptySample()
            }
            ForEach(theme.frames.compactMap(CardFrame.named)) { frame in
                Swatch(
                    name: frame.name, size: CGSize(width: 70, height: 50), isSelected: theme.frame(selection) == frame.id
                ) {
                    select(frame.id)
                } sample: {
                    Color.white
                        .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                        .overlay { FrameArt(frame: frame, corner: 16) }
                }
            }
        }
    }
}

/// Muestras de los fondos de tarjeta que ofrece el tema.
struct BackgroundSwatches: View {
    let selection: String
    let select: (String) -> Void
    @Environment(\.theme) private var theme

    var body: some View {
        SwatchRow {
            Swatch(name: "Sin fondo", size: CGSize(width: 66, height: 46), isSelected: selection == CardBackground.none) {
                select(CardBackground.none)
            } sample: {
                EmptySample()
            }
            ForEach(theme.backgrounds.compactMap(CardBackground.named)) { background in
                Swatch(
                    name: background.name, size: CGSize(width: 66, height: 46),
                    isSelected: theme.background(selection) == background.id
                ) {
                    select(background.id)
                } sample: {
                    CardBackdrop(color: 0xFFFFFF, background: background.id)
                        .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                }
            }
        }
    }
}

private struct SwatchRow<Content: View>: View {
    @ViewBuilder let content: Content

    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 12) { content }.padding(4)
        }
    }
}

private struct EmptySample: View {
    var body: some View {
        RoundedRectangle(cornerRadius: 14, style: .continuous)
            .fill(.white)
            .overlay { Text("—").koraFont(16, weight: 700, .system).foregroundStyle(Color.cardBody) }
    }
}

/// Una muestra con su nombre debajo.
struct Swatch<Sample: View>: View {
    let name: String
    let size: CGSize
    let isSelected: Bool
    let select: () -> Void
    @ViewBuilder let sample: Sample
    @Environment(\.theme) private var theme

    var body: some View {
        Button(action: select) {
            VStack(spacing: 5) {
                sample
                    .frame(width: size.width, height: size.height)
                    .overlay {
                        RoundedRectangle(cornerRadius: 16, style: .continuous)
                            .strokeBorder(isSelected ? theme.accent : .clear, lineWidth: 3)
                            .padding(-3)
                    }
                Text(name)
                    .koraFont(11, weight: 700, .system)
                    .foregroundStyle(Color.ink.opacity(isSelected ? 1 : 0.65))
                    .multilineTextAlignment(.center)
                    .frame(width: size.width + 6)
            }
        }
        .buttonStyle(.plain)
        .accessibilityLabel(name)
        .accessibilityAddTraits(isSelected ? [.isSelected] : [])
    }
}

/// Los colores de la paleta y, al final, uno propio.
struct ColorPalette: View {
    let selection: String
    /// Muestra los tonos vivos, los que se usan en el logo.
    var isVivid = false
    let select: (String) -> Void
    @Environment(\.theme) private var theme

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 8) {
                ForEach(CardColor.all) { color in
                    Button { select(color.id) } label: {
                        Circle()
                            .fill(Color(color.vivid))
                            .overlay { Circle().strokeBorder(selection == color.id ? theme.accent : .white, lineWidth: 3) }
                            .frame(maxWidth: 40)
                            .aspectRatio(1, contentMode: .fit)
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(color.id.capitalized)
                    .accessibilityAddTraits(selection == color.id ? [.isSelected] : [])
                }
            }
            ColorPicker(selection: custom, supportsOpacity: false) {
                Text(selection.hasPrefix("#") ? "Color propio: \(selection)" : "Elegir otro color")
                    .koraFont(14, weight: 700, .system)
                    .foregroundStyle(Color.ink)
            }
        }
    }

    private var custom: Binding<Color> {
        Binding(
            get: { Color(isVivid ? CardColor.vivid(selection) : CardColor.card(selection)) },
            set: { select(UInt32($0).hexColor) }
        )
    }
}
