import UIKit
import XCTest

/// Recorre la app con las tarjetas de ejemplo (`Demo`) y deja una captura de cada pantalla.
final class TourTests: XCTestCase {
    /// Tarjetas, barra de frases, categorías y cuadrícula.
    @MainActor
    func testCards() {
        let app = launch("-quieto")
        checkWidth(in: app)
        capture("01 Inicio")
        tap("¡A jugar!", in: app)
        waitFor("Nueva tarjeta", in: app)
        capture("02 Tarjetas")

        // Deslizar sobre una tarjeta mueve la lista, sin decirla
        guard let card = find("Pudú", in: app) else { return }
        let top = card.frame.minY
        drag("Pudú", in: app)
        XCTAssertFalse(app.buttons["Borrar la frase"].exists, "\(device): al deslizar se apretó la tarjeta")
        // En el iPad caben casi todas y se mueve poco
        if device == "iPhone", card.exists {
            XCTAssertLessThan(card.frame.minY, top - 50, "\(device): la lista no se desliza sobre una tarjeta")
        }
        app.swipeDown()

        // Apretar largo también vale: muchos niños no sueltan enseguida
        find("Búho", in: app)?.press(forDuration: 1.5)
        waitFor("Borrar la frase", in: app)
        tap("Pudú", in: app)
        tap("Decir la frase", in: app)
        capture("03 Frase")
        tap("Borrar la frase", in: app)

        tap("Animales", in: app)
        waitFor("Nocturnos", in: app)
        tap("Ver en cuadrícula", in: app)
        waitFor("Ver en lista", in: app)
        capture("04 Cuadrícula")
    }

    /// Editar una tarjeta con el teclado abierto; después, empezar otra y salir sin guardarla.
    @MainActor
    func testEditor() {
        let app = launch("-quieto")
        tap("¡A jugar!", in: app)
        find("Editar", in: app)?.press(forDuration: 1.2)
        waitFor("Guardar", in: app)
        capture("05 Editar")
        // En el iPhone, la ficha para crear una categoría está al final de la fila
        drag("Comida", by: CGVector(dx: -150, dy: 0), in: app)
        tap("➕ Nueva", in: app)
        waitFor("Elige un ícono", in: app)
        tap("Cerrar", in: app)
        waitFor("Guardar", in: app)
        write(" Luna", into: "Descripción", in: app)
        capture("06 Teclado")
        tap("Guardar", in: app)
        waitFor("Nueva tarjeta", in: app)
        XCTAssertFalse(app.buttons["Borrar la frase"].exists, "\(device): apretar el lápiz también dijo la tarjeta")
        let edited = app.staticTexts.matching(NSPredicate(format: "label CONTAINS %@", "Vuela de noche Luna")).firstMatch
        XCTAssertTrue(edited.waitForExistence(timeout: 10), "\(device): no se guardó lo escrito al final de la descripción")

        tap("Nueva tarjeta", in: app)
        waitFor("Guardar", in: app)
        write("Sol", into: "Título", in: app)
        tap("Volver", in: app)
        tap("Salir", in: app)
        waitFor("Ver en cuadrícula", in: app)
    }

    /// Menú, configuración y salir de la cuenta.
    @MainActor
    func testSettings() {
        let app = launch("-quieto")
        tap("Abrir menú", in: app)
        waitFor("Configuración", in: app)
        capture("07 Menú")
        tap("Configuración", in: app)
        tap("Tema", in: app)
        tap("Océano", scrolling: true, in: app)
        capture("08 Configuración")
        tap("Parámetros", in: app)
        tap("Borde de la tarjeta", scrolling: true, in: app)
        tap("Conchas", scrolling: true, in: app)
        capture("09 Parámetros")
        tap("Diseño de la tarjeta", scrolling: true, in: app)
        tap("Elegir diseño", scrolling: true, in: app)
        tap("Foto redonda pequeña arriba y texto centrado debajo", scrolling: true, in: app)
        waitFor("Elegir diseño", in: app)

        tap("Abrir menú", in: app)
        tap("🎨  Temas", in: app)
        tap("Bosque", in: app)
        tap("Abrir menú", in: app)
        tap("Cerrar sesión", in: app)
        tap("Sí, salir", in: app)
        waitFor("Entrar", in: app)
        capture("10 Entrar")
        XCTAssertTrue(app.textFields["Correo"].exists, "\(device): el campo del correo no dice su nombre")
    }

