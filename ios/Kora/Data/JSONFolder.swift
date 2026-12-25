import Foundation

/// Carpeta privada de la app con archivos JSON.
struct JSONFolder: Sendable {
    let url: URL

    init(url: URL) {
        self.url = url
        try? FileManager.default.createDirectory(at: url, withIntermediateDirectories: true)
    }

    /// Carpeta que se conserva al actualizar la app. Queda fuera de la copia de iCloud si `backedUp` es falso
    /// (lo que se puede volver a descargar no debe ocupar espacio ahí).
    init(named name: String, backedUp: Bool = true) {
        var url = URL.applicationSupportDirectory.appendingPathComponent(name, isDirectory: true)
        self.init(url: url)
        if !backedUp {
            var values = URLResourceValues()
            values.isExcludedFromBackup = true
            try? url.setResourceValues(values)
        }
    }

    func read<Value: Decodable>(_ name: String, as type: Value.Type = Value.self) -> Value? {
        guard let data = try? Data(contentsOf: file(name)) else { return nil }
        return try? JSONDecoder().decode(type, from: data)
    }

    func write<Value: Encodable>(_ value: Value, as name: String) {
        guard let data = try? JSONEncoder().encode(value) else { return }
        try? data.write(to: file(name), options: .atomic)
    }

    func delete(_ name: String) {
        try? FileManager.default.removeItem(at: file(name))
    }

    private func file(_ name: String) -> URL {
        url.appendingPathComponent(name).appendingPathExtension("json")
    }
}
