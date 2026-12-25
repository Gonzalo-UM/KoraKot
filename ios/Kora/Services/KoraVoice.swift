import AVFoundation
import SherpaOnnx

/// Las voces que se pueden elegir en Configuración.
enum VoiceOption: String, CaseIterable, Identifiable {
    case woman = "piper:1"
    case man = "piper:0"

    /// La voz guardada en los ajustes; si no hay ninguna, la de mujer.
    init(saved: String) {
        self = VoiceOption(rawValue: saved) ?? .woman
    }

    var id: String { rawValue }

    var label: String {
        switch self {
        case .woman: return "Kora · mujer (voz natural)"
        case .man: return "Kora · hombre (voz natural)"
        }
    }

    /// Su número en el modelo de Piper.
    var speaker: Int { self == .man ? 0 : 1 }
}

/// La voz de Kora: Piper, una red neuronal que funciona sin internet (la misma de Android). Si el modelo no
/// carga, habla la voz en español del sistema.
@MainActor
final class KoraVoice {
    var option = VoiceOption.woman

    private let piper = PiperVoice()
    private let system = AVSpeechSynthesizer()
    private var player: AVAudioPlayer?
    private var speaking: Task<Void, Never>?

    /// Carga el modelo por adelantado, para que la primera palabra salga sin espera.
    func prepare() {
        // "playback" suena aunque el teléfono esté en silencio: para quien usa Kora es su voz
        try? AVAudioSession.sharedInstance().setCategory(.playback, mode: .spokenAudio, options: .mixWithOthers)
        Task { await piper.load() }
    }

    /// Dice un texto. Si estaba diciendo otro, lo corta.
    func speak(_ text: String) {
        let text = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !text.isEmpty else { return }
        stop()
        let speaker = option.speaker
        speaking = Task {
            let audio = await piper.audio(for: text, speaker: speaker)
            guard !Task.isCancelled else { return }
            if let audio, play(audio) { return }
            speakWithSystem(text)
        }
    }

    func stop() {
        speaking?.cancel()
        player?.stop()
        system.stopSpeaking(at: .immediate)
    }

    private func play(_ audio: Data) -> Bool {
        try? AVAudioSession.sharedInstance().setActive(true)
        player = try? AVAudioPlayer(data: audio)
        return player?.play() ?? false
    }

    private func speakWithSystem(_ text: String) {
        let utterance = AVSpeechUtterance(string: text)
        utterance.voice = ["es-ES", "es-MX", "es-US"].lazy.compactMap { AVSpeechSynthesisVoice(language: $0) }.first
        utterance.rate = AVSpeechUtteranceDefaultSpeechRate * 0.9
        utterance.pitchMultiplier = 1.1
        system.speak(utterance)
    }
}

/// Piper `es_ES-sharvard-medium` con sherpa-onnx. Es un actor para generar un audio a la vez, fuera de la pantalla.
actor PiperVoice {
    private var engine: SherpaOnnxOfflineTtsWrapper?
    private var didTry = false
    /// Audios ya generados: las palabras se repiten mucho.
    private let ready = NSCache<NSString, NSData>()

    init() {
        ready.countLimit = 32
    }

    func load() {
        guard !didTry else { return }
        didTry = true
        // Los archivos los copia la fase "Copiar dibujos, letras y voz" del proyecto
        guard let folder = Bundle.main.resourceURL?.appendingPathComponent("piper") else { return }
        let model = folder.appendingPathComponent("es_ES-sharvard-medium.onnx").path
        guard FileManager.default.fileExists(atPath: model) else { return }

        let vits = sherpaOnnxOfflineTtsVitsModelConfig(
            model: model,
            tokens: folder.appendingPathComponent("tokens.txt").path,
            dataDir: folder.appendingPathComponent("espeak-ng-data").path
        )
        var config = sherpaOnnxOfflineTtsConfig(model: sherpaOnnxOfflineTtsModelConfig(vits: vits, numThreads: 2))
        let engine = SherpaOnnxOfflineTtsWrapper(config: &config)
        if engine.tts != nil { self.engine = engine }
    }

    /// Audio WAV con el texto dicho; `nil` si Piper no está disponible o si ya no hace falta.
    func audio(for text: String, speaker: Int) -> Data? {
        let key = "\(speaker)|\(text)" as NSString
        if let saved = ready.object(forKey: key) { return saved as Data }
        load()
        guard let engine, !Task.isCancelled else { return nil }
        let options = SherpaOnnxGenerationConfigSwift(silenceScale: 0.15, speed: 0.95, sid: speaker)
        let result = engine.generateWithConfig(text: text, config: options, callback: nil, arg: nil)
        guard result.audio != nil else { return nil }
        let audio = Data(wave: result.samples, sampleRate: Int(result.sampleRate))
        ready.setObject(audio as NSData, forKey: key)
        return audio
    }
}

extension Data {
    /// Archivo WAV de un canal y 16 bits con las muestras dadas (de -1 a 1).
    init(wave samples: [Float], sampleRate: Int) {
        func bytes<Value: FixedWidthInteger>(_ value: Value) -> Data {
            Swift.withUnsafeBytes(of: value.littleEndian) { Data($0) }
        }
        let size = samples.count * 2
        self.init(capacity: 44 + size)
        append(contentsOf: "RIFF".utf8)
        append(bytes(UInt32(36 + size)))
        append(contentsOf: "WAVEfmt ".utf8)
        append(bytes(UInt32(16)))
        append(bytes(UInt16(1))) // PCM
        append(bytes(UInt16(1))) // un canal
        append(bytes(UInt32(sampleRate)))
        append(bytes(UInt32(sampleRate * 2)))
        append(bytes(UInt16(2)))
        append(bytes(UInt16(16)))
        append(contentsOf: "data".utf8)
        append(bytes(UInt32(size)))
        let values = samples.map { Int16(Swift.max(-1, Swift.min(1, $0)) * Float(Int16.max)).littleEndian }
        append(values.withUnsafeBytes { Data($0) })
    }
}
