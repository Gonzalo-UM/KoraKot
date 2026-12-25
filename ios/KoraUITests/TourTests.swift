import XCTest

/// Recorre la app con las tarjetas de ejemplo (`Demo`) y deja una captura de cada pantalla.
final class TourTests: XCTestCase {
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

    /// Elemento que dice `text` en alguna parte.
    @MainActor
    private func element(_ app: XCUIApplication, with text: String) -> XCUIElement {
        app.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS %@", text)).firstMatch
    }

    @MainActor
    func testTour() {
        let app = launch("-quieto")
        capture(app, "01 Inicio")

        // Tarjetas y barra de frases
        app.buttons["¡A jugar!"].tap()
        XCTAssertTrue(app.buttons["Búho"].waitForExistence(timeout: 10))
        capture(app, "02 Tarjetas")
        app.buttons["Búho"].tap()
        XCTAssertTrue(app.buttons["Decir la frase"].waitForExistence(timeout: 5))
        app.buttons["Pudú"].tap()
        app.buttons["Decir la frase"].tap()
        capture(app, "03 Frase")
        app.buttons["Borrar la frase"].tap()
        app.buttons["🦊 Animales"].tap()
        XCTAssertTrue(app.buttons["🌙 Nocturnos"].waitForExistence(timeout: 5))
        app.buttons["Ver en cuadrícula"].tap()
        capture(app, "04 Cuadrícula")
        app.buttons["Ver en lista"].tap()

        // Editar una tarjeta, con el teclado abierto
        app.buttons["Editar"].firstMatch.tap()
        XCTAssertTrue(app.buttons["Guardar"].waitForExistence(timeout: 10))
        capture(app, "05 Editar")
        element(app, with: "Descripción").tap()
        app.typeText(" Luna")
        capture(app, "06 Teclado")
        app.buttons["Guardar"].tap()
        XCTAssertTrue(app.buttons["Nueva tarjeta"].waitForExistence(timeout: 10))
        XCTAssertTrue(element(app, with: "Luna").waitForExistence(timeout: 10))

        // Crear una y salir sin guardar
        app.buttons["Nueva tarjeta"].tap()
        XCTAssertTrue(app.buttons["Guardar"].waitForExistence(timeout: 10))
        element(app, with: "Título").tap()
        app.typeText("Sol")
        app.buttons["Volver"].tap()
        app.buttons["Salir"].firstMatch.tap()
        XCTAssertTrue(app.buttons["Nueva tarjeta"].waitForExistence(timeout: 10))

        // Menú y configuración
        app.buttons["Abrir menú"].tap()
        XCTAssertTrue(element(app, with: "Configuración").waitForExistence(timeout: 5))
        capture(app, "07 Menú")
        element(app, with: "Configuración").tap()
        XCTAssertTrue(element(app, with: "✨ Tema").waitForExistence(timeout: 10))
        element(app, with: "✨ Tema").tap()
        app.buttons["Océano"].tap()
        capture(app, "08 Configuración")
        app.buttons["🎨 Parámetros"].tap()
        XCTAssertTrue(element(app, with: "🌿 Borde de la tarjeta").waitForExistence(timeout: 5))
        element(app, with: "🌿 Borde de la tarjeta").tap()
        app.buttons["Conchas"].tap()
        capture(app, "09 Parámetros")

        // Salir de la cuenta
        app.buttons["Abrir menú"].tap()
        element(app, with: "Cerrar sesión").tap()
        app.buttons["Sí, salir"].firstMatch.tap()
        XCTAssertTrue(app.buttons["Entrar"].waitForExistence(timeout: 10))
        capture(app, "10 Entrar")
    }

    /// El Inicio de cada tema.
    @MainActor
    func testThemes() {
        let themes = [
            "bosque", "oceano", "desierto", "amazonas", "artico", "japon", "pantano", "sabana", "pradera", "montana", "cueva",
            "volcan", "arrecife", "rios",
        ]
        for theme in themes { capture(launch("-quieto", "-tema", theme), "Tema \(theme)") }
    }

    /// Con las animaciones encendidas no se cierra ni se pega.
    @MainActor
    func testAnimations() {
        let app = launch()
        app.swipeUp()
        capture(app, "Animaciones")
        app.swipeDown()
        app.buttons["¡A jugar!"].tap()
        XCTAssertTrue(app.buttons["Búho"].waitForExistence(timeout: 30))
    }
}
