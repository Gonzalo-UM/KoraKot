import SwiftUI

/// La app de un usuario, por capas: el fondo ilustrado, las pantallas, las plantas del frente, la barra de frases y,
/// encima de todo, el menú o la galería de temas.
struct MainView: View {
    @ObservedObject var model: UserModel
    let signOut: () -> Void

    @StateObject private var router = Router()
    /// Categorías desplegadas en el menú. Se recuerdan mientras la app esté abierta.
    @State private var openCategories: Set<String> = []
    @Environment(\.scenePhase) private var scenePhase
    @Environment(\.accessibilityReduceMotion) private var reducesMotion

    private var isActive: Bool { scenePhase == .active }
    private var isAnimated: Bool { model.settings.animations && !reducesMotion && isActive && router.layer == nil }

    var body: some View {
        ZStack {
            SceneBackground(scene: model.settings.scene)
            pages
            Foreground()
            if showsPhrase {
                PhraseBar()
                    .padding(.bottom, 10)
                    .frame(maxHeight: .infinity, alignment: .bottom)
                    .transition(.opacity)
            }
            if router.layer != nil {
                // Tocando aquí se cierra lo que esté encima, y también deslizando: el menú hacia la izquierda y la
                // galería hacia abajo. Puesto en el menú, ese gesto competiría con su desplazamiento
                Color.black.opacity(0.5)
                    .ignoresSafeArea()
                    .onTapGesture { router.show(nil) }
                    .gesture(DragGesture(minimumDistance: 15).onEnded { drag in
                        let isClosing = router.layer == .menu ? drag.translation.width < -50 : drag.translation.height > 50
                        if isClosing { router.show(nil) }
                    })
                    .accessibilityHidden(true)
            }
            if router.layer == .menu {
                MenuDrawer(openCategories: $openCategories, signOut: signOut)
                    .transition(reducesMotion ? .opacity : .move(edge: .leading))
            }
            if router.layer == .themes {
                ThemeGallery()
                    .transition(reducesMotion ? .opacity : .move(edge: .bottom))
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
                layer(screen(for: page.route), isOnTop: page.id == router.pages.last?.id, usesKeyboard: page.route.isForm)
                    .transition(reducesMotion ? .opacity : .move(edge: .trailing).combined(with: .opacity))
            }
        }
    }

    private func layer<Content: View>(_ content: Content, isOnTop: Bool, usesKeyboard: Bool = false) -> some View {
        // Lo que una pantalla toma de las de afuera no le llega solo, porque tiene su propio controlador
        let page = content
            .environment(\.theme, .named(model.settings.theme))
            .environment(\.isAnimated, isAnimated && isOnTop)
            .environmentObject(model)
            .environmentObject(router)
            .limitedTextSize()
        return PageHost(isOnTop: isOnTop, isReadable: router.layer == nil, usesKeyboard: usesKeyboard, content: page)
            .ignoresSafeArea()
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

    /// La barra de frases sale en las pantallas donde hay tarjetas para tocar. Con algo encima no: VoiceOver la leería.
    private var showsPhrase: Bool {
        !model.phrase.isEmpty && router.layer == nil && router.top?.isForm != true
    }
}
