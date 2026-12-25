import XCTest

/// Recorre la app con las tarjetas de ejemplo (`Demo`) y deja una captura de cada pantalla.
final class TourTests: XCTestCase {
    /// Tarjetas, barra de frases, categorías y cuadrícula.
    @MainActor
    func testCards() {
        let app = launch("-quieto")
        capture(app, "01 Inicio")
        tap("¡A jugar!", in: app)
        waitFor("Nueva tarjeta", in: app)
        capture(app, "02 Tarjetas")

        tap("Búho", in: app)
        tap("Pudú", in: app)
        tap("Decir la frase", in: app)
        capture(app, "03 Frase")
        tap("Borrar la frase", in: app)

        tap("Animales", in: app)
        waitFor("Nocturnos", in: app)
        tap("Ver en cuadrícula", in: app)
        waitFor("Ver en lista", in: app)
        capture(app, "04 Cuadrícula")
    }

    /// Editar una tarjeta con el teclado abierto; después, empezar otra y salir sin guardarla.
    @MainActor
    func testEditor() {
        let app = launch("-quieto")
        tap("¡A jugar!", in: app)
        tap("Editar", in: app)
        waitFor("Guardar", in: app)
        capture(app, "05 Editar")
        field("Descripción", in: app).tap()
        app.typeText(" Luna")
        capture(app, "06 Teclado")
        tap("Guardar", in: app)
        waitFor("Nueva tarjeta", in: app)
        let edited = app.staticTexts.matching(NSPredicate(format: "label CONTAINS %@", "Luna")).firstMatch
        XCTAssertTrue(edited.waitForExistence(timeout: 10))

        tap("Nueva tarjeta", in: app)
        waitFor("Guardar", in: app)
        field("Título", in: app).tap()
        app.typeText("Sol")
        tap("Volver", in: app)
        tap("Salir", in: app)
        waitFor("Nueva tarjeta", in: app)
    }

    /// Menú, configuración y salir de la cuenta.
    @MainActor
    func testSettings() {
        let app = launch("-quieto")
        tap("Abrir menú", in: app)
        waitFor("Configuración", in: app)
        capture(app, "07 Menú")
        tap("Configuración", in: app)
        tap("Tema", in: app)
        tap("Océano", in: app)
        capture(app, "08 Configuración")
        tap("Parámetros", in: app)
        tap("Borde de la tarjeta", in: app)
        tap("Conchas", in: app)
        capture(app, "09 Parámetros")

        tap("Abrir menú", in: app)
        tap("Cerrar sesión", in: app)
        tap("Sí, salir", in: app)
        waitFor("Entrar", in: app)
        capture(app, "10 Entrar")
    }

    /// El Inicio con cada tema.
    @MainActor
    func testThemes() {
        let themes = [
            "Bosque", "Océano", "Desierto", "Amazonas", "Ártico", "Bosque japonés", "Pantano", "Sabana", "Pradera",
            "Alta montaña", "Cuevas", "Volcán", "Arrecife", "Ríos y lagos",
        ]
        let app = launch("-quieto")
        for theme in themes {
            tap("Abrir menú", in: app)
            tap("Configuración", in: app)
            tap("Tema", in: app)
            tap(theme, in: app)
            tap("Volver", in: app)
            waitFor("¡A jugar!", in: app)
            capture(app, "Tema \(theme)")
        }
    }

    /// Con las animaciones encendidas no se cierra ni se pega.
    @MainActor
    func testAnimations() {
        let app = launch()
        app.swipeUp()
        capture(app, "Animaciones")
        app.swipeDown()
        tap("¡A jugar!", in: app)
        waitFor("Nueva tarjeta", in: app)
    }

    // MARK: Piezas

    @MainActor
    private func launch(_ arguments: String...) -> XCUIApplication {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-demo"] + arguments
        app.launch()
        XCTAssertTrue(app.buttons["¡A jugar!"].waitForExistence(timeout: 60))
        return app
    }

    @MainActor
    private func capture(_ app: XCUIApplication, _ name: String) {
        let capture = XCTAttachment(screenshot: app.screenshot())
        capture.name = name
        capture.lifetime = .keepAlways
        add(capture)
    }

    /// Lo que termina con `label` ("Tema" encuentra "✨ Tema") y se puede tocar: las pantallas que quedan detrás
    /// tienen botones con los mismos nombres. Si no aparece, desliza para buscarlo.
    @MainActor
    private func find(_ label: String, in app: XCUIApplication) -> XCUIElement? {
        let matches = app.descendants(matching: .any).matching(NSPredicate(format: "label ENDSWITH %@", label))
        for attempt in 0..<15 {
            if let match = matches.allElementsBoundByIndex.first(where: { $0.isHittable }) { return match }
            if attempt < 5 { Thread.sleep(forTimeInterval: 0.5) } else { app.swipeUp(velocity: .slow) }
        }
        return nil
    }

    @MainActor
    private func waitFor(_ label: String, in app: XCUIApplication, line: UInt = #line) {
        let element = find(label, in: app)
        XCTAssertNotNil(element, "No aparece «\(label)»", line: line)
    }

    @MainActor
    private func tap(_ label: String, in app: XCUIApplication, line: UInt = #line) {
        if let element = find(label, in: app) { return element.tap() }
        let others = app.buttons.allElementsBoundByIndex.filter { $0.isHittable }.map { $0.label }
        XCTFail("No está «\(label)». Se pueden tocar: \(others.joined(separator: ", "))", line: line)
    }

    /// Un campo de texto del formulario. El de varias líneas es de otro tipo.
    @MainActor
    private func field(_ label: String, in app: XCUIApplication) -> XCUIElement {
        let oneLine = app.textFields[label]
        return oneLine.exists ? oneLine : app.textViews[label]
    }
}
