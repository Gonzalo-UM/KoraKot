import SwiftUI

/// Configuración: "Cuenta" (la app en general) y "Parámetros" (cómo nacen las tarjetas nuevas).
struct SettingsScreen: View {
    @EnvironmentObject private var router: Router
    @Environment(\.theme) private var theme
    @State private var showsCards = false

    var body: some View {
        KoraScreen(title: "Configuración", back: { router.pop() }) {
            ScrollView {
                VStack(spacing: 12) {
                    HStack(spacing: 8) {
                        tab("👤 Cuenta", isSelected: !showsCards) { showsCards = false }
                        tab("🎨 Parámetros", isSelected: showsCards) { showsCards = true }
                    }
                    if showsCards { CardSettings() } else { AccountSettings() }
                }
                .pageWidth()
                .padding(.top, 14)
                .padding(.bottom, 90)
            }
            .scrollDismissesKeyboard(.interactively)
        }
    }

    private func tab(_ title: String, isSelected: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .koraFont(15, weight: 700, .system)
                .foregroundStyle(isSelected ? theme.onAccent : Color.ink.opacity(0.75))
                .frame(maxWidth: .infinity)
                .padding(.vertical, 12)
                .background(isSelected ? theme.accent : Color.chip, in: Capsule())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(isSelected ? [.isSelected] : [])
    }
}

// MARK: - Cuenta

private struct AccountSettings: View {
    @EnvironmentObject private var model: UserModel
    @Environment(\.theme) private var theme

    var body: some View {
        FoldingPanel(title: "👋 Usuario") {
            TextBox(label: "Nombre", text: $model.settings.userName)
            Hint(text: "Este nombre es el que se saluda en el inicio.")
        }
        FoldingPanel(title: "🖌️ Logo") { logo }
        FoldingPanel(title: "✨ Tema") { themes }
        if theme.scenes.count > 1 {
            FoldingPanel(title: "🌲 Fondo de la app") { scenes }
        }
        FoldingPanel(title: "⚡ Rendimiento") {
            Toggle(isOn: $model.settings.animations) {
                VStack(alignment: .leading, spacing: 4) {
                    FormTitle(text: "Animaciones")
                    Hint(text: "Si lo apagas, la app va más liviana.")
                }
            }
            .tint(theme.accent)
        }
        FoldingPanel(title: "🔐 Cuenta") {
            InfoRow(label: "Correo", value: model.session.email)
            InfoRow(label: "Proyecto", value: model.projectID)
            InfoRow(label: "Región de los datos", value: "southamerica-east1 (São Paulo)")
            InfoRow(label: "Sincronización", value: "Activa (en la nube)", color: .jade)
        }
        FoldingPanel(title: "📊 Tus datos") {
            HStack(spacing: 12) {
                Count(value: model.library?.cards.count, label: "tarjetas", color: theme.accent)
                Count(value: model.library?.categories.count, label: "categorías", color: .bubblegum)
            }
        }
        FoldingPanel(title: "💜 Acerca de Kora") {
            VStack(spacing: 6) {
                Text("Apoyo para terapia de lenguaje y habla").koraFont(14, weight: 600, .system)
                Text("Versión \(version)").koraFont(12, .system)
            }
            .foregroundStyle(Color.ink.opacity(0.7))
            .frame(maxWidth: .infinity)
        }
    }

    private var version: String {
        Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? "1.0"
    }

    @ViewBuilder
    private var logo: some View {
        Hint(text: "Color del logo de Kora, el corazón con el latido del Inicio.")
        KoraHeart(color: Color(CardColor.vivid(model.settings.logoColor)), size: 78)
            .frame(width: 112, height: 112)
            .panel(.white.opacity(0.08), cornerRadius: 26)
            .frame(maxWidth: .infinity)
        Button("Igual que las tarjetas") { model.settings.logoColor = model.settings.cardColor }
            .buttonStyle(PillButtonStyle.quiet)
        ColorPalette(selection: model.settings.logoColor, isVivid: true) { model.settings.logoColor = $0 }
    }

