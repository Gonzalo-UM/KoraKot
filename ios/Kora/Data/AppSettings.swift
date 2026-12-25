import Foundation

/// Lo que se elige en Configuración. La apariencia se copia a cada tarjeta nueva.
struct AppSettings: Codable, Equatable, Sendable {
    var userName = ""
    var theme = "bosque"
    /// Escena de fondo, para los temas que tienen más de una.
    var scene = 3
    var logoColor = "#c180ff"
    var animations = true
    var voice = ""
    var cardColor = "#ffffff"
    var cardBackground = "ninguno"
    var cardFont = "kids"
    var cardDesign = "clasico"
    var cardFrame = "ninguno"
    /// Última categoría abierta: "¡A jugar!" continúa ahí.
    var lastCategoryID = CardCategory.all.id
}

extension AppSettings {
    /// Cambia el tema y lleva a él la escena y la apariencia de las tarjetas nuevas.
    mutating func use(_ theme: KoraTheme) {
        self.theme = theme.id
        scene = theme.scenes.count - 1
        cardFrame = theme.frame(cardFrame)
        cardBackground = theme.background(cardBackground)
    }
}

/// Ajustes, favoritas y recientes de un usuario, guardados en el dispositivo.
struct SettingsStore {
    static let maxRecents = 12

    private let defaults: UserDefaults
    private let defaultName: String

    /// `defaultName` es el nombre que se muestra si el usuario aún no eligió uno.
    init(defaults: UserDefaults, defaultName: String) {
        self.defaults = defaults
        self.defaultName = defaultName
    }

    /// Lo guardado; lo que falte (ajustes agregados en versiones nuevas) queda con su valor inicial.
    func load() -> AppSettings {
        let initial = AppSettings(userName: defaultName)
        guard let saved = defaults.data(forKey: "settings"),
              let savedValues = try? JSONDecoder().decode(Fields.self, from: saved),
              let initialValues = try? JSONDecoder().decode(Fields.self, from: JSONEncoder().encode(initial)),
              let values = try? JSONEncoder().encode(initialValues.merging(savedValues) { _, new in new }),
              let settings = try? JSONDecoder().decode(AppSettings.self, from: values)
        else { return initial }
        return settings
    }

    func save(_ settings: AppSettings) {
        defaults.set(try? JSONEncoder().encode(settings), forKey: "settings")
    }

    /// Categorías que se ven en cuadrícula en vez de lista.
    var gridCategories: Set<String> {
        get { Set(defaults.stringArray(forKey: "gridCategories") ?? []) }
        nonmutating set { defaults.set(newValue.sorted(), forKey: "gridCategories") }
    }

    /// Tarjetas favoritas (ids), en el orden en que se marcaron.
    var favorites: [String] {
        get { defaults.stringArray(forKey: "favorites") ?? [] }
        nonmutating set { defaults.set(newValue, forKey: "favorites") }
    }

    /// Últimas tarjetas tocadas (ids), la más reciente primero.
    var recents: [String] {
        get { defaults.stringArray(forKey: "recents") ?? [] }
        nonmutating set { defaults.set(newValue, forKey: "recents") }
    }

    /// Categorías base que este usuario ya recibió, por si después las borró.
    var baseCategories: Set<String> {
        get { Set(defaults.stringArray(forKey: "baseCategories") ?? []) }
        nonmutating set { defaults.set(newValue.sorted(), forKey: "baseCategories") }
    }
}
