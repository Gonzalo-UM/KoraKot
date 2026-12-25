import UIKit
import XCTest
@testable import Kora

/// Las piezas chicas: orden de las tarjetas, ajustes, colores, fotos, audio y movimientos.
final class ModelTests: XCTestCase {
    func testOrganizesCards() {
        let library = CardLibrary(
            categories: [CardCategory(id: "animales", name: "Animales"), CardCategory(id: "comida", name: "Comida")],
            subcategories: [CardSubcategory(id: "granja", name: "Granja", categoryID: "animales")],
            cards: [
                Card(id: "vaca", categoryID: "animales", subcategoryID: "granja"),
                Card(id: "buho", categoryID: "animales", subcategoryID: "ya-no-existe"),
                Card(id: "suelta"),
            ]
        )
        XCTAssertEqual(library.cards(in: CardCategory.all.id).count, 3)
        XCTAssertEqual(library.cards(in: "animales").map(\.id), ["vaca", "buho"])
        XCTAssertEqual(library.cards(in: "animales", subcategoryID: CardSubcategory.othersID).map(\.id), ["buho"])
        XCTAssertEqual(library.subcategories(in: "animales").map(\.name), ["Otras", "Granja"])
        XCTAssertEqual(library.subcategories(in: "comida").map(\.name), ["Otras"])
        XCTAssertEqual(library.category("ya-no-existe"), .all)
    }

    func testRemembersSettings() throws {
        let name = UUID().uuidString
        let defaults = try XCTUnwrap(UserDefaults(suiteName: name))
        defer { defaults.removePersistentDomain(forName: name) }
        let store = SettingsStore(defaults: defaults, defaultName: "Ana")
        XCTAssertEqual(store.load(), AppSettings(userName: "Ana"))

        var settings = AppSettings(userName: "Anita", animations: false, lastCategoryID: "animales")
        settings.use(.oceano)
        store.save(settings)
        XCTAssertEqual(SettingsStore(defaults: defaults, defaultName: "Ana").load(), settings)

        // Guardado por una versión que aún no tenía los otros ajustes
        defaults.set(Data(#"{"theme": "desierto"}"#.utf8), forKey: "settings")
        XCTAssertEqual(store.load(), AppSettings(userName: "Ana", theme: "desierto"))
    }

    func testReadsColors() {
        XCTAssertEqual(UInt32(hexColor: "#c180ff"), 0xC180FF)
        for text in ["", "#fff", "c180ff", "#zzzzzz", "rosa"] { XCTAssertNil(UInt32(hexColor: text), text) }
        XCTAssertEqual(UInt32(0x00A0FF).hexColor, "#00a0ff")
        XCTAssertEqual(CardColor.card("rosa"), 0xFFE6F0)
        XCTAssertEqual(CardColor.card("#123456"), 0x123456)
        XCTAssertTrue(UInt32(0xFFFFFF).isLight)
        XCTAssertFalse(UInt32(0x5B21B6).isLight)
    }

    func testShrinksPhotos() throws {
        let photo = UIGraphicsImageRenderer(size: CGSize(width: 1000, height: 750)).image { context in
            UIColor.orange.setFill()
            context.fill(CGRect(x: 0, y: 0, width: 1000, height: 750))
        }
        let saved = try XCTUnwrap(CardPhoto.dataURL(from: photo))
        XCTAssertTrue(saved.hasPrefix("data:image/jpeg;base64,"))
        XCTAssertEqual(CardPhoto.image(from: saved)?.size, CGSize(width: 600, height: 450))
        XCTAssertNil(CardPhoto.image(from: "https://ejemplo.test/foto.png"))
        XCTAssertNil(CardPhoto.image(from: "data:image/png;base64,"))
    }

    func testWritesAudio() {
        let audio = Data(wave: [0, 1, -1, 2], sampleRate: 22050)
        XCTAssertEqual(audio.count, 44 + 8)
        XCTAssertEqual(String(decoding: audio.prefix(4), as: UTF8.self), "RIFF")
        XCTAssertEqual(Array(audio.suffix(8)), [0, 0, 0xFF, 0x7F, 0x01, 0x80, 0xFF, 0x7F])
    }

    func testEncodesForms() {
        XCTAssertEqual(["b": "niña/1?&#+", "a": "Mis cosas"].formEncoded, "a=Mis%20cosas&b=ni%C3%B1a%2F1%3F%26%23%2B")
    }

    func testMoves() {
        XCTAssertEqual(Motion.ease(-1), 0)
        XCTAssertEqual(Motion.ease(0.5), 0.5)
        XCTAssertEqual(Motion.ease(2), 1)
        XCTAssertEqual(Motion.envelope(-1, lasting: 2, ramp: 0.5), 0)
        XCTAssertEqual(Motion.envelope(1, lasting: 2, ramp: 0.5), 1)
        XCTAssertEqual(Motion.envelope(3, lasting: 2, ramp: 0.5), 0)
        XCTAssertEqual(Motion.loop(7, duration: 4), 0.75)
        XCTAssertEqual(Motion.swing(nil, from: 2, to: 4, duration: 1), 3)
        XCTAssertEqual(Motion.swing(0, from: 2, to: 4, duration: 1), 2)
        XCTAssertEqual(Motion.swing(1, from: 2, to: 4, duration: 1), 4)
        XCTAssertEqual(Motion.swing(2, from: 2, to: 4, duration: 1), 2)
    }
}
