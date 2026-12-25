import SwiftUI

/// Todo lo del usuario que tiene la sesión iniciada: sus tarjetas, ajustes, favoritas y la barra de frases.
@MainActor
final class UserModel: ObservableObject {
    /// Palabra de la barra de frases. Una misma tarjeta puede ir varias veces.
    struct Word: Identifiable {
        let id = UUID()
        let card: Card
    }

    static let maxWords = 20

    let session: UserSession
    /// Proyecto de Firebase, para mostrarlo en Configuración.
    let projectID: String

    /// `nil` mientras no haya nada que mostrar.
    @Published private(set) var library: CardLibrary?
    /// Por qué no se pudieron cargar las tarjetas; solo si tampoco hay una copia guardada.
    @Published private(set) var loadError: String?
    @Published var settings: AppSettings {
        didSet {
            store.save(settings)
            voice.option = VoiceOption(saved: settings.voice)
        }
    }
    @Published private(set) var favorites: [String]
    @Published private(set) var recents: [String]
    @Published private(set) var gridCategories: Set<String>
    @Published private(set) var phrase: [Word] = []
    /// Cuántos cambios se han hecho: al aumentar, se sincroniza de nuevo.
    @Published private(set) var changes = 0

    private let repository: CardRepository
    private let store: SettingsStore
    private let voice: KoraVoice
    private var didAddBaseCategories = false

    init(session: UserSession, projectID: String, repository: CardRepository, store: SettingsStore, voice: KoraVoice) {
        self.session = session
        self.projectID = projectID
        self.repository = repository
        self.store = store
        self.voice = voice
        let settings = store.load()
        self.settings = settings
        favorites = store.favorites
        recents = store.recents
        gridCategories = store.gridCategories
        voice.option = VoiceOption(saved: settings.voice)
    }

    // MARK: - Sincronización

    /// Muestra lo guardado y sincroniza; si no se puede, insiste cada 20 segundos. No avisa que falta internet: la app
    /// funciona igual.
    func keepInSync() async {
        await reload()
        while !Task.isCancelled {
            if await sync() { return }
            try? await Task.sleep(for: .seconds(20))
        }
    }

    /// Envía los cambios pendientes y trae lo último. Devuelve si resultó.
    @discardableResult
    func sync() async -> Bool {
        do {
            try await addBaseCategories()
            try await repository.sync()
        } catch {
            if library == nil, !(error is CancellationError) {
                loadError = error is NetworkError
                    ? "Sin conexión a internet y aún no hay tarjetas guardadas en este dispositivo."
                    : error.localizedDescription
            }
            return false
        }
        await reload()
        return true
    }

    /// La primera vez, cada usuario recibe su propia copia de las categorías base (Frases).
    private func addBaseCategories() async throws {
        guard !didAddBaseCategories else { return }
        do {
            let received = try await repository.addBaseCategories(except: store.baseCategories)
            store.baseCategories.formUnion(received)
        } catch is FirestoreError {
            // No están disponibles; el resto se sincroniza igual
        }
        didAddBaseCategories = true
    }

    private func reload() async {
        guard let saved = await repository.library() else { return }
        loadError = nil
        if saved != library { library = saved }
    }

    /// Hay que llamarla después de cada cambio en las tarjetas o categorías.
    private func didChange() async {
        await reload()
        changes += 1
    }

    // MARK: - Tarjetas

    /// Copia de una tarjeta para el formulario, con la apariencia que se ve; si no se da `id`, una nueva.
    func draft(of id: String?, category: String, subcategory: String?) -> Card {
        var card = Card(categoryID: category, subcategoryID: subcategory ?? CardSubcategory.othersID)
        if let library, let id, let saved = library.card(id) {
            card = saved
            card.subcategoryID = library.subcategoryID(of: saved)
        }
        card.design = card.design ?? settings.cardDesign
        card.frame = card.frame ?? settings.cardFrame
        card.background = card.background ?? settings.cardBackground
        return card
    }

    /// Guarda una tarjeta del formulario, nueva o editada.
    func save(_ card: Card) async {
        if card.id.isEmpty {
            await repository.createCard(card, settings: settings)
        } else {
            await repository.updateCard(card.id, [
                "title": card.title,
                "description": card.details,
                "image": card.image,
                "categoryId": card.categoryID,
                "subcategoryId": card.subcategoryID ?? CardSubcategory.othersID,
                "design": card.design ?? settings.cardDesign,
                "frame": card.frame ?? settings.cardFrame,
                "background": card.background ?? settings.cardBackground,
            ])
        }
        await didChange()
    }

    func delete(_ card: Card) async {
        await repository.deleteCard(card.id)
        phrase.removeAll { $0.card.id == card.id }
        await didChange()
    }

    var favoriteCards: [Card] { cards(favorites) }

    /// Las tarjetas de una lista de ids, en ese orden. Omite las que ya no existen.
    func cards(_ ids: [String]) -> [Card] {
        ids.compactMap { library?.card($0) }
    }

    func toggleFavorite(_ card: Card) {
        if let index = favorites.firstIndex(of: card.id) {
            favorites.remove(at: index)
        } else {
            favorites.append(card.id)
        }
        store.favorites = favorites
    }

    // MARK: - Categorías

    func createCategory(name: String, icon: String) async -> CardCategory {
        let created = await repository.createCategory(name: name, icon: icon)
        await didChange()
        return created
    }

    func createSubcategory(name: String, icon: String, in category: String) async -> CardSubcategory {
        let created = await repository.createSubcategory(name: name, icon: icon, in: category)
        await didChange()
        return created
    }

    func setIcon(_ icon: String, of category: CardCategory) async {
        await repository.setIcon(icon, ofCategory: category.id)
        await didChange()
    }

    func setIcon(_ icon: String, of subcategory: CardSubcategory) async {
        await repository.setIcon(icon, ofSubcategory: subcategory.id, in: subcategory.categoryID)
        await didChange()
    }

    func delete(_ category: CardCategory) async {
        await repository.deleteCategory(category.id)
        if settings.lastCategoryID == category.id { settings.lastCategoryID = CardCategory.all.id }
        await didChange()
    }

    func delete(_ subcategory: CardSubcategory) async {
        await repository.deleteSubcategory(subcategory.id, in: subcategory.categoryID)
        await didChange()
    }

    /// Cambia entre lista y cuadrícula. Cada categoría recuerda la suya.
    func toggleGrid(_ category: String) {
        if gridCategories.remove(category) == nil { gridCategories.insert(category) }
        store.gridCategories = gridCategories
    }

    // MARK: - Voz y frases

    func speak(_ text: String) {
        voice.speak(text)
    }

    /// Al tocar una tarjeta: la dice, la suma a la frase (salvo que sea la última) y la deja en Recientes.
    func say(_ card: Card) {
        voice.speak(card.title)
        if phrase.last?.card.id != card.id, phrase.count < Self.maxWords {
            withAnimation(.easeOut(duration: 0.2)) { phrase.append(Word(card: card)) }
        }
        recents = Array(([card.id] + recents.filter { $0 != card.id }).prefix(SettingsStore.maxRecents))
        store.recents = recents
    }

    func sayPhrase() {
        voice.speak(phrase.map(\.card.title).joined(separator: " "))
    }

    func removeFromPhrase(_ id: UUID?) {
        withAnimation(.easeOut(duration: 0.2)) { phrase.removeAll { $0.id == id } }
    }

    func clearPhrase() {
        withAnimation(.easeOut(duration: 0.2)) { phrase = [] }
    }
}
