import Foundation

/// Cualquier valor JSON. Firestore envía cada campo como `{"stringValue": "…"}` y Kora lo guarda tal cual,
/// así no se pierde nada de lo que no conoce (por ejemplo, campos que agregue la app web).
enum JSONValue: Codable, Equatable, Sendable {
    case null
    case string(String)
    case bool(Bool)
    case number(Double)
    case array([JSONValue])
    case object([String: JSONValue])

    init(from decoder: Decoder) throws {
        let container = try decoder.singleValueContainer()
        if container.decodeNil() {
            self = .null
        } else if let value = try? container.decode(String.self) {
            self = .string(value)
        } else if let value = try? container.decode(Bool.self) {
            self = .bool(value)
        } else if let value = try? container.decode(Double.self) {
            self = .number(value)
        } else if let value = try? container.decode([JSONValue].self) {
            self = .array(value)
        } else {
            self = .object(try container.decode([String: JSONValue].self))
        }
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.singleValueContainer()
        switch self {
        case .null: try container.encodeNil()
        case .string(let value): try container.encode(value)
        case .bool(let value): try container.encode(value)
        case .number(let value): try container.encode(value)
        case .array(let value): try container.encode(value)
        case .object(let value): try container.encode(value)
        }
    }

    /// Valor de una clave, si es un objeto.
    subscript(key: String) -> JSONValue? {
        guard case .object(let values) = self else { return nil }
        return values[key]
    }

    var string: String? {
        guard case .string(let value) = self else { return nil }
        return value
    }

    var array: [JSONValue]? {
        guard case .array(let value) = self else { return nil }
        return value
    }
}

extension JSONValue: ExpressibleByStringLiteral, ExpressibleByArrayLiteral, ExpressibleByDictionaryLiteral {
    init(stringLiteral value: String) {
        self = .string(value)
    }

    init(arrayLiteral elements: JSONValue...) {
        self = .array(elements)
    }

    init(dictionaryLiteral elements: (String, JSONValue)...) {
        self = .object(Dictionary(elements, uniquingKeysWith: { _, last in last }))
    }
}

/// Campos de un documento de Firestore.
typealias Fields = [String: JSONValue]

extension JSONValue {
    /// Campo de texto de Firestore.
    static func text(_ value: String) -> JSONValue {
        ["stringValue": .string(value)]
    }

    /// Campo de fecha de Firestore.
    static func timestamp(_ date: Date) -> JSONValue {
        let formatter = ISO8601DateFormatter()
        formatter.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        return ["timestampValue": .string(formatter.string(from: date))]
    }
}

extension Dictionary where Key == String, Value == JSONValue {
    /// Texto de un campo; vacío si falta o no es texto.
    func text(_ name: String) -> String {
        self[name]?["stringValue"]?.string ?? ""
    }

    /// Como `text`, pero `nil` si está vacío.
    func optionalText(_ name: String) -> String? {
        let value = text(name)
        return value.isEmpty ? nil : value
    }
}
