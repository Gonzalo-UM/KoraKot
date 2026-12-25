import SwiftUI

/// Las tarjetas de una categoría. Arriba se cambia de categoría y de subcategoría sin volver al menú.
struct CardsScreen: View {
    let categoryID: String
    /// `nil` = las de todas sus subcategorías.
    let subcategoryID: String?

    @EnvironmentObject private var model: UserModel
    @EnvironmentObject private var router: Router
    @State private var cardToDelete: Card?

    /// Id de la ficha "Todas" en la fila de subcategorías.
    private static let everySubcategory = ""

    var body: some View {
        KoraScreen(title: title, back: { router.pop() }) {
            VStack(spacing: 8) {
                if let library = model.library {
                    categoryChips(library)
                    subcategoryChips(library)
                    cards(library.cards(in: categoryID, subcategoryID: selectedSubcategory))
                } else if let error = model.loadError {
                    LoadError(message: error) { Task { await model.sync() } }
                } else {
                    ProgressView().frame(maxHeight: .infinity)
                }
            }
            .padding(.top, 10)
        } actions: {
            BarButton(symbol: "plus", label: "Nueva tarjeta") {
                router.push(.edit(category: categoryID, subcategory: selectedSubcategory))
            }
            BarButton(
                symbol: isGrid ? "list.bullet" : "square.grid.2x2.fill",
                label: isGrid ? "Ver en lista" : "Ver en cuadrícula"
            ) {
                model.toggleGrid(categoryID)
            }
        }
        // "¡A jugar!" continuará en esta categoría
        .task(id: categoryID) { model.settings.lastCategoryID = categoryID }
        .alert("¿Eliminar la tarjeta?", isPresented: $cardToDelete.isPresent(), presenting: cardToDelete) { card in
            Button("Eliminar", role: .destructive) { Task { await model.delete(card) } }
            Button("Cancelar", role: .cancel) {}
        } message: { card in
            Text("¿Seguro que quieres eliminar “\(card.title)”? Esta acción no se puede deshacer. 🧹")
        }
    }

    private var title: String {
        let category = model.library?.category(categoryID) ?? .all
        return "\(category.shownIcon) \(category.name)"
    }

    private var isGrid: Bool { model.gridCategories.contains(categoryID) }

    private var subcategories: [CardSubcategory] {
        categoryID == CardCategory.all.id ? [] : model.library?.subcategories(in: categoryID) ?? []
    }

    /// La elegida, si todavía existe: "Otras" desaparece al quedarse sin tarjetas.
    private var selectedSubcategory: String? {
        subcategories.contains { $0.id == subcategoryID } ? subcategoryID : nil
    }

    private func categoryChips(_ library: CardLibrary) -> some View {
        let choices = ([CardCategory.all] + library.categories).map {
            ChipRow.Choice(id: $0.id, title: "\($0.shownIcon) \($0.name)")
        }
        return ChipRow(choices: choices, selection: categoryID, margin: 12) { id in
            if id != categoryID { router.replaceTop(with: .cards(category: id)) }
        }
    }

    @ViewBuilder
    private func subcategoryChips(_ library: CardLibrary) -> some View {
        // Si solo está "Otras", no hay nada que elegir
        if subcategories.contains(where: { $0.id != CardSubcategory.othersID }) {
            let choices = subcategories.map { ChipRow.Choice(id: $0.id, title: "\($0.shownIcon) \($0.name)") }
            ChipRow(
                choices: [ChipRow.Choice(id: Self.everySubcategory, title: "Todas")] + choices,
                selection: selectedSubcategory ?? Self.everySubcategory, margin: 12
            ) { id in
                let subcategory = id == Self.everySubcategory ? nil : id
                router.replaceTop(with: .cards(category: categoryID, subcategory: subcategory))
            }
        }
    }

    @ViewBuilder
    private func cards(_ cards: [Card]) -> some View {
        if cards.isEmpty {
            Text("Todavía no hay tarjetas aquí.\n¡Crea la primera! ✨")
                .koraFont(16, weight: 700, .system)
                .foregroundStyle(Color.ink.opacity(0.75))
                .multilineTextAlignment(.center)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
        } else {
            GeometryReader { space in
                ScrollView {
                    Group {
                        if isGrid { grid(cards, width: space.size.width) } else { list(cards, width: space.size.width) }
                    }
                    .padding(.top, 6)
                    // La última se puede subir por encima de las plantas y de la barra de frases
                    .padding(.bottom, 150)
                }
                .refreshable { await model.sync() }
            }
            // Al cambiar de categoría, la lista parte desde arriba
            .id("\(categoryID)/\(selectedSubcategory ?? "")")
        }
    }

    private func grid(_ cards: [Card], width: CGFloat) -> some View {
        let columns = Array(repeating: GridItem(.flexible(), spacing: 14), count: max(2, Int(width / 240)))
        return LazyVGrid(columns: columns, spacing: 14) {
            ForEach(cards) { view(for: $0, design: .square) }
        }
        .padding(.horizontal, 14)
    }

    private func list(_ cards: [Card], width: CGFloat) -> some View {
        LazyVStack(spacing: 16) {
            ForEach(cards) { card in
                let isSquare = CardLook.design(of: card, settings: model.settings) == .square
                view(for: card)
                    // Una cuadrada a todo el ancho no cabría en la pantalla
                    .frame(maxWidth: isSquare ? min(width, 760) / 2 : .infinity)
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .padding(.horizontal, 6)
        .pageWidth()
    }

    private func view(for card: Card, design: CardDesign? = nil) -> some View {
        let actions = CardActions(
            isFavorite: model.favorites.contains(card.id),
            toggleFavorite: { model.toggleFavorite(card) },
            edit: { router.push(.edit(card: card.id, category: categoryID)) },
            delete: { cardToDelete = card }
        )
        return CardView(card: card, settings: model.settings, design: design, actions: actions) { model.say(card) }
    }
}

/// Aviso de que no se pudieron cargar las tarjetas.
private struct LoadError: View {
    let message: String
    let retry: () -> Void

    var body: some View {
        VStack(spacing: 10) {
            Text("📡").font(.system(size: 40)).accessibilityHidden(true)
            Text(message).koraFont(16, weight: 700, .system).foregroundStyle(Color.ink).multilineTextAlignment(.center)
            Button("Reintentar", action: retry).buttonStyle(PillButtonStyle())
        }
        .padding(24)
        .frame(maxHeight: .infinity)
    }
}