    /// El Inicio con cada tema. La galería los muestra todos sin deslizar, y se abre desde el botón y desde el menú.
    @MainActor
    func testThemes() {
        let themes = [
            "Bosque", "Océano", "Desierto", "Amazonas", "Ártico", "Bosque japonés", "Pantano", "Sabana", "Pradera",
            "Alta montaña", "Cuevas", "Volcán", "Arrecife", "Ríos y lagos",
        ]
        let app = launch("-quieto")
        tap("Temas", in: app)
        waitFor("Ríos y lagos", in: app)
        capture("14 Temas")
        tap("Cerrar", in: app)

        // Deslizarla hacia abajo la cierra sin cambiar el tema. Apretar uno largo lo elige
        tap("Temas", in: app)
        drag("Océano", by: CGVector(dx: 0, dy: 150), in: app)
        tap("Temas", in: app)
        XCTAssertEqual(find("Bosque", in: app)?.isSelected, true, "\(device): al deslizar la galería se eligió un tema")
        find("Océano", in: app)?.press(forDuration: 1.5)
        tap("Temas", in: app)
        XCTAssertEqual(find("Océano", in: app)?.isSelected, true, "\(device): apretar largo no elige el tema")
        tap("Cerrar", in: app)

        for (index, theme) in themes.enumerated() {
            if index.isMultiple(of: 2) {
                tap("Temas", in: app)
            } else {
                tap("Abrir menú", in: app)
                tap("🎨  Temas", in: app)
            }
            tap(theme, in: app)
            waitFor("¡A jugar!", in: app)
            capture("Tema \(theme)")
        }
    }

