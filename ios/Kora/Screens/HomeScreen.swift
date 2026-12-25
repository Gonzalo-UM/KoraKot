import SwiftUI

/// Inicio. El título con su rama y la pieza del logo están fijos; lo demás se desplaza por encima de ellos.
struct HomeScreen: View {
    @EnvironmentObject private var model: UserModel
    @EnvironmentObject private var router: Router
    @Environment(\.theme) private var theme
    @State private var startled: Double?
    @State private var scrollWatch = ScrollWatch()
    /// Orden de Recientes al llegar al Inicio: si cambiara al tocar una, el toque siguiente caería en otra tarjeta.
    @State private var recentIDs: [String] = []

    var body: some View {
        KoraScreen(title: "Inicio") {
            GeometryReader { space in
                let title = TitleLayout(theme: theme, space: space)
                ZStack(alignment: .topLeading) {
                    LogoStage(color: Color(CardColor.vivid(model.settings.logoColor)))
                        .padding(.bottom, 34)
                        .frame(maxHeight: .infinity, alignment: .bottom)
                    header.padding(.top, TitleLayout.top).frame(maxWidth: .infinity)
                    scrollingContent
                    perchedAnimals.offset(title.animals)
                    groundAnimal.frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomTrailing)
                }
                // Puesta de fondo no cambia el ancho del Inicio, aunque en el iPhone sea más ancha que la pantalla
                .background(alignment: .topLeading) {
                    ArtImage(name: theme.branch.image, width: title.branch.width)
                        .offset(title.branch.origin)
                        // Lo que sube por detrás de la barra no se ve, pero igual taparía el botón del menú
                        .allowsHitTesting(false)
                }
            }
        } actions: {
            ThemesButton()
        }
        .onAppear { recentIDs = model.recents }
        .onChange(of: model.recents) { recents in
            if recentIDs.isEmpty { recentIDs = recents }
        }
        .onChange(of: router.pages.isEmpty) { isOnTop in
            if isOnTop { recentIDs = model.recents }
        }
    }

    // MARK: Lo que está fijo

    private var header: some View {
        VStack(spacing: 18) {
            HStack(spacing: 8) {
                Circle().fill(Color.tangerine).frame(width: 8, height: 8)
                Text(greeting).koraFont(14).foregroundStyle(Color.ink).lineLimit(1)
            }
            .padding(.horizontal, 14)
            .padding(.vertical, 6)
            .panel(theme.panel, cornerRadius: 20)
            HStack(spacing: 0) {
                Text("KORA")
                    .font(KoraFont.baloo.font(size: 56, weight: 800))
                    .tracking(-1)
                    .foregroundStyle(.white)
                    .fixedSize()
                    // Para que se lea también sobre nieve o flores claras
                    .shadow(color: theme.night.opacity(0.95), radius: 5, y: 2)
                    .accessibilityHidden(true)
                // Lugar de los animales de la rama
                Color.clear.frame(width: 80, height: 1)
            }
        }
    }

    private var greeting: String {
        let name = model.settings.userName.trimmingCharacters(in: .whitespaces)
        return name.isEmpty ? "¡Hola! 👋" : "¡Hola, \(name)! 👋"
    }

    private var perchedAnimals: some View {
        Group {
            if let pair = theme.pair {
                PerchedPair(pair: pair, startled: startled)
            } else {
                Owls(startled: startled)
            }
        }
        .fixedSize()
        .contentShape(Rectangle())
        .onTapGesture { startled = Motion.now }
        .accessibilityHidden(true)
    }

    @ViewBuilder
    private var groundAnimal: some View {
        if let walker = theme.walker {
            GroundWalker(walker: walker).padding(.trailing, walker.trailing).padding(.bottom, walker.bottom)
        } else {
            // Junto a las hojas de la esquina, que pasan por delante
            Pudu().padding(.trailing, 84).padding(.bottom, 10)
        }
    }

    // MARK: Lo que se desplaza

    private var scrollingContent: some View {
        ScrollView(showsIndicators: false) {
            VStack(spacing: 12) {
                // Deja libre el lugar del título, que está fijo detrás
                header.hidden()
                introduction
                ToyButton(title: "¡A jugar!") { router.push(.cards(category: lastCategory)) }
                ToyButton(title: "Crear tarjeta", isSecondary: true) {
                    router.push(.edit(category: CardCategory.all.id))
                }
                shortcuts
                // Deja ver la pieza del logo
                Color.clear.frame(height: 290)
                DemoCard()
            }
            .padding(.horizontal, 20)
            .padding(.top, TitleLayout.top)
            // La última tarjeta queda por encima de las plantas y del animal que pasea
            .padding(.bottom, 128)
            .frame(maxWidth: 640)
            .frame(maxWidth: .infinity)
            .background { scrollDetector }
        }
        .coordinateSpace(name: "inicio")
    }

    /// La última categoría abierta; "Todo" si ya no existe.
    private var lastCategory: String {
        model.library?.category(model.settings.lastCategoryID).id ?? CardCategory.all.id
    }

    private var introduction: some View {
        VStack(spacing: 8) {
            Text("Juega, escucha y aprende palabras").koraFont(18, weight: 700).foregroundStyle(Color.ink)
            Text("\(theme.phrase) de palabras. Toca una tarjeta y escúchala en voz alta. 🎧")
                .koraFont(15, .system)
                .foregroundStyle(Color.ink.opacity(0.9))
        }
        .multilineTextAlignment(.center)
        .fixedSize(horizontal: false, vertical: true)
        .padding(.horizontal, 16)
        .padding(.vertical, 12)
        .panel(theme.panel, cornerRadius: 20)
    }

    @ViewBuilder
    private var shortcuts: some View {
        let favorites = model.favoriteCards, recents = model.cards(recentIDs)
        if !favorites.isEmpty { QuickCards(title: "⭐ Favoritas", cards: favorites) { model.say($0) } }
        if !recents.isEmpty { QuickCards(title: "🕘 Recientes", cards: recents) { model.say($0) } }
    }

    /// Los animales de la rama se asustan cada vez que se empieza a desplazar.
    private var scrollDetector: some View {
        GeometryReader { content in
            Color.clear.onChange(of: content.frame(in: .named("inicio")).minY) { _ in
                if scrollWatch.didStart(), Motion.now - (startled ?? 0) > 2.5 { startled = Motion.now }
            }
        }
    }
}

