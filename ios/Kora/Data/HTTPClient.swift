import Foundation

/// No se pudo hablar con el servidor: sin internet, sin señal o tiempo agotado.
struct NetworkError: LocalizedError {
    var errorDescription: String? { "No hay conexión a internet. Inténtalo de nuevo." }
}

/// Envía una petición y entrega el cuerpo y el código de la respuesta. Lanza `NetworkError` si no hay internet.
struct HTTPClient: Sendable {
    let send: @Sendable (URLRequest) async throws -> (body: Data, status: Int)

    static let live = HTTPClient { request in
        do {
            let (data, response) = try await session.data(for: request)
            return (data, (response as? HTTPURLResponse)?.statusCode ?? 0)
        } catch let error as URLError where error.code == .cancelled {
            throw CancellationError()
        } catch {
            throw NetworkError()
        }
    }

    // Sin caché en disco: las respuestas llevan datos del usuario y Kora ya guarda su propia copia.
    // Si la red no responde pronto se usa esa copia, en vez de dejar la pantalla esperando.
    private static let session: URLSession = {
        let configuration = URLSessionConfiguration.ephemeral
        configuration.timeoutIntervalForRequest = 15
        configuration.timeoutIntervalForResource = 60
        return URLSession(configuration: configuration)
    }()
}

extension URLRequest {
    static func json(_ method: String, _ url: URL, body: JSONValue? = nil) throws -> URLRequest {
        var request = URLRequest(url: url)
        request.httpMethod = method
        if let body {
            request.httpBody = try JSONEncoder().encode(body)
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        }
        return request
    }

    static func form(_ url: URL, _ values: [String: String]) -> URLRequest {
        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.httpBody = Data(values.formEncoded.utf8)
        request.setValue("application/x-www-form-urlencoded", forHTTPHeaderField: "Content-Type")
        return request
    }
}

extension Dictionary where Key == String, Value == String {
    /// `clave=valor&clave=valor`, para un formulario o una dirección web.
    var formEncoded: String {
        let allowed = CharacterSet(charactersIn: "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~")
        return map { "\($0.key)=\($0.value.addingPercentEncoding(withAllowedCharacters: allowed) ?? "")" }
            .sorted()
            .joined(separator: "&")
    }
}
