import SwiftUI

enum TopBar {
    static let height: CGFloat = 58
}

/// Pantalla con la barra de arriba (menú, volver, título y acciones). El contenido se recorta bajo la barra,
/// así nada la tapa al desplazarse.
struct KoraScreen<Content: View, Actions: View>: View {
    private let title: String
    private let hasMenu: Bool
    private let back: (() -> Void)?
    private let content: Content
    private let actions: Actions

    @Environment(\.theme) private var theme
    @EnvironmentObject private var router: Router

    init(
        title: String, hasMenu: Bool = true, back: (() -> Void)? = nil,
        @ViewBuilder content: () -> Content, @ViewBuilder actions: () -> Actions
    ) {
        self.title = title
        self.hasMenu = hasMenu
        self.back = back
        self.content = content()
        self.actions = actions()
    }

    var body: some View {
        if PageVariant.current == 5 { page } else { page.accessibilityAction(.escape) { back?() } }
    }

    private var page: some View {
        VStack(spacing: 0) {
            bar
            content
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .clipShape(BelowTop())
                .overlay(alignment: .leading) { EdgeSwipe { swipeFromEdge() } }
        }
    }

    private func swipeFromEdge() {
        if let back { back() } else { router.setMenu(open: true) }
    }

    private var bar: some View {
        HStack(spacing: 0) {
            if hasMenu { BarButton(symbol: "line.3.horizontal", label: "Abrir menú") { router.setMenu(open: true) } }
            if let back { BarButton(symbol: "chevron.backward", label: "Volver", action: back) }
            Text(title)
                .koraFont(19, weight: 800)
                .foregroundStyle(.white)
                .lineLimit(1)
                .padding(.leading, 6)
                .accessibilityAddTraits(.isHeader)
            Spacer(minLength: 4)
            actions
        }
        .padding(.horizontal, 10)
        .frame(height: TopBar.height)
        .background {
            theme.topBar
                .clipShape(UnevenRoundedRectangle(bottomLeadingRadius: 26, bottomTrailingRadius: 26))
                .ignoresSafeArea(edges: [.top, .horizontal])
        }
    }
}

extension KoraScreen where Actions == EmptyView {
    init(title: String, hasMenu: Bool = true, back: (() -> Void)? = nil, @ViewBuilder content: () -> Content) {
        self.init(title: title, hasMenu: hasMenu, back: back, content: content, actions: { EmptyView() })
    }
}

/// Franja del borde izquierdo: al deslizar desde ahí se vuelve atrás o, en el Inicio, se abre el menú.
private struct EdgeSwipe: View {
    let action: () -> Void

    var body: some View {
        Color.clear
            .frame(width: 16)
            .contentShape(Rectangle())
            .gesture(DragGesture(minimumDistance: 15).onEnded { drag in
                if drag.translation.width > 50, abs(drag.translation.height) < drag.translation.width { action() }
            })
            .accessibilityHidden(true)
    }
}

/// Recorta lo que se pasa hacia arriba y deja libres los otros lados.
private struct BelowTop: Shape {
    func path(in rect: CGRect) -> Path {
        Path(CGRect(x: rect.minX - 1000, y: rect.minY, width: rect.width + 2000, height: rect.height + 1000))
    }
}

extension View {
    /// Margen de las listas y formularios, con un ancho cómodo de leer en el iPad.
    func pageWidth() -> some View {
        frame(maxWidth: 760).padding(.horizontal, 12).frame(maxWidth: .infinity)
    }

    /// Recuadro oscuro translúcido, para que el texto se lea sobre el fondo ilustrado.
    func panel(_ color: Color, cornerRadius: CGFloat = 24) -> some View {
        background(color, in: RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
    }
}
