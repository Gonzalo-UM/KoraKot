import SwiftUI

/// Botón de la barra de arriba que abre la galería de temas. Muestra el dibujo del que está puesto.
struct ThemesButton: View {
    @EnvironmentObject private var router: Router
    @Environment(\.theme) private var theme

    var body: some View {
        Button { router.chooseTheme() } label: {
            HStack(spacing: 8) {
                Image(art: theme.preview)
                    .resizable()
                    .scaledToFill()
                    .frame(width: 34, height: 34)
                    .clipShape(Circle())
                    .overlay { Circle().strokeBorder(.white, lineWidth: 2) }
                    .accessibilityHidden(true)
                Text("Temas").koraFont(16, weight: 700).foregroundStyle(.white)
            }
            .padding(.leading, 4)
            .padding(.trailing, 14)
            .frame(height: 42)
            .background(.white.opacity(0.18), in: Capsule())
            .contentShape(Capsule())
        }
        .buttonStyle(.plain)
    }
}

/// Galería con el dibujo de cada tema. Tocar uno lo pone y cierra la galería.
struct ThemeGallery: View {
    @EnvironmentObject private var model: UserModel
    @Environment(\.theme) private var theme
    @Environment(\.dismiss) private var dismiss
    @Environment(\.verticalSizeClass) private var height

    var body: some View {
        KoraSheet(title: "Elige un tema") {
            // Con el iPhone de lado hay poca altura: más chicos caben en dos filas
            ThumbnailGrid(minimum: height == .compact ? 79 : 94) {
                ForEach(KoraTheme.all) { choice in
                    Thumbnail(image: choice.preview, name: choice.name, isSelected: choice.id == theme.id) {
                        if choice.id != theme.id { model.settings.use(choice) }
                        dismiss()
                    }
                }
            }
        }
    }
}

/// Miniaturas en filas: tres por fila en el iPhone y más donde haya ancho, para que los temas se vean todos juntos.
struct ThumbnailGrid<Content: View>: View {
    /// Ancho mínimo de cada una.
    var minimum: CGFloat = 94
    @ViewBuilder let content: Content

    var body: some View {
        LazyVGrid(columns: [GridItem(.adaptive(minimum: minimum), spacing: 12, alignment: .top)], spacing: 12) { content }
    }
}

/// Miniatura de un tema o de un fondo, con su nombre debajo.
struct Thumbnail: View {
    let image: String
    let name: String
    let isSelected: Bool
    let select: () -> Void
    @Environment(\.theme) private var theme

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 18, style: .continuous)
        VStack(spacing: 5) {
            Color.clear
                .aspectRatio(1.4, contentMode: .fit)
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
        // Sin `Button`, por lo mismo que en `IconGrid`: al deslizar la hoja con el dedo encima, también se apretaría
        .onTapGesture(perform: select)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(name)
        .accessibilityAddTraits(isSelected ? [.isButton, .isSelected] : [.isButton])
        .accessibilityAction { select() }
    }
}
