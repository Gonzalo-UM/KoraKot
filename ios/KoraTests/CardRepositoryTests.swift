import XCTest
@testable import Kora

/// Las tarjetas con y sin internet.
final class CardRepositoryTests: XCTestCase {
    private let server = FakeFirestore()
    private let folder = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)

    override func setUp() async throws {
        await server.put("categories/animales", [
            "ownerId": "ana", "name": "Animales", "icon": "🦊",
            "subcategories": #"[{"id":"nocturnos","name":"Nocturnos","icon":"🌙"},{"id":"granja","name":"Granja"}]"#,
        ])
        await server.put("categories/ajena", ["ownerId": "otra", "name": "De otra persona"])
        await server.put("cards/buho", [
            "ownerId": "ana", "title": "Búho", "image": "foto-1", "categoryId": "animales", "subcategoryId": "nocturnos",
            "color": "#ffffff",
        ])
        await server.put("cards/ajena", ["ownerId": "otra", "title": "Ajena"])
    }

    override func tearDown() async throws {
        try FileManager.default.removeItem(at: folder)
    }

    /// Como abrir la app de nuevo: el mismo teléfono y el mismo servidor, con la memoria vacía.
    private func openKora(as user: String = "ana") -> CardRepository {
        let server = self.server
        let api = FirestoreAPI(
            config: FirestoreConfig(projectId: "prueba", apiKey: "clave"),
            http: HTTPClient { try await server.respond(to: $0) },
            token: { "pase-\(user)" }
        )
        return CardRepository(
            api: api, ownerID: user, copies: JSONFolder(url: folder.appendingPathComponent("copias-\(user)")),
            images: JSONFolder(url: folder.appendingPathComponent("fotos"))
        )
    }

    private func library(_ kora: CardRepository) async throws -> CardLibrary {
        let library = await kora.library()
        return try XCTUnwrap(library)
    }

    /// Abre la app, sincroniza y entrega lo que se ve.
    @discardableResult
    private func openAndSync() async throws -> CardLibrary {
        let kora = openKora()
        try await kora.sync()
        return try await library(kora)
    }

    func testDownloadsOnlyWhatIsOwn() async throws {
        let library = try await openAndSync()
        XCTAssertEqual(library.categories, [CardCategory(id: "animales", name: "Animales", icon: "🦊")])
        XCTAssertEqual(library.subcategories, [
            CardSubcategory(id: "nocturnos", name: "Nocturnos", categoryID: "animales", icon: "🌙"),
            CardSubcategory(id: "granja", name: "Granja", categoryID: "animales"),
        ])
        XCTAssertEqual(library.cards, [
            Card(
                id: "buho", title: "Búho", image: "foto-1", categoryID: "animales", subcategoryID: "nocturnos", color: "#ffffff"
            ),
        ])
        let passes = await server.passes
        XCTAssertEqual(passes, ["Bearer pase-ana"])
    }

    func testDownloadsEachPhotoOnce() async throws {
        try await openAndSync()
        await server.setOnline(true)
        let library = try await openAndSync()
        XCTAssertEqual(library.cards.first?.image, "foto-1")
        let requests = await server.requests
        XCTAssertEqual(requests, ["POST :runQuery", "POST :runQuery"])
    }

    func testShowsTheSavedCopyWithoutInternet() async throws {
        let before = try await openAndSync()
        await server.setOnline(false)
        let kora = openKora()
        let saved = try await library(kora)
        XCTAssertEqual(saved, before)
        do {
            try await kora.sync()
            XCTFail("Sin internet no puede sincronizar")
        } catch {
            XCTAssertTrue(error is NetworkError)
        }
    }

    func testHasNothingToShowBeforeTheFirstDownload() async {
        let library = await openKora().library()
        XCTAssertNil(library)
    }

    func testSendsOfflineChangesLater() async throws {
        try await openAndSync()
        await server.setOnline(false)
        let kora = openKora()
        let food = await kora.createCategory(name: "Comida", icon: "🍎")
        await kora.createCard(Card(title: "Pan", image: "foto-2", categoryID: food.id), settings: AppSettings())
        await kora.deleteCard("buho")
        let created = try await library(kora).cards.first
        let bread = try XCTUnwrap(created)
        await kora.updateCard(bread.id, ["title": "Pan tostado"])

        // Se ve de inmediato, también al volver a abrir la app
        let seen = try await library(openKora())
        XCTAssertEqual(seen.categories.map(\.name), ["Animales", "Comida"])
        XCTAssertEqual(seen.cards.map(\.title), ["Pan tostado"])
        XCTAssertEqual(seen.cards.map(\.image), ["foto-2"])
        var ids = await server.ids("cards")
        XCTAssertEqual(ids, ["buho", "ajena"])

        await server.setOnline(true)
        let synced = try await openAndSync()
        XCTAssertEqual(synced, seen)
        ids = await server.ids("cards")
        XCTAssertEqual(ids, ["ajena", bread.id])
        let title = await server.text("cards/\(bread.id)", "title")
        XCTAssertEqual(title, "Pan tostado")
        let owner = await server.text("cards/\(bread.id)", "ownerId")
        XCTAssertEqual(owner, "ana")
        let icon = await server.text("categories/\(food.id)", "icon")
        XCTAssertEqual(icon, "🍎")

        // No queda nada por enviar
        await server.setOnline(true)
        try await openAndSync()
        let requests = await server.requests
        XCTAssertEqual(requests, ["POST :runQuery", "POST :runQuery"])
    }

    func testSkipsAChangeThatTheServerRejects() async throws {
        try await openAndSync()
        await server.setOnline(false)
        let kora = openKora()
        let first = await kora.createCategory(name: "Uno", icon: "")
        _ = await kora.createCategory(name: "Dos", icon: "")
        await server.setOnline(true)
        await server.put("categories/\(first.id)", ["ownerId": "ana", "name": "Uno"]) // ya había llegado
        let library = try await openAndSync()
        XCTAssertEqual(library.categories.map(\.name), ["Animales", "Dos", "Uno"])
    }

    func testSendsOnlyWhatChanged() async throws {
        try await openAndSync()
        // Mientras tanto, en otro dispositivo cambian la foto
        await server.put("cards/buho", [
            "ownerId": "ana", "title": "Búho", "image": "foto-3", "categoryId": "animales", "subcategoryId": "nocturnos",
        ])
        let kora = openKora()
        await kora.updateCard("buho", ["title": "Lechuza", "image": "foto-1", "categoryId": "animales"])
        try await kora.sync()
        let card = try await library(kora).cards.first
        XCTAssertEqual(card?.title, "Lechuza")
        XCTAssertEqual(card?.image, "foto-3")
        let image = await server.text("cards/buho", "image")
        XCTAssertEqual(image, "foto-3")
    }

    func testChangesSubcategories() async throws {
        let kora = openKora()
        try await kora.sync()
        let sea = await kora.createSubcategory(name: "Del Mar", icon: "🐟", in: "animales")
        XCTAssertTrue(sea.id.hasPrefix("del-mar-"), sea.id)
        await kora.setIcon("🐮", ofSubcategory: "granja", in: "animales")
        await kora.deleteSubcategory("nocturnos", in: "animales")
        try await kora.sync()
        let now = try await library(kora)
        XCTAssertEqual(now.subcategories.map(\.name), ["Granja", "Del Mar"])
        XCTAssertEqual(now.subcategories.map(\.icon), ["🐮", "🐟"])
        XCTAssertEqual(now.cards.first?.subcategoryID, CardSubcategory.othersID)
    }

    func testKeepsTheCardsOfADeletedCategory() async throws {
        let kora = openKora()
        try await kora.sync()
        await kora.deleteCategory("animales")
        try await kora.sync()
        let now = try await library(kora)
        XCTAssertEqual(now.categories, [])
        XCTAssertEqual(now.cards.first?.categoryID, CardCategory.all.id)
        XCTAssertEqual(now.cards.first?.image, "foto-1")
    }

    func testCopiesTheBaseCategoriesOnce() async throws {
        await server.put("categories/frases", ["ownerId": "base", "name": "Frases"])
        await server.put("cards/quiero", ["ownerId": "base", "title": "Quiero", "categoryId": "frases", "image": "foto-4"])
        let kora = openKora()
        var received = try await kora.addBaseCategories(except: [])
        XCTAssertEqual(received, ["frases"])
        try await kora.sync()
        let now = try await library(kora)
        let copy = try XCTUnwrap(now.categories.first { $0.name == "Frases" })
        XCTAssertEqual(now.cards(in: copy.id).map(\.title), ["Quiero"])
        XCTAssertEqual(now.cards(in: copy.id).map(\.image), ["foto-4"])

        // Ya las tiene: no se repiten
        let cards = await server.ids("cards")
        received = try await openKora().addBaseCategories(except: [])
        XCTAssertEqual(received, ["frases"])
        // Las había recibido y las borró: no vuelven
        received = try await openKora(as: "luis").addBaseCategories(except: ["frases"])
        XCTAssertEqual(received, [])
        try await openAndSync()
        let cardsNow = await server.ids("cards")
        XCTAssertEqual(cardsNow, cards)
    }

    func testSurvivesDamagedFiles() async throws {
        try await openAndSync()
        for file in ["copias-ana/cards", "copias-ana/pending", "fotos/buho"] {
            try Data("{esto no es json".utf8).write(to: folder.appendingPathComponent("\(file).json"))
        }
        let library = try await openAndSync()
        XCTAssertEqual(library.cards.first?.image, "foto-1")
    }
}
