#if DEBUG
import UIKit

/// Diagnóstico: cuando la prueba lo pide, anota en un archivo lo que VoiceOver puede leer y dónde está.
enum ReadAloud {
    static func start() {
        guard let folder = ProcessInfo.processInfo.environment["LECTURA"] else { return }
        let request = folder + "/pide.txt"
        Task { @MainActor in
            while true {
                if let name = try? String(contentsOfFile: request, encoding: .utf8) {
                    try? read().joined(separator: "\n").write(toFile: "\(folder)/\(name).txt", atomically: true, encoding: .utf8)
                    try? FileManager.default.removeItem(atPath: request)
                }
                try? await Task.sleep(for: .milliseconds(200))
            }
        }
    }

    @MainActor
    private static func read() -> [String] {
        var lines: [String] = []
        for scene in UIApplication.shared.connectedScenes {
            guard let scene = scene as? UIWindowScene else { continue }
            for window in scene.windows where !window.isHidden { visit(window, depth: 0, lines: &lines) }
        }
        return lines
    }

    @MainActor
    private static func visit(_ object: NSObject, depth: Int, lines: inout [String]) {
        guard depth < 80, lines.count < 400 else { return }
        let view = object as? UIView
        if let view, view.isHidden || view.alpha < 0.01 { return }
        let isHidden = object.accessibilityElementsHidden
        if isHidden || object.isAccessibilityElement || view == nil {
            let frame = object.accessibilityFrame, point = object.accessibilityActivationPoint
            let place = [frame.minX, frame.minY, frame.width, frame.height].map(number).joined(separator: ",")
            let kind = isHidden ? "escondido" : object.isAccessibilityElement ? "elemento" : "grupo"
            let name = (object as? UIAccessibilityIdentification)?.accessibilityIdentifier ?? ""
            lines.append(
                String(repeating: " ", count: min(depth, 40)) + "\(kind) «\(object.accessibilityLabel ?? "")» \(name) [\(place)]"
                    + " toque \(number(point.x)),\(number(point.y))"
            )
        }
        if isHidden || object.isAccessibilityElement { return }
        var children = (object.accessibilityElements ?? []).compactMap { $0 as? NSObject }
        let count = object.accessibilityElementCount()
        if children.isEmpty, count != NSNotFound, count > 0 {
            children = (0..<count).compactMap { object.accessibilityElement(at: $0) as? NSObject }
        }
        if children.isEmpty, let view { children = view.subviews }
        for child in children { visit(child, depth: depth + 1, lines: &lines) }
    }

    private static func number(_ value: CGFloat) -> String {
        value.isFinite && abs(value) < 100_000 ? "\(Int(value))" : "?"
    }
}
#endif
