#if DEBUG
import UIKit

/// Tarjetas de ejemplo, para probar la app sin cuenta ni internet. Se abre con el argumento `-demo`; además,
/// `-tema artico` elige el tema y `-quieto` apaga las animaciones.
@MainActor
enum Demo {
    private static let arguments = ProcessInfo.processInfo.arguments

    static var isOn: Bool { arguments.contains("-demo") }

    static func user(voice: KoraVoice) -> UserModel {
        ReadAloud.start()
        // Siempre parte de cero
        let folder = FileManager.default.temporaryDirectory.appendingPathComponent("demo", isDirectory: true)
        try? FileManager.default.removeItem(at: folder)
        UserDefaults.standard.removePersistentDomain(forName: "demo")
        let copies = JSONFolder(url: folder.appendingPathComponent("copias"))
        let images = JSONFolder(url: folder.appendingPathComponent("fotos"))
        let store = SettingsStore(defaults: UserDefaults(suiteName: "demo") ?? .standard, defaultName: "Ana")

        copies.write(categories.map { document($0, in: .categories) }, as: "categories")
        copies.write(cards.map { document($0, in: .cards) }, as: "cards")
        for (card, drawing) in drawings {
            images.write(["updateTime": "", "image": CardPhoto.dataURL(from: Art.image(drawing)) ?? ""], as: card)
        }

        var settings = store.load()
        if let theme = value(of: "-tema") { settings.use(.named(theme)) }
        settings.animations = !arguments.contains("-quieto")
        store.save(settings)
        store.favorites = ["c1", "c3"]
        store.recents = ["c2", "c5"]

        let offline = HTTPClient { _ in throw NetworkError() }
        let config = FirestoreConfig(projectId: "demo", apiKey: "")
        return UserModel(
            session: UserSession(uid: "demo", email: "demo@kora.test", name: "Ana"), projectID: config.projectId,
            repository: CardRepository(
                api: FirestoreAPI(config: config, http: offline, token: { "" }), ownerID: "demo", copies: copies, images: images
            ),
            store: store, voice: voice
        )
    }

    private static func value(of option: String) -> String? {
        guard let index = arguments.firstIndex(of: option), index + 1 < arguments.count else { return nil }
        return arguments[index + 1]
    }

    private static func document(_ values: [String: String], in collection: FirestoreCollection) -> FirestoreDocument {
        FirestoreDocument(name: "demo/\(collection.rawValue)/\(values["id"] ?? "")", fields: values.mapValues { .text($0) })
    }

    // Campos de cada documento, con los nombres que tienen en Firestore

    private static let categories = [
        [
            "id": "animales", "name": "Animales", "icon": "🦊",
            "subcategories": #"[{"id":"nocturnos","name":"Nocturnos","icon":"🌙"},{"id":"mascotas","name":"Mascotas"}]"#,
        ],
        ["id": "comida", "name": "Comida", "icon": "🍎"],
        ["id": "frases", "name": "Frases", "icon": "💬"],
    ]

    private static let cards = [
        [
            "id": "c1", "title": "Búho", "description": "Vuela de noche", "categoryId": "animales",
            "subcategoryId": "nocturnos", "design": "clasico", "frame": "noche", "background": "noche", "color": "morado",
        ],
        [
            "id": "c2", "title": "Pudú", "description": "Vive en el bosque", "categoryId": "animales",
            "design": "destacado", "frame": "hongos", "background": "bosque", "color": "amarillo",
        ],
        [
            "id": "c3", "title": "Gata", "description": "Dice miau", "categoryId": "animales", "subcategoryId": "mascotas",
            "design": "vertical", "frame": "ramitas", "background": "hojas", "color": "blanco",
        ],
        [
            "id": "c4", "title": "Yo quiero", "categoryId": "frases",
            "design": "compacto", "frame": "ninguno", "background": "ninguno", "color": "rosa",
        ],
        [
            "id": "c5", "title": "Mariposa", "description": "Tiene alas azules", "categoryId": "animales",
            "design": "cuadrado", "frame": "helechos", "background": "lunares", "color": "azul",
        ],
        [
            "id": "c6", "title": "Agua", "description": "Para la sed", "categoryId": "comida",
            "design": "clasico", "frame": "bellotas", "background": "suelo", "color": "#0e7490",
        ],
    ]

    /// Dibujo que hace de foto en cada tarjeta.
    private static let drawings = [
        "c1": "animal_buho", "c2": "animal_pudu", "c3": "animal_gatita_de_pie", "c5": "animal_morpho_azul",
    ]
}
#endif
