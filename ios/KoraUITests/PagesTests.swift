import UIKit
import XCTest

/// Diagnóstico temporal: cómo ven la prueba y VoiceOver los botones al volver a una pantalla, y dónde cae el toque.
/// `PAGINAS` elige la forma de esconder las pantallas de atrás. Todo queda anotado en `/tmp/kora`.
final class PagesTests: XCTestCase {
    private let variant = ProcessInfo.processInfo.environment["PAGINAS"] ?? "0"
    private let folder = "/tmp/kora"
    private var places: [String: CGPoint] = [:]
    private var notes: [String] = []

    @MainActor
    func testPages() {
        continueAfterFailure = true
        XCUIDevice.shared.orientation = .portrait
        try? FileManager.default.createDirectory(atPath: folder, withIntermediateDirectories: true)
        backToHome(byPlace: false)
        backToHome(byPlace: true)
        backToCards(byPlace: false)
        backToCards(byPlace: true)
    }

    /// Inicio → menú → Configuración → Inicio, y ahí se toca el menú.
    @MainActor
    private func backToHome(byPlace: Bool) {
        let moment = byPlace ? "Inicio por lugar" : "Inicio por elemento"
        let app = launch()
        report("\(moment), nuevo", ["Abrir menú"], app, remembering: true)
        press("Abrir menú", app)
        press("Configuración", app)
        press("Volver", app)
        Thread.sleep(forTimeInterval: 1.5)
        report("\(moment), de vuelta", ["Abrir menú"], app)
        if byPlace { readAloud("\(moment), de vuelta") }
        press("Abrir menú", app, byPlace: byPlace)
        note("\(moment): después de tocar el menú, a la vista \(visible(app))")
    }

    /// Inicio → Tarjetas → editar y guardar → tarjeta nueva y salir, y ahí se toca la cuadrícula.
    @MainActor
    private func backToCards(byPlace: Bool) {
        let moment = byPlace ? "Tarjetas por lugar" : "Tarjetas por elemento"
        let bar = ["Abrir menú", "Volver", "Nueva tarjeta", "Ver en cuadrícula"]
        let app = launch()
        press("¡A jugar!", app)
        Thread.sleep(forTimeInterval: 1)
        report("\(moment), nuevo", bar, app, remembering: true)
        press("Editar", app)
        write(" Luna", into: "Descripción", app)
        press("Guardar", app)
        Thread.sleep(forTimeInterval: 1.5)
        report("\(moment), al guardar", bar, app)
        press("Nueva tarjeta", app)
        write("Sol", into: "Título", app)
        press("Volver", app)
        press("Salir", app)
        Thread.sleep(forTimeInterval: 1.5)
        report("\(moment), al salir", bar, app)
        if byPlace { readAloud("\(moment), al salir") }
        press("Ver en cuadrícula", app, byPlace: byPlace)
        note("\(moment): después de tocar la cuadrícula, a la vista \(visible(app))")
    }

    // MARK: Piezas

    @MainActor
    private func launch() -> XCUIApplication {
        let app = XCUIApplication()
        app.launchArguments = ["-paginas", variant, "-demo", "-quieto"]
        app.launchEnvironment["LECTURA"] = folder
        app.launch()
        _ = app.buttons["¡A jugar!"].waitForExistence(timeout: 60)
        return app
    }

    @MainActor
    private func matches(_ label: String, _ app: XCUIApplication) -> [XCUIElement] {
        let hasLabel = NSPredicate(format: "label ENDSWITH %@", label)
        return app.descendants(matching: .any).matching(hasLabel).allElementsBoundByIndex
    }

    /// Anota tipo, símbolo, recuadro y si se puede tocar.
    @MainActor
    private func report(_ moment: String, _ labels: [String], _ app: XCUIApplication, remembering: Bool = false) {
        for label in labels {
            var found: [String] = []
            for element in matches(label, app) {
                let frame = element.frame, canTap = element.isHittable
                let place = [frame.minX, frame.minY, frame.width, frame.height].map(number).joined(separator: ",")
                found.append("\(element.elementType.rawValue)/\(element.identifier) [\(place)] \(canTap ? "sí" : "no")")
                if remembering, canTap { places[label] = CGPoint(x: frame.midX, y: frame.midY) }
            }
            note("\(moment) · \(label): \(found.joined(separator: " | "))")
        }
        save(app.debugDescription, as: "arbol \(moment)")
    }

    /// Toca el primero que se pueda; con `byPlace`, el punto de la pantalla donde estaba al abrirla.
    @MainActor
    private func press(_ label: String, _ app: XCUIApplication, byPlace: Bool = false) {
        if !byPlace {
            for _ in 0..<12 {
                if let match = matches(label, app).first(where: { $0.isHittable }) { return match.tap() }
                Thread.sleep(forTimeInterval: 0.5)
            }
            note("no se puede tocar «\(label)»")
        }
        guard let place = places[label] else { return note("no sé dónde está «\(label)»") }
        let corner = app.coordinate(withNormalizedOffset: CGVector(dx: 0, dy: 0))
        corner.withOffset(CGVector(dx: place.x, dy: place.y)).tap()
    }

    @MainActor
    private func write(_ text: String, into label: String, _ app: XCUIApplication) {
        let notFields = [XCUIElement.ElementType.button, .staticText].map { $0.rawValue }
        let field = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label == %@ AND NOT (elementType IN %@)", label, notFields)).firstMatch
        guard field.waitForExistence(timeout: 10) else { return note("no está el campo «\(label)»") }
        field.tap()
        _ = app.keyboards.firstMatch.waitForExistence(timeout: 5)
        app.typeText(text)
    }

    @MainActor
    private func visible(_ app: XCUIApplication) -> String {
        Thread.sleep(forTimeInterval: 1.5)
        let signs = ["Cerrar sesión", "Guardar", "Ver en lista", "Ver en cuadrícula", "¡A jugar!", "Tema"]
        return signs.filter { sign in matches(sign, app).contains { $0.isHittable } }.joined(separator: ", ")
    }

    /// Pide a la app que anote lo que lee VoiceOver.
    @MainActor
    private func readAloud(_ moment: String) {
        let request = "\(folder)/pide.txt"
        try? "\(prefix) voz \(moment)".write(toFile: request, atomically: true, encoding: .utf8)
        for _ in 0..<20 where FileManager.default.fileExists(atPath: request) { Thread.sleep(forTimeInterval: 0.3) }
        if FileManager.default.fileExists(atPath: request) { note("la app no anotó lo que lee VoiceOver") }
    }

    @MainActor
    private var prefix: String { "\(variant) \(UIDevice.current.model)" }

    @MainActor
    private func note(_ text: String) {
        XCTContext.runActivity(named: "DIAG \(prefix) \(text)") { _ in }
        notes.append(text)
        save(notes.joined(separator: "\n"), as: "notas")
    }

    @MainActor
    private func save(_ text: String, as name: String) {
        try? text.write(toFile: "\(folder)/\(prefix) \(name).txt", atomically: true, encoding: .utf8)
    }

    private func number(_ value: CGFloat) -> String {
        value.isFinite && abs(value) < 100_000 ? "\(Int(value))" : "?"
    }
}
