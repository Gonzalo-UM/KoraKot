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
    private var isAnimated: Bool { model.settings.animations && !reducesMotion && isActive && !router.isMenuOpen }

    var body: some View {
        ZStack {
            SceneBackground(scene: model.settings.scene)
            pages.hiddenFromAccessibility(router.isMenuOpen)
            Foreground()
            if showsPhrase {
                PhraseBar()
                    .padding(.bottom, 10)
                    .frame(maxHeight: .infinity, alignment: .bottom)
                    .transition(.opacity)
                    .hiddenFromAccessibility(router.isMenuOpen)
            }
            if router.isMenuOpen {
                // El menú se cierra tocando aquí o deslizando hacia la izquierda. Puesto en el menú, ese gesto
                // competiría con su desplazamiento
                Color.black.opacity(0.5)
                    .ignoresSafeArea()
                    .onTapGesture { router.setMenu(open: false) }
                    .gesture(DragGesture(minimumDistance: 15).onEnded { drag in
                        if drag.translation.width < -50 { router.setMenu(open: false) }
                    })
                    .accessibilityHidden(true)
                MenuDrawer(openCategories: $openCategories, signOut: signOut)
                    .transition(reducesMotion ? .opacity : .move(edge: .leading))
            }
        }
        .environment(\.theme, .named(model.settings.theme))
        .environment(\.isAnimated, isAnimated)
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
            layer(HomeScreen(), isOnTop: router.pages.isEmpty)
            ForEach(router.pages) { page in
                layer(screen(for: page.route), isOnTop: page.id == router.pages.last?.id)
                    .transition(reducesMotion ? .opacity : .move(edge: .trailing).combined(with: .opacity))
            }
        }
    }

    @ViewBuilder
    private func layer<Content: View>(_ content: Content, isOnTop: Bool) -> some View {
        if PageVariant.current == 3 {
            PageHost(isOnTop: isOnTop, isReadable: !router.isMenuOpen, content: withValues(content, isOnTop: isOnTop))
                .ignoresSafeArea()
        } else {
            content.modifier(PageVisibility(isOnTop: isOnTop))
        }
    }

    /// Lo que una pantalla toma de las de afuera. No le llega solo: tiene su propio controlador.
    private func withValues<Content: View>(_ content: Content, isOnTop: Bool) -> some View {
        content
            .environment(\.theme, .named(model.settings.theme))
            .environment(\.isAnimated, isAnimated && isOnTop)
            .environmentObject(model)
            .environmentObject(router)
            .dynamicTypeSize(...DynamicTypeSize.xxLarge)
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
            .hiddenFromAccessibility(!isOnTop)
    }
}

private extension View {
    /// Esconde toda una pantalla de VoiceOver y de Control por Botón. Necesita su propio contenedor: sin él, el
    /// `false` llega a cada elemento y vuelve a mostrar lo que la pantalla esconde por dentro.
    @ViewBuilder
    func hiddenFromAccessibility(_ isHidden: Bool) -> some View {
        switch PageVariant.current {
        case 1:
            if #available(iOS 18.0, *) { accessibilityHidden(true, isEnabled: isHidden) } else { self }
        case 2, 3:
            self
        case 4:
            accessibilityElement(children: isHidden ? .ignore : .contain).accessibilityHidden(isHidden)
        case 6:
            if #available(iOS 17.0, *) {
                accessibilityElement(children: .contain).contentShape(.accessibility, Rectangle()).accessibilityHidden(isHidden)
            } else {
                self
            }
        default:
            accessibilityElement(children: .contain).accessibilityHidden(isHidden)
        }
    }
}
