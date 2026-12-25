import SwiftUI

/// Botón grande de juguete: color del tema, contorno crema y una sombra dura que se aplasta al presionarlo.
struct ToyButton: View {
    let title: String
    /// Usa el segundo color del tema.
    var isSecondary = false
    let action: () -> Void
    @Environment(\.theme) private var theme

    var body: some View {
        Button(title, action: action)
            .buttonStyle(ToyButtonStyle(
                color: Color(isSecondary ? theme.palette.secondary : theme.palette.primary),
                shadow: Color(isSecondary ? theme.palette.secondaryShadow : theme.palette.primaryShadow)
            ))
    }
}

private struct ToyButtonStyle: ButtonStyle {
    let color: Color
    let shadow: Color

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .koraFont(19, weight: 700)
            .foregroundStyle(Color.cream)
            .padding(.horizontal, 24)
            .padding(.vertical, 12)
            .frame(maxWidth: .infinity)
            .background(color, in: Capsule())
            .overlay { Capsule().strokeBorder(Color.cream, lineWidth: 3) }
            .offset(y: configuration.isPressed ? 4 : 0)
            .background { Capsule().fill(shadow).offset(y: 5) }
            .padding(.bottom, 5)
    }
}

/// Botón redondeado de un color plano.
struct PillButtonStyle: ButtonStyle {
    var color = Color.tangerine
    var text = Color.white

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .koraFont(15, weight: 700)
            .foregroundStyle(text)
            .padding(.horizontal, 16)
            .padding(.vertical, 9)
            .background(color, in: Capsule())
            .opacity(configuration.isPressed ? 0.7 : 1)
    }
}

extension PillButtonStyle {
    /// Para las acciones menos importantes.
    static let quiet = PillButtonStyle(color: Color(0x3B2B58), text: .ink)
}

extension View {
    /// Toque que también vale si el dedo se queda apretando, como hacen muchos niños: `onTapGesture` lo descarta a los
    /// 0,75 segundos.
    func onPress(perform action: @escaping () -> Void) -> some View {
        gesture(
            TapGesture()
                .exclusively(before: LongPressGesture(minimumDuration: 0.75, maximumDistance: 45))
                .onEnded { _ in action() }
        )
    }
}

/// Botón de la barra de arriba.
struct BarButton: View {
    let symbol: String
    let label: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Image(systemName: symbol)
                .font(.system(size: 20, weight: .bold))
                .foregroundStyle(.white)
                .frame(width: 44, height: 44)
                .contentShape(Rectangle())
        }
        .accessibilityLabel(label)
    }
}

/// Ficha para elegir una opción entre varias.
struct Chip: View {
    let title: String
    let isSelected: Bool
    let action: () -> Void
    @Environment(\.theme) private var theme

    var body: some View {
        Button(action: action) {
            Text(title)
                .koraFont(14, weight: 700, .system)
                .lineLimit(1)
                .foregroundStyle(isSelected ? theme.onAccent : Color.ink.opacity(0.75))
                .padding(.horizontal, 14)
                .padding(.vertical, 9)
                .background(isSelected ? theme.accent : Color.chip, in: Capsule())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(isSelected ? [.isSelected] : [])
    }
}

/// Fila de fichas que se desliza hacia el lado. Mantiene a la vista la elegida.
struct ChipRow: View {
    struct Choice: Identifiable {
        let id: String
        let title: String
    }

    let choices: [Choice]
    let selection: String
    /// Espacio a los lados. La fila pasa por encima de él al deslizarse.
    var margin: CGFloat = 0
    /// Si se da, agrega al final la ficha "Nueva".
    var create: (() -> Void)?
    let select: (String) -> Void

    var body: some View {
        ScrollViewReader { row in
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(choices) { choice in
                        Chip(title: choice.title, isSelected: choice.id == selection) { select(choice.id) }
                    }
                    if let create { Chip(title: "➕ Nueva", isSelected: false, action: create) }
                }
                .padding(.horizontal, margin)
            }
            .onAppear { row.scrollTo(selection, anchor: .center) }
            .onChange(of: selection) { choice in
                withAnimation { row.scrollTo(choice, anchor: .center) }
            }
        }
    }
}
