import XCTest
@testable import Kora

/// Servidor de mentira: responde como Firestore a lo que pide la app.
actor FakeFirestore {
    private struct Saved {
        let name: String
        var fields: Fields
        var version: Int
    }

    private static let root = "projects/prueba/databases/(default)/documents"

    /// Lo que se le ha pedido: `POST :runQuery`, `PATCH cards/buho`…
    private(set) var requests: [String] = []
    /// Los pases que han mostrado al pedir.
    private(set) var passes: Set<String> = []
    var isOnline = true
    private var saved: [Saved] = []
    private var lastVersion = 0

    func setOnline(_ isOnline: Bool) {
        self.isOnline = isOnline
        requests = []
    }

    // MARK: Lo que hay guardado

    func put(_ path: String, _ values: [String: String]) {
        lastVersion += 1
        let name = "\(Self.root)/\(path)"
        saved.removeAll { $0.name == name }
        saved.append(Saved(name: name, fields: values.mapValues { .text($0) }, version: lastVersion))
    }

    /// Texto de un campo; `nil` si el documento no existe.
    func text(_ path: String, _ field: String) -> String? {
        saved.first { $0.name == "\(Self.root)/\(path)" }?.fields.text(field)
    }

    func ids(_ collection: String) -> [String] {
        saved.filter { $0.name.hasPrefix("\(Self.root)/\(collection)/") }.map { String($0.name.split(separator: "/").last!) }
    }

    // MARK: Respuestas

    func respond(to request: URLRequest) throws -> (body: Data, status: Int) {
        guard isOnline else { throw NetworkError() }
        let address = URLComponents(url: request.url!, resolvingAgainstBaseURL: false)!
        let parameters = address.queryItems ?? []
        XCTAssertEqual(address.host, "firestore.googleapis.com")
        XCTAssertEqual(parameters.last, URLQueryItem(name: "key", value: "clave"))
        passes.insert(request.value(forHTTPHeaderField: "Authorization") ?? "")

        let name = String(address.path.dropFirst("/v1/".count))
        let method = request.httpMethod ?? ""
        requests.append("\(method) \(name.dropFirst(Self.root.count).drop { $0 == "/" })")
        let body = try request.httpBody.map { try JSONDecoder().decode(JSONValue.self, from: $0) } ?? .null

        switch (method, name) {
        case ("POST", "\(Self.root):runQuery"):
            return try answer(query(body))
        case ("POST", "\(Self.root):batchGet"):
            return try answer(batch(body))
        case ("POST", _):
            let created = "\(name)/\(parameters.first { $0.name == "documentId" }?.value ?? "")"
            guard !saved.contains(where: { $0.name == created }) else { return (Data(), 409) }
            saved.append(Saved(name: created, fields: body["fields"]?.object ?? [:], version: 0))
            return try answer(newVersion(of: saved.count - 1))
        case ("PATCH", _):
            guard let index = saved.firstIndex(where: { $0.name == name }) else { return (Data(), 404) }
            for parameter in parameters where parameter.name == "updateMask.fieldPaths" {
                let field = parameter.value ?? ""
                saved[index].fields[field] = body["fields"]?[field]
            }
            return try answer(newVersion(of: index))
        case ("DELETE", _):
            saved.removeAll { $0.name == name }
            return try answer([:])
        default:
            return (Data(), 400)
        }
    }

    private func answer(_ value: JSONValue) throws -> (body: Data, status: Int) {
        (try JSONEncoder().encode(value), 200)
    }

    private func newVersion(of index: Int) -> JSONValue {
        lastVersion += 1
        saved[index].version = lastVersion
        return document(saved[index], only: nil)
    }

    private func query(_ body: JSONValue) -> JSONValue {
        let query = body["structuredQuery"]
        let collection = query?["from"]?.array?.first?["collectionId"]?.string ?? ""
        let filter = query?["where"]?["fieldFilter"]
        let field = filter?["field"]?["fieldPath"]?.string ?? ""
        let selected = query?["select"]?["fields"]?.array?.compactMap { $0["fieldPath"]?.string }
        let rows = saved
            .filter { $0.name.hasPrefix("\(Self.root)/\(collection)/") && $0.fields[field] == filter?["value"] }
            .map { JSONValue.object(["document": document($0, only: selected)]) }
        // Sin resultados, Firestore igual responde un elemento, sin "document"
        return .array(rows.isEmpty ? [["readTime": "ahora"]] : rows)
    }

    private func batch(_ body: JSONValue) -> JSONValue {
        let names = body["documents"]?.array?.compactMap(\.string) ?? []
        let selected = body["mask"]?["fieldPaths"]?.array?.compactMap(\.string)
        return .array(names.map { name in
            guard let found = saved.first(where: { $0.name == name }) else { return ["missing": .string(name)] }
            return ["found": document(found, only: selected)]
        })
    }

    private func document(_ saved: Saved, only selected: [String]?) -> JSONValue {
        [
            "name": .string(saved.name),
            "fields": .object(saved.fields.filter { selected?.contains($0.key) ?? true }),
            "updateTime": .string("v\(saved.version)"),
        ]
    }
}

private extension JSONValue {
    var object: Fields? {
        guard case .object(let values) = self else { return nil }
        return values
    }
}
