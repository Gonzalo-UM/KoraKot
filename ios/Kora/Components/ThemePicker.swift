import SwiftUI

/// Botón de la barra de arriba que abre la galería de temas. Muestra el dibujo del que está puesto.
struct ThemesButton: View {
    @EnvironmentObject private var router: Router
    @Environment(\.theme) private var theme

    var body: some View {
        Button { router.show(.themes) } label: {
            HStack(spacing: 8) {
                Image(art: theme.preview)
                    .resizable()
                    .scaledToFill()
                    .frame(width: 34, height: 34)
                    .clipShape(Circle())
                    .overlay { Circle().strokeBorder(.white, lineWidth: 2) }
                    .accessibilityHidden(true)
                Text("Temas").koraFont(16, weight: 700).foregroundStyle(.white)
            }
            .padding(.leading, 4)
            .padding(.trailing, 14)
            .frame(height: 42)
            .background(.white.opacity(0.18), in: Capsule())
            .contentShape(Capsule())
        }
        .buttonStyle(.plain)
    }
}

/// Galería con el dibujo de cada tema. Tocar uno lo pone y cierra la galería.
///
/// Es una capa de `MainView`, como el menú. Con `.sheet`, iOS a veces no la mostraba.
struct ThemeGallery: View {
    @EnvironmentObject private var model: UserModel
    @EnvironmentObject private var router: Router
    @Environment(\.theme) private var theme
    @Environment(\.verticalSizeClass) private var height
    /// Cuánto la ha bajado el dedo. Si se suelta antes de cerrarla, vuelve a su lugar.
    @GestureState(resetTransaction: Transaction(animation: .easeOut(duration: 0.25))) private var pulled: CGFloat = 0

    var body: some View {
        ViewThatFits(in: .vertical) {
            // A la vez que el toque de las miniaturas: así sigue al dedo desde el principio
            panel { themes.simultaneousGesture(pullDown) }
            // Donde no caben todos, como con la letra grande, se deslizan
            panel { ScrollView { themes } }
        }
        .frame(maxWidth: 880)
        .padding(.top, 8)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottom)
        .offset(y: pulled)
        .accessibilityAction(.escape) { router.show(nil) }
    }

    private func panel<Content: View>(@ViewBuilder content: () -> Content) -> some View {
        VStack(spacing: 10) {
            VStack(spacing: 2) {
                Capsule().fill(Color.ink.opacity(0.35)).frame(width: 36, height: 5)
                SheetTitle(text: "Elige un tema") { router.show(nil) }
            }
            .contentShape(Rectangle())
            .gesture(pullDown)
            content()
        }
        .padding(.top, 8)
        .padding(.horizontal, 20)
        .background {
            UnevenRoundedRectangle(topLeadingRadius: 28, topTrailingRadius: 28)
                .fill(theme.night)
                .ignoresSafeArea(edges: [.horizontal, .bottom])
        }
    }

    private var themes: some View {
        // Tres por fila en el iPhone y siete en el iPad. Con el iPhone de lado, más chicos para que quepan en dos filas
        ThumbnailGrid(minimum: height == .compact ? 79 : 100) {
            ForEach(KoraTheme.all) { choice in
                Thumbnail(image: choice.preview, name: choice.name, isSelected: choice.id == theme.id) {
                    if choice.id != theme.id { model.settings.use(choice) }
                    router.show(nil)
                }
            }
        }
        .padding(.bottom, 12)
        .contentShape(Rectangle())
    }

    private var pullDown: some Gesture {
        DragGesture(minimumDistance: 15, coordinateSpace: .global)
            .updating($pulled) { drag, pulled, _ in pulled = max(drag.translation.height, 0) }
            .onEnded { drag in
                if drag.translation.height > 80 { router.show(nil) }
            }
    }
}

/// Miniaturas del mismo ancho, en filas: todas las que quepan con al menos `minimum`.
struct ThumbnailGrid: Layout {
    var minimum: CGFloat = 94
    private static let spacing: CGFloat = 12

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        // Para medir, SwiftUI también prueba sin ancho y con uno infinito
        let width = min(proposal.width ?? 320, 2000)
        let rows = arrange(subviews, in: width).rows
        return CGSize(width: width, height: rows.reduce(0, +) + Self.spacing * CGFloat(max(rows.count - 1, 0)))
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        let grid = arrange(subviews, in: bounds.width)
        var top = bounds.minY
        for (row, height) in grid.rows.enumerated() {
            for column in 0..<grid.columns where row * grid.columns + column < subviews.count {
                subviews[row * grid.columns + column].place(
                    at: CGPoint(x: bounds.minX + CGFloat(column) * (grid.side + Self.spacing), y: top),
                    proposal: ProposedViewSize(width: grid.side, height: nil)
                )
            }
            top += height + Self.spacing
        }
    }

    /// Cuántas van por fila, el ancho de cada una y el alto de cada fila.
    private func arrange(_ subviews: Subviews, in width: CGFloat) -> (columns: Int, side: CGFloat, rows: [CGFloat]) {
        let columns = max(Int((width + Self.spacing) / (minimum + Self.spacing)), 1)
        let side = max((width - Self.spacing * CGFloat(columns - 1)) / CGFloat(columns), 0)
        let heights = subviews.map { $0.sizeThatFits(ProposedViewSize(width: side, height: nil)).height }
        let rows = stride(from: 0, to: heights.count, by: columns).map { first in
            heights[first..<min(first + columns, heights.count)].max() ?? 0
        }
        return (columns, side, rows)
    }
}

/// Miniatura de un tema o de un fondo, con su nombre debajo.
struct Thumbnail: View {
    let image: String
    let name: String
    let isSelected: Bool
    let select: () -> Void
    @Environment(\.theme) private var theme

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 18, style: .continuous)
        VStack(spacing: 5) {
            Color.clear
                .aspectRatio(1.4, contentMode: .fit)
                .overlay { Image(art: image).resizable().scaledToFill() }
                .clipShape(shape)
                .overlay {
                    shape.strokeBorder(isSelected ? theme.accent : .white.opacity(0.25), lineWidth: isSelected ? 4 : 1)
                }
            Text(name)
                .koraFont(14, weight: 700, .system)
                .foregroundStyle(isSelected ? theme.accentSoft : Color.ink.opacity(0.8))
                .multilineTextAlignment(.center)
        }
        .contentShape(Rectangle())
        // Sin `Button`, por lo mismo que en `IconGrid`: al deslizar la galería con el dedo encima, también se apretaría
        .onPress(perform: select)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(name)
        .accessibilityAddTraits(isSelected ? [.isButton, .isSelected] : [.isButton])
        .accessibilityAction { select() }
    }
}