/// Reconoce cuándo comienza un desplazamiento: el primer movimiento después de estar quieto.
private final class ScrollWatch {
    private var lastMove = 0.0

    func didStart() -> Bool {
        let rest = Motion.now - lastMove
        lastMove = Motion.now
        return rest > 0.3
    }
}

/// Dónde van la rama que pasa detrás de "KORA" y los animales posados en ella.
private struct TitleLayout {
    /// Espacio sobre el saludo.
    static let top: CGFloat = 16

    let branch: (width: CGFloat, origin: CGSize)
    let animals: CGSize

    init(theme: KoraTheme, space: GeometryProxy) {
        // Los animales se posan justo a la derecha de "KORA"
        let perch = CGPoint(x: space.size.width / 2 + 46, y: Self.top + 114)
        // En pantallas anchas la rama crece lo necesario para seguir entrando desde el borde izquierdo
        let reach = (perch.x + space.safeAreaInsets.leading) / theme.branch.perch.x
        let width = max(min(max(space.size.width * 1.3, 470), 620), reach)
        let height = width / Art.aspect(theme.branch.image)
        branch = (width, CGSize(width: perch.x - width * theme.branch.perch.x, height: perch.y - height * theme.branch.perch.y))
        // Los búhos miden 59 de alto
        animals = CGSize(width: perch.x + (theme.pair?.offset ?? 4), height: perch.y - (theme.pair?.bigHeight ?? 59))
    }
}

/// Tarjeta de muestra, al final del Inicio.
private struct DemoCard: View {
    @EnvironmentObject private var model: UserModel

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text("PRUEBA UNA TARJETA")
                .koraFont(11, weight: 700)
                .tracking(1.5)
                .foregroundStyle(Color.ink.opacity(0.6))
            Button { model.speak("Gato") } label: { card }.buttonStyle(.plain)
            Text("Toca la tarjeta para escuchar la palabra 🔊")
                .koraFont(12)
                .foregroundStyle(Color.ink.opacity(0.7))
                .frame(maxWidth: .infinity)
        }
        .padding(16)
        .panel(.shelf)
    }

    private var card: some View {
        HStack(spacing: 12) {
            ArtImage(name: "animal_gatita_durmiendo", width: 76)
            VStack(alignment: .leading, spacing: 4) {
                Text("Gato").koraFont(20, weight: 800).foregroundStyle(Color.cardInk)
                Text("Animales")
                    .koraFont(11, weight: 700)
                    .foregroundStyle(Color(0x3B2A52))
                    .padding(.horizontal, 10)
                    .padding(.vertical, 2)
                    .background(Color.sunny, in: Capsule())
                Text("Un animal que dice miau").koraFont(14, weight: 600).foregroundStyle(Color.cardBody)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            SpeakerBadge(size: 40)
        }
        .padding(14)
        .background(.white, in: RoundedRectangle(cornerRadius: 22, style: .continuous))
    }
}
