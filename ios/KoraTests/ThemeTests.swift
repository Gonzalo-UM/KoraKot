import AVFoundation
import XCTest
@testable import Kora

/// Que en la app esté todo lo que se copia de Android: dibujos, letras y voz.
final class ThemeTests: XCTestCase {
    private func assertExists(_ art: String, line: UInt = #line) {
        XCTAssertNotNil(Art.url(art), "Falta el dibujo \(art)", line: line)
    }

    func testEveryThemeIsComplete() {
        XCTAssertEqual(Set(KoraTheme.all.map(\.id)).count, KoraTheme.all.count)
        for theme in KoraTheme.all {
            var art = [theme.stage.image, theme.branch.image, theme.leftPlants, theme.rightPlants, theme.flyer.image]
            art += theme.scenes.flatMap { [$0.image, $0.thumbnail] }
            art += [theme.sky, theme.roots, theme.pair?.big, theme.pair?.baby, theme.walker?.image].compactMap { $0 }
            art.forEach { assertExists($0) }
            XCTAssertEqual(theme.frames.compactMap(CardFrame.named).count, theme.frames.count, theme.name)
            XCTAssertEqual(theme.backgrounds.compactMap(CardBackground.named).count, theme.backgrounds.count, theme.name)
        }
    }

    func testEveryDrawingExists() {
        CardFrame.all.forEach { assertExists($0.image) }
        CardBackground.all.forEach { assertExists($0.image) }
        let animals = ["owl_real_perch", "owl_baby_perch", "animal_gatita_durmiendo"]
        let pudu = ["", "outline_"].flatMap { group in
            ["body", "head", "leg_ff", "leg_fb", "leg_nf", "leg_nb"].map { "pudu_\(group)\($0)" }
        }
        let others = ["logo_corazon", "logo_latido", "deco_estrella_1_blur", "deco_estrella_2_blur"]
        (animals + pudu + others).forEach { assertExists($0) }
    }

    /// Una tarjeta hecha con un tema también tiene que combinar con los demás.
    func testTranslatesTheLookOfOtherThemes() {
        for theme in KoraTheme.all {
            for frame in CardFrame.all { XCTAssertTrue(theme.frames.contains(theme.frame(frame.id)), "\(theme.id): \(frame.id)") }
            for background in CardBackground.all {
                XCTAssertTrue(theme.backgrounds.contains(theme.background(background.id)), "\(theme.id): \(background.id)")
            }
            XCTAssertEqual(theme.frame(CardFrame.none), CardFrame.none)
            XCTAssertEqual(theme.background("lunares"), "lunares")
        }
    }

    func testFontsExist() {
        for font in ["baloo2", "nunito"] {
            XCTAssertNotNil(Bundle.main.url(forResource: font, withExtension: "ttf", subdirectory: "Fonts"), font)
        }
    }

    func testNaturalVoiceSpeaks() async throws {
        let voice = PiperVoice()
        for speaker in VoiceOption.allCases.map(\.speaker) {
            let audio = await voice.audio(for: "Mariposa", speaker: speaker)
            let duration = try AVAudioPlayer(data: XCTUnwrap(audio)).duration
            XCTAssertGreaterThan(duration, 0.3)
            XCTAssertLessThan(duration, 3)
        }
    }
}
