import Foundation

/// Todas las tarjetas del usuario y cómo están ordenadas.
struct CardLibrary: Equatable, Sendable {
    var categories: [CardCategory] = []
    var subcategories: [CardSubcategory] = []
    var cards: [Card] = []

    func card(_ id: String) -> Card? {
        cards.first { $0.id == id }
    }

    /// La categoría pedida; "Todo" si es la general o si ya no existe.
    func category(_ id: String) -> CardCategory {
        categories.first { $0.id == id } ?? .all
    }

    /// Subcategoría de una tarjeta; "Otras" si no tiene o si la suya ya no existe.
    func subcategoryID(of card: Card) -> String {
        guard let id = card.subcategoryID,
              subcategories.contains(where: { $0.id == id && $0.categoryID == card.categoryID })
        else { return CardSubcategory.othersID }
        return id
    }

    /// Subcategorías de una categoría, más "Otras" si no tiene ninguna o le quedan tarjetas sueltas.
    func subcategories(in categoryID: String) -> [CardSubcategory] {
        let own = subcategories.filter { $0.categoryID == categoryID }
        let hasLooseCards = cards.contains {
            $0.categoryID == categoryID && subcategoryID(of: $0) == CardSubcategory.othersID
        }
        return own.isEmpty || hasLooseCards ? [.others(in: categoryID)] + own : own
    }

    /// Tarjetas de una categoría ("Todo" = todas) y, si se pide, de una sola subcategoría.
    func cards(in categoryID: String, subcategoryID: String? = nil) -> [Card] {
        cards.filter { card in
            let inCategory = categoryID == CardCategory.all.id || card.categoryID == categoryID
            return inCategory && (subcategoryID == nil || self.subcategoryID(of: card) == subcategoryID)
        }
    }
}

// MARK: - Documentos de Firestore

extension CardLibrary {
    /// `image` entrega la foto guardada de una tarjeta.
    init(categories: [FirestoreDocument], cards: [FirestoreDocument], image: (String) -> String) {
        self.init(
            categories: categories
                .map { CardCategory(id: $0.id, name: $0.fields.text("name"), icon: $0.fields.text("icon")) }
                .sorted { $0.name.localizedCaseInsensitiveCompare($1.name) == .orderedAscending },
            subcategories: categories.flatMap { Self.subcategories(of: $0) },
            cards: cards.map { document in
                let fields = document.fields
                return Card(
                    id: document.id,
                    title: fields.text("title"),
                    details: fields.text("description"),
                    image: image(document.id),
                    categoryID: fields.optionalText("categoryId") ?? CardCategory.all.id,
                    subcategoryID: fields.optionalText("subcategoryId"),
                    color: fields.optionalText("color"),
                    background: fields.optionalText("background"),
                    font: fields.optionalText("fontFamily"),
                    design: fields.optionalText("design"),
                    frame: fields.optionalText("frame")
                )
            }
        )
    }

    /// Las subcategorías van como JSON en un campo de texto de su categoría, así la app web no se ve afectada.
    private struct StoredSubcategory: Codable {
        let id: String
        let name: String
        var icon: String?
    }

    static func subcategories(of category: FirestoreDocument) -> [CardSubcategory] {
        let json = Data(category.fields.text("subcategories").utf8)
        return ((try? JSONDecoder().decode([StoredSubcategory].self, from: json)) ?? []).map {
            CardSubcategory(id: $0.id, name: $0.name, categoryID: category.id, icon: $0.icon ?? "")
        }
    }

    static func encode(_ subcategories: [CardSubcategory]) -> String {
        let stored = subcategories.map { StoredSubcategory(id: $0.id, name: $0.name, icon: $0.icon.isEmpty ? nil : $0.icon) }
        return (try? JSONEncoder().encode(stored)).map { String(decoding: $0, as: UTF8.self) } ?? "[]"
    }
}
