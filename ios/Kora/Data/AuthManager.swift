import Foundation
import Security

/// Usuario con la sesión iniciada.
struct UserSession: Codable, Equatable, Sendable {
    let uid: String
    let email: String
    let name: String
}

/// Problema con la cuenta o el inicio de sesión, con un mensaje listo para mostrar.
struct AuthError: LocalizedError, Equatable {
    let message: String

    var errorDescription: String? { message }
}

/// Inicio de sesión con Firebase Authentication por su API web: con correo y contraseña o con Google.
/// La sesión queda guardada en el llavero del dispositivo.
actor AuthManager {
    private struct Credentials: Codable {
        let user: UserSession
        var idToken: String
        var refreshToken: String
        var expiresAt: Date
    }

    /// Respuesta de Firebase al entrar.
    private struct Account: Decodable {
        let localId: String
        let email: String?
        let displayName: String?
        let fullName: String?
        let idToken: String
        let refreshToken: String
        let expiresIn: String?
    }

    /// Sesión que había al abrir la app.
    nonisolated let savedSession: UserSession?

    private let apiKey: String
    private let http: HTTPClient
    private let storage: SecureStorage
    private var credentials: Credentials?

    init(apiKey: String, http: HTTPClient = .live, storage: SecureStorage = .keychain) {
        self.apiKey = apiKey
        self.http = http
        self.storage = storage
        let saved = storage.load().flatMap { try? JSONDecoder().decode(Credentials.self, from: $0) }
        credentials = saved
        savedSession = saved?.user
    }

    func signIn(email: String, password: String) async throws -> UserSession {
        let account = try await enter("signInWithPassword", [
            "email": .string(email), "password": .string(password), "returnSecureToken": .bool(true),
        ])
        return open(account)
    }

    func signUp(name: String, email: String, password: String) async throws -> UserSession {
        let account = try await enter("signUp", [
            "email": .string(email), "password": .string(password), "returnSecureToken": .bool(true),
        ])
        // El nombre queda en la cuenta, para verlo también en otros dispositivos
        _ = try? await call("update", ["idToken": .string(account.idToken), "displayName": .string(name)])
        return open(account, name: name)
    }

    /// Entra con el pase que entrega Google (ver `GoogleSignIn`).
    func signIn(googleToken: String) async throws -> UserSession {
        let account = try await enter("signInWithIdp", [
            "postBody": .string(["id_token": googleToken, "providerId": "google.com"].formEncoded),
            "requestUri": "http://localhost",
            "returnIdpCredential": .bool(true),
            "returnSecureToken": .bool(true),
        ])
        return open(account)
    }

    func sendPasswordReset(email: String) async throws {
        _ = try await call("sendOobCode", ["requestType": "PASSWORD_RESET", "email": .string(email)])
    }

    func signOut() {
        keep(nil)
    }

    /// Pase vigente para Firestore. Dura una hora; si venció, pide otro.
    func token() async throws -> String {
        guard let current = credentials else { throw Self.sessionEnded }
        if current.expiresAt.timeIntervalSinceNow > 60 { return current.idToken }

        struct Renewed: Decodable {
            let id_token: String
            let refresh_token: String
            let expires_in: String
        }
        let url = URL(string: "https://securetoken.googleapis.com/v1/token?key=\(apiKey)")!
        let response = try await http.send(.form(url, ["grant_type": "refresh_token", "refresh_token": current.refreshToken]))
        // 400 o 403: la cuenta se borró, se desactivó o cambió de contraseña
        if response.status == 400 || response.status == 403 { throw Self.sessionEnded }
        guard let renewed = try? JSONDecoder().decode(Renewed.self, from: response.body) else { throw NetworkError() }
        // Mientras se pedía pudo cerrarse la sesión
        guard credentials?.user == current.user else { throw Self.sessionEnded }
        keep(Credentials(
            user: current.user, idToken: renewed.id_token, refreshToken: renewed.refresh_token,
            expiresAt: Self.expiry(renewed.expires_in)
        ))
        return renewed.id_token
    }

    private static let sessionEnded = AuthError(message: "Tu sesión terminó. Cierra sesión y vuelve a entrar.")

    private static func expiry(_ seconds: String?) -> Date {
        Date(timeIntervalSinceNow: seconds.flatMap { TimeInterval($0) } ?? 3600)
    }

    private func open(_ account: Account, name: String? = nil) -> UserSession {
        let email = account.email ?? ""
        let names = [name, account.displayName, account.fullName].compactMap { $0 }
        let user = UserSession(
            uid: account.localId, email: email,
            name: names.first { !$0.isEmpty } ?? email.split(separator: "@").first.map(String.init) ?? ""
        )
        keep(Credentials(
            user: user, idToken: account.idToken, refreshToken: account.refreshToken,
            expiresAt: Self.expiry(account.expiresIn)
        ))
        return user
    }

    private func keep(_ credentials: Credentials?) {
        self.credentials = credentials
        storage.save(credentials.flatMap { try? JSONEncoder().encode($0) })
    }

    private func enter(_ method: String, _ body: JSONValue) async throws -> Account {
        try JSONDecoder().decode(Account.self, from: await call(method, body))
    }

    private func call(_ method: String, _ body: JSONValue) async throws -> Data {
        let url = URL(string: "https://identitytoolkit.googleapis.com/v1/accounts:\(method)?key=\(apiKey)")!
        let response = try await http.send(.json("POST", url, body: body))
        guard response.status == 200 else {
            let answer = try? JSONDecoder().decode(JSONValue.self, from: response.body)
            throw AuthError(message: Self.explain(answer?["error"]?["message"]?.string ?? ""))
        }
        return response.body
    }

    /// Mensaje en español para los códigos de error de Firebase.
    static func explain(_ code: String) -> String {
        let messages: [(codes: [String], text: String)] = [
            (["EMAIL_EXISTS"], "Ya existe una cuenta con ese correo. Prueba entrar."),
            (["INVALID_LOGIN_CREDENTIALS", "INVALID_PASSWORD", "EMAIL_NOT_FOUND"], "El correo o la contraseña no son correctos."),
            (["INVALID_EMAIL"], "Ese correo no es válido."),
            (["WEAK_PASSWORD", "MISSING_PASSWORD"], "La contraseña debe tener al menos 6 caracteres."),
            (["USER_DISABLED"], "Esta cuenta está desactivada."),
            (["TOO_MANY_ATTEMPTS"], "Demasiados intentos. Espera un momento e inténtalo de nuevo."),
            (["CONFIGURATION_NOT_FOUND", "OPERATION_NOT_ALLOWED", "PASSWORD_LOGIN_DISABLED"],
             "El inicio de sesión aún no está activado en Firebase."),
            (["INVALID_IDP_RESPONSE"], "Google no aceptó el inicio de sesión. Inténtalo de nuevo."),
        ]
        return messages.first { $0.codes.contains(where: code.hasPrefix) }?.text ?? "No se pudo iniciar sesión (\(code))."
    }
}

/// Dónde se guarda la sesión: el llavero del dispositivo o, en las pruebas, la memoria.
struct SecureStorage: Sendable {
    let load: @Sendable () -> Data?
    /// Guarda los datos; con `nil`, los borra.
    let save: @Sendable (Data?) -> Void

    static let keychain = SecureStorage(
        load: {
            var query = keychainItem
            query[kSecReturnData as String] = true
            var result: CFTypeRef?
            SecItemCopyMatching(query as CFDictionary, &result)
            return result as? Data
        },
        save: { data in
            SecItemDelete(keychainItem as CFDictionary)
            guard let data else { return }
            var item = keychainItem
            item[kSecValueData as String] = data
            item[kSecAttrAccessible as String] = kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
            SecItemAdd(item as CFDictionary, nil)
        }
    )

    private static var keychainItem: [String: Any] {
        [kSecClass as String: kSecClassGenericPassword, kSecAttrService as String: "com.kora.app.session"]
    }
}
