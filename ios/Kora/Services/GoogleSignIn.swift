import CryptoKit
import Foundation

/// Entrar con Google desde el navegador del sistema (OAuth con PKCE), sin el SDK de Google. Uso: se abre `url`,
/// Google vuelve a la app por `scheme` y `token` cambia esa respuesta por el pase que pide Firebase.
struct GoogleSignIn {
    let clientID: String
    private let verifier = GoogleSignIn.randomText()
    private let state = GoogleSignIn.randomText()

    init(clientID: String) {
        self.clientID = clientID
    }

    /// El ID de cliente al revés: `com.googleusercontent.apps.123`.
    var scheme: String { clientID.split(separator: ".").reversed().joined(separator: ".") }

    private var redirect: String { "\(scheme):/oauth2redirect" }

    var url: URL {
        let challenge = Data(SHA256.hash(data: Data(verifier.utf8))).base64URL
        let parameters = [
            "client_id": clientID, "redirect_uri": redirect, "response_type": "code", "scope": "openid email profile",
            "code_challenge": challenge, "code_challenge_method": "S256", "state": state,
        ]
        return URL(string: "https://accounts.google.com/o/oauth2/v2/auth?\(parameters.formEncoded)")!
    }

    func token(from callback: URL, http: HTTPClient = .live) async throws -> String {
        struct Answer: Decodable {
            let id_token: String
        }
        let items = URLComponents(url: callback, resolvingAgainstBaseURL: false)?.queryItems ?? []
        guard items.first(where: { $0.name == "state" })?.value == state,
              let code = items.first(where: { $0.name == "code" })?.value
        else { throw Self.failure }
        let response = try await http.send(.form(URL(string: "https://oauth2.googleapis.com/token")!, [
            "client_id": clientID, "code": code, "code_verifier": verifier,
            "grant_type": "authorization_code", "redirect_uri": redirect,
        ]))
        guard let answer = try? JSONDecoder().decode(Answer.self, from: response.body) else { throw Self.failure }
        return answer.id_token
    }

    private static let failure = AuthError(message: "No se pudo entrar con Google. Inténtalo de nuevo.")

    private static func randomText() -> String {
        Data((0..<32).map { _ in UInt8.random(in: .min ... .max) }).base64URL
    }
}

private extension Data {
    /// Base64 con los caracteres que admite una dirección web.
    var base64URL: String {
        base64EncodedString()
            .replacingOccurrences(of: "+", with: "-")
            .replacingOccurrences(of: "/", with: "_")
            .replacingOccurrences(of: "=", with: "")
    }
}
