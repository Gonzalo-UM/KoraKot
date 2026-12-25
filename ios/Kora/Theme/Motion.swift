import SwiftUI

/// Movimientos como funciones del tiempo, en segundos: dan la posición de cada instante sin guardar nada.
/// Sin hora (`nil`) dan la posición de reposo.
enum Motion {
    static var now: Double { Date.now.timeIntervalSinceReferenceDate }

    /// Avance de 0 a 1, con comienzo y final suaves.
    static func ease(_ progress: Double) -> Double {
        let x = min(max(progress, 0), 1)
        return x * x * (3 - 2 * x)
    }

    /// Avance de 0 a 1 de algo que comienza en `start` y dura `duration`.
    static func progress(_ time: Double, from start: Double = 0, lasting duration: Double) -> Double {
        min(max((time - start) / duration, 0), 1)
    }

    /// Sube de 0 a 1 en `ramp` segundos, se queda ahí y baja al terminar `duration`.
    static func envelope(_ time: Double, lasting duration: Double, ramp: Double) -> Double {
        min(max(min(time, duration - time) / ramp, 0), 1)
    }

    /// Avanza de 0 a 1 y vuelve a empezar, una y otra vez.
    static func loop(_ time: Double?, duration: Double, phase: Double = 0) -> Double {
        let turns = (time ?? 0) / duration + phase
        return turns - turns.rounded(.down)
    }

    /// Va de un valor a otro y vuelve, una y otra vez; cada ida dura `duration`.
    static func swing(_ time: Double?, from start: Double, to end: Double, duration: Double) -> Double {
        guard let time else { return (start + end) / 2 }
        let phase = loop(time, duration: duration * 2) * 2
        return start + (end - start) * ease(phase < 1 ? phase : 2 - phase)
    }
}

/// Redibuja su contenido unas 30 veces por segundo, dándole la hora. Con las animaciones apagadas, o si otra
/// pantalla lo tapa, queda quieto y la hora es `nil`.
struct Animated<Content: View>: View {
    @ViewBuilder let content: (Double?) -> Content
    @Environment(\.isAnimated) private var isAnimated

    var body: some View {
        TimelineView(.animation(minimumInterval: 1 / 30, paused: !isAnimated)) { timeline in
            content(isAnimated ? timeline.date.timeIntervalSinceReferenceDate : nil)
        }
    }
}

private struct IsAnimatedKey: EnvironmentKey {
    static let defaultValue = true
}

extension EnvironmentValues {
    /// Los dibujos se mueven. Es falso si se apagó en Configuración, si el dispositivo pide reducir el movimiento
    /// o si la pantalla está tapada.
    var isAnimated: Bool {
        get { self[IsAnimatedKey.self] }
        set { self[IsAnimatedKey.self] = newValue }
    }
}
