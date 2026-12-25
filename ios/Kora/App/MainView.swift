import SwiftUI

/// La app de un usuario, por capas: el fondo ilustrado, las pantallas, las plantas del frente, la barra de frases y el
/// menú.
struct MainView: View {
    @ObservedObject var model: UserModel
    let signOut: () -> Void

    @StateObject private var router = Router()
    /// Categorías desplegadas en el menú. Se recuerdan mientras la app esté abierta.
    @State private var openCategories: Set<String> = []
    @Environment(\.scenePhase) private var scenePhase
    @Environment(\.accessibilityReduceMotion) private var reducesMotion

    private var isActive: Bool { scenePhase == .active }

    var body: some View {
        ZStack {
            SceneBackground(scene: model.settings.scene)
            pages.accessibilityHidden(router.isMenuOpen)
            Foreground()
            if showsPhrase {
                PhraseBar()
                    .padding(.bottom, 10)
                    .frame(maxHeight: .infinity, alignment: .bottom)
                    .transition(.opacity)
                    .accessibilityHidden(router.isMenuOpen)
            }
            if router.isMenuOpen {
                Color.black.opacity(0.5)
                    .ignoresSafeArea()
                    .onTapGesture { router.setMenu(open: false) }
                    .accessibilityHidden(true)
                MenuDrawer(openCategories: $openCategories, signOut: signOut)
                    .transition(reducesMotion ? .opacity : .move(edge: .leading))
            }
        }
        .environment(\.theme, .named(model.settings.theme))
        .environment(\.isAnimated, model.settings.animations && !reducesMotion && isActive && !router.isMenuOpen)
        .environmentObject(model)
        .environmentObject(router)
        // Se repite con cada cambio y cada vez que se vuelve a la app
        .task(id: [isActive ? 1 : 0, model.changes]) {
            if isActive { await model.keepInSync() }
        }
    }

    /// El Inicio y las pantallas abiertas encima. Solo se ve la de más arriba; las otras conservan su estado.
    private var pages: some View {
        ZStack {
            HomeScreen().modifier(PageVisibility(isOnTop: router.pages.isEmpty))
            ForEach(router.pages) { page in
                screen(for: page.route)
                    .modifier(PageVisibility(isOnTop: page.id == router.pages.last?.id))
                    .transition(reducesMotion ? .opacity : .move(edge: .trailing).combined(with: .opacity))
            }
        }
    }

    @ViewBuilder
    private func screen(for route: Router.Route) -> some View {
        switch route {
        case .cards(let category, let subcategory):
            CardsScreen(categoryID: category, subcategoryID: subcategory)
        case .edit(let card, let category, let subcategory):
            CardEditScreen(card: model.draft(of: card, category: category, subcategory: subcategory))
        case .settings:
            SettingsScreen()
        }
    }

    /// La barra de frases sale en las pantallas donde hay tarjetas para tocar.
    private var showsPhrase: Bool {
        guard !model.phrase.isEmpty else { return false }
        switch router.top {
        case nil, .cards: return true
        case .edit, .settings: return false
        }
    }
}

private struct PageVisibility: ViewModifier {
    let isOnTop: Bool
    @Environment(\.isAnimated) private var isAnimated

    func body(content: Content) -> some View {
        content
            .environment(\.isAnimated, isAnimated && isOnTop)
            .opacity(isOnTop ? 1 : 0)
            .allowsHitTesting(isOnTop)
            .accessibilityHidden(!isOnTop)
    }
}