    /// Deslizar con el dedo sobre un botón mueve la pantalla, sin apretarlo.
    @MainActor
    func testScrolling() {
        let app = launch("-quieto")
        drag("¡A jugar!", in: app)
        waitFor("Crear tarjeta", in: app)

        // En horizontal, el menú no cabe entero en el iPhone
        XCUIDevice.shared.orientation = .landscapeLeft
        waitFor("Abrir menú", in: app)
        checkWidth(in: app)
        capture("11 Horizontal")
        tap("Temas", in: app)
        waitFor("Ríos y lagos", in: app)
        capture("15 Temas horizontal")
        drag("Elige un tema", by: CGVector(dx: 0, dy: 150), in: app)
        tap("Abrir menú", in: app)
        drag("Configuración", in: app)
        drag("Animales", in: app)
        waitFor("Frases", in: app)
        capture("12 Menú horizontal")
        let edge = app.coordinate(withNormalizedOffset: CGVector(dx: 0.9, dy: 0.5))
        edge.press(forDuration: 0.1, thenDragTo: app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)))
        waitFor("Abrir menú", in: app)

        // La hoja de íconos sigue abierta hasta elegir uno
        XCUIDevice.shared.orientation = .portrait
        tap("Abrir menú", in: app)
        tap("Cambiar el ícono", in: app)
        drag("🐶", in: app)
        waitFor("🍎", in: app)
        capture("13 Íconos")
        tap("🍎", in: app)
        waitFor("Cerrar sesión", in: app)
    }

    /// Con el menú o la galería de temas encima, VoiceOver y Control por Botón no llegan a la pantalla de atrás.
    @MainActor
    func testCoveredPage() {
        let app = launch("-quieto")
        continueAfterFailure = true
        tap("Abrir menú", in: app)
        waitFor("Cerrar sesión", in: app)
        checkCovered("el menú", in: app)
        tap("🎨  Temas", in: app)
        waitFor("Ríos y lagos", in: app)
        checkCovered("la galería", in: app)
        tap("Cerrar", in: app)
        waitFor("Crear tarjeta", in: app)
    }

    /// Con las animaciones encendidas no se cierra ni se pega.
    @MainActor
    func testAnimations() {
        let app = launch()
        app.swipeUp()
        capture("Animaciones")
        app.swipeDown()
        tap("¡A jugar!", in: app)
        waitFor("Nueva tarjeta", in: app)
    }

    // MARK: Piezas

    @MainActor
    private var device: String { UIDevice.current.model }

    @MainActor
    private func launch(_ arguments: String...) -> XCUIApplication {
        continueAfterFailure = false
        XCUIDevice.shared.orientation = .portrait
        let app = XCUIApplication()
        app.launchArguments = ["-demo"] + arguments
        app.launch()
        XCTAssertTrue(app.buttons["¡A jugar!"].waitForExistence(timeout: 60), "\(device): no abre el Inicio")
        return app
    }

    @MainActor
    private func capture(_ name: String) {
        // Lo que se espera ya se puede tocar mientras la pantalla termina de entrar
        Thread.sleep(forTimeInterval: 0.5)
        // Se vuelve a dibujar derecha: en horizontal, la imagen original viene acostada
        let screen = XCUIScreen.main.screenshot().image
        let format = UIGraphicsImageRendererFormat()
        format.scale = screen.scale
        format.preferredRange = .standard
        let data = UIGraphicsImageRenderer(size: screen.size, format: format).pngData { _ in screen.draw(at: .zero) }
        let capture = XCTAttachment(data: data, uniformTypeIdentifier: "public.png")
        capture.name = name
        capture.lifetime = .keepAlways
        add(capture)
    }

    /// El Inicio queda centrado: algo más ancho que la pantalla correría los botones hacia un lado.
    @MainActor
    private func checkWidth(in app: XCUIApplication, line: UInt = #line) {
        let screen = app.frame, button = app.buttons["Crear tarjeta"].frame
        XCTAssertEqual(
            button.minX - screen.minX, screen.maxX - button.maxX, accuracy: 2,
            "\(device): los botones del Inicio no quedan centrados", line: line
        )
    }

    @MainActor
    private func checkCovered(_ layer: String, in app: XCUIApplication, line: UInt = #line) {
        guard app.buttons["Crear tarjeta"].exists else { return }
        XCTFail("\(device): con \(layer) encima se puede leer la pantalla de atrás", line: line)
        // Qué elemento la contiene, para el registro
        print(app.debugDescription)
    }

    /// Lo que termina con `label` ("Tema" encuentra "✨ Tema"). Puede haber varios, como el "Editar" de cada tarjeta.
    @MainActor
    private func matches(_ label: String, in app: XCUIApplication) -> [XCUIElement] {
        let hasLabel = NSPredicate(format: "label ENDSWITH %@", label)
        return app.descendants(matching: .any).matching(hasLabel).allElementsBoundByIndex
    }

    /// El primero que se puede tocar. Con `scrolling`, si no está a la vista desliza para buscarlo.
    @MainActor
    private func find(
        _ label: String, scrolling: Bool = false, in app: XCUIApplication, line: UInt = #line
    ) -> XCUIElement? {
        for attempt in 0..<16 {
            if let match = matches(label, in: app).first(where: { $0.isHittable }) { return match }
            if scrolling, attempt > 3 { app.swipeUp(velocity: .slow) } else { Thread.sleep(forTimeInterval: 0.5) }
        }
        // Este mensaje se lee en la página de GitHub, sin abrir los registros
        let hidden = matches(label, in: app).map { place($0) }.joined(separator: " y ")
        let others = app.buttons.allElementsBoundByIndex.filter { $0.isHittable }.map { "\($0.label) \(place($0))" }
        XCTFail(
            "\(device): no se puede tocar «\(label)» (está en \(hidden)). Sí se puede: \(others.joined(separator: ", "))",
            line: line
        )
        return nil
    }

    /// El recuadro de un elemento: "[izquierda, arriba, ancho, alto]".
    @MainActor
    private func place(_ element: XCUIElement) -> String {
        let frame = element.frame
        let sides = [frame.minX, frame.minY, frame.width, frame.height].map { $0.isFinite ? "\(Int($0))" : "?" }
        return "[\(sides.joined(separator: ", "))]"
    }

    @MainActor
    private func waitFor(_ label: String, in app: XCUIApplication, line: UInt = #line) {
        _ = find(label, in: app, line: line)
    }

    @MainActor
    private func tap(_ label: String, scrolling: Bool = false, in app: XCUIApplication, line: UInt = #line) {
        find(label, scrolling: scrolling, in: app, line: line)?.tap()
    }

    /// Desliza lento con el dedo puesto primero sobre `label`. Si no se dice hacia dónde, hacia arriba.
    @MainActor
    private func drag(
        _ label: String, by distance: CGVector = CGVector(dx: 0, dy: -200), in app: XCUIApplication, line: UInt = #line
    ) {
        guard let element = find(label, in: app, line: line) else { return }
        let finger = element.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5))
        finger.press(forDuration: 0.2, thenDragTo: finger.withOffset(distance), withVelocity: .slow, thenHoldForDuration: 0)
    }

    /// Escribe en un campo del formulario.
    @MainActor
    private func write(_ text: String, into label: String, in app: XCUIApplication, line: UInt = #line) {
        // El tipo de los campos varía con la versión de iOS. La vista previa de una tarjeta nueva también dice "Título"
        let notFields = [XCUIElement.ElementType.button, .staticText].map { $0.rawValue }
        let field = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label == %@ AND NOT (elementType IN %@)", label, notFields)).firstMatch
        guard field.waitForExistence(timeout: 10) else {
            let fields = (app.textFields.allElementsBoundByIndex + app.textViews.allElementsBoundByIndex)
                .map { "\($0.elementType.rawValue) «\($0.label)»" }.joined(separator: ", ")
            return XCTFail("\(device): no está el campo «\(label)». Hay: \(fields)", line: line)
        }
        field.tap()
        _ = app.keyboards.firstMatch.waitForExistence(timeout: 5)
        app.typeText(text)
    }
}