    @ViewBuilder
    private var themes: some View {
        Hint(text: "Cambia el estilo de toda la app: fondo, animales, colores, bordes y fondos de las tarjetas.")
        LazyVGrid(columns: [GridItem(.adaptive(minimum: 94), spacing: 12, alignment: .top)], spacing: 14) {
            ForEach(KoraTheme.all) { choice in
                Thumbnail(image: choice.preview, name: choice.name, isSelected: choice.id == theme.id) {
                    model.settings.use(choice)
                }
            }
        }
    }

    @ViewBuilder
    private var scenes: some View {
        Hint(text: "Elige el bosque que se ve detrás de toda la app.")
        LazyVGrid(columns: [GridItem(.adaptive(minimum: 94), spacing: 12, alignment: .top)], spacing: 14) {
            ForEach(theme.scenes.indices, id: \.self) { index in
                let scene = theme.scenes[index]
                Thumbnail(image: scene.thumbnail, name: scene.name, isSelected: index == model.settings.scene) {
                    model.settings.scene = index
                }
            }
        }
    }
}

/// Miniatura de un tema o de un fondo, con su nombre debajo.
private struct Thumbnail: View {
    let image: String
    let name: String
    let isSelected: Bool
    let select: () -> Void
    @Environment(\.theme) private var theme

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 18, style: .continuous)
        Button(action: select) {
            VStack(spacing: 6) {
                Color.clear
                    .frame(height: 96)
                    .overlay { Image(art: image).resizable().scaledToFill() }
                    .clipShape(shape)
                    .overlay {
                        shape.strokeBorder(isSelected ? theme.accent : .white.opacity(0.25), lineWidth: isSelected ? 4 : 1)
                    }
                Text(name)
                    .koraFont(14, weight: 700, .system)
                    .foregroundStyle(isSelected ? theme.accentSoft : Color.ink.opacity(0.8))
                    .multilineTextAlignment(.center)
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(name)
        .accessibilityAddTraits(isSelected ? [.isSelected] : [])
    }
}

private struct InfoRow: View {
    let label: String
    let value: String
    var color = Color.ink

    var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: 12) {
            Text(label).foregroundStyle(Color.ink.opacity(0.65))
            Spacer(minLength: 0)
            Text(value).foregroundStyle(color).multilineTextAlignment(.trailing)
        }
        .koraFont(13, weight: 600, .system)
        .accessibilityElement(children: .combine)
    }
}

private struct Count: View {
    /// `nil` mientras no se sabe.
    let value: Int?
    let label: String
    let color: Color

    var body: some View {
        VStack(spacing: 0) {
            Text(value.map(String.init) ?? "…").koraFont(30, weight: 800).foregroundStyle(Color.ink)
            Text(label).koraFont(12, weight: 700, .system).foregroundStyle(Color.ink.opacity(0.7))
        }
        .padding(.vertical, 12)
        .frame(maxWidth: .infinity)
        .panel(color.opacity(0.18), cornerRadius: 20)
        .accessibilityElement(children: .combine)
    }
}

// MARK: - Parámetros

private struct CardSettings: View {
    @EnvironmentObject private var model: UserModel
    @Environment(\.theme) private var theme
    @State private var isChoosingDesign = false

    /// Tarjeta de ejemplo: no tiene apariencia propia, así muestra la que se elige aquí.
    static let sample = Card(id: "muestra", title: "Gato", details: "Un animal que dice miau")

