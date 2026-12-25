import SwiftUI

/// Lo que vive mientras la app está abierta: la cuenta, la voz y el usuario que tiene la sesión iniciada.
@MainActor
final class AppModel: ObservableObject {
    /// `nil` = hay que mostrar el inicio de sesión.
    @Published private(set) var user: UserModel?

    let auth: AuthManager
    /// Para "Continuar con Google"; `nil` si no está configurado.
    let googleClientID: String?

    private let config: FirestoreConfig
    private let voice = KoraVoice()

    init() {
        guard let config = try? FirestoreConfig.load() else {
            fatalError("Falta firestore.json o tiene un error: ver README.md")
        }
        self.config = config
        googleClientID = config.googleIosClientId.flatMap { $0.isEmpty ? nil : $0 }
        // El llavero sobrevive al desinstalar la app: en una instalación nueva se parte sin sesión
        if !UserDefaults.standard.bool(forKey: "wasOpened") {
            SecureStorage.keychain.save(nil)
            UserDefaults.standard.set(true, forKey: "wasOpened")
        }
        auth = AuthManager(apiKey: config.apiKey)
        voice.prepare()
        #if DEBUG
        if Demo.isOn {
            user = Demo.user(voice: voice)
            return
        }
        #endif
        if let session = auth.savedSession { open(session) }
    }

    /// Abre la app con las tarjetas y los ajustes de un usuario.
    func open(_ session: UserSession) {
        let auth = self.auth
        let repository = CardRepository(
            api: FirestoreAPI(config: config, http: .live, token: { try await auth.token() }),
            ownerID: session.uid,
            copies: JSONFolder(named: "offline-\(session.uid)"),
            images: JSONFolder(named: "cards-media", backedUp: false)
        )
        let defaults = UserDefaults(suiteName: "kora-settings-\(session.uid)") ?? .standard
        user = UserModel(
            session: session, projectID: config.projectId, repository: repository,
            store: SettingsStore(defaults: defaults, defaultName: session.name), voice: voice
        )
    }

    /// Las tarjetas quedan guardadas: vuelven a estar al entrar de nuevo.
    func signOut() {
        voice.stop()
        user = nil
        Task { await auth.signOut() }
    }
}
