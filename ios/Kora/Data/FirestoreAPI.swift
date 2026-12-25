import Foundation

/// Proyecto de Firebase de Kora. Se lee de `firestore.json`, que no se sube al repositorio (ver README).
struct FirestoreConfig: Decodable, Sendable {
    let projectId: String
    let apiKey: String
    /// ID de cliente de iOS de Google; sin él no se muestra "Continuar con Google".
    var googleIosClientId: String?

    static func load() throws -> FirestoreConfig {
        guard let url = Bundle.main.url(forResource: "firestore", withExtension: "json") else {
            throw CocoaError(.fileNoSuchFile)
        }
        return try JSONDecoder().decode(FirestoreConfig.self, from: Data(contentsOf: url))
    }
}

/// Firestore respondió con un error (permisos, documento inexistente…).
struct FirestoreError: LocalizedError {
    let status: Int

    /// El servidor está ocupado o con problemas: conviene volver a intentarlo más tarde.
    var isTemporary: Bool { [401, 408, 429].contains(status) || status >= 500 }

    var errorDescription: String? { "El servidor respondió con el error \(status)." }
}

enum FirestoreCollection: String, Codable, Sendable {
    case categories, cards
}

struct FirestoreDocument: Codable, Equatable, Sendable {
    private enum CodingKeys: String, CodingKey {
        case name, fields, updateTime
    }

    /// Ruta completa: `projects/…/documents/cards/abc`.
    let name: String
    var fields: Fields
    /// Cambia cada vez que se guarda el documento.
    var updateTime = ""

    var id: String { name.split(separator: "/").last.map(String.init) ?? name }
}

extension FirestoreDocument {
    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        self.init(
            name: try container.decode(String.self, forKey: .name),
            // Firestore omite "fields" si el documento no tiene ninguno
            fields: try container.decodeIfPresent(Fields.self, forKey: .fields) ?? [:],
            updateTime: try container.decodeIfPresent(String.self, forKey: .updateTime) ?? ""
        )
    }
}

/// Un cambio por enviar a Firestore.
struct PendingChange: Codable, Equatable, Sendable {
    enum Kind: String, Codable, Sendable {
        case create, update, delete
    }

    let kind: Kind
    let collection: FirestoreCollection
    let id: String
    var fields: Fields = [:]
}

/// Lo mínimo de Firestore que usa Kora, por su API web y sin el SDK de Firebase. Cada petición lleva
/// el pase del usuario (`token`), para que las reglas de seguridad sepan quién pide los datos.
struct FirestoreAPI: Sendable {
    let config: FirestoreConfig
    let http: HTTPClient
    let token: @Sendable () async throws -> String

    private var root: String { "https://firestore.googleapis.com/v1/\(database)" }
    private var database: String { "projects/\(config.projectId)/databases/(default)/documents" }

    func documentName(_ collection: FirestoreCollection, _ id: String) -> String {
        "\(database)/\(collection.rawValue)/\(id)"
    }

    /// Documentos de un dueño; con `select`, solo esos campos (por ejemplo, sin las fotos, que pesan mucho).
    func query(
        _ collection: FirestoreCollection, owner: String, select: [String]? = nil
    ) async throws -> [FirestoreDocument] {
        struct Row: Decodable {
            let document: FirestoreDocument?
        }
        var query: Fields = [
            "from": [["collectionId": .string(collection.rawValue)]],
            "where": ["fieldFilter": ["field": ["fieldPath": "ownerId"], "op": "EQUAL", "value": .text(owner)]],
        ]
        if let select {
            query["select"] = ["fields": .array(select.map { ["fieldPath": .string($0)] })]
        }
        let body = try await request("POST", "\(root):runQuery", body: ["structuredQuery": .object(query)])
        return try JSONDecoder().decode([Row].self, from: body).compactMap(\.document)
    }

    /// Lee varios documentos de una vez, solo con los campos pedidos.
    func documents(_ names: [String], select: [String]) async throws -> [FirestoreDocument] {
        struct Row: Decodable {
            let found: FirestoreDocument?
        }
        var found: [FirestoreDocument] = []
        for start in stride(from: 0, to: names.count, by: 100) {
            let page = names[start..<min(start + 100, names.count)]
            let body = try await request("POST", "\(root):batchGet", body: [
                "documents": .array(page.map { .string($0) }),
                "mask": ["fieldPaths": .array(select.map { .string($0) })],
            ])
            found += try JSONDecoder().decode([Row].self, from: body).compactMap(\.found)
        }
        return found
    }

    /// Envía un cambio y devuelve la nueva fecha de modificación del documento.
    @discardableResult
    func send(_ change: PendingChange) async throws -> String {
        struct Saved: Decodable {
            let updateTime: String?
        }
        let collection = "\(root)/\(change.collection.rawValue)"
        let document = "\(collection)/\(change.id)"
        let body: Data
        switch change.kind {
        case .create:
            body = try await request("POST", collection, query: ["documentId=\(change.id)"], body: ["fields": .object(change.fields)])
        case .update:
            // Solo los campos cambiados, y solo si el documento sigue existiendo
            let mask = change.fields.keys.sorted().map { "updateMask.fieldPaths=\($0)" }
            body = try await request(
                "PATCH", document, query: mask + ["currentDocument.exists=true"], body: ["fields": .object(change.fields)]
            )
        case .delete:
            body = try await request("DELETE", document)
        }
        return (try? JSONDecoder().decode(Saved.self, from: body))?.updateTime ?? ""
    }

    private func request(
        _ method: String, _ address: String, query: [String] = [], body: JSONValue? = nil
    ) async throws -> Data {
        let parameters = (query + ["key=\(config.apiKey)"]).joined(separator: "&")
        guard let url = URL(string: "\(address)?\(parameters)") else { throw URLError(.badURL) }
        let pass = try await token()
        var request = try URLRequest.json(method, url, body: body)
        request.setValue("Bearer \(pass)", forHTTPHeaderField: "Authorization")
        let response = try await http.send(request)
        guard (200..<300).contains(response.status) else { throw FirestoreError(status: response.status) }
        return response.body
    }
}
