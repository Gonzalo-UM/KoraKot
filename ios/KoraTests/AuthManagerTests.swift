import XCTest
@testable import Kora

/// Lo que responde Firebase al entrar.
private func account(_ name: String = "Ana", lasts seconds: Int = 3600) -> Data {
    Data("""
    {
        "localId": "u1", "email": "ana@kora.test", "displayName": "\(name)",
        "idToken": "t1", "refreshToken": "r/1+", "expiresIn": "\(seconds)"
    }
    """.utf8)
}

/// La cuenta: entrar, registrarse y conservar la sesión.
final class AuthManagerTests: XCTestCase {
    /// Firebase de mentira y el llavero, en memoria.
    private final class Fake: @unchecked Sendable {
        var requests: [(url: String, body: String)] = []
        var saved: Data?
        var respond: (String) throws -> (body: Data, status: Int) = { _ in (Data(), 500) }

        var auth: AuthManager {
            AuthManager(
                apiKey: "clave",
                http: HTTPClient { [self] request in
                    let url = request.url?.absoluteString ?? ""
                    requests.append((url, String(decoding: request.httpBody ?? Data(), as: UTF8.self)))
                    return try respond(url)
                },
                storage: SecureStorage(load: { [self] in saved }, save: { [self] in saved = $0 })
            )
        }
    }

    private let fake = Fake()

    func testKeepsTheSession() async throws {
        fake.respond = { _ in (account(), 200) }
        let session = try await fake.auth.signIn(email: "ana@kora.test", password: "secreta")
        XCTAssertEqual(session, UserSession(uid: "u1", email: "ana@kora.test", name: "Ana"))
        XCTAssertEqual(
            fake.requests.first?.url, "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=clave"
        )
        // Al abrir la app de nuevo sigue ahí, y el pase vigente no se vuelve a pedir
        let reopened = fake.auth
        XCTAssertEqual(reopened.savedSession, session)
        let pass = try await reopened.token()
        XCTAssertEqual(pass, "t1")
        XCTAssertEqual(fake.requests.count, 1)
    }

    func testRenewsAnExpiredPass() async throws {
        fake.respond = { url in
            if url.contains("securetoken") {
                return (Data(#"{"id_token": "t2", "refresh_token": "r2", "expires_in": "3600"}"#.utf8), 200)
            }
            return (account(lasts: 0), 200)
        }
        let auth = fake.auth
        _ = try await auth.signIn(email: "ana@kora.test", password: "secreta")
        let pass = try await auth.token()
        XCTAssertEqual(pass, "t2")
        XCTAssertEqual(fake.requests.last?.body, "grant_type=refresh_token&refresh_token=r%2F1%2B")
        let same = try await auth.token()
        XCTAssertEqual(same, "t2")
        XCTAssertEqual(fake.requests.count, 2)
    }

    func testKeepsTheSessionWithoutInternet() async throws {
        fake.respond = { _ in (account(lasts: 0), 200) }
        let auth = fake.auth
        _ = try await auth.signIn(email: "ana@kora.test", password: "secreta")
        fake.respond = { _ in throw NetworkError() }
        do {
            _ = try await auth.token()
            XCTFail("Sin internet no puede renovar el pase")
        } catch {
            XCTAssertTrue(error is NetworkError)
        }
        XCTAssertEqual(fake.auth.savedSession?.uid, "u1")
    }

    func testTellsWhenTheAccountNoLongerWorks() async throws {
        fake.respond = { url in url.contains("securetoken") ? (Data(), 400) : (account(lasts: 0), 200) }
        let auth = fake.auth
        _ = try await auth.signIn(email: "ana@kora.test", password: "secreta")
        do {
            _ = try await auth.token()
            XCTFail("La cuenta ya no sirve")
        } catch {
            XCTAssertTrue(error is AuthError)
        }
    }

    func testSignsUpWithTheChosenName() async throws {
        // Aunque falle al guardar el nombre en la cuenta
        fake.respond = { url in url.contains(":update") ? (Data(), 500) : (account(""), 200) }
        let session = try await fake.auth.signUp(name: "Anita", email: "ana@kora.test", password: "secreta")
        XCTAssertEqual(session.name, "Anita")
        XCTAssertEqual(fake.requests.count, 2)
    }

    func testSignsInWithGoogle() async throws {
        fake.respond = { _ in (account(), 200) }
        _ = try await fake.auth.signIn(googleToken: "abc.def")
        XCTAssertTrue(fake.requests[0].body.contains("id_token=abc.def&providerId=google.com"))
    }

    func testExplainsErrors() async {
        fake.respond = { _ in (Data(#"{"error": {"message": "INVALID_LOGIN_CREDENTIALS"}}"#.utf8), 400) }
        do {
            _ = try await fake.auth.signIn(email: "ana@kora.test", password: "mala")
            XCTFail("La contraseña no era correcta")
        } catch {
            XCTAssertEqual(error.localizedDescription, "El correo o la contraseña no son correctos.")
        }
        XCTAssertNil(fake.saved)
    }

    func testSignOutForgetsEverything() async throws {
        fake.respond = { _ in (account(), 200) }
        let auth = fake.auth
        _ = try await auth.signIn(email: "ana@kora.test", password: "secreta")
        await auth.signOut()
        XCTAssertNil(fake.saved)
        XCTAssertNil(fake.auth.savedSession)
    }

    func testGoogleAddress() throws {
        let google = GoogleSignIn(clientID: "123-abc.apps.googleusercontent.com")
        XCTAssertEqual(google.scheme, "com.googleusercontent.apps.123-abc")
        let address = google.url.absoluteString
        XCTAssertTrue(address.contains("redirect_uri=com.googleusercontent.apps.123-abc%3A%2Foauth2redirect"), address)
        XCTAssertTrue(address.contains("code_challenge_method=S256"), address)
    }
}