    var body: some View {
        Hint(text: "Así nacen las tarjetas nuevas. ⚙️ Cada tarjeta ya creada se cambia desde su lápiz.")
            .multilineTextAlignment(.center)
        FoldingPanel(title: "👀 Vista previa", isFixed: true) {
            CardView(card: Self.sample, settings: model.settings) { model.speak(Self.sample.title) }
                .frame(maxWidth: model.settings.cardDesign == CardDesign.square.id ? 220 : .infinity)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 6)
        }
        FoldingPanel(title: "🎨 Color de la tarjeta") {
            ColorPalette(selection: model.settings.cardColor) { model.settings.cardColor = $0 }
        }
        FoldingPanel(title: "🌈 Fondo de la tarjeta") { background }
        FoldingPanel(title: "🌿 Borde de la tarjeta") {
            FrameSwatches(selection: model.settings.cardFrame) { model.settings.cardFrame = $0 }
        }
        FoldingPanel(title: "🔤 Tipo de texto") {
            ForEach(CardFont.allCases) { font in
                OptionRow(isSelected: model.settings.cardFont == font.id) {
                    model.settings.cardFont = font.id
                } label: {
                    Text(font.name).koraFont(12, weight: 700, .system).foregroundStyle(Color.ink.opacity(0.65))
                    Text("Perro, gato y luna").koraFont(18, font.font).foregroundStyle(Color.ink)
                }
            }
        }
        FoldingPanel(title: "🗣️ Voz del audio") { voice }
        FoldingPanel(title: "🧩 Diseño de la tarjeta") {
            let design = CardDesign(rawValue: model.settings.cardDesign) ?? .classic
            FormTitle(text: design.name)
            Hint(text: design.details)
            Button("Elegir diseño") { isChoosingDesign = true }.buttonStyle(PillButtonStyle())
        }
        .sheet(isPresented: $isChoosingDesign) { DesignPicker() }
    }

    @ViewBuilder
    private var background: some View {
        BackgroundSwatches(selection: model.settings.cardBackground) { model.settings.cardBackground = $0 }
        Hint(text: "También puedes usar una foto tuya.")
        PhotoButtons { model.settings.cardBackground = $0 }
        if model.settings.cardBackground.hasPrefix("data:") {
            Button("Quitar la foto") { model.settings.cardBackground = CardBackground.none }
                .koraFont(14, weight: 700, .system)
                .foregroundStyle(Color.ink.opacity(0.75))
        }
    }

    @ViewBuilder
    private var voice: some View {
        ForEach(VoiceOption.allCases) { option in
            OptionRow(isSelected: VoiceOption(saved: model.settings.voice) == option) {
                model.settings.voice = option.id
            } label: {
                Text(option.label).koraFont(15, weight: 700, .system).foregroundStyle(Color.ink)
            }
        }
        Button("Probar voz 🔊") { model.speak("Hola, soy Kora. ¡Vamos a aprender!") }.buttonStyle(PillButtonStyle())
        Hint(text: "Voces Piper es_ES-sharvard (CC BY 3.0, Universidad de Edimburgo).")
    }
}

/// Una opción de una lista, a todo el ancho.
private struct OptionRow<Label: View>: View {
    let isSelected: Bool
    let select: () -> Void
    @ViewBuilder let label: Label
    @Environment(\.theme) private var theme

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 18, style: .continuous)
        Button(action: select) {
            VStack(alignment: .leading, spacing: 2) { label }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, 14)
                .padding(.vertical, 10)
                .background(isSelected ? theme.accent.opacity(0.22) : .white.opacity(0.06), in: shape)
                .overlay { shape.strokeBorder(isSelected ? theme.accent : .white.opacity(0.12), lineWidth: 2) }
                .contentShape(shape)
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(isSelected ? [.isSelected] : [])
    }
}

/// Hoja con una tarjeta de ejemplo de cada diseño, para elegir uno.
private struct DesignPicker: View {
    @EnvironmentObject private var model: UserModel
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        KoraSheet(title: "Elegir diseño 🧩") {
            ForEach(CardDesign.allCases) { design in
                VStack(alignment: .leading, spacing: 8) {
                    FormTitle(text: design.name)
                    Hint(text: design.details)
                    CardView(card: CardSettings.sample, settings: model.settings, design: design) { choose(design) }
                        .frame(maxWidth: design == .square ? 200 : .infinity)
                        .padding(6)
                }
                .padding(12)
                .frame(maxWidth: .infinity, alignment: .leading)
                .panel(.white.opacity(design.id == model.settings.cardDesign ? 0.12 : 0.05), cornerRadius: 18)
                .contentShape(Rectangle())
                .onTapGesture { choose(design) }
                .accessibilityElement(children: .ignore)
                .accessibilityLabel("\(design.name). \(design.details)")
                .accessibilityAddTraits(design.id == model.settings.cardDesign ? [.isButton, .isSelected] : [.isButton])
                .accessibilityAction { choose(design) }
            }
        }
    }

    private func choose(_ design: CardDesign) {
        model.settings.cardDesign = design.id
        dismiss()
    }
}
