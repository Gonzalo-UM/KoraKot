import Foundation

/// Tarjetas y categorías del usuario. Todo cambio se guarda primero en el teléfono y queda en cola; `sync` envía
/// la cola en orden y trae lo último de Firestore. Así Kora funciona igual con o sin internet.
actor CardRepository {
    /// Foto de una tarjeta y la versión del documento a la que corresponde.
    private struct SavedImage: Codable {
        var updateTime: String
        var image: String
    }

    /// Lo que se lee de cada tarjeta. La foto pesa mucho: solo se descarga cuando la tarjeta cambió.
    private static let cardFields = [
        "title", "description", "categoryId", "subcategoryId", "color", "background", "fontFamily", "design", "frame",
    ]
    /// Dueño de las categorías que recibe cada usuario nuevo.
    private static let baseOwner = "base"

    private let api: FirestoreAPI
    private let ownerID: String
    private let copies: JSONFolder
    private let images: JSONFolder

    private var pending: [PendingChange]
    /// Fotos ya leídas del teléfono.
    private var loadedImages: [String: SavedImage] = [:]
    /// Cuántos cambios se han hecho; sirve para notar si hubo uno mientras se descargaba.
    private var changeCount = 0
    private var running: Task<Void, Error>?

    init(api: FirestoreAPI, ownerID: String, copies: JSONFolder, images: JSONFolder) {
        self.api = api
        self.ownerID = ownerID
        self.copies = copies
        self.images = images
        pending = copies.read("pending") ?? []
    }

    // MARK: - Lectura

    /// Lo guardado en el teléfono; `nil` si aún no se ha descargado nada.
    func library() -> CardLibrary? {
        guard let categories = documents(.categories), let cards = documents(.cards) else { return nil }
        return CardLibrary(categories: categories, cards: cards) { savedImage($0)?.image ?? "" }
    }

    /// Envía los cambios en cola y descarga lo último. Si falla, lo guardado y la cola quedan como estaban.
    func sync() async throws {
        if let running { return try await running.value }
        let task = Task {
            defer { running = nil }
            try await sendAndDownload()
        }
        running = task
        try await task.value
    }

    private func sendAndDownload() async throws {
        while true {
            try await sendPending()
            let start = changeCount
            async let categories = api.query(.categories, owner: ownerID)
            async let cards = api.query(.cards, owner: ownerID, select: Self.cardFields)
            let (newCategories, newCards) = try await (categories, cards)
            try await downloadImages(of: newCards)
            // Si entretanto se hizo un cambio, lo descargado ya es antiguo: otra vuelta
            guard start == changeCount else { continue }
            copies.write(newCategories, as: FirestoreCollection.categories.rawValue)
            copies.write(newCards, as: FirestoreCollection.cards.rawValue)
            return
        }
    }

    private func sendPending() async throws {
        while let change = pending.first {
            do {
                let updateTime = try await api.send(change)
                // Si se envió una foto, se anota su versión para no volver a descargarla
                if change.fields["image"] != nil, let saved = savedImage(change.id) {
                    keep(SavedImage(updateTime: updateTime, image: saved.image), for: change.id)
                }
            } catch let error as FirestoreError where !error.isTemporary {
                // Ya se había enviado o ya no se puede aplicar: que no bloquee a los demás
            }
            pending.removeFirst()
            copies.write(pending, as: "pending")
        }
    }

    private func downloadImages(of cards: [FirestoreDocument]) async throws {
        let outdated = cards.filter { savedImage($0.id)?.updateTime != $0.updateTime }
        guard !outdated.isEmpty else { return }
        let downloaded = try await api.documents(outdated.map(\.name), select: ["image"])
        // Las que se cambiaron entretanto en el teléfono son más nuevas que las descargadas
        for document in downloaded where !pending.contains(where: { $0.id == document.id }) {
            keep(SavedImage(updateTime: document.updateTime, image: document.fields.text("image")), for: document.id)
        }
    }

    private func savedImage(_ id: String) -> SavedImage? {
        if let image = loadedImages[id] { return image }
        loadedImages[id] = images.read(id)
        return loadedImages[id]
    }

    private func keep(_ image: SavedImage, for id: String) {
        loadedImages[id] = image
        images.write(image, as: id)
    }

    private func documents(_ collection: FirestoreCollection) -> [FirestoreDocument]? {
        copies.read(collection.rawValue)
    }

    // MARK: - Cambios

    private func save(_ change: PendingChange) {
        var documents = self.documents(change.collection) ?? []
        var fields = change.fields
        if change.collection == .cards, let image = fields.removeValue(forKey: "image") {
            keep(SavedImage(updateTime: "", image: image["stringValue"]?.string ?? ""), for: change.id)
        }
        switch change.kind {
        case .create:
            documents.append(FirestoreDocument(name: api.documentName(change.collection, change.id), fields: fields))
        case .update:
            if let index = documents.firstIndex(where: { $0.id == change.id }) {
                documents[index].fields.merge(fields) { _, new in new }
            }
        case .delete:
            documents.removeAll { $0.id == change.id }
            if change.collection == .cards {
                loadedImages[change.id] = nil
                images.delete(change.id)
            }
        }
        copies.write(documents, as: change.collection.rawValue)
        pending.append(change)
        copies.write(pending, as: "pending")
        changeCount += 1
    }

    private func create(_ collection: FirestoreCollection, _ fields: Fields) -> String {
        let letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
        let id = String((0..<20).compactMap { _ in letters.randomElement() })
        let own: Fields = ["ownerId": .text(ownerID)]
        save(PendingChange(kind: .create, collection: collection, id: id, fields: fields.merging(own) { _, new in new }))
        return id
    }

    private func update(_ collection: FirestoreCollection, _ id: String, _ fields: Fields) {
        save(PendingChange(kind: .update, collection: collection, id: id, fields: fields))
    }

    // MARK: Tarjetas

    /// Guarda una tarjeta nueva. Lo que no traiga de apariencia lo toma de Configuración.
    func createCard(_ card: Card, settings: AppSettings) {
        _ = create(.cards, [
            "title": .text(card.title),
            "description": .text(card.details),
            "image": .text(card.image),
            "audioUrl": .text(""),
            "categoryId": .text(card.categoryID),
            "subcategoryId": .text(card.subcategoryID ?? CardSubcategory.othersID),
            "createdAt": .timestamp(.now),
            "color": .text(card.color ?? settings.cardColor),
            "background": .text(card.background ?? settings.cardBackground),
            "fontFamily": .text(card.font ?? settings.cardFont),
            "design": .text(card.design ?? settings.cardDesign),
            "frame": .text(card.frame ?? settings.cardFrame),
            "voiceName": .text(settings.voice),
        ])
    }

    /// Pone estos valores en una tarjeta (con los nombres que tienen en Firestore). Envía solo los que cambian, para no
    /// pisar lo que se haya hecho en otro dispositivo.
    func updateCard(_ id: String, _ values: [String: String]) {
        guard var saved = documents(.cards)?.first(where: { $0.id == id })?.fields else { return }
        saved["image"] = .text(savedImage(id)?.image ?? "")
        let changes = values.filter { saved.text($0.key) != $0.value }
        guard !changes.isEmpty else { return }
        update(.cards, id, changes.mapValues { .text($0) })
    }

    func deleteCard(_ id: String) {
        save(PendingChange(kind: .delete, collection: .cards, id: id))
    }

    // MARK: Categorías

    func createCategory(name: String, icon: String) -> CardCategory {
        var fields: Fields = ["name": .text(name), "createdAt": .timestamp(.now)]
        if !icon.isEmpty { fields["icon"] = .text(icon) }
        return CardCategory(id: create(.categories, fields), name: name, icon: icon)
    }

    func setIcon(_ icon: String, ofCategory id: String) {
        update(.categories, id, ["icon": .text(icon)])
    }

    /// Borra una categoría. Sus tarjetas no se pierden: quedan en "Todo", sin categoría.
    func deleteCategory(_ id: String) {
        for card in cards(where: { $0.categoryID == id }) {
            updateCard(card.id, ["categoryId": CardCategory.all.id, "subcategoryId": CardSubcategory.othersID])
        }
        save(PendingChange(kind: .delete, collection: .categories, id: id))
    }

    func createSubcategory(name: String, icon: String, in categoryID: String) -> CardSubcategory {
        let slug = name.lowercased().split { !($0.isASCII && ($0.isLetter || $0.isNumber)) }.joined(separator: "-")
        let id = "\(slug.isEmpty ? "sub" : slug)-\(UUID().uuidString.prefix(6).lowercased())"
        let created = CardSubcategory(id: id, name: name, categoryID: categoryID, icon: icon)
        changeSubcategories(of: categoryID) { $0.append(created) }
        return created
    }

    func setIcon(_ icon: String, ofSubcategory id: String, in categoryID: String) {
        changeSubcategories(of: categoryID) { list in
            for index in list.indices where list[index].id == id { list[index].icon = icon }
        }
    }

    /// Borra una subcategoría. Sus tarjetas siguen en la categoría, en "Otras".
    func deleteSubcategory(_ id: String, in categoryID: String) {
        for card in cards(where: { $0.categoryID == categoryID && $0.subcategoryID == id }) {
            updateCard(card.id, ["subcategoryId": CardSubcategory.othersID])
        }
        changeSubcategories(of: categoryID) { list in list.removeAll { $0.id == id } }
    }

    private func changeSubcategories(of categoryID: String, _ change: (inout [CardSubcategory]) -> Void) {
        guard let document = documents(.categories)?.first(where: { $0.id == categoryID }) else { return }
        var subcategories = CardLibrary.subcategories(of: document)
        change(&subcategories)
        update(.categories, categoryID, ["subcategories": .text(CardLibrary.encode(subcategories))])
    }

    private func cards(where condition: (Card) -> Bool) -> [Card] {
        CardLibrary(categories: [], cards: documents(.cards) ?? []) { _ in "" }.cards.filter(condition)
    }

    // MARK: Categorías base

    /// Copia al usuario las categorías base (por ejemplo, Frases) que aún no tiene, con sus tarjetas. No repite las
    /// de `received`, que ya recibió en este dispositivo, por si las borró. Devuelve las que ya tiene.
    func addBaseCategories(except received: Set<String>) async throws -> Set<String> {
        // Hay que saber con certeza qué tiene el usuario, para no duplicar
        try await sync()
        let base = try await api.query(.categories, owner: Self.baseOwner)
        let owned = Set((documents(.categories) ?? []).map { $0.fields.text("baseId") })
        let missing = base.filter { !owned.contains($0.id) && !received.contains($0.id) }
        if !missing.isEmpty {
            let baseCards = try await api.query(.cards, owner: Self.baseOwner)
            for category in missing {
                let copy = create(.categories, category.fields.merging(["baseId": .text(category.id)]) { _, new in new })
                for card in baseCards where card.fields.text("categoryId") == category.id {
                    _ = create(.cards, card.fields.merging(["categoryId": .text(copy)]) { _, new in new })
                }
            }
        }
        return owned.intersection(base.map(\.id)).union(missing.map(\.id))
    }
}
