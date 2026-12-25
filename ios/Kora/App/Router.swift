import SwiftUI

/// Dónde está el usuario: las pantallas abiertas sobre el Inicio y el menú lateral.
@MainActor
final class Router: ObservableObject {
    enum Route: Equatable {
        /// Tarjetas de una categoría y, si se da, de una sola de sus subcategorías.
        case cards(category: String, subcategory: String? = nil)
        /// Formulario de una tarjeta. Sin `card`, crea una nueva.
        case edit(card: String? = nil, category: String, subcategory: String? = nil)
        case settings

        /// Tiene dónde escribir, y no tarjetas para tocar.
        var isForm: Bool {
            switch self {
            case .cards: return false
            case .edit, .settings: return true
            }
        }
    }

    struct Page: Identifiable {
        let id = UUID()
        var route: Route
    }

    /// Pantallas abiertas, la de más arriba al final. Vacío = Inicio.
    @Published private(set) var pages: [Page] = []
    @Published private(set) var isMenuOpen = false
    /// La galería de temas, encima de todo.
    @Published var isChoosingTheme = false
    /// Falta abrir la galería: espera a que el menú termine de cerrarse.
    private var opensThemesNext = false

    var top: Route? { pages.last?.route }

    func push(_ route: Route) {
        withAnimation(.easeOut(duration: 0.25)) { pages.append(Page(route: route)) }
    }

    func pop() {
        withAnimation(.easeOut(duration: 0.25)) { _ = pages.popLast() }
    }

    /// Cambia lo que muestra la pantalla de arriba sin abrir otra.
    func replaceTop(with route: Route) {
        guard !pages.isEmpty else { return push(route) }
        pages[pages.count - 1].route = route
    }

    /// Va a una pantalla desde el menú: cierra las demás. Sin `route`, vuelve al Inicio.
    func open(_ route: Route?) {
        withAnimation(.easeOut(duration: 0.25)) {
            isMenuOpen = false
            pages = route.map { [Page(route: $0)] } ?? []
        }
    }

    func setMenu(open isOpen: Bool) {
        opensThemesNext = false
        withAnimation(.easeOut(duration: 0.25)) { isMenuOpen = isOpen }
    }

    /// Abre la galería de temas. Desde el menú, recién cuando termina de cerrarse: si las dos cosas pasan a la vez, iOS a
    /// veces no muestra la galería.
    func chooseTheme() {
        if isMenuOpen {
            setMenu(open: false)
            opensThemesNext = true
        } else {
            isChoosingTheme = true
        }
    }

    /// El menú ya salió de la pantalla.
    func menuDidClose() {
        if opensThemesNext { isChoosingTheme = true }
        opensThemesNext = false
    }
}
