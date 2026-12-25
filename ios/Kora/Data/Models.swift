import Foundation

/// Tarjeta con una palabra. Vive en Firestore, con los mismos campos que usan Android y la app web.
struct Card: Identifiable, Equatable, Sendable {
    var id = ""
    var title = ""
    var details = ""
    /// Foto como data URL (`data:image/jpeg;base64,…`); vacío si no tiene.
    var image = ""
    var categoryID = CardCategory.all.id
    var subcategoryID: String?
    // Apariencia propia; `nil` = la de Configuración
    var color: String?
    var background: String?
    var font: String?
    var design: String?
    var frame: String?
}

struct CardCategory: Identifiable, Equatable, Sendable {
    /// "Todo" muestra todas las tarjetas. Usa el id de las tarjetas sin categoría, así también se ven aquí.
    static let all = CardCategory(id: "default", name: "Todo")

    var id: String
    var name: String
    /// Emoji elegido por el usuario; vacío = el de siempre.
    var icon = ""

    var shownIcon: String {
        if !icon.isEmpty { return icon }
        return id == Self.all.id ? "🌈" : "📁"
    }
}

struct CardSubcategory: Identifiable, Equatable, Sendable {
    /// Reúne las tarjetas que no tienen subcategoría.
    static let othersID = "default"

    var id: String
    var name: String
    var categoryID: String
    var icon = ""

    var shownIcon: String { icon.isEmpty ? "🏷️" : icon }

    static func others(in categoryID: String) -> CardSubcategory {
        CardSubcategory(id: othersID, name: "Otras", categoryID: categoryID)
    }
}
